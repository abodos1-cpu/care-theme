package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.CockpitPreferencesRepository
import com.example.data.security.CloudActivationCode
import com.example.data.security.CloudDeviceLicense
import com.example.data.security.CloudGateMode
import com.example.data.security.CloudGateUiState
import com.example.data.security.CloudLicenseRepository
import com.example.data.security.CloudLicenseRules
import com.example.data.security.CloudUiState
import com.example.data.security.DeviceIdentitySnapshot
import com.example.data.security.DeviceLicenseManager
import com.example.data.security.OFFLINE_GRACE_DAYS
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudLicenseViewModel(
    private val repository: CloudLicenseRepository,
    private val prefsRepo: CockpitPreferencesRepository,
    private val deviceIdentity: DeviceIdentitySnapshot,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserDisplayName: String?,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private companion object {
        const val TAG = "CloudLicenseVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val HEARTBEAT_MIN_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L
    }

    private val isOwnerAdmin = CloudLicenseRules.isVerifiedAdmin(currentUserEmail, isEmailVerified)
    private val keystoreTagFlow = MutableStateFlow<Pair<Boolean, ByteArray?>>(false to null)
    private val isBusyFlow = MutableStateFlow(false)
    private val feedbackErrorFlow = MutableStateFlow("")
    private val statusBannerFlow = MutableStateFlow("")
    private val generatedCodesFlow = MutableStateFlow<List<String>>(emptyList())

    private var heartbeatSentThisSession = false

    private val licenseStreamState: StateFlow<CloudUiState<CloudDeviceLicense?>> =
        repository.observeUserLicense(currentUserId)
            .map<CloudDeviceLicense?, CloudUiState<CloudDeviceLicense?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing license", rootError)
                emit(CloudUiState.Error(rootError.localizedMessage ?: "تعذر التحقق من الترخيص السحابي"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading
            )

    val adminCodesState: StateFlow<CloudUiState<List<CloudActivationCode>>> =
        if (isOwnerAdmin) {
            repository.observeRecentActivationCodes(limitCount = 30L)
                .map<List<CloudActivationCode>, CloudUiState<List<CloudActivationCode>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing admin codes", rootError)
                    emit(CloudUiState.Error(rootError.localizedMessage ?: "تعذر تحميل الأكواد"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = CloudUiState.Loading
                )
        } else {
            MutableStateFlow(CloudUiState.Success(emptyList()))
        }

    val adminLicensesState: StateFlow<CloudUiState<List<CloudDeviceLicense>>> =
        if (isOwnerAdmin) {
            repository.observeRecentLicenses(limitCount = 30L)
                .map<List<CloudDeviceLicense>, CloudUiState<List<CloudDeviceLicense>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing admin licenses", rootError)
                    emit(CloudUiState.Error(rootError.localizedMessage ?: "تعذر تحميل التراخيص"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = CloudUiState.Loading
                )
        } else {
            MutableStateFlow(CloudUiState.Success(emptyList()))
        }

    val lastGeneratedCodes: StateFlow<List<String>> = generatedCodesFlow

    val gateState: StateFlow<CloudGateUiState> = combine(
        licenseStreamState,
        prefsRepo.settingsFlow,
        keystoreTagFlow,
        isBusyFlow,
        feedbackErrorFlow,
        statusBannerFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val licenseState = values[0] as CloudUiState<CloudDeviceLicense?>
        val settings = values[1] as com.example.data.preferences.CockpitSettings
        @Suppress("UNCHECKED_CAST")
        val ksPair = values[2] as Pair<Boolean, ByteArray?>
        val busy = values[3] as Boolean
        val errorMsg = values[4] as String
        val statusMsg = values[5] as String

        val nowMillis = System.currentTimeMillis()
        if (!deviceIdentity.hasValidSignature) {
            return@combine CloudGateUiState(
                mode = CloudGateMode.SIGNATURE_TAMPERED,
                userId = currentUserId,
                userEmail = currentUserEmail,
                isEmailVerified = isEmailVerified,
                isOwnerAdmin = isOwnerAdmin,
                isBusy = busy,
                errorMessageAr = "توقيع التطبيق غير مطابق للتوقيع الرسمي؛ تم إيقاف التشغيل حمايةً للنسخة."
            )
        }

        // Verified primary owner account (abo.d.o.s1@gmail.com) is free to open on ANY screen/device
        // simultaneously without device-conflict locks, activation code prompts, or transfer cooldowns.
        if (CloudLicenseRules.hasUnrestrictedOwnerMultiDeviceAccess(currentUserEmail, isEmailVerified)) {
            val existingLicense = (licenseState as? CloudUiState.Success)?.data
            return@combine CloudGateUiState(
                mode = CloudGateMode.UNLOCKED,
                userId = currentUserId,
                userEmail = currentUserEmail,
                isEmailVerified = isEmailVerified,
                isOwnerAdmin = true,
                license = existingLicense,
                remainingCooldownDays = 0L,
                canTransferNow = true,
                offlineGraceRemainingDays = OFFLINE_GRACE_DAYS,
                isBusy = busy,
                errorMessageAr = errorMsg,
                statusBannerAr = statusMsg
            )
        }

        val secret = DeviceLicenseManager.readConfiguredActivationSecret()
        val expectedProof = if (ksPair.first) {
            DeviceLicenseManager.computeBindingProof(
                deviceId = deviceIdentity.deviceId,
                certDigestHex = deviceIdentity.certDigestHex,
                secret = secret,
                keystoreMacBytes = ksPair.second
            )
        } else null

        val savedDeviceBindingValid = expectedProof != null && DeviceLicenseManager.isSavedBindingValidForDevice(
            identity = deviceIdentity,
            settings = settings,
            secret = secret,
            expectedProofDigestOverride = expectedProof
        )
        val permanentActivationValid = CloudLicenseRules.isPermanentDeviceActivationValid(
            cachedUid = settings.cloudLicenseUid,
            currentUid = currentUserId,
            savedDeviceBindingValid = savedDeviceBindingValid,
            cachedStatus = settings.cloudLicenseStatus
        )
        val offlineDaysLeft = CloudLicenseRules.remainingOfflineGraceDays(
            lastVerifiedMillis = settings.lastCloudVerifiedMillis,
            nowMillis = nowMillis
        )

        when (licenseState) {
            is CloudUiState.Loading -> {
                if (permanentActivationValid) {
                    CloudGateUiState(
                        mode = CloudGateMode.UNLOCKED,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        offlineGraceRemainingDays = offlineDaysLeft,
                        isBusy = busy,
                        errorMessageAr = errorMsg,
                        statusBannerAr = statusMsg
                    )
                } else {
                    CloudGateUiState(
                        mode = CloudGateMode.LOADING,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        isBusy = busy,
                        errorMessageAr = errorMsg
                    )
                }
            }

            is CloudUiState.Error -> {
                if (permanentActivationValid) {
                    CloudGateUiState(
                        mode = CloudGateMode.UNLOCKED,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        offlineGraceRemainingDays = offlineDaysLeft,
                        isBusy = busy,
                        errorMessageAr = errorMsg,
                        statusBannerAr = statusMsg
                    )
                } else {
                    CloudGateUiState(
                        mode = CloudGateMode.OFFLINE_GRACE_EXPIRED,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        offlineGraceRemainingDays = 0L,
                        isBusy = busy,
                        errorMessageAr = errorMsg.ifBlank { licenseState.message }
                    )
                }
            }

            is CloudUiState.Success -> {
                val license = licenseState.data
                if (license == null) {
                    CloudGateUiState(
                        mode = CloudGateMode.ACTIVATE_WITH_CODE,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        license = null,
                        isBusy = busy,
                        errorMessageAr = errorMsg,
                        statusBannerAr = statusMsg
                    )
                } else if (license.status != "active") {
                    CloudGateUiState(
                        mode = CloudGateMode.REVOKED,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        license = license,
                        isBusy = busy,
                        errorMessageAr = "تم إيقاف هذا الترخيص من قِبل الإدارة."
                    )
                } else if (!DeviceLicenseManager.constantTimeEquals(license.boundDeviceId, deviceIdentity.deviceId)) {
                    val cooldownDays = CloudLicenseRules.remainingTransferCooldownDays(license, nowMillis)
                    CloudGateUiState(
                        mode = CloudGateMode.DEVICE_CONFLICT_TRANSFER,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        license = license,
                        remainingCooldownDays = cooldownDays,
                        canTransferNow = cooldownDays <= 0L,
                        isBusy = busy,
                        errorMessageAr = errorMsg,
                        statusBannerAr = statusMsg
                    )
                } else {
                    val unlockedCooldownDays = CloudLicenseRules.remainingTransferCooldownDays(license, nowMillis)
                    CloudGateUiState(
                        mode = CloudGateMode.UNLOCKED,
                        userId = currentUserId,
                        userEmail = currentUserEmail,
                        isEmailVerified = isEmailVerified,
                        isOwnerAdmin = isOwnerAdmin,
                        license = license,
                        remainingCooldownDays = unlockedCooldownDays,
                        canTransferNow = unlockedCooldownDays <= 0L,
                        offlineGraceRemainingDays = OFFLINE_GRACE_DAYS,
                        isBusy = busy,
                        errorMessageAr = errorMsg,
                        statusBannerAr = statusMsg
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CloudGateUiState(
            mode = if (isOwnerAdmin && deviceIdentity.hasValidSignature) {
                CloudGateMode.UNLOCKED
            } else {
                CloudGateMode.LOADING
            },
            userId = currentUserId,
            userEmail = currentUserEmail,
            isEmailVerified = isEmailVerified,
            isOwnerAdmin = isOwnerAdmin
        )
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val ksTag = DeviceLicenseManager.computeKeystoreBindingTag(
                deviceId = deviceIdentity.deviceId,
                certDigestHex = deviceIdentity.certDigestHex
            )
            keystoreTagFlow.value = true to ksTag
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.syncUserProfile(
                userId = currentUserId,
                email = currentUserEmail,
                displayName = currentUserDisplayName
            )
        }
        observeLicenseCacheAndSilentHeartbeat()
    }

    private suspend fun persistLocalHardwareLicenseCache(nowMillis: Long = System.currentTimeMillis()) {
        val ksPair = keystoreTagFlow.value
        val ksTag = if (ksPair.first) {
            ksPair.second
        } else {
            DeviceLicenseManager.computeKeystoreBindingTag(
                deviceId = deviceIdentity.deviceId,
                certDigestHex = deviceIdentity.certDigestHex
            ).also { keystoreTagFlow.value = true to it }
        }
        val secret = DeviceLicenseManager.readConfiguredActivationSecret()
        val proof = DeviceLicenseManager.computeBindingProof(
            deviceId = deviceIdentity.deviceId,
            certDigestHex = deviceIdentity.certDigestHex,
            secret = secret,
            keystoreMacBytes = ksTag
        )
        prefsRepo.saveCloudLicenseCache(
            uid = currentUserId,
            email = currentUserEmail,
            deviceId = deviceIdentity.deviceId,
            proofDigest = proof,
            certDigest = deviceIdentity.certDigestHex,
            verifiedMillis = nowMillis,
            status = "active"
        )
    }

    private fun observeLicenseCacheAndSilentHeartbeat() {
        if (isOwnerAdmin && deviceIdentity.hasValidSignature) {
            viewModelScope.launch(Dispatchers.IO) {
                persistLocalHardwareLicenseCache()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            licenseStreamState.collect { state ->
                if (state is CloudUiState.Success) {
                    val license = state.data
                    val now = System.currentTimeMillis()
                    if (isOwnerAdmin && deviceIdentity.hasValidSignature) {
                        // Keep owner cache active on every screen without wiping other owner screens
                        persistLocalHardwareLicenseCache(now)
                        if (license != null &&
                            license.status == "active" &&
                            DeviceLicenseManager.constantTimeEquals(license.boundDeviceId, deviceIdentity.deviceId)
                        ) {
                            val lastHeartbeatMs = license.lastHeartbeatAt?.toDate()?.time ?: 0L
                            val needsHeartbeat = !heartbeatSentThisSession &&
                                (now - lastHeartbeatMs >= HEARTBEAT_MIN_INTERVAL_MILLIS)
                            if (needsHeartbeat) {
                                heartbeatSentThisSession = true
                                repository.sendSilentHeartbeat(
                                    userId = currentUserId,
                                    boundDeviceId = deviceIdentity.deviceId
                                )
                            }
                        }
                    } else if (license != null &&
                        license.status == "active" &&
                        DeviceLicenseManager.constantTimeEquals(license.boundDeviceId, deviceIdentity.deviceId)
                    ) {
                        persistLocalHardwareLicenseCache(now)
                        val lastHeartbeatMs = license.lastHeartbeatAt?.toDate()?.time ?: 0L
                        val needsHeartbeat = !heartbeatSentThisSession &&
                            (now - lastHeartbeatMs >= HEARTBEAT_MIN_INTERVAL_MILLIS)
                        if (needsHeartbeat) {
                            heartbeatSentThisSession = true
                            repository.sendSilentHeartbeat(
                                userId = currentUserId,
                                boundDeviceId = deviceIdentity.deviceId
                            )
                        }
                    } else if (license != null) {
                        // Transferred to another device or revoked -> immediately purge offline grace cache
                        prefsRepo.clearCloudLicenseCache()
                    }
                }
            }
        }
    }

    fun redeemActivationCode(rawCode: String) {
        if (isBusyFlow.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            statusBannerFlow.value = ""
            val result = repository.redeemActivationCodeAndBindDevice(
                userId = currentUserId,
                ownerEmail = currentUserEmail,
                rawCode = rawCode,
                deviceId = deviceIdentity.deviceId,
                certPrefix = deviceIdentity.signingPrefix
            )
            result.onSuccess {
                statusBannerFlow.value = "تم تفعيل الترخيص وربطه بهذه الشاشة بنجاح."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    fun claimOwnerDirectBinding() {
        if (!isOwnerAdmin || isBusyFlow.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            val result = repository.claimOwnerDirectLicense(
                userId = currentUserId,
                ownerEmail = currentUserEmail,
                deviceId = deviceIdentity.deviceId,
                certPrefix = deviceIdentity.signingPrefix
            )
            result.onSuccess {
                statusBannerFlow.value = "تم تفعيل جهاز المالك وفتح لوحة الإدارة."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    fun transferLicenseToCurrentDevice() {
        if (isBusyFlow.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            statusBannerFlow.value = ""
            val result = repository.transferLicenseToCurrentDevice(
                userId = currentUserId,
                newDeviceId = deviceIdentity.deviceId,
                newCertPrefix = deviceIdentity.signingPrefix
            )
            result.onSuccess {
                statusBannerFlow.value = "تم نقل الترخيص إلى هذه الشاشة، وستتوقف الشاشة السابقة تلقائياً."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    fun generateAdminCodes(count: Int, batchTag: String) {
        if (!isOwnerAdmin || isBusyFlow.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            val result = repository.generateActivationCodesBatch(
                adminUid = currentUserId,
                count = count,
                batchTag = batchTag
            )
            result.onSuccess { created ->
                generatedCodesFlow.value = created
                statusBannerFlow.value = "تم إنشاء ${created.size} كود تفعيل جديد في السحابة."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    fun grantImmediateTransferToUser(targetUserId: String) {
        if (!isOwnerAdmin || isBusyFlow.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            val result = repository.setAdminImmediateTransferOverride(targetUserId, allowImmediate = true)
            result.onSuccess {
                statusBannerFlow.value = "تم السماح بالنقل الفوري للمستخدم بدون انتظار 60 يوماً."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    fun toggleUserLicenseStatus(targetUserId: String, currentStatus: String) {
        if (!isOwnerAdmin || isBusyFlow.value) return
        val nextStatus = if (currentStatus == "active") "revoked" else "active"
        viewModelScope.launch(Dispatchers.IO) {
            isBusyFlow.value = true
            feedbackErrorFlow.value = ""
            val result = repository.setAdminLicenseStatus(targetUserId, nextStatus)
            result.onSuccess {
                statusBannerFlow.value = if (nextStatus == "active") "تم تفعيل الترخيص." else "تم إيقاف الترخيص."
            }.onFailure { err ->
                feedbackErrorFlow.value = mapLicenseErrorToArabic(err)
            }
            isBusyFlow.value = false
        }
    }

    suspend fun clearLocalCacheForSignOut() {
        prefsRepo.clearCloudLicenseCache()
    }

    private fun mapLicenseErrorToArabic(err: Throwable): String {
        val raw = err.localizedMessage.orEmpty()
        return when {
            err is IllegalArgumentException && raw.isNotBlank() -> raw
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "كود التفعيل غير صالح أو مستخدم مسبقاً، أو لم تكتمل مدة الـ 60 يوماً للنقل."
            raw.contains("NOT_FOUND", ignoreCase = true) ->
                "لم يتم العثور على الكود المطلوب. تأكد من كتابته بشكل صحيح."
            raw.contains("UNAVAILABLE", ignoreCase = true) || raw.contains("offline", ignoreCase = true) ->
                "يرجى توصيل الشاشة بالإنترنت لإتمام هذه العملية."
            else -> raw.ifBlank { "حدث خطأ غير متوقع أثناء التحقق السحابي." }
        }
    }
}
