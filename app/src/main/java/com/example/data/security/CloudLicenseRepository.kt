package com.example.data.security

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudLicenseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // CRITICAL: Always pass custom database ID from R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("تغير الحساب النشط؛ يرجى إعادة المحاولة.")
        }
        return uid
    }

    fun observeUserLicense(userId: String): Flow<CloudDeviceLicense?> = flow {
        val uid = requireUserId(userId)
        val path = "licenses/$uid"
        emitAll(
            db.collection("licenses").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CloudDeviceLicense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncUserProfile(
        userId: String,
        email: String,
        displayName: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeEmail = email.trim().ifBlank { "${uid}@google.user" }.take(128)
            val cleanName = displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanName != null) {
                    updates["displayName"] = cleanName
                }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to safeEmail,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemActivationCodeAndBindDevice(
        userId: String,
        ownerEmail: String,
        rawCode: String,
        deviceId: String,
        certPrefix: String
    ): Result<Unit> {
        val codeId = CloudLicenseRules.normalizeActivationCodeIdOrNull(rawCode)
            ?: return Result.failure(IllegalArgumentException("صيغة كود التفعيل غير صحيحة (مثال: HV9-XXXX-XXXX-XXXX)."))
        val safeDeviceId = DeviceLicenseManager.normalizeDeviceIdOrNull(deviceId)
            ?: return Result.failure(IllegalArgumentException("معرّف الشاشة غير صالح."))
        val docPath = "licenses/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeEmail = ownerEmail.trim().ifBlank { "${uid}@google.user" }.take(128)
            val safeCert = certPrefix.trim().take(32)

            val codeRef = db.collection("activation_codes").document(codeId)
            val licenseRef = db.collection("licenses").document(uid)

            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "status" to "redeemed",
                    "redeemedByUid" to uid,
                    "redeemedDeviceId" to safeDeviceId,
                    "redeemedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                licenseRef,
                mapOf(
                    "userId" to uid,
                    "ownerEmail" to safeEmail,
                    "boundDeviceId" to safeDeviceId,
                    "boundCertPrefix" to safeCert,
                    "activationCodeId" to codeId,
                    "status" to "active",
                    "transferCount" to 0L,
                    "allowImmediateTransfer" to false,
                    "boundAt" to FieldValue.serverTimestamp(),
                    "lastHeartbeatAt" to FieldValue.serverTimestamp(),
                    "lastTransferAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimOwnerDirectLicense(
        userId: String,
        ownerEmail: String,
        deviceId: String,
        certPrefix: String
    ): Result<Unit> {
        val safeDeviceId = DeviceLicenseManager.normalizeDeviceIdOrNull(deviceId)
            ?: return Result.failure(IllegalArgumentException("معرّف الشاشة غير صالح."))
        val docPath = "licenses/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeEmail = ownerEmail.trim().ifBlank { "${uid}@google.user" }.take(128)
            val safeCert = certPrefix.trim().take(32)
            db.collection("licenses").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "ownerEmail" to safeEmail,
                        "boundDeviceId" to safeDeviceId,
                        "boundCertPrefix" to safeCert,
                        "activationCodeId" to "OWNER_DIRECT",
                        "status" to "active",
                        "transferCount" to 0L,
                        "allowImmediateTransfer" to false,
                        "boundAt" to FieldValue.serverTimestamp(),
                        "lastHeartbeatAt" to FieldValue.serverTimestamp(),
                        "lastTransferAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendSilentHeartbeat(
        userId: String,
        boundDeviceId: String
    ): Result<Unit> {
        val docPath = "licenses/$userId"
        return try {
            val uid = requireUserId(userId)
            require(boundDeviceId.isNotBlank()) { "Device ID required" }
            db.collection("licenses").document(uid)
                .update(
                    mapOf(
                        "lastHeartbeatAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun transferLicenseToCurrentDevice(
        userId: String,
        newDeviceId: String,
        newCertPrefix: String
    ): Result<Unit> {
        val safeDeviceId = DeviceLicenseManager.normalizeDeviceIdOrNull(newDeviceId)
            ?: return Result.failure(IllegalArgumentException("معرّف الشاشة الجديدة غير صالح."))
        val docPath = "licenses/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("licenses").document(uid)
                .update(
                    mapOf(
                        "boundDeviceId" to safeDeviceId,
                        "boundCertPrefix" to newCertPrefix.trim().take(32),
                        "lastTransferAt" to FieldValue.serverTimestamp(),
                        "lastHeartbeatAt" to FieldValue.serverTimestamp(),
                        "transferCount" to FieldValue.increment(1L),
                        "allowImmediateTransfer" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Actions (Enforced server-side by isAdmin() in firestore.rules) ---

    suspend fun generateActivationCodesBatch(
        adminUid: String,
        count: Int,
        batchTag: String
    ): Result<List<String>> {
        val safeCount = count.coerceIn(1, 20)
        val cleanBatchTag = batchTag.trim().take(64).ifBlank { "H9-BATCH" }
        return try {
            val uid = requireUserId(adminUid)
            val createdCodes = mutableListOf<String>()
            val batch = db.batch()
            repeat(safeCount) {
                val codeId = CloudLicenseRules.generateOneTimeCodeId()
                createdCodes.add(codeId)
                val ref = db.collection("activation_codes").document(codeId)
                batch.set(
                    ref,
                    mapOf(
                        "status" to "unused",
                        "batchTag" to cleanBatchTag,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(createdCodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activation_codes")
            Result.failure(e)
        }
    }

    fun observeRecentActivationCodes(limitCount: Long = 30L): Flow<List<CloudActivationCode>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("activation_codes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(1L, 50L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudActivationCode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "activation_codes")
                    }
                    throw error
                }
        )
    }

    fun observeRecentLicenses(limitCount: Long = 30L): Flow<List<CloudDeviceLicense>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("licenses")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(1L, 50L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDeviceLicense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "licenses")
                    }
                    throw error
                }
        )
    }

    suspend fun setAdminImmediateTransferOverride(
        targetUserId: String,
        allowImmediate: Boolean
    ): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        if (!CloudLicenseRules.isValidFirestoreDocId(cleanTarget)) {
            return Result.failure(IllegalArgumentException("معرّف المستخدم غير صالح."))
        }
        val docPath = "licenses/$cleanTarget"
        return try {
            requireUserId()
            db.collection("licenses").document(cleanTarget)
                .update(
                    mapOf(
                        "allowImmediateTransfer" to allowImmediate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setAdminLicenseStatus(
        targetUserId: String,
        newStatus: String
    ): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        val safeStatus = if (newStatus == "revoked") "revoked" else "active"
        if (!CloudLicenseRules.isValidFirestoreDocId(cleanTarget)) {
            return Result.failure(IllegalArgumentException("معرّف المستخدم غير صالح."))
        }
        val docPath = "licenses/$cleanTarget"
        return try {
            requireUserId()
            db.collection("licenses").document(cleanTarget)
                .update(
                    mapOf(
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
