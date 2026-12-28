package com.example.data.security

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import kotlin.math.ceil

const val OWNER_ADMIN_EMAIL = "abo.d.o.s1@gmail.com"
const val TRANSFER_COOLDOWN_DAYS = 60L
const val TRANSFER_COOLDOWN_MILLIS = TRANSFER_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
const val OFFLINE_GRACE_DAYS = 30L
const val OFFLINE_GRACE_MILLIS = OFFLINE_GRACE_DAYS * 24L * 60L * 60L * 1000L

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudActivationCode(
    @DocumentId val id: String = "",
    val status: String = "unused",
    val batchTag: String? = null,
    val createdByUid: String = "",
    val redeemedByUid: String? = null,
    val redeemedDeviceId: String? = null,
    @ServerTimestamp val redeemedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDeviceLicense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerEmail: String = "",
    val boundDeviceId: String = "",
    val boundCertPrefix: String = "",
    val activationCodeId: String = "",
    val status: String = "active",
    val transferCount: Long = 0L,
    val allowImmediateTransfer: Boolean = false,
    @ServerTimestamp val boundAt: Timestamp? = null,
    @ServerTimestamp val lastHeartbeatAt: Timestamp? = null,
    @ServerTimestamp val lastTransferAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

enum class CloudGateMode {
    LOADING,
    AUTH_REQUIRED,
    ACTIVATE_WITH_CODE,
    DEVICE_CONFLICT_TRANSFER,
    REVOKED,
    OFFLINE_GRACE_EXPIRED,
    SIGNATURE_TAMPERED,
    UNLOCKED
}

@Immutable
data class CloudGateUiState(
    val mode: CloudGateMode = CloudGateMode.LOADING,
    val userId: String = "",
    val userEmail: String = "",
    val isEmailVerified: Boolean = false,
    val isOwnerAdmin: Boolean = false,
    val license: CloudDeviceLicense? = null,
    val remainingCooldownDays: Long = 0L,
    val canTransferNow: Boolean = false,
    val offlineGraceRemainingDays: Long = OFFLINE_GRACE_DAYS,
    val isBusy: Boolean = false,
    val errorMessageAr: String = "",
    val statusBannerAr: String = ""
)

object CloudLicenseRules {
    private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{3,128}$")
    private val CLEAN_CODE_ALNUM_REGEX = Regex("^[A-Z0-9]{12,16}$")
    private const val CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val secureRandom = SecureRandom()

    fun isVerifiedAdmin(email: String?, isEmailVerified: Boolean): Boolean =
        email.orEmpty().trim().equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    /**
     * Only the cryptographically verified Google account matching [OWNER_ADMIN_EMAIL] may open
     * the app freely across unlimited car head-units and phones simultaneously without
     * single-device binding or transfer cooldowns.
     */
    fun hasUnrestrictedOwnerMultiDeviceAccess(email: String?, isEmailVerified: Boolean): Boolean =
        isVerifiedAdmin(email, isEmailVerified)

    fun isValidFirestoreDocId(id: String): Boolean = VALID_DOC_ID_REGEX.matches(id)

    fun normalizeActivationCodeIdOrNull(raw: String?): String? {
        val trimmed = raw.orEmpty().trim().uppercase()
        if (trimmed.isEmpty()) return null
        val stripped = trimmed.replace(Regex("[^A-Z0-9]"), "")
        if (stripped.startsWith("HV9") && stripped.length == 15) {
            return "HV9-${stripped.substring(3, 7)}-${stripped.substring(7, 11)}-${stripped.substring(11, 15)}"
        }
        if (CLEAN_CODE_ALNUM_REGEX.matches(stripped) && stripped.length == 12) {
            return "HV9-${stripped.substring(0, 4)}-${stripped.substring(4, 8)}-${stripped.substring(8, 12)}"
        }
        val safeDashed = trimmed.replace(Regex("\\s+"), "")
        return if (safeDashed.length in 6..32 && VALID_DOC_ID_REGEX.matches(safeDashed)) {
            safeDashed
        } else {
            null
        }
    }

    fun generateOneTimeCodeId(): String {
        fun chunk(len: Int): String = buildString(len) {
            repeat(len) {
                append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
            }
        }
        return "HV9-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    fun remainingTransferCooldownDays(
        license: CloudDeviceLicense,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (license.allowImmediateTransfer) return 0L
        val lastTransferMillis = license.lastTransferAt?.toDate()?.time ?: return 0L
        val elapsedMillis = (nowMillis - lastTransferMillis).coerceAtLeast(0L)
        if (elapsedMillis >= TRANSFER_COOLDOWN_MILLIS) return 0L
        val remainingMillis = TRANSFER_COOLDOWN_MILLIS - elapsedMillis
        return ceil(remainingMillis.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toLong().coerceAtLeast(1L)
    }

    fun maskDeviceId(deviceId: String): String {
        val clean = deviceId.trim()
        return if (clean.length >= 16 && clean.startsWith("HV9-")) {
            "HV9-****-****-${clean.takeLast(4)}"
        } else {
            clean
        }
    }

    fun isPermanentDeviceActivationValid(
        cachedUid: String,
        currentUid: String,
        savedDeviceBindingValid: Boolean,
        cachedStatus: String
    ): Boolean {
        if (cachedUid.isBlank() || cachedUid != currentUid) return false
        if (!savedDeviceBindingValid) return false
        return cachedStatus == "active"
    }

    fun isOfflineGraceValid(
        cachedUid: String,
        currentUid: String,
        lastVerifiedMillis: Long,
        savedDeviceBindingValid: Boolean,
        cachedStatus: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (cachedUid.isBlank() || cachedUid != currentUid) return false
        if (!savedDeviceBindingValid) return false
        if (cachedStatus != "active") return false
        if (lastVerifiedMillis <= 0L) return false
        val elapsed = nowMillis - lastVerifiedMillis
        return elapsed in 0L..OFFLINE_GRACE_MILLIS
    }

    fun remainingOfflineGraceDays(
        lastVerifiedMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (lastVerifiedMillis <= 0L) return 0L
        val elapsed = (nowMillis - lastVerifiedMillis).coerceAtLeast(0L)
        val remaining = (OFFLINE_GRACE_MILLIS - elapsed).coerceAtLeast(0L)
        return ceil(remaining.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toLong()
    }
}
