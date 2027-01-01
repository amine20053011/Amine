package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

class TipsRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً")
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun observePublicPredictions(): Flow<List<Prediction>> = flow {
        val uid = requireUserId()
        val path = "predictions"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Prediction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Prediction> { it.matchDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeVipPredictions(): Flow<List<Prediction>> = flow {
        val uid = requireUserId()
        val path = "vip_predictions"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "VIP")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Prediction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Prediction> { it.matchDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSettings(): Flow<AppSettings?> = flow {
        val uid = requireUserId()
        val path = "settings/$APP_SETTINGS_DOC_ID"
        emitAll(
            db.collection("settings").document(APP_SETTINGS_DOC_ID)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        AppSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("المستخدم غير مسجل الدخول")
            val uid = user.uid
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val displayName = (user.displayName?.trim().takeUnless { it.isNullOrEmpty() }
                ?: user.email?.substringBefore("@")
                ?: "متابع Tips By Amine").take(100)
            val email = user.email?.trim()?.take(150)?.takeIf { it.isNotEmpty() }

            val existing = ref.get().await()
            if (!existing.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "vipEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to displayName,
                    "email" to email,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishPrediction(input: PredictionInput): Result<Unit> {
        val collectionName = if (input.category.isVipTier) "vip_predictions" else "predictions"
        val visibility = if (input.category.isVipTier) "VIP" else "PUBLIC"
        var docPath = collectionName
        return try {
            val uid = requireUserId()
            validatePredictionInput(input)
            val docRef = db.collection(collectionName).document()
            docPath = docRef.path
            val cleanAnalysis = input.analysis.trim().take(600).takeIf { it.isNotEmpty() }
            val payload = mapOf(
                "league" to input.league.trim().take(80),
                "homeTeam" to input.homeTeam.trim().take(80),
                "awayTeam" to input.awayTeam.trim().take(80),
                "matchTime" to input.matchTime.trim().take(60),
                "matchDate" to input.matchDate.trim(),
                "pick" to input.pick.trim().take(120),
                "odds" to input.odds,
                "confidence" to input.confidence.toLong().coerceIn(1L, 5L),
                "category" to input.category.name,
                "status" to input.status.name,
                "visibility" to visibility,
                "analysis" to cleanAnalysis,
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePrediction(
        predictionId: String,
        isVipCollection: Boolean,
        input: PredictionInput
    ): Result<Unit> {
        val collectionName = if (isVipCollection) "vip_predictions" else "predictions"
        var docPath = "$collectionName/$predictionId"
        return try {
            requireUserId()
            require(predictionId.isNotBlank()) { "معرّف التوقع غير صالح" }
            validatePredictionInput(input)
            val allowedCategory = if (isVipCollection) {
                if (input.category.isVipTier) input.category else PredictionCategory.VIP
            } else {
                if (!input.category.isVipTier) input.category else PredictionCategory.FREE
            }
            val ref = db.collection(collectionName).document(predictionId)
            docPath = ref.path
            val cleanAnalysis = input.analysis.trim().take(600)
            val updateMap = mutableMapOf<String, Any>(
                "league" to input.league.trim().take(80),
                "homeTeam" to input.homeTeam.trim().take(80),
                "awayTeam" to input.awayTeam.trim().take(80),
                "matchTime" to input.matchTime.trim().take(60),
                "matchDate" to input.matchDate.trim(),
                "pick" to input.pick.trim().take(120),
                "odds" to input.odds,
                "confidence" to input.confidence.toLong().coerceIn(1L, 5L),
                "category" to allowedCategory.name,
                "status" to input.status.name,
                "analysis" to cleanAnalysis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePredictionStatus(
        predictionId: String,
        isVipCollection: Boolean,
        newStatus: PredictionStatus
    ): Result<Unit> {
        val collectionName = if (isVipCollection) "vip_predictions" else "predictions"
        var docPath = "$collectionName/$predictionId"
        return try {
            requireUserId()
            require(predictionId.isNotBlank()) { "معرّف التوقع غير صالح" }
            val ref = db.collection(collectionName).document(predictionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePrediction(
        predictionId: String,
        isVipCollection: Boolean
    ): Result<Unit> {
        val collectionName = if (isVipCollection) "vip_predictions" else "predictions"
        var docPath = "$collectionName/$predictionId"
        return try {
            requireUserId()
            require(predictionId.isNotBlank()) { "معرّف التوقع غير صالح" }
            val ref = db.collection(collectionName).document(predictionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setUserVip(targetUserId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "معرّف المستخدم غير صالح" }
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "vipEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(
        contactUrl: String,
        contactLabel: String,
        vipMessage: String,
        dailyBannerText: String
    ): Result<Unit> {
        val docPath = "settings/$APP_SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = db.collection("settings").document(APP_SETTINGS_DOC_ID)
            val cleanUrl = contactUrl.trim().take(300)
            val cleanLabel = contactLabel.trim().take(80)
            val cleanVipMsg = vipMessage.trim().take(300)
            val cleanBanner = dailyBannerText.trim().take(200)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val createMap = mapOf(
                    "visibility" to "PUBLIC",
                    "contactUrl" to cleanUrl.takeIf { it.isNotEmpty() },
                    "contactLabel" to cleanLabel.takeIf { it.isNotEmpty() },
                    "vipMessage" to cleanVipMsg.takeIf { it.isNotEmpty() },
                    "dailyBannerText" to cleanBanner.takeIf { it.isNotEmpty() },
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(createMap).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "contactUrl" to cleanUrl,
                    "contactLabel" to cleanLabel,
                    "vipMessage" to cleanVipMsg,
                    "dailyBannerText" to cleanBanner,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun validatePredictionInput(input: PredictionInput) {
        require(input.league.trim().length in 1..80) { "يرجى إدخال اسم الدوري (حتى 80 حرفاً)" }
        require(input.homeTeam.trim().length in 1..80) { "يرجى إدخال اسم الفريق المضيف" }
        require(input.awayTeam.trim().length in 1..80) { "يرجى إدخال اسم الفريق الضيف" }
        require(input.matchTime.trim().length in 1..60) { "يرجى إدخال وقت المباراة" }
        require(DATE_REGEX.matches(input.matchDate.trim())) { "صيغة التاريخ يجب أن تكون yyyy-MM-dd" }
        require(input.pick.trim().length in 1..120) { "يرجى إدخال نص التوقع" }
        require(input.odds in 1.01..100.0) { "المعامل يجب أن يكون بين 1.01 و 100.0" }
        require(input.confidence in 1..5) { "درجة الثقة يجب أن تكون بين 1 و 5" }
        require(input.analysis.trim().length <= 600) { "التحليل يجب ألا يتجاوز 600 حرف" }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
