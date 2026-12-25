package com.example.data.security

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.example.data.preferences.CockpitSettings
import com.example.data.update.AppUpdateChecker
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

enum class LicenseProtectionMode(val titleAr: String, val subtitleAr: String) {
    DEVICE_PINNED(
        titleAr = "مقفل برقم الشاشة المصرح بها",
        subtitleAr = "يعمل التطبيق حصرياً على معرّف الجهاز المصرح به أثناء البناء ولا يمكن تشغيله على أي جهاز آخر"
    ),
    ACTIVATION_CODE_REQUIRED(
        titleAr = "مقفل بكود تفعيل مرتبط بالجهاز",
        subtitleAr = "يرتبط التطبيق ببصمة هذه الشاشة ولا ينتقل التفعيل عند نسخ النسخة أو بياناتها لجهاز آخر"
    ),
    LOCAL_BOUND(
        titleAr = "مربوط محلياً بهذه الشاشة",
        subtitleAr = "تم ربط الإعدادات محلياً ببصمة هذه الشاشة مع قابلية الترقية عبر التحديث المباشر"
    ),
    OPEN_OWNER_SETUP(
        titleAr = "جاهز للربط بجهاز واحد",
        subtitleAr = "انسخ معرّف الجهاز وأضفه في إعدادات البناء لقفل أي نسخ مستقبلية على هذه الشاشة فقط"
    )
}

enum class LicenseLockReason {
    NONE,
    DEVICE_NOT_AUTHORIZED,
    ACTIVATION_CODE_REQUIRED,
    TAMPERED_SIGNATURE
}

@Immutable
data class DeviceLicenseUiState(
    val deviceId: String = "",
    val signingPrefix: String = "",
    val isLocked: Boolean = false,
    val lockReason: LicenseLockReason = LicenseLockReason.NONE,
    val mode: LicenseProtectionMode = LicenseProtectionMode.OPEN_OWNER_SETUP,
    val isActivatedLocally: Boolean = false,
    val hasPinnedDeviceRule: Boolean = false,
    val hasSecretCodeRule: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val statusMessageAr: String = ""
)

data class DeviceIdentitySnapshot(
    val deviceId: String,
    val certDigestHex: String,
    val signingPrefix: String,
    val hasValidSignature: Boolean
)

object DeviceLicenseManager {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "haval_h9_device_license_hmac_v1"
    private const val PLACEHOLDER_PREFIX = "optional_"
    private val DEVICE_ID_HEX_REGEX = Regex("^[0-9A-F]{12}$")
    private val ACTIVATION_HEX_REGEX = Regex("^[0-9A-F]{16}$")

    fun isConfiguredSecretValue(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        return !lower.startsWith(PLACEHOLDER_PREFIX) &&
            lower != "your_api_key_here" &&
            lower != "change_me" &&
            lower != "placeholder"
    }

    fun readConfiguredAuthorizedDeviceIds(): List<String> {
        val raw = runCatching { BuildConfig.AUTHORIZED_DEVICE_ID }.getOrNull().orEmpty()
        return parseAuthorizedDeviceIds(raw)
    }

    fun readConfiguredActivationSecret(): String {
        val raw = runCatching { BuildConfig.DEVICE_ACTIVATION_SECRET }.getOrNull().orEmpty().trim()
        return if (isConfiguredSecretValue(raw)) raw else ""
    }

    fun parseAuthorizedDeviceIds(rawAllowlist: String): List<String> {
        if (!isConfiguredSecretValue(rawAllowlist)) return emptyList()
        return rawAllowlist.split(',', ';', '\n', ' ')
            .mapNotNull { token -> normalizeDeviceIdOrNull(token) }
            .distinct()
    }

    fun normalizeDeviceIdOrNull(raw: String?): String? {
        val stripped = raw.orEmpty()
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
        val hexPart = when {
            stripped.startsWith("HV9") && stripped.length == 15 -> stripped.substring(3)
            stripped.length == 12 -> stripped
            else -> return null
        }
        if (!DEVICE_ID_HEX_REGEX.matches(hexPart)) return null
        return "HV9-${hexPart.substring(0, 4)}-${hexPart.substring(4, 8)}-${hexPart.substring(8, 12)}"
    }

    fun normalizeActivationCodeOrNull(raw: String?): String? {
        val stripped = raw.orEmpty()
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
        if (!ACTIVATION_HEX_REGEX.matches(stripped)) return null
        return "${stripped.substring(0, 4)}-${stripped.substring(4, 8)}-${stripped.substring(8, 12)}-${stripped.substring(12, 16)}"
    }

