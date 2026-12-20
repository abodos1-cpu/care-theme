package com.example.data.hazard

import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

object RoadHazardShareCodec {
    private const val PACK_FORMAT_VERSION = 1
    const val MAX_IMPORT_JSON_CHARS = 512 * 1024
    const val MAX_IMPORT_ITEMS = 500

    fun exportPackJson(
        hazards: List<RoadHazardEntity>,
        packLabelAr: String = "حزمة نقاط التحذير الشخصية"
    ): String {
        val root = JSONObject()
        root.put("format", "haval_road_hazards_pack")
        root.put("version", PACK_FORMAT_VERSION)
        root.put("label", packLabelAr.trim().take(80))
        root.put("exportedAtMillis", System.currentTimeMillis())

        val arr = JSONArray()
        hazards.take(MAX_IMPORT_ITEMS).forEach { h ->
            if (!RoadHazardRepository.isValidCoordinate(h.latitude, h.longitude)) return@forEach
            val item = JSONObject()
            item.put("typeId", h.type.id)
            item.put("titleAr", h.displayTitleAr.take(80))
            item.put("lat", h.latitude)
            item.put("lon", h.longitude)
            if (h.headingDeg != null && h.headingDeg.isFinite()) {
                item.put("headingDeg", h.headingDeg.toDouble())
            }
            item.put("bothDirections", h.bothDirections)
            if (h.type == RoadHazardType.RADAR && h.radarSpeedLimitKmh != null) {
                item.put("radarSpeedLimitKmh", h.radarSpeedLimitKmh.coerceIn(30, 180))
            }
            arr.put(item)
        }
        root.put("hazards", arr)
        return root.toString(2)
    }

    fun parseImportPackJson(rawJson: String): Result<List<RoadHazardEntity>> = runCatching {
        if (rawJson.isBlank()) {
            throw IllegalArgumentException("الملف فارغ")
        }
        if (rawJson.length > MAX_IMPORT_JSON_CHARS) {
            throw IllegalArgumentException("حجم الملف أكبر من الحد المسموح (512 كيلوبايت)")
        }
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("hazards")
            ?: throw IllegalArgumentException("صيغة ملف نقاط التحذير غير صحيحة")

        val now = System.currentTimeMillis()
        val parsed = mutableListOf<RoadHazardEntity>()
        val limit = minOf(arr.length(), MAX_IMPORT_ITEMS)
        for (i in 0 until limit) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (!RoadHazardRepository.isValidCoordinate(lat, lon)) continue
            val type = RoadHazardType.fromId(obj.optString("typeId", ""))
            val title = obj.optString("titleAr", "").trim().take(80).ifEmpty { type.labelAr }
            val heading = if (obj.has("headingDeg") && !obj.isNull("headingDeg")) {
                val h = obj.optDouble("headingDeg", Double.NaN)
                if (h.isFinite()) (((h.toFloat() % 360f) + 360f) % 360f) else null
            } else {
                null
            }
            val bothDirs = obj.optBoolean("bothDirections", heading == null)
            val radarLimit = if (type == RoadHazardType.RADAR && obj.has("radarSpeedLimitKmh") && !obj.isNull("radarSpeedLimitKmh")) {
                obj.optInt("radarSpeedLimitKmh", 0).takeIf { it in 30..180 }
            } else {
                null
            }
            parsed += RoadHazardEntity(
                id = "imp_${now}_${i}_${UUID.randomUUID().toString().take(6)}",
                typeId = type.id,
                titleAr = title,
                latitude = lat,
                longitude = lon,
                headingDeg = heading,
                bothDirections = bothDirs,
                radarSpeedLimitKmh = radarLimit,
                createdAtMillis = now + i,
                hitCount = 0
            )
        }
        parsed
    }
}
