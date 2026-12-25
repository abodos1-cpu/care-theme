package com.example.data.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val latestTag: String,
        val apkDownloadUrl: String,
        val releasePageUrl: String
    ) : UpdateCheckState

    data class UpdateAvailable(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val latestVersionName: String,
        val latestVersionCode: Int?,
        val releaseTag: String,
        val releaseNotes: String,
        val apkDownloadUrl: String,
        val releasePageUrl: String
    ) : UpdateCheckState

    data class NoReleasesYet(
        val releasesPageUrl: String
    ) : UpdateCheckState

    data class Error(
        val messageAr: String
    ) : UpdateCheckState
}

sealed interface ApkDownloadResult {
    data class ReadyToInstall(
        val apkFile: File,
        val packageName: String,
        val versionName: String,
        val versionCode: Int,
        val installedSigPrefix: String?,
        val archiveSigPrefix: String?,
        val isSignatureCompatible: Boolean
    ) : ApkDownloadResult

    data class Failed(
        val messageAr: String
    ) : ApkDownloadResult
}

sealed interface ApkInstallUiState {
    data object Idle : ApkInstallUiState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long = 0L,
        val estimatedSecondsRemaining: Long? = null
    ) : ApkInstallUiState {
        val progressFraction: Float?
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }
    data class NeedsInstallPermission(val readyApk: ApkDownloadResult.ReadyToInstall) : ApkInstallUiState
    data class Installing(val readyApk: ApkDownloadResult.ReadyToInstall) : ApkInstallUiState
    data object Success : ApkInstallUiState
    data class Failed(
        val messageAr: String,
        val readyApk: ApkDownloadResult.ReadyToInstall? = null,
        val isSignatureConflict: Boolean = false
    ) : ApkInstallUiState
}

fun computeDownloadSpeedAndEta(
    downloadedBytes: Long,
    totalBytes: Long,
    elapsedMillis: Long
): Pair<Long, Long?> {
    if (downloadedBytes <= 0L || elapsedMillis < 400L) return 0L to null
    val speedBytesPerSec = ((downloadedBytes * 1000L) / elapsedMillis).coerceAtLeast(1L)
    val etaSeconds = if (totalBytes > downloadedBytes) {
        val remainingBytes = totalBytes - downloadedBytes
        ((remainingBytes + speedBytesPerSec - 1L) / speedBytesPerSec).coerceAtLeast(1L)
    } else if (totalBytes > 0L && downloadedBytes >= totalBytes) {
        0L
    } else {
        null
    }
    return speedBytesPerSec to etaSeconds
}

fun formatDownloadEtaAr(seconds: Long?): String = when {
    seconds == null -> "جاري حساب المدة..."
    seconds <= 3L -> "ثوانٍ قليلة متبقية"
    seconds < 60L -> "المتبقي ~${seconds} ثانية"
    else -> {
        val mins = seconds / 60L
        val remSecs = seconds % 60L
        if (remSecs == 0L) {
            "المتبقي ~${mins} دقيقة"
        } else {
            "المتبقي ~${mins} د ${remSecs} ث"
        }
    }
}

object AppUpdateChecker {
    const val GITHUB_OWNER = "abodos1-cpu"
    const val GITHUB_REPO = "care-theme"
    const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val DIRECT_LATEST_APK_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest/download/car-theme.apk"
    const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val EXPECTED_SIGNING_SHA256_PREFIX = "89:AC:1F:A7"

    private fun githubApiTokenOrNull(): String? =
        BuildConfig.GITHUB_UPDATE_TOKEN.trim().takeIf {
            it.isNotEmpty() && !it.equals("optional_github_token_here", ignoreCase = true)
        }

    private const val MIN_VALID_APK_BYTES = 1_000_000L
    internal const val MAX_VALID_APK_BYTES = 150L * 1024L * 1024L
    private const val MAX_RELEASE_JSON_BYTES = 512L * 1024L
    private val VALID_RELEASE_TAG_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private const val MAX_SAFE_REDIRECTS = 5