    fun computeDeviceId(
        androidId: String,
        packageName: String,
        certDigestHex: String
    ): String {
        val safeAndroidId = androidId.trim().lowercase().ifBlank { "fallback-device-id" }
        val safePackage = packageName.trim().lowercase().ifBlank { "com.aistudio.havalh9.dashkx" }
        val safeCert = certDigestHex.trim().uppercase()
        val material = "HV9_DEVICE_V1|$safeAndroidId|$safePackage|$safeCert"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(StandardCharsets.UTF_8))
        val hex12 = digest.take(6).joinToString("") { b -> "%02X".format(b) }
        return "HV9-${hex12.substring(0, 4)}-${hex12.substring(4, 8)}-${hex12.substring(8, 12)}"
    }

    fun generateActivationCode(secret: String, deviceId: String): String? {
        val cleanSecret = secret.trim()
        val canonicalDeviceId = normalizeDeviceIdOrNull(deviceId) ?: return null
        if (!isConfiguredSecretValue(cleanSecret)) return null
        val hmacBytes = computeHmacSha256(
            keyBytes = cleanSecret.toByteArray(StandardCharsets.UTF_8),
            message = "CAR_LAUNCHER_ACTIVATE_V1:$canonicalDeviceId"
        )
        val hex16 = hmacBytes.take(8).joinToString("") { b -> "%02X".format(b) }
        return "${hex16.substring(0, 4)}-${hex16.substring(4, 8)}-${hex16.substring(8, 12)}-${hex16.substring(12, 16)}"
    }

    fun verifyActivationCode(secret: String, deviceId: String, candidateCode: String): Boolean {
        val expected = generateActivationCode(secret, deviceId) ?: return false
        val normalizedCandidate = normalizeActivationCodeOrNull(candidateCode) ?: return false
        return constantTimeEquals(expected, normalizedCandidate)
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return MessageDigest.isEqual(
            a.toByteArray(StandardCharsets.UTF_8),
            b.toByteArray(StandardCharsets.UTF_8)
        )
    }

    fun computeBindingProof(
        deviceId: String,
        certDigestHex: String,
        secret: String,
        keystoreMacBytes: ByteArray? = null
    ): String {
        val canonicalId = normalizeDeviceIdOrNull(deviceId) ?: return ""
        val material = buildString {
            append("HV9_BIND_PROOF_V1|")
            append(canonicalId)
            append('|')
            append(certDigestHex.trim().uppercase())
            if (keystoreMacBytes != null && keystoreMacBytes.isNotEmpty()) {
                append('|')
                append(keystoreMacBytes.joinToString("") { b -> "%02X".format(b) })
            }
        }
        val keyBytes = if (isConfiguredSecretValue(secret)) {
            secret.trim().toByteArray(StandardCharsets.UTF_8)
        } else {
            "HV9_LOCAL_DEVICE_BIND_SALT_V1".toByteArray(StandardCharsets.UTF_8)
        }
        return computeHmacSha256(keyBytes, material)
            .joinToString("") { b -> "%02X".format(b) }
    }

    @SuppressLint("HardwareIds")
    fun captureDeviceIdentity(context: Context): DeviceIdentitySnapshot {
        val rawAndroidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val fallbackId = if (rawAndroidId.isBlank()) {
            "${Build.BRAND}:${Build.MODEL}:${Build.DEVICE}:${Build.HARDWARE}"
        } else {
            rawAndroidId
        }
        val sigDigests = AppUpdateChecker.getInstalledSigningSha256HexList(context)
        val primaryCertDigest = sigDigests.firstOrNull().orEmpty()
        val sigPrefix = AppUpdateChecker.getInstalledSigningSha256Prefix(context).orEmpty()
        val signatureValid = if (BuildConfig.DEBUG) {
            sigPrefix.isEmpty() || AppUpdateChecker.isMatchingExpectedSignature(sigPrefix)
        } else {
            primaryCertDigest.isNotEmpty()
        }
        val deviceId = computeDeviceId(
            androidId = fallbackId,
            packageName = context.packageName,
            certDigestHex = primaryCertDigest
        )
        return DeviceIdentitySnapshot(
            deviceId = deviceId,
            certDigestHex = primaryCertDigest,
            signingPrefix = sigPrefix,
            hasValidSignature = signatureValid
        )
    }

    @Synchronized
    fun computeKeystoreBindingTag(deviceId: String, certDigestHex: String): ByteArray? {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existingKey = (keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey) ?: run {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE_PROVIDER)
                generator.init(
                    KeyGenParameterSpec.Builder(
                        KEYSTORE_ALIAS,
                        KeyProperties.PURPOSE_SIGN
                    ).build()
                )
                generator.generateKey()
            }
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(existingKey)
            mac.doFinal("HV9_KS_V1|$deviceId|$certDigestHex".toByteArray(StandardCharsets.UTF_8))
        }.getOrNull()
    }

    fun evaluateAccessState(
        identity: DeviceIdentitySnapshot,
        settings: CockpitSettings,
        authorizedIds: List<String> = readConfiguredAuthorizedDeviceIds(),
        activationSecret: String = readConfiguredActivationSecret(),
        nowMillis: Long = System.currentTimeMillis(),
        expectedProofDigestOverride: String? = null
    ): DeviceLicenseUiState {
        val hasPinnedRule = authorizedIds.isNotEmpty()
        val hasSecretRule = isConfiguredSecretValue(activationSecret)
        val lockoutSec = ((settings.activationLockoutUntilMillis - nowMillis) / 1000L)
            .coerceAtLeast(0L)
            .toInt()

        if (!identity.hasValidSignature) {
            return DeviceLicenseUiState(
                deviceId = identity.deviceId,
                signingPrefix = identity.signingPrefix,
                isLocked = true,
                lockReason = LicenseLockReason.TAMPERED_SIGNATURE,
                mode = if (hasPinnedRule) LicenseProtectionMode.DEVICE_PINNED else LicenseProtectionMode.ACTIVATION_CODE_REQUIRED,
                isActivatedLocally = false,
                hasPinnedDeviceRule = hasPinnedRule,
                hasSecretCodeRule = hasSecretRule,
                failedAttempts = settings.failedActivationAttempts,
                lockoutRemainingSeconds = lockoutSec,
                statusMessageAr = "توقيع التطبيق غير مطابق للتوقيع الأصلي — تم إيقاف التشغيل لحماية البرنامج."
            )
        }

        val matchesSavedBinding = isSavedBindingValidForDevice(
            identity = identity,
            settings = settings,
            secret = activationSecret,
            expectedProofDigestOverride = expectedProofDigestOverride
        )

        if (hasPinnedRule) {
            val isAllowedDevice = authorizedIds.any { allowed ->
                constantTimeEquals(allowed, identity.deviceId)
            }
            if (isAllowedDevice) {
                return DeviceLicenseUiState(
                    deviceId = identity.deviceId,
                    signingPrefix = identity.signingPrefix,
                    isLocked = false,
                    lockReason = LicenseLockReason.NONE,
                    mode = LicenseProtectionMode.DEVICE_PINNED,
                    isActivatedLocally = true,
                    hasPinnedDeviceRule = true,
                    hasSecretCodeRule = hasSecretRule,
                    failedAttempts = 0,
                    lockoutRemainingSeconds = 0,
                    statusMessageAr = "الشاشة مرخّصة ومقيدة بمعرّف هذا الجهاز فقط."
                )
            }
            // Fallback: if activation secret is ALSO configured and this device activated via secret code, allow it
            if (hasSecretRule && matchesSavedBinding) {
                return DeviceLicenseUiState(
                    deviceId = identity.deviceId,
                    signingPrefix = identity.signingPrefix,
                    isLocked = false,
                    lockReason = LicenseLockReason.NONE,
                    mode = LicenseProtectionMode.ACTIVATION_CODE_REQUIRED,
                    isActivatedLocally = true,
                    hasPinnedDeviceRule = true,
                    hasSecretCodeRule = true,
                    failedAttempts = 0,
                    lockoutRemainingSeconds = 0,
                    statusMessageAr = "تم تفعيل هذه الشاشة بكود تفعيل مرتبط ببصمة الجهاز."
                )
            }
            return DeviceLicenseUiState(
                deviceId = identity.deviceId,
                signingPrefix = identity.signingPrefix,
                isLocked = true,
                lockReason = if (hasSecretRule) {
                    LicenseLockReason.ACTIVATION_CODE_REQUIRED
                } else {
                    LicenseLockReason.DEVICE_NOT_AUTHORIZED
                },
                mode = LicenseProtectionMode.DEVICE_PINNED,
                isActivatedLocally = false,
                hasPinnedDeviceRule = true,
                hasSecretCodeRule = hasSecretRule,
                failedAttempts = settings.failedActivationAttempts,
                lockoutRemainingSeconds = lockoutSec,
                statusMessageAr = if (hasSecretRule) {
                    "هذا الجهاز غير مضاف في القائمة المباشرة. أدخل كود التفعيل الخاص بمعرّف هذه الشاشة."
                } else {
                    "هذا التطبيق مقفل لشاشة سيارة محددة فقط ولا يمكن تشغيله على هذا الجهاز."
                }
            )
        }

        if (hasSecretRule) {
            return if (matchesSavedBinding) {
                DeviceLicenseUiState(
                    deviceId = identity.deviceId,
                    signingPrefix = identity.signingPrefix,
                    isLocked = false,
                    lockReason = LicenseLockReason.NONE,
                    mode = LicenseProtectionMode.ACTIVATION_CODE_REQUIRED,
                    isActivatedLocally = true,
                    hasPinnedDeviceRule = false,
                    hasSecretCodeRule = true,
                    failedAttempts = 0,
                    lockoutRemainingSeconds = 0,
                    statusMessageAr = "تم تفعيل التطبيق بنجاح على هذه الشاشة فقط."
                )
            } else {
                DeviceLicenseUiState(
                    deviceId = identity.deviceId,
                    signingPrefix = identity.signingPrefix,
                    isLocked = true,
                    lockReason = LicenseLockReason.ACTIVATION_CODE_REQUIRED,
                    mode = LicenseProtectionMode.ACTIVATION_CODE_REQUIRED,
                    isActivatedLocally = false,
                    hasPinnedDeviceRule = false,
                    hasSecretCodeRule = true,
                    failedAttempts = settings.failedActivationAttempts,
                    lockoutRemainingSeconds = lockoutSec,
                    statusMessageAr = "يرجى إدخال كود التفعيل الخاص بمعرّف هذه الشاشة لفتح البرنامج."
                )
            }
        }

        // Open setup mode (no build-time device pin or activation secret set yet)
        val locallyBound = matchesSavedBinding
        return DeviceLicenseUiState(
            deviceId = identity.deviceId,
            signingPrefix = identity.signingPrefix,
            isLocked = false,
            lockReason = LicenseLockReason.NONE,
            mode = if (locallyBound) LicenseProtectionMode.LOCAL_BOUND else LicenseProtectionMode.OPEN_OWNER_SETUP,
            isActivatedLocally = locallyBound,
            hasPinnedDeviceRule = false,
            hasSecretCodeRule = false,
            failedAttempts = settings.failedActivationAttempts,
            lockoutRemainingSeconds = lockoutSec,
            statusMessageAr = if (locallyBound) {
                "تم تثبيت ربط هذه النسخة محلياً بمعرّف شاشتك. لقفل أي تثبيت خارجي أضف AUTHORIZED_DEVICE_ID في Secrets."
            } else {
                "انسخ معرّف الجهاز وأضفه في AI Studio Secrets لتقييد التطبيق بهذه الشاشة فقط."
            }
        )
    }

    fun isSavedBindingValidForDevice(
        identity: DeviceIdentitySnapshot,
        settings: CockpitSettings,
        secret: String,
        expectedProofDigestOverride: String? = null
    ): Boolean {
        val savedId = normalizeDeviceIdOrNull(settings.activatedDeviceId) ?: return false
        if (!constantTimeEquals(savedId, identity.deviceId)) return false
        if (settings.activationCertDigest.isNotBlank() && identity.certDigestHex.isNotBlank()) {
            if (!constantTimeEquals(settings.activationCertDigest.uppercase(), identity.certDigestHex.uppercase())) {
                return false
            }
        }
        val expectedProof = expectedProofDigestOverride ?: computeBindingProof(
            deviceId = identity.deviceId,
            certDigestHex = identity.certDigestHex,
            secret = secret
        )
        return constantTimeEquals(settings.activationProofDigest.uppercase(), expectedProof.uppercase())
    }

    fun computeLockoutDurationMillis(nextAttemptCount: Int): Long = when {
        nextAttemptCount >= 10 -> 300_000L
        nextAttemptCount >= 8 -> 60_000L
        nextAttemptCount >= 5 -> 30_000L
        else -> 0L
    }

    private fun computeHmacSha256(keyBytes: ByteArray, message: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
    }
}
