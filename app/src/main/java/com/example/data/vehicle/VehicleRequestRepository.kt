package com.example.data.vehicle

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.example.data.security.DeviceLicenseManager
import com.example.data.security.OperationType
import com.example.data.security.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
@Immutable
data class Vehicle360RequestRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val deviceId: String = "",
    val vin: String = "",
    val makeEn: String = "",
    val modelEn: String = "",
    val year: String = "",
    val colorId: String = "white",
    val displayTitleAr: String = "",
    val status: String = "pending",
    val assignedModelId: String? = null,
    val adminNote: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isPending: Boolean get() = status.equals("pending", ignoreCase = true)
    val isFulfilled: Boolean get() = status.equals("fulfilled", ignoreCase = true)
    val isRejected: Boolean get() = status.equals("rejected", ignoreCase = true)
}

/**
 * Firestore repository for customer 360° vehicle pack requests (`/vehicle_requests/{requestId}`).
 *
 * - Customers can submit a free request containing their car info + head-unit `Device ID` and track status.
 * - Owner/Admin can view all pending requests, copy a clean batch brief to fulfill them, and mark fulfilled.
 * - Uses the project's single named Firestore database (`R.string.firestore_database_id`).
 */
class VehicleRequestRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً لإرسال طلب تجهيز سيارتك.")

    fun observeMyRequests(userId: String): Flow<List<Vehicle360RequestRecord>> = flow {
        val uid = requireUserId()
        if (uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "vehicle_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                Vehicle360RequestRecord::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllRequestsForAdmin(): Flow<List<Vehicle360RequestRecord>> = flow {
        val uid = requireUserId()
        val path = "vehicle_requests"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                Vehicle360RequestRecord::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedWith(
                            compareBy<Vehicle360RequestRecord> { if (it.isPending) 0 else 1 }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun submitVehicleRequest(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        deviceId: String,
        vin: String
    ): Result<String> {
        val safeDeviceId = DeviceLicenseManager.normalizeDeviceIdOrNull(deviceId)
            ?: deviceId.trim().uppercase(Locale.US).take(64).takeIf { it.length >= 8 }
            ?: return Result.failure(IllegalArgumentException("تعذر قراءة معرّف شاشة السيارة."))

        val cleanMake = model.makeEn.trim().ifBlank { model.brand.nameEn }.take(64)
        val cleanModel = model.modelEn.trim().ifBlank { model.shortTitleAr }.take(64)
        val cleanYear = model.studioYear.toString().take(16)
        val cleanTitle = model.shortTitleAr.trim().ifBlank { "$cleanMake $cleanModel" }.take(96)
        val cleanVin = vin.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").take(32)
        val requestId = "req_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val docPath = "vehicle_requests/$requestId"

        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.trim()?.take(128)
                ?.takeIf { it.length >= 3 }
                ?: "${uid}@google.user"

            val payload = mapOf(
                "userId" to uid,
                "userEmail" to email,
                "deviceId" to safeDeviceId,
                "vin" to cleanVin,
                "makeEn" to cleanMake,
                "modelEn" to cleanModel,
                "year" to cleanYear,
                "colorId" to color.id,
                "displayTitleAr" to cleanTitle,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("vehicle_requests").document(requestId).set(payload).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRequestStatusAsAdmin(
        requestId: String,
        newStatus: String,
        assignedModelId: String? = null,
        adminNote: String? = null
    ): Result<Unit> {
        val safeId = requestId.trim()
        if (safeId.length < 3 || safeId.length > 128) {
            return Result.failure(IllegalArgumentException("معرّف الطلب غير صالح."))
        }
        val safeStatus = newStatus.trim().lowercase(Locale.US)
        if (safeStatus !in setOf("pending", "fulfilled", "rejected")) {
            return Result.failure(IllegalArgumentException("حالة الطلب غير صالحة."))
        }
        val docPath = "vehicle_requests/$safeId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            assignedModelId?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let {
                updates["assignedModelId"] = it
            }
            adminNote?.trim()?.take(200)?.takeIf { it.isNotEmpty() }?.let {
                updates["adminNote"] = it
            }
            db.collection("vehicle_requests").document(safeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelMyPendingRequest(requestId: String): Result<Unit> {
        val safeId = requestId.trim()
        val docPath = "vehicle_requests/$safeId"
        return try {
            requireUserId()
            db.collection("vehicle_requests").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun formatPendingRequestsForAssistant(requests: List<Vehicle360RequestRecord>): String {
            val pending = requests.filter { it.isPending }
            if (pending.isEmpty()) return "لا توجد طلبات جديدة حالياً."
            return buildString {
                appendLine("جهّز لي صور 360 درجة للسيارات التالية وأضفها للمستودع العام (cars_catalog.json) وخصص كل سيارة لرقم شاشة العميل (device_assignments):")
                pending.forEachIndexed { idx, req ->
                    val colorLabel = VehicleColorOption.fromId(req.colorId).labelAr
                    append("${idx + 1}) ${req.makeEn} ${req.modelEn} ${req.year} (${req.displayTitleAr})")
                    append(" | اللون: ${req.colorId} ($colorLabel)")
                    append(" | Device ID: ${req.deviceId}")
                    if (req.vin.isNotBlank()) {
                        append(" | VIN: ${req.vin}")
                    }
                    appendLine()
                }
            }.trim()
        }
    }
}