    internal fun isAllowedDownloadRedirectHost(host: String): Boolean {
        val normalized = host.trim().lowercase()
        if (normalized.isEmpty()) return false
        return normalized == "github.com" ||
            normalized == "api.github.com" ||
            normalized == "codeload.github.com" ||
            normalized == "objects.githubusercontent.com" ||
            normalized == "release-assets.githubusercontent.com" ||
            normalized == "github-releases.githubusercontent.com" ||
            (normalized.endsWith(".githubusercontent.com") && normalized.length > ".githubusercontent.com".length)
    }

    internal fun isAllowedDownloadRedirectUrl(url: HttpUrl): Boolean {
        if (url.scheme != "https") return false
        if (url.encodedUsername.isNotEmpty() || url.encodedPassword.isNotEmpty()) return false
        return isAllowedDownloadRedirectHost(url.host)
    }

    private val validatedRedirectInterceptor = Interceptor { chain ->
        var currentRequest = chain.request()
        if (!isAllowedDownloadRedirectUrl(currentRequest.url)) {
            throw IOException("Blocked download request to untrusted host")
        }
        var response = chain.proceed(currentRequest)
        var redirectCount = 0
        while (response.isRedirect) {
            if (redirectCount >= MAX_SAFE_REDIRECTS) {
                response.close()
                throw IOException("Too many redirects during update download")
            }
            val location = response.header("Location")
            if (location.isNullOrBlank()) {
                return@Interceptor response
            }
            val nextUrl = currentRequest.url.resolve(location)
            if (nextUrl == null || !isAllowedDownloadRedirectUrl(nextUrl)) {
                response.close()
                throw IOException("Blocked update redirect to untrusted destination")
            }
            response.close()
            val nextReqBuilder = currentRequest.newBuilder().url(nextUrl)
            if (!nextUrl.host.equals(currentRequest.url.host, ignoreCase = true)) {
                nextReqBuilder.removeHeader("Authorization")
            }
            currentRequest = nextReqBuilder.build()
            response = chain.proceed(currentRequest)
            redirectCount++
        }
        response
    }

    private val apiClient: OkHttpClient by lazy {
        client.newBuilder()
            .addInterceptor(validatedRedirectInterceptor)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        client.newBuilder()
            .addInterceptor(validatedRedirectInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkLatestRelease(
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val requestBuilder = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "car-launcher-haval-h9")
            githubApiTokenOrNull()?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
            }
            val request = requestBuilder.build()

            apiClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateCheckState.NoReleasesYet(RELEASES_PAGE_URL)
                }
                if (response.code == 403 || response.code == 429) {
                    checkLatestReleaseViaWebRedirect(currentVersionName, currentVersionCode)
                        ?.let { return@withContext it }
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckState.Error(
                        "تعذر الاتصال بـ GitHub حالياً (رمز ${response.code}). تأكد من اتصال الإنترنت."
                    )
                }
                val contentLength = response.body?.contentLength() ?: -1L
                if (contentLength > MAX_RELEASE_JSON_BYTES) {
                    return@withContext UpdateCheckState.Error("استجابة غير صالحة من خادم التحديثات.")
                }
                val rawBody = response.peekBody(MAX_RELEASE_JSON_BYTES).string()
                if (rawBody.isBlank()) {
                    return@withContext UpdateCheckState.Error("استجابة فارغة من خادم التحديثات.")
                }

