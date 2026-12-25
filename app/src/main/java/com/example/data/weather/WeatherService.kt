package com.example.data.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WeatherCity(
    val id: String,
    val nameAr: String,
    val lat: Double,
    val lon: Double
)

object WeatherPresets {
    val cities = listOf(
        WeatherCity("riyadh", "الرياض", 24.7136, 46.6753),
        WeatherCity("jeddah", "جدة", 21.4858, 39.1925),
        WeatherCity("dammam", "الدمام", 26.4207, 50.0888),
        WeatherCity("dubai", "دبي", 25.2048, 55.2708),
        WeatherCity("kuwait", "الكويت", 29.3759, 47.9774),
        WeatherCity("cairo", "القاهرة", 30.0444, 31.2357)
    )

    fun findById(id: String): WeatherCity = cities.firstOrNull { it.id == id } ?: cities.first()
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Ready(
        val cityNameAr: String,
        val temperatureC: Int,
        val windKmh: Int,
        val conditionAr: String,
        val weatherCode: Int,
        val isDay: Boolean,
        val isFromGps: Boolean
    ) : WeatherUiState

    data class Error(val cityNameAr: String, val messageAr: String) : WeatherUiState
}

class WeatherService {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchCurrentWeather(
        lat: Double,
        lon: Double,
        cityNameAr: String,
        isFromGps: Boolean
    ): WeatherUiState = withContext(Dispatchers.IO) {
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
            return@withContext WeatherUiState.Error(cityNameAr, "إحداثيات غير صالحة")
        }
        try {
            val url =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,wind_speed_10m,is_day"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext WeatherUiState.Error(cityNameAr, "تعذر تحديث الطقس")
                }
                val contentLength = response.body?.contentLength() ?: -1L
                if (contentLength > MAX_WEATHER_BODY_BYTES) {
                    return@withContext WeatherUiState.Error(cityNameAr, "بيانات غير صالحة")
                }
                val body = response.peekBody(MAX_WEATHER_BODY_BYTES).string()
                if (body.isBlank()) {
                    return@withContext WeatherUiState.Error(cityNameAr, "بيانات غير متوفرة")
                }
                val root = JSONObject(body)
                val current = root.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").toInt()
                val code = current.getInt("weather_code")
                val wind = current.getDouble("wind_speed_10m").toInt()
                val isDay = current.optInt("is_day", 1) == 1

                WeatherUiState.Ready(
                    cityNameAr = cityNameAr,
                    temperatureC = temp,
                    windKmh = wind,
                    conditionAr = mapWmoToArabic(code),
                    weatherCode = code,
                    isDay = isDay,
                    isFromGps = isFromGps
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            WeatherUiState.Error(cityNameAr, "غير متصل")
        }
    }

    private fun mapWmoToArabic(code: Int): String = when (code) {
        0 -> "سماء صافية"
        1, 2 -> "غائم جزئياً"
        3 -> "غائم"
        45, 48 -> "ضباب خفيف"
        51, 53, 55, 61, 63, 65 -> "أمطار"
        71, 73, 75 -> "ثلوج"
        80, 81, 82 -> "زخات مطر"
        95, 96, 99 -> "عاصفة رعدية"
        else -> "معتدل"
    }

    private companion object {
        const val MAX_WEATHER_BODY_BYTES = 256L * 1024L
    }
}
