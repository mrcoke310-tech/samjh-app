package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AdminRecord
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.Announcement
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.CouponCode
import com.example.model.CouponRedemption
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.LibraryItem
import com.example.model.LibraryItemType
import com.example.model.NexoraEconomy
import com.example.model.PaymentMethod
import com.example.model.PlanSettings
import com.example.model.PlanTier
import com.example.model.PlannerTask
import com.example.model.ReminderCategory
import com.example.model.SmartReminder
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.UiLanguage
import com.example.model.UpgradeRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UsageRecord
import com.example.model.UserFeedback
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "SamajhFirestoreRepo"
private const val BOOTSTRAPPED_ADMIN_EMAIL = "maazwali35@gmail.com"

enum class QuotaDenialReason {
    NONE,
    DAILY_LIMIT_REACHED,
    INSUFFICIENT_DIAMONDS
}

data class QuotaCheckResult(
    val allowed: Boolean,
    val usedToday: Long,
    val dailyLimit: Long,
    val planTier: PlanTier,
    val denialReason: QuotaDenialReason = QuotaDenialReason.NONE,
    val diamondCost: Long = 0L,
    val remainingDiamonds: Long = 0L
)

class SamajhFirestoreRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.unwrapFirestoreCancellation(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    private fun resolveEffectiveDiamonds(snap: DocumentSnapshot, plan: PlanTier): Long {
        return if (snap.contains("diamondBalance")) {
            (snap.getLong("diamondBalance") ?: plan.defaultDiamonds).coerceAtLeast(0L)
        } else {
            plan.defaultDiamonds
        }
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val parsed = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (parsed != null && !snap.contains("diamondBalance")) {
                            parsed.copy(diamondBalance = PlanTier.fromRaw(parsed.planTier).defaultDiamonds)
                        } else parsed
                    } else null
                }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val resolvedEmail = (
                user.email?.takeIf { it.isNotBlank() }
                    ?: user.providerData.firstOrNull { !it.email.isNullOrBlank() }?.email
                    ?: ""
                ).trim().take(120)
            if (!existing.exists()) {
                val safeName = (user.displayName ?: resolvedEmail.substringBefore("@").ifBlank { null } ?: "Nexora AI User")
                    .trim()
                    .take(80)
                    .ifBlank { "Nexora AI User" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to resolvedEmail,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "uiLanguage" to UiLanguage.ENGLISH.name,
                    "aiLanguage" to AiLanguage.AUTO.name,
                    "themeMode" to "SYSTEM",
                    "planTier" to PlanTier.FREE.name,
                    "dailyAiCount" to 0L,
                    "dailyResetDate" to todayDateKey(),
                    "totalAiCount" to 0L,
                    "diamondBalance" to NexoraEconomy.DEFAULT_FREE_DIAMONDS,
                    "last72hBonusAtMillis" to 0L,
                    "shareRewardCount" to 0L,
                    "lastShareDate" to "",
                    "lastCouponCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        displayName: String? = null,
        uiLanguage: UiLanguage? = null,
        aiLanguage: AiLanguage? = null,
        themeMode: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user preference update." }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let {
                updates["displayName"] = it
            }
            uiLanguage?.let { updates["uiLanguage"] = it.name }
            aiLanguage?.let { updates["aiLanguage"] = it.name }
            themeMode?.takeIf { it in listOf("SYSTEM", "LIGHT", "DARK") }?.let {
                updates["themeMode"] = it
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PLAN SETTINGS & QUOTA ---

    fun observePlanSettings(): Flow<PlanSettings> = flow {
        val uid = auth.currentUser?.uid ?: ""
        val path = "app_settings/plan_limits"
        emitAll(
            db.collection("app_settings").document("plan_limits")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlanSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlanSettings()
                    } else PlanSettings()
                }
                .unwrapFirestoreCancellation(uid, path)
        )
    }

    suspend fun checkAndConsumeAiQuota(feature: AiFeatureKey): Result<QuotaCheckResult> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val userPath = "users/$uid"
        return try {
            val today = todayDateKey()
            val userSnap = db.collection("users").document(uid).get().await()
            val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User profile is initializing. Please try again."))

            val settingsSnap = try {
                db.collection("app_settings").document("plan_limits").get().await()
            } catch (_: Exception) {
                null
            }
            val settings = settingsSnap?.toObject(PlanSettings::class.java) ?: PlanSettings()
            val plan = PlanTier.fromRaw(profile.planTier)
            val dailyLimit = when (plan) {
                PlanTier.FREE -> settings.freeDailyLimit
                PlanTier.PRO -> settings.proDailyLimit
                PlanTier.PREMIUM -> settings.premiumDailyLimit
            }

            val currentDaily = if (profile.dailyResetDate == today) profile.dailyAiCount else 0L
            val currentDiamonds = resolveEffectiveDiamonds(userSnap, plan)
            val cost = feature.diamondCost

            if (currentDiamonds < cost) {
                return Result.success(
                    QuotaCheckResult(
                        allowed = false,
                        usedToday = currentDaily,
                        dailyLimit = dailyLimit,
                        planTier = plan,
                        denialReason = QuotaDenialReason.INSUFFICIENT_DIAMONDS,
                        diamondCost = cost,
                        remainingDiamonds = currentDiamonds
                    )
                )
            }

            if (currentDaily >= dailyLimit) {
                return Result.success(
                    QuotaCheckResult(
                        allowed = false,
                        usedToday = currentDaily,
                        dailyLimit = dailyLimit,
                        planTier = plan,
                        denialReason = QuotaDenialReason.DAILY_LIMIT_REACHED,
                        diamondCost = cost,
                        remainingDiamonds = currentDiamonds
                    )
                )
            }

            val newDiamonds = (currentDiamonds - cost).coerceAtLeast(0L)
            val newDaily = currentDaily + 1L
            val newTotal = profile.totalAiCount + 1L
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyAiCount" to newDaily,
                    "dailyResetDate" to today,
                    "totalAiCount" to newTotal,
                    "diamondBalance" to newDiamonds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Track per-feature usage record
            val recordId = "${today}_${feature.name}"
            val recordRef = db.collection("users").document(uid)
                .collection("usageRecords").document(recordId)
            val existingRecord = recordRef.get().await()
            if (existingRecord.exists()) {
                recordRef.update("count", FieldValue.increment(1L)).await()
            } else {
                recordRef.set(
                    mapOf(
                        "userId" to uid,
                        "feature" to feature.name,
                        "dateKey" to today,
                        "count" to 1L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                QuotaCheckResult(
                    allowed = true,
                    usedToday = newDaily,
                    dailyLimit = dailyLimit,
                    planTier = plan,
                    denialReason = QuotaDenialReason.NONE,
                    diamondCost = cost,
                    remainingDiamonds = newDiamonds
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    // --- 72-HOUR FREE DIAMOND BONUS, SHARE REWARD & COUPONS ---

    suspend fun claim72hFreeBonus(): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Profile is still loading."))

            val settings = try {
                db.collection("app_settings").document("plan_limits").get().await()
                    .toObject(PlanSettings::class.java) ?: PlanSettings()
            } catch (_: Exception) {
                PlanSettings()
            }

            val now = System.currentTimeMillis()
            val lastClaim = profile.last72hBonusAtMillis
            if (lastClaim > 0L) {
                val elapsed = now - lastClaim
                if (elapsed < NexoraEconomy.BONUS_72H_INTERVAL_MS) {
                    val remainingMs = NexoraEconomy.BONUS_72H_INTERVAL_MS - elapsed
                    val hoursLeft = remainingMs / 3_600_000L
                    val minsLeft = (remainingMs % 3_600_000L) / 60_000L
                    return Result.failure(
                        IllegalStateException("Next 72-hour Diamond chest unlocks in ${hoursLeft}h ${minsLeft}m.")
                    )
                }
            }

            val plan = PlanTier.fromRaw(profile.planTier)
            val currentDiamonds = resolveEffectiveDiamonds(userSnap, plan)
            val reward = settings.bonus72hDiamonds.coerceIn(1L, 100L)

            userRef.update(
                mapOf(
                    "diamondBalance" to (currentDiamonds + reward),
                    "last72hBonusAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun claimAppShareReward(): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val userPath = "users/$uid"
        return try {
            val today = todayDateKey()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Profile is still loading."))

            if (profile.lastShareDate == today) {
                return Result.failure(
                    IllegalStateException("Today's Share reward is already claimed! Share again tomorrow for more Diamonds.")
                )
            }

            val settings = try {
                db.collection("app_settings").document("plan_limits").get().await()
                    .toObject(PlanSettings::class.java) ?: PlanSettings()
            } catch (_: Exception) {
                PlanSettings()
            }

            val plan = PlanTier.fromRaw(profile.planTier)
            val currentDiamonds = resolveEffectiveDiamonds(userSnap, plan)
            val reward = settings.shareRewardDiamonds.coerceIn(1L, 100L)

            userRef.update(
                mapOf(
                    "diamondBalance" to (currentDiamonds + reward),
                    "shareRewardCount" to (profile.shareRewardCount + 1L),
                    "lastShareDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun redeemCouponCode(rawCode: String): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val code = rawCode.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^[A-Z0-9_-]{3,24}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid coupon code (3–24 letters or numbers)."))
        }
        val path = "coupons/$code"
        return try {
            val couponRef = db.collection("coupons").document(code)
            val couponSnap = couponRef.get().await()
            if (!couponSnap.exists()) {
                return Result.failure(IllegalStateException("Coupon code \"$code\" was not found."))
            }
            val coupon = couponSnap.toObject(CouponCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid coupon format."))
            if (!coupon.active) {
                return Result.failure(IllegalStateException("This coupon code is currently paused by Admin."))
            }
            if (coupon.usedCount >= coupon.maxUses) {
                return Result.failure(IllegalStateException("This coupon code has reached its maximum uses."))
            }

            val redemptionRef = db.collection("users").document(uid)
                .collection("couponRedemptions").document(code)
            val existingRedemption = redemptionRef.get().await()
            if (existingRedemption.exists()) {
                return Result.failure(IllegalStateException("You have already redeemed coupon \"$code\"."))
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Profile is still initializing."))
            val plan = PlanTier.fromRaw(profile.planTier)
            val currentDiamonds = resolveEffectiveDiamonds(userSnap, plan)
            val reward = coupon.diamondReward.coerceIn(1L, 50000L)

            val batch = db.batch()
            batch.set(
                redemptionRef,
                mapOf(
                    "userId" to uid,
                    "code" to code,
                    "diamondReward" to reward,
                    "redeemedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "diamondBalance" to (currentDiamonds + reward),
                    "lastCouponCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                couponRef,
                mapOf(
                    "usedCount" to (coupon.usedCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyCouponRedemptions(userId: String): Flow<List<CouponRedemption>> = flow {
        val path = "users/$userId/couponRedemptions"
        emitAll(
            db.collection("users").document(userId).collection("couponRedemptions")
                .orderBy("redeemedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CouponRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    fun observeUsageRecords(userId: String): Flow<List<UsageRecord>> = flow {
        val path = "users/$userId/usageRecords"
        emitAll(
            db.collection("users").document(userId).collection("usageRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(UsageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    // --- CONVERSATIONS & MESSAGES ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    suspend fun createConversation(title: String, language: AiLanguage): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/conversations"
        return try {
            val authUid = requireUserId()
            val cleanTitle = title.trim().take(120).ifBlank { "New Conversation" }
            val docRef = db.collection("users").document(authUid).collection("conversations").document()
            docRef.set(
                mapOf(
                    "userId" to authUid,
                    "title" to cleanTitle,
                    "lastMessage" to "",
                    "language" to language.name,
                    "bookmarked" to false,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        updateTitleIfFirst: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val msgPath = "users/$uid/conversations/$conversationId/messages"
        return try {
            val authUid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
            val cleanText = text.trim().take(20000).ifBlank { "..." }
            val convRef = db.collection("users").document(authUid)
                .collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "userId" to authUid,
                    "conversationId" to conversationId,
                    "role" to if (role == "USER") "USER" else "ASSISTANT",
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val convUpdates = mutableMapOf<String, Any>(
                "lastMessage" to cleanText.take(500),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updateTitleIfFirst?.trim()?.take(120)?.takeIf { it.isNotEmpty() }?.let {
                convUpdates["title"] = it
            }
            convRef.update(convUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/conversations/$conversationId"
        return try {
            val authUid = requireUserId()
            val convRef = db.collection("users").document(authUid)
                .collection("conversations").document(conversationId)
            val messages = convRef.collection("messages").get().await()
            messages.documents.forEach { it.reference.delete().await() }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DAILY PLANNER TASKS ---

    fun observeTasks(userId: String): Flow<List<PlannerTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(PlannerTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    suspend fun addTask(
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        dueDate: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/tasks"
        return try {
            val authUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val docRef = db.collection("users").document(authUid).collection("tasks").document()
            docRef.set(
                mapOf(
                    "userId" to authUid,
                    "title" to cleanTitle,
                    "notes" to notes.trim().take(1000),
                    "category" to category.name,
                    "priority" to priority.name,
                    "dueDate" to dueDate.trim().take(20).ifBlank { todayDateKey() },
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        dueDate: String,
        completed: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/tasks/$taskId"
        return try {
            val authUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(taskId.isNotBlank() && cleanTitle.isNotEmpty()) { "Invalid task data" }
            db.collection("users").document(authUid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "notes" to notes.trim().take(1000),
                        "category" to category.name,
                        "priority" to priority.name,
                        "dueDate" to dueDate.trim().take(20).ifBlank { todayDateKey() },
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/tasks/$taskId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/tasks/$taskId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("tasks").document(taskId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SMART REMINDERS ---

    fun observeReminders(userId: String): Flow<List<SmartReminder>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users").document(userId).collection("reminders")
                .orderBy("triggerAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(SmartReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    suspend fun addReminder(
        title: String,
        notes: String,
        category: ReminderCategory,
        triggerAtMillis: Long,
        notificationId: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/reminders"
        return try {
            val authUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty() && triggerAtMillis > 0L) { "Invalid reminder details" }
            val docRef = db.collection("users").document(authUid).collection("reminders").document()
            docRef.set(
                mapOf(
                    "userId" to authUid,
                    "title" to cleanTitle,
                    "notes" to notes.trim().take(500),
                    "category" to category.name,
                    "triggerAtMillis" to triggerAtMillis,
                    "notificationId" to notificationId.toLong().coerceAtLeast(0L),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/reminders/$reminderId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("reminders").document(reminderId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/reminders/$reminderId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("reminders").document(reminderId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PERSONAL LIBRARY ---

    fun observeLibrary(userId: String): Flow<List<LibraryItem>> = flow {
        val path = "users/$userId/library"
        emitAll(
            db.collection("users").document(userId).collection("library")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { it.toObjects(LibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    suspend fun saveToLibrary(
        itemType: LibraryItemType,
        title: String,
        summary: String,
        content: String,
        language: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/library"
        return try {
            val authUid = requireUserId()
            val cleanTitle = title.trim().take(160).ifBlank { itemType.label }
            val cleanContent = content.trim().take(40000).ifBlank { cleanTitle }
            val cleanSummary = summary.trim().take(400).ifBlank { cleanContent.take(180) }
            val docRef = db.collection("users").document(authUid).collection("library").document()
            docRef.set(
                mapOf(
                    "userId" to authUid,
                    "itemType" to itemType.name,
                    "title" to cleanTitle,
                    "summary" to cleanSummary,
                    "content" to cleanContent,
                    "language" to language.trim().take(30).ifBlank { "ENGLISH" },
                    "bookmarked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLibraryBookmark(itemId: String, bookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/library/$itemId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("library").document(itemId)
                .update(
                    mapOf(
                        "bookmarked" to bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryItem(itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/library/$itemId"
        return try {
            val authUid = requireUserId()
            db.collection("users").document(authUid).collection("library").document(itemId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- FEEDBACK & ANNOUNCEMENTS ---

    suspend fun submitFeedback(
        category: FeedbackCategory,
        message: String,
        rating: Int
    ): Result<Unit> {
        val path = "feedback"
        return try {
            val authUid = requireUserId()
            val cleanMessage = message.trim().take(2000)
            require(cleanMessage.isNotEmpty()) { "Feedback message cannot be empty" }
            val docRef = db.collection("feedback").document()
            docRef.set(
                mapOf(
                    "userId" to authUid,
                    "userEmail" to (auth.currentUser?.email ?: "").take(120),
                    "category" to category.name,
                    "message" to cleanMessage,
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "status" to FeedbackStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveAnnouncements(userId: String): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    // --- ACCOUNT DELETION CLEANUP ---

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val authUid = requireUserId()
            check(authUid == userId) { "Refusing cross-user account deletion." }
            val userDoc = db.collection("users").document(authUid)

            // Delete subcollections
            val convs = userDoc.collection("conversations").get().await()
            for (conv in convs.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                msgs.documents.forEach { it.reference.delete().await() }
                conv.reference.delete().await()
            }
            listOf("tasks", "reminders", "library", "usageRecords", "couponRedemptions").forEach { sub ->
                val docs = userDoc.collection(sub).get().await()
                docs.documents.forEach { it.reference.delete().await() }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN ROLE & CONSOLE ---

    private fun FirebaseUser.matchesMasterAdminEmail(): Boolean {
        val directMatch = email?.trim()?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
        val providerMatch = providerData.any {
            it.email?.trim()?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
        }
        return isEmailVerified && (directMatch || providerMatch)
    }

    fun isMasterAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.matchesMasterAdminEmail()
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.matchesMasterAdminEmail()) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: Exception) {
            Log.d(TAG, "Admin check returned false: ${e.message}")
            false
        }
    }

    fun observeAllUsersForAdmin(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .limit(200)
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    fun observeAllFeedbackForAdmin(adminUid: String): Flow<List<UserFeedback>> = flow {
        val path = "feedback"
        emitAll(
            db.collection("feedback")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    fun observeAllAnnouncementsForAdmin(adminUid: String): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    fun observeAdminsForAdmin(adminUid: String): Flow<List<AdminRecord>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    suspend fun updateUserPlanByAdmin(
        targetUserId: String,
        planTier: PlanTier,
        creditPackageDiamonds: Boolean = true
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUserId)
            val updates = mutableMapOf<String, Any>(
                "planTier" to planTier.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (creditPackageDiamonds && planTier != PlanTier.FREE) {
                val userSnap = userRef.get().await()
                val settings = try {
                    db.collection("app_settings").document("plan_limits").get().await()
                        .toObject(PlanSettings::class.java) ?: PlanSettings()
                } catch (_: Exception) {
                    PlanSettings()
                }
                val currentDiamonds = resolveEffectiveDiamonds(userSnap, PlanTier.fromRaw(userSnap.getString("planTier")))
                val packageDiamonds = when (planTier) {
                    PlanTier.PRO -> settings.proPackageDiamonds
                    PlanTier.PREMIUM -> settings.premiumPackageDiamonds
                    PlanTier.FREE -> settings.freeMonthlyDiamonds
                }
                updates["diamondBalance"] = maxOf(currentDiamonds, packageDiamonds)
            }
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserDiamonds(targetUserId: String, delta: Long): Result<Long> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUserId)
            val snap = userRef.get().await()
            val currentPlan = PlanTier.fromRaw(snap.getString("planTier"))
            val currentDiamonds = resolveEffectiveDiamonds(snap, currentPlan)
            val nextDiamonds = (currentDiamonds + delta).coerceIn(0L, 10_000_000L)
            userRef.update(
                mapOf(
                    "diamondBalance" to nextDiamonds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextDiamonds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserDiamonds(targetUserId: String, exactBalance: Long): Result<Long> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val safeBalance = exactBalance.coerceIn(0L, 10_000_000L)
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "diamondBalance" to safeBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(safeBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetUserDailyQuotaByAdmin(targetUserId: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "dailyAiCount" to 0L,
                    "dailyResetDate" to todayDateKey(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfileByAdmin(targetUserId: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val adminUid = requireUserId()
            check(targetUserId != adminUid) { "You cannot delete your active admin profile here." }
            db.collection("users").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFeedbackStatus(feedbackId: String, status: FeedbackStatus): Result<Unit> {
        val path = "feedback/$feedbackId"
        return try {
            requireUserId()
            db.collection("feedback").document(feedbackId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedbackByAdmin(feedbackId: String): Result<Unit> {
        val path = "feedback/$feedbackId"
        return try {
            requireUserId()
            db.collection("feedback").document(feedbackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun grantAdminAccess(targetUid: String, email: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val cleanEmail = email.trim().take(120)
        val path = "admins/$cleanUid"
        return try {
            val masterUid = requireUserId()
            check(isMasterAdmin()) { "Only the verified master admin ($BOOTSTRAPPED_ADMIN_EMAIL) can grant admin access." }
            require(cleanUid.isNotBlank() && cleanEmail.contains("@")) { "Valid User UID and email are required." }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "email" to cleanEmail,
                    "addedBy" to masterUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdminAccess(targetUid: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "admins/$cleanUid"
        return try {
            requireUserId()
            check(isMasterAdmin()) { "Only the verified master admin ($BOOTSTRAPPED_ADMIN_EMAIL) can revoke admin access." }
            require(cleanUid.isNotBlank()) { "Valid User UID is required." }
            db.collection("admins").document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(title: String, body: String): Result<Unit> {
        val path = "announcements"
        return try {
            val adminUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanBody = body.trim().take(2000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and body are required" }
            db.collection("announcements").document().set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAnnouncementActive(announcementId: String, active: Boolean): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlanSettings(
        freeDailyLimit: Long,
        proDailyLimit: Long,
        premiumDailyLimit: Long,
        maxFileSizeMb: Long,
        proPricePkr: Long = 1490L,
        premiumPricePkr: Long = 3490L,
        easypaisaNumber: String = "",
        easypaisaTitle: String = "",
        jazzcashNumber: String = "",
        jazzcashTitle: String = "",
        cardCheckoutUrl: String = "",
        freeMonthlyDiamonds: Long = NexoraEconomy.DEFAULT_FREE_DIAMONDS,
        proPackageDiamonds: Long = NexoraEconomy.DEFAULT_PRO_DIAMONDS,
        premiumPackageDiamonds: Long = NexoraEconomy.DEFAULT_PREMIUM_DIAMONDS,
        bonus72hDiamonds: Long = NexoraEconomy.DEFAULT_BONUS_72H_DIAMONDS,
        shareRewardDiamonds: Long = NexoraEconomy.DEFAULT_SHARE_DIAMONDS
    ): Result<Unit> {
        val path = "app_settings/plan_limits"
        return try {
            val adminUid = requireUserId()
            db.collection("app_settings").document("plan_limits").set(
                mapOf(
                    "freeDailyLimit" to freeDailyLimit.coerceIn(1L, 5000L),
                    "proDailyLimit" to proDailyLimit.coerceIn(1L, 20000L),
                    "premiumDailyLimit" to premiumDailyLimit.coerceIn(1L, 100000L),
                    "freeMonthlyDiamonds" to freeMonthlyDiamonds.coerceIn(10L, 100000L),
                    "proPackageDiamonds" to proPackageDiamonds.coerceIn(50L, 500000L),
                    "premiumPackageDiamonds" to premiumPackageDiamonds.coerceIn(100L, 1000000L),
                    "bonus72hDiamonds" to bonus72hDiamonds.coerceIn(1L, 100L),
                    "shareRewardDiamonds" to shareRewardDiamonds.coerceIn(1L, 100L),
                    "maxFileSizeMb" to maxFileSizeMb.coerceIn(1L, 25L),
                    "proPricePkr" to proPricePkr.coerceIn(0L, 1000000L),
                    "premiumPricePkr" to premiumPricePkr.coerceIn(0L, 1000000L),
                    "easypaisaNumber" to easypaisaNumber.trim().take(40),
                    "easypaisaTitle" to easypaisaTitle.trim().take(80),
                    "jazzcashNumber" to jazzcashNumber.trim().take(40),
                    "jazzcashTitle" to jazzcashTitle.trim().take(80),
                    "cardCheckoutUrl" to cardCheckoutUrl.trim().take(300),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN COUPONS ---

    fun observeCouponsForAdmin(adminUid: String): Flow<List<CouponCode>> = flow {
        val path = "coupons"
        emitAll(
            db.collection("coupons")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CouponCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    suspend fun createCouponByAdmin(code: String, diamondReward: Long, maxUses: Long): Result<Unit> {
        val normalized = code.trim().uppercase(Locale.US)
        val path = "coupons/$normalized"
        return try {
            val adminUid = requireUserId()
            require(normalized.matches(Regex("^[A-Z0-9_-]{3,24}$"))) {
                "Coupon code must be 3–24 characters (A-Z, 0-9, _ or -)."
            }
            val safeReward = diamondReward.coerceIn(1L, 50000L)
            val safeMax = maxUses.coerceIn(1L, 1000000L)
            db.collection("coupons").document(normalized).set(
                mapOf(
                    "code" to normalized,
                    "diamondReward" to safeReward,
                    "maxUses" to safeMax,
                    "usedCount" to 0L,
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCouponActiveByAdmin(codeId: String, active: Boolean): Result<Unit> {
        val path = "coupons/$codeId"
        return try {
            requireUserId()
            db.collection("coupons").document(codeId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCouponByAdmin(
        codeId: String,
        diamondReward: Long,
        maxUses: Long,
        active: Boolean
    ): Result<Unit> {
        val path = "coupons/$codeId"
        return try {
            requireUserId()
            val safeReward = diamondReward.coerceIn(1L, 50000L)
            val safeMax = maxUses.coerceIn(1L, 1000000L)
            db.collection("coupons").document(codeId).update(
                mapOf(
                    "diamondReward" to safeReward,
                    "maxUses" to safeMax,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCouponByAdmin(codeId: String): Result<Unit> {
        val path = "coupons/$codeId"
        return try {
            requireUserId()
            db.collection("coupons").document(codeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PAYMENT & UPGRADE REQUESTS (EASYPAISA / JAZZCASH / DEBIT CARD) ---

    fun observeMyUpgradeRequests(userId: String): Flow<List<UpgradeRequest>> = flow {
        val path = "upgrade_requests"
        emitAll(
            db.collection("upgrade_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UpgradeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(userId, path)
        )
    }

    fun observeAllUpgradeRequestsForAdmin(adminUid: String): Flow<List<UpgradeRequest>> = flow {
        val path = "upgrade_requests"
        emitAll(
            db.collection("upgrade_requests")
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UpgradeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreCancellation(adminUid, path)
        )
    }

    suspend fun submitUpgradeRequest(
        requestedPlan: PlanTier,
        paymentMethod: PaymentMethod,
        amountPkr: Long,
        senderAccount: String,
        transactionRef: String,
        receiptImageBase64: String = "",
        notes: String = ""
    ): Result<String> {
        val path = "upgrade_requests"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val resolvedEmail = (
                user?.email?.takeIf { it.isNotBlank() }
                    ?: user?.providerData?.firstOrNull { !it.email.isNullOrBlank() }?.email
                    ?: ""
                ).trim().take(120)
            val resolvedName = (user?.displayName ?: resolvedEmail.substringBefore("@").ifBlank { null } ?: "Nexora AI User")
                .trim().take(80).ifBlank { "Nexora AI User" }
            val cleanSender = senderAccount.trim().take(80).ifBlank { resolvedName }
            val cleanRef = transactionRef.trim().take(80)
            val cleanReceipt = receiptImageBase64.trim().take(450000)
            require(requestedPlan == PlanTier.PRO || requestedPlan == PlanTier.PREMIUM) {
                "Only Pro or Premium plans can be requested."
            }
            require(cleanRef.isNotEmpty() || cleanReceipt.length >= 10) {
                "Please upload a payment receipt from gallery or enter your Transaction ID."
            }
            val docRef = db.collection("upgrade_requests").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to resolvedName,
                    "userEmail" to resolvedEmail,
                    "requestedPlan" to requestedPlan.name,
                    "paymentMethod" to paymentMethod.name,
                    "amountPkr" to amountPkr.coerceIn(0L, 1000000L),
                    "senderAccount" to cleanSender,
                    "transactionRef" to cleanRef,
                    "receiptImageBase64" to cleanReceipt,
                    "notes" to notes.trim().take(500),
                    "status" to UpgradeRequestStatus.PENDING.name,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewUpgradeRequestByAdmin(
        request: UpgradeRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val reqPath = "upgrade_requests/${request.id}"
        return try {
            requireUserId()
            val cleanNote = adminNote.trim().take(300)
            if (!approve) {
                require(cleanNote.isNotEmpty()) { "Please enter a rejection reason before sending." }
            }
            val finalMessage = if (approve && cleanNote.isEmpty()) {
                "Verified! Your ${request.requestedPlan} plan is now active."
            } else {
                cleanNote
            }
            val nextStatus = if (approve) UpgradeRequestStatus.APPROVED else UpgradeRequestStatus.REJECTED
            if (approve) {
                val targetTier = PlanTier.fromRaw(request.requestedPlan)
                val userRef = db.collection("users").document(request.userId)
                val userSnap = userRef.get().await()
                val settings = try {
                    db.collection("app_settings").document("plan_limits").get().await()
                        .toObject(PlanSettings::class.java) ?: PlanSettings()
                } catch (_: Exception) {
                    PlanSettings()
                }
                val currentDiamonds = resolveEffectiveDiamonds(userSnap, PlanTier.fromRaw(userSnap.getString("planTier")))
                val packageDiamonds = when (targetTier) {
                    PlanTier.PRO -> settings.proPackageDiamonds
                    PlanTier.PREMIUM -> settings.premiumPackageDiamonds
                    PlanTier.FREE -> settings.freeMonthlyDiamonds
                }
                userRef.update(
                    mapOf(
                        "planTier" to targetTier.name,
                        "diamondBalance" to maxOf(currentDiamonds, packageDiamonds),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("upgrade_requests").document(request.id).update(
                mapOf(
                    "status" to nextStatus.name,
                    "adminNote" to finalMessage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUpgradeRequest(requestId: String): Result<Unit> {
        val path = "upgrade_requests/$requestId"
        return try {
            requireUserId()
            db.collection("upgrade_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