                parseReleaseJson(
                    rawJson = rawBody,
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            checkLatestReleaseViaWebRedirect(currentVersionName, currentVersionCode)
                ?: UpdateCheckState.Error("تعذر فحص التحديثات. تحقق من اتصال الإنترنت في شاشة السيارة.")
        }
    }

    private fun checkLatestReleaseViaWebRedirect(
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckState? {
        return runCatching {
            val noRedirectClient = client.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
            val req = Request.Builder()
                .url(RELEASES_PAGE_URL)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("User-Agent", "car-launcher-haval-h9")
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location") ?: resp.request.url.toString()
                val tag = parseLatestTagFromRedirectUrl(location) ?: return@runCatching null
                val remoteCode = extractBuildCodeFromTag(tag)
                val remoteVersionName = extractVersionNameFromTag(tag).ifBlank { currentVersionName }
                val isNewer = when {
                    remoteCode != null -> remoteCode > currentVersionCode
                    else -> compareVersionNames(remoteVersionName, currentVersionName) > 0
                }
                val apkUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/download/$tag/car-theme.apk"
                val pageUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/tag/$tag"
                if (isNewer) {
                    UpdateCheckState.UpdateAvailable(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        latestVersionName = remoteVersionName,
                        latestVersionCode = remoteCode,
                        releaseTag = tag,
                        releaseNotes = "تحديث متاح ($tag) عبر المسار الاحتياطي السريع.",
                        apkDownloadUrl = apkUrl,
                        releasePageUrl = pageUrl
                    )
                } else {
                    UpdateCheckState.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        latestTag = tag,
                        apkDownloadUrl = apkUrl,
                        releasePageUrl = pageUrl
                    )
                }
            }
        }.getOrNull()
    }

    internal fun parseLatestTagFromRedirectUrl(urlOrPath: String): String? {
        val marker = "/releases/tag/"
        val idx = urlOrPath.indexOf(marker, ignoreCase = true)
        if (idx < 0) return null
        val tail = urlOrPath.substring(idx + marker.length)
            .substringBefore('?')
            .substringBefore('#')
            .trim('/')
            .trim()
        if (tail.isEmpty() || tail.equals("latest", ignoreCase = true) || tail.contains("..")) {
            return null
        }
        return tail.takeIf { VALID_RELEASE_TAG_REGEX.matches(it) }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        preferredUrl: String?,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        val targetUrl = resolveDownloadTargetUrl(preferredUrl)
        runCatching {
            File(context.cacheDir, "updates").listFiles()?.forEach { it.delete() }
        }
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val partFile = File(updatesDir, "car-launcher.apk.part")
        val finalApkFile = File(updatesDir, "car-launcher.apk")

        try {
            val apiToken = githubApiTokenOrNull()
            val isGitHubApiAsset = apiToken != null && sanitizeApiAssetUrl(targetUrl) != null
            val requestBuilder = Request.Builder()
                .url(targetUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header(
                    "Accept",
                    if (isGitHubApiAsset) {
                        "application/octet-stream"
                    } else {
                        "application/vnd.android.package-archive, application/octet-stream, */*"
                    }
                )
                .header("User-Agent", "car-launcher-haval-h9")
            if (isGitHubApiAsset) {
                requestBuilder.header("Authorization", "Bearer $apiToken")
            }
            val request = requestBuilder.build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadResult.Failed(
                        "تعذر تحميل ملف التحديث (رمز ${response.code}). تأكد من وجود إصدار منشور واتصال الإنترنت."
                    )
                }
                val body = response.body ?: return@withContext ApkDownloadResult.Failed(
                    "خادم التحميل أعاد ملفاً فارغاً."
                )
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    return@withContext ApkDownloadResult.Failed(
                        "الرابط أعاد صفحة ويب بدلاً من ملف APK. تأكد من رفع الملف في GitHub Releases."
                    )
                }

                val totalBytes = body.contentLength().coerceAtLeast(-1L)
                if (totalBytes > MAX_VALID_APK_BYTES) {
                    return@withContext ApkDownloadResult.Failed(
                        "حجم ملف التحديث يتجاوز الحد الأقصى المسموح به."
                    )
                }
                var downloadedBytes = 0L
                var lastReportedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            downloadedBytes += read
                            if (downloadedBytes > MAX_VALID_APK_BYTES) {
                                runCatching { partFile.delete() }
                                return@withContext ApkDownloadResult.Failed(
                                    "تجاوز حجم التنزيل الحد الأقصى المسموح به وتم إيقافه."
                                )
                            }
                            output.write(buffer, 0, read)
                            if (downloadedBytes - lastReportedBytes >= 131_072L ||
                                (totalBytes > 0L && downloadedBytes >= totalBytes)
                            ) {
                                lastReportedBytes = downloadedBytes
                                onProgress(downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloadedBytes, totalBytes)
            }

            if (!partFile.exists() || partFile.length() < MIN_VALID_APK_BYTES) {
                runCatching { partFile.delete() }
                return@withContext ApkDownloadResult.Failed(
                    "الملف المحمّل غير مكتمل (${partFile.length()} بايت). أعد المحاولة عند استقرار الإنترنت."
                )
            }

            val magicHeader = ByteArray(4)
            val headerRead = FileInputStream(partFile).use { it.read(magicHeader) }
            if (headerRead < 4 || !isValidApkMagicHeader(magicHeader)) {
                runCatching { partFile.delete() }
                return@withContext ApkDownloadResult.Failed(
                    "الملف المحمّل ليس حزمة APK صالحة (ترويسة الملف غير مدعومة)."
                )
            }

            if (finalApkFile.exists()) {
                runCatching { finalApkFile.delete() }
            }
            if (!partFile.renameTo(finalApkFile)) {
                partFile.copyTo(finalApkFile, overwrite = true)
                runCatching { partFile.delete() }
            }

            verifyApkArchive(context, finalApkFile)
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            if (e is CancellationException) throw e
            ApkDownloadResult.Failed(
                "فشل تنزيل التحديث: ${e.localizedMessage ?: "خطأ في الاتصال"}."
            )
        }
    }

    private fun resolveDownloadTargetUrl(preferredUrl: String?): String {
        val apiToken = githubApiTokenOrNull()
        val sanitizedApi = if (apiToken != null) preferredUrl?.let(::sanitizeApiAssetUrl) else null
        if (sanitizedApi != null) {
            return sanitizedApi
        }
        val sanitized = preferredUrl?.let(::sanitizeRepoUrl)
        if (sanitized != null && !sanitized.equals(DIRECT_LATEST_APK_URL, ignoreCase = true)) {
            return sanitized
        }
        // Try resolving the direct tag download asset URL once to minimize redirects
        val resolvedFromApi = runCatching {
            val requestBuilder = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "car-launcher-haval-h9")
            apiToken?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
            }
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val raw = response.body?.string().orEmpty()
                if (raw.isBlank()) return@runCatching null
                val assets = JSONObject(raw).optJSONArray("assets") ?: return@runCatching null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        if (apiToken != null) {
                            sanitizeApiAssetUrl(asset.optString("url", ""))?.let { return@runCatching it }
                        }
                        sanitizeRepoUrl(asset.optString("browser_download_url", ""))?.let { return@runCatching it }
                    }
                }
                null
            }
        }.getOrNull()

        return resolvedFromApi ?: sanitized ?: DIRECT_LATEST_APK_URL
    }

    @Suppress("DEPRECATION")
    private fun verifyApkArchive(context: Context, apkFile: File): ApkDownloadResult {
        val pm = context.packageManager
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
                )
            }.getOrNull()
                ?: runCatching {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
                }.getOrNull()
                ?: runCatching {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
                }.getOrNull()
                ?: runCatching {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
                }.getOrNull()
        } else {
            runCatching {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
            }.getOrNull()
                ?: runCatching {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
                }.getOrNull()
        } ?: return ApkDownloadResult.Failed(
            "تعذر قراءة بيانات حزمة التحديث (ملف APK تالف أو غير مدعوم على هذا الإصدار)."
        )

        if (archiveInfo.packageName != context.packageName) {
            runCatching { apkFile.delete() }
            return ApkDownloadResult.Failed(
                "معرّف الحزمة (${archiveInfo.packageName}) لا يطابق التطبيق المثبت (${context.packageName})."
            )
        }

        val archiveDigests = extractSigningSha256HexList(archiveInfo)
        val installedDigests = getInstalledSigningSha256HexList(context)
        if (archiveDigests.isEmpty()) {
            runCatching { apkFile.delete() }
            return ApkDownloadResult.Failed(
                "حزمة التحديث غير موقّعة رقمياً أو تعذر التحقق من شهادتها."
            )
        }
        val archiveSigPrefix = extractSigningPrefixFromPackageInfo(archiveInfo)
        val installedSigPrefix = getInstalledSigningSha256Prefix(context)
        val isSigCompatible = isArchiveSignatureCompatible(installedDigests, archiveDigests)

        return ApkDownloadResult.ReadyToInstall(
            apkFile = apkFile,
            packageName = archiveInfo.packageName,
            versionName = archiveInfo.versionName ?: BuildConfigVersionFallback(archiveInfo),
            versionCode = PackageInfoCompat.getLongVersionCode(archiveInfo).toInt(),
            installedSigPrefix = installedSigPrefix,
            archiveSigPrefix = archiveSigPrefix,
            isSignatureCompatible = isSigCompatible
        )
    }

    private fun BuildConfigVersionFallback(info: android.content.pm.PackageInfo): String =
        PackageInfoCompat.getLongVersionCode(info).toString()

    internal fun isValidApkMagicHeader(firstFourBytes: ByteArray): Boolean =
        firstFourBytes.size >= 4 &&
            firstFourBytes[0] == 0x50.toByte() &&
            firstFourBytes[1] == 0x4B.toByte() &&
            firstFourBytes[2] == 0x03.toByte() &&
            firstFourBytes[3] == 0x04.toByte()

    internal fun parseReleaseJson(
        rawJson: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): UpdateCheckState {
        val json = JSONObject(rawJson)
        val tagName = json.optString("tag_name", "").trim()
        val htmlUrl = sanitizeRepoUrl(json.optString("html_url", "")) ?: RELEASES_PAGE_URL
        val notes = json.optString("body", "").trim()

        var apkUrl: String? = null
        val useApiAssetUrl = githubApiTokenOrNull() != null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = if (useApiAssetUrl) {
                        sanitizeApiAssetUrl(asset.optString("url", ""))
                            ?: sanitizeRepoUrl(asset.optString("browser_download_url", ""))
                    } else {
                        sanitizeRepoUrl(asset.optString("browser_download_url", ""))
                    }
                    if (apkUrl != null) break
                }
            }
        }
        val resolvedApkUrl = apkUrl ?: DIRECT_LATEST_APK_URL

        val remoteCode = extractBuildCodeFromTag(tagName)
        val remoteVersionName = extractVersionNameFromTag(tagName).ifBlank { currentVersionName }

        val isNewer = when {
            remoteCode != null -> remoteCode > currentVersionCode
            else -> compareVersionNames(remoteVersionName, currentVersionName) > 0
        }

        return if (isNewer) {
            UpdateCheckState.UpdateAvailable(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                latestVersionName = remoteVersionName,
                latestVersionCode = remoteCode,
                releaseTag = tagName.ifBlank { remoteVersionName },
                releaseNotes = notes,
                apkDownloadUrl = resolvedApkUrl,
                releasePageUrl = htmlUrl
            )
        } else {
            UpdateCheckState.UpToDate(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                latestTag = tagName.ifBlank { "v$currentVersionName" },
                apkDownloadUrl = resolvedApkUrl,
                releasePageUrl = htmlUrl
            )
        }
    }

    internal fun extractBuildCodeFromTag(tag: String): Int? {
        val match = Regex("(?i)(?:-b|-c)(\\d+)$").find(tag.trim()) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()
    }

    internal fun extractVersionNameFromTag(tag: String): String {
        return tag.trim()
            .removePrefix("v")
            .removePrefix("V")
            .replace(Regex("(?i)(?:-b|-c)\\d+$"), "")
            .trim()
    }

    internal fun compareVersionNames(remote: String, local: String): Int {
        val rParts = remote.split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val lParts = local.split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    internal fun sanitizeRepoUrl(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any(Char::isWhitespace) || trimmed.contains("..")) {
            return null
        }
        val parsed = trimmed.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "https" || !parsed.host.equals("github.com", ignoreCase = true)) {
            return null
        }
        if (parsed.encodedUsername.isNotEmpty() || parsed.encodedPassword.isNotEmpty()) {
            return null
        }
        val basePath = "/$GITHUB_OWNER/$GITHUB_REPO"
        val path = parsed.encodedPath
        return if (path == basePath || path.startsWith("$basePath/")) {
            parsed.toString()
        } else {
            null
        }
    }

    internal fun sanitizeApiAssetUrl(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any(Char::isWhitespace) || trimmed.contains("..")) {
            return null
        }
        val parsed = trimmed.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "https" || !parsed.host.equals("api.github.com", ignoreCase = true)) {
            return null
        }
        if (parsed.encodedUsername.isNotEmpty() || parsed.encodedPassword.isNotEmpty()) {
            return null
        }
        val requiredPrefix = "/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/assets/"
        return if (parsed.encodedPath.startsWith(requiredPrefix)) {
            parsed.toString()
        } else {
            null
        }
    }

    internal fun isArchiveSignatureCompatible(
        installedSha256Digests: List<String>,
        archiveSha256Digests: List<String>
    ): Boolean {
        if (installedSha256Digests.isEmpty() || archiveSha256Digests.isEmpty()) {
            return false
        }
        return installedSha256Digests.any { installed ->
            archiveSha256Digests.any { archive -> installed.equals(archive, ignoreCase = true) }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractRawSigningCertBytes(info: android.content.pm.PackageInfo): List<ByteArray> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            signingInfo?.apkContentsSigners?.takeIf { it.isNotEmpty() }
                ?: signingInfo?.signingCertificateHistory?.takeIf { it.isNotEmpty() }
                ?: info.signatures?.takeIf { it.isNotEmpty() }
        } else {
            info.signatures?.takeIf { it.isNotEmpty() }
        }
        return sigs?.map { it.toByteArray() }.orEmpty()
    }

    private fun extractSigningSha256HexList(info: android.content.pm.PackageInfo): List<String> =
        extractRawSigningCertBytes(info).map(::computeSha256Hex)

    private fun extractSigningPrefixFromPackageInfo(info: android.content.pm.PackageInfo): String? {
        val bytes = extractRawSigningCertBytes(info).firstOrNull() ?: return null
        return computeSha256Prefix(bytes)
    }

    internal fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { b -> "%02X".format(b) }
    }

    internal fun computeSha256Prefix(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.take(4).joinToString(":") { b -> "%02X".format(b) }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfoWithSigners(context: Context): android.content.pm.PackageInfo? {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
                )
            }.getOrNull()
                ?: runCatching {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                }.getOrNull()
                ?: runCatching {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                }.getOrNull()
        } else {
            runCatching {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }.getOrNull()
        }
    }

    fun getInstalledSigningSha256HexList(context: Context): List<String> {
        val info = getInstalledPackageInfoWithSigners(context) ?: return emptyList()
        return extractSigningSha256HexList(info)
    }

    fun getInstalledSigningSha256Prefix(context: Context): String? {
        val info = getInstalledPackageInfoWithSigners(context) ?: return null
        return extractSigningPrefixFromPackageInfo(info)
    }

    fun isMatchingExpectedSignature(prefix: String?): Boolean =
        prefix != null && prefix.equals(EXPECTED_SIGNING_SHA256_PREFIX, ignoreCase = true)
}
