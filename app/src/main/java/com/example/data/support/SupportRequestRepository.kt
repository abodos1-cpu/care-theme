package com.example.data.support

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.R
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

enum class SupportRequestCategory(
    val id: String,
    val labelAr: String,
    val hintAr: String
) {
    MAINTENANCE("maintenance", "طلب صيانة / تعديل", "مثال: مشكلة في عداد السرعة، الخريطة، أو ميزة تحتاج صيانة"),
    BUG("bug", "بلاغ عطل / خطأ", "مثال: خطأ في صورة سيارة، إغلاق مفاجئ، أو زر لا يستجيب"),
    FEATURE("feature", "اقتراح ميزة جديدة", "مثال: ثيم جديد، ويدجت إضافي، أو اختصار تريده في الواجهة"),
    GENERAL("general", "استفسار عام", "أي ملاحظة أو استفسار مباشر للمالك");

    companion object {
        fun fromId(raw: String?): SupportRequestCategory =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
@Immutable
data class SupportRequestRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val deviceId: String = "",
    val category: String = "maintenance",
    val title: String = "",
    val description: String = "",
    val vehicleContext: String = "",
    val appVersion: String = "",
    val status: String = "pending",
    val aiPriority: String? = null,
    val adminNote: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val categoryEnum: SupportRequestCategory
        get() = SupportRequestCategory.fromId(category)

    val isPending: Boolean
        get() = status.equals("pending", ignoreCase = true)

    val isInProgress: Boolean
        get() = status.equals("in_progress", ignoreCase = true)

    val isResolved: Boolean
        get() = status.equals("resolved", ignoreCase = true)

    val isRejected: Boolean
        get() = status.equals("rejected", ignoreCase = true)

    val isOpenForTriage: Boolean
        get() = isPending || isInProgress
}

/**
 * Firestore repository for customer maintenance, bug, and feature support tickets
 * stored at `/support_requests/{requestId}` on the named Firestore database.
 */
class SupportRequestRepository(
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
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً لإرسال طلب الصيانة أو الدعم.")

    fun observeMySupportRequests(userId: String): Flow<List<SupportRequestRecord>> = flow {
        val uid = requireUserId()
        if (uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "support_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                SupportRequestRecord::class.java,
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

    fun observeAllSupportRequestsForAdmin(): Flow<List<SupportRequestRecord>> = flow {
        val uid = requireUserId()
        val path = "support_requests"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                SupportRequestRecord::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedWith(
                            compareBy<SupportRequestRecord> {
                                when {
                                    it.isPending -> 0
                                    it.isInProgress -> 1
                                    else -> 2
                                }
                            }.thenBy {
                                when (it.aiPriority?.lowercase(Locale.US)) {
                                    "urgent" -> 0
                                    "important" -> 1
                                    "normal" -> 2
                                    else -> 3
                                }
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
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

    suspend fun submitSupportRequest(
        category: SupportRequestCategory,
        title: String,
        description: String,
        deviceId: String,
        vehicleContext: String,
        appVersion: String
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("يرجى كتابة عنوان مختصر (3 أحرف على الأقل)."))
        }
        val cleanDescription = description.trim().take(800)
        if (cleanDescription.length < 5) {
            return Result.failure(IllegalArgumentException("يرجى توضيح تفاصيل البلاغ أو الصيانة (5 أحرف على الأقل)."))
        }
        val safeDeviceId = DeviceLicenseManager.normalizeDeviceIdOrNull(deviceId)
            ?: deviceId.trim().uppercase(Locale.US).take(64).takeIf { it.length >= 8 }
            ?: return Result.failure(IllegalArgumentException("تعذر قراءة معرّف الجهاز."))

        val cleanVehicle = vehicleContext.trim().take(120)
        val cleanVersion = appVersion.trim().ifBlank { "4.0" }.take(32)
        val requestId = "sup_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val docPath = "support_requests/$requestId"

        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.trim()?.take(128)
                ?.takeIf { it.length >= 3 }
                ?: "$uid@google.user"

            val payload = mapOf(
                "userId" to uid,
                "userEmail" to email,
                "deviceId" to safeDeviceId,
                "category" to category.id,
                "title" to cleanTitle,
                "description" to cleanDescription,
                "vehicleContext" to cleanVehicle,
                "appVersion" to cleanVersion,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("support_requests").document(requestId).set(payload).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSupportRequestAsAdmin(
        requestId: String,
        newStatus: String? = null,
        aiPriority: String? = null,
        adminNote: String? = null
    ): Result<Unit> {
        val safeId = requestId.trim()
        if (safeId.length < 3 || safeId.length > 128) {
            return Result.failure(IllegalArgumentException("معرّف البلاغ غير صالح."))
        }
        val docPath = "support_requests/$safeId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            newStatus?.trim()?.lowercase(Locale.US)?.let { status ->
                if (status !in setOf("pending", "in_progress", "resolved", "rejected")) {
                    return Result.failure(IllegalArgumentException("حالة البلاغ غير صالحة."))
                }
                updates["status"] = status
            }
            aiPriority?.trim()?.lowercase(Locale.US)?.let { priority ->
                if (priority !in setOf("urgent", "important", "normal")) {
                    return Result.failure(IllegalArgumentException("تصنيف الأهمية غير صالح."))
                }
                updates["aiPriority"] = priority
            }
            adminNote?.trim()?.take(240)?.takeIf { it.isNotEmpty() }?.let {
                updates["adminNote"] = it
            }
            db.collection("support_requests").document(safeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportRequest(requestId: String): Result<Unit> {
        val safeId = requestId.trim()
        val docPath = "support_requests/$safeId"
        return try {
            requireUserId()
            db.collection("support_requests").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
