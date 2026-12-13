package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.QuotaDenialReason
import com.example.data.SamajhAiRepository
import com.example.data.SamajhFirestoreRepository
import com.example.data.UserPreferencesStore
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
import com.example.model.UiState
import com.example.model.UpgradeRequest
import com.example.model.UsageRecord
import com.example.model.UserFeedback
import com.example.model.UserProfile
import com.example.ui.theme.ThemePreference
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SamajhMainVM"
private const val STOP_TIMEOUT_MS = 5_000L

data class ChatScreenState(
    val activeConversationId: String? = null,
    val streamingReply: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null
)

data class CouponRedeemUiState(
    val isSubmitting: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class SamajhMainViewModel(
    private val firestoreRepo: SamajhFirestoreRepository,
    private val aiRepo: SamajhAiRepository,
    private val prefsStore: UserPreferencesStore,
    val currentUserId: String
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isMasterAdmin = MutableStateFlow(false)
    val isMasterAdmin: StateFlow<Boolean> = _isMasterAdmin.asStateFlow()

    private val _isAdminChecked = MutableStateFlow(false)
    val isAdminChecked: StateFlow<Boolean> = _isAdminChecked.asStateFlow()

    private val _chatState = MutableStateFlow(ChatScreenState())
    val chatState: StateFlow<ChatScreenState> = _chatState.asStateFlow()

    private val _couponUiState = MutableStateFlow(CouponRedeemUiState())
    val couponUiState: StateFlow<CouponRedeemUiState> = _couponUiState.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    private var chatJob: Job? = null

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                if (user.uid == currentUserId) {
                    firestoreRepo.ensureUserProfile(user)
                }
            }
            refreshAdminStatusInternal()
        }
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            refreshAdminStatusInternal()
        }
    }

    private suspend fun refreshAdminStatusInternal() {
        _isAdminChecked.value = false
        _isMasterAdmin.value = firestoreRepo.isMasterAdmin()
        _isAdmin.value = firestoreRepo.checkIsAdmin()
        _isAdminChecked.value = true
    }

    private fun <T> Flow<T>.toUiStateFlow(initialErrorLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "$initialErrorLabel: ${root.message}", root)
                emit(UiState.Error(root.message ?: initialErrorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId)
            .toUiStateFlow("Failed to load user profile")

    val planSettings: StateFlow<PlanSettings> =
        firestoreRepo.observePlanSettings()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(PlanSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlanSettings())

    val announcements: StateFlow<List<Announcement>> =
        firestoreRepo.observeActiveAnnouncements(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val tasksState: StateFlow<UiState<List<PlannerTask>>> =
        firestoreRepo.observeTasks(currentUserId)
            .toUiStateFlow("Failed to load tasks")

    val remindersState: StateFlow<UiState<List<SmartReminder>>> =
        firestoreRepo.observeReminders(currentUserId)
            .toUiStateFlow("Failed to load reminders")

    val libraryState: StateFlow<UiState<List<LibraryItem>>> =
        firestoreRepo.observeLibrary(currentUserId)
            .toUiStateFlow("Failed to load personal library")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        firestoreRepo.observeConversations(currentUserId)
            .toUiStateFlow("Failed to load conversations")

    val usageRecords: StateFlow<List<UsageRecord>> =
        firestoreRepo.observeUsageRecords(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                firestoreRepo.observeMessages(currentUserId, convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load messages"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    // Admin streams (activated only when isAdmin == true)
    @OptIn(ExperimentalCoroutinesApi::class)
    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeAllUsersForAdmin(currentUserId)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminFeedbackState: StateFlow<UiState<List<UserFeedback>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeAllFeedbackForAdmin(currentUserId)
                .map<List<UserFeedback>, UiState<List<UserFeedback>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAnnouncementsState: StateFlow<UiState<List<Announcement>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeAllAnnouncementsForAdmin(currentUserId)
                .map<List<Announcement>, UiState<List<Announcement>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminRecordsState: StateFlow<UiState<List<AdminRecord>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeAdminsForAdmin(currentUserId)
                .map<List<AdminRecord>, UiState<List<AdminRecord>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myUpgradeRequestsState: StateFlow<List<UpgradeRequest>> =
        firestoreRepo.observeMyUpgradeRequests(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myCouponRedemptionsState: StateFlow<List<CouponRedemption>> =
        firestoreRepo.observeMyCouponRedemptions(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminUpgradeRequestsState: StateFlow<UiState<List<UpgradeRequest>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeAllUpgradeRequestsForAdmin(currentUserId)
                .map<List<UpgradeRequest>, UiState<List<UpgradeRequest>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminCouponsState: StateFlow<UiState<List<CouponCode>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeCouponsForAdmin(currentUserId)
                .map<List<CouponCode>, UiState<List<CouponCode>>> { UiState.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(UiState.Error(e.message ?: "Admin access required"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun notifyUser(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun claim72hFreeBonus(onClaimedAt: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val res = firestoreRepo.claim72hFreeBonus()
            res.onSuccess { reward ->
                onClaimedAt(System.currentTimeMillis())
                _snackbarEvents.tryEmit("+$reward Free Diamonds claimed! Next chest unlocks in 72 hours.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not claim 72-hour Diamond bonus.")
            }
        }
    }

    fun claimAppShareReward() {
        viewModelScope.launch {
            val res = firestoreRepo.claimAppShareReward()
            res.onSuccess { reward ->
                _snackbarEvents.tryEmit("+$reward Diamonds added for sharing Nexora AI!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Share reward not available right now.")
            }
        }
    }

    fun redeemCouponCode(code: String) {
        if (_couponUiState.value.isSubmitting) return
        viewModelScope.launch {
            _couponUiState.value = CouponRedeemUiState(isSubmitting = true)
            val res = firestoreRepo.redeemCouponCode(code)
            res.onSuccess { reward ->
                val msg = "Coupon redeemed! +$reward Diamonds added to your wallet."
                _couponUiState.value = CouponRedeemUiState(isSubmitting = false, statusMessage = msg, isError = false)
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                val msg = err.message ?: "Invalid or already used coupon code."
                _couponUiState.value = CouponRedeemUiState(isSubmitting = false, statusMessage = msg, isError = true)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun clearCouponBanner() {
        _couponUiState.value = _couponUiState.value.copy(statusMessage = null, isError = false)
    }

    // --- PREFERENCES ---

    fun updateUiLanguage(language: UiLanguage) {
        viewModelScope.launch {
            prefsStore.setUiLanguage(language)
            firestoreRepo.updateUserPreferences(currentUserId, uiLanguage = language)
        }
    }

    fun updateAiLanguage(language: AiLanguage) {
        viewModelScope.launch {
            prefsStore.setAiLanguage(language)
            firestoreRepo.updateUserPreferences(currentUserId, aiLanguage = language)
        }
    }

    fun updateThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            prefsStore.setThemePreference(theme)
            firestoreRepo.updateUserPreferences(currentUserId, themeMode = theme.name)
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateUserPreferences(currentUserId, displayName = name)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Profile updated" else res.exceptionOrNull()?.message ?: "Update failed"
            )
        }
    }

    // --- AI CHAT ---

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
        _chatState.value = _chatState.value.copy(
            activeConversationId = conversationId,
            streamingReply = "",
            errorMessage = null
        )
    }

    fun startNewConversation() {
        chatJob?.cancel()
        _activeConversationId.value = null
        _chatState.value = ChatScreenState()
    }

    fun sendChatMessage(
        promptText: String,
        aiLanguage: AiLanguage,
        existingMessages: List<ChatMessage>
    ) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() || _chatState.value.isGenerating) return

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _chatState.value = _chatState.value.copy(
                isGenerating = true,
                streamingReply = "",
                errorMessage = null
            )

            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(AiFeatureKey.CHAT).getOrThrow()
                if (!quota.allowed) {
                    val denialMsg = when (quota.denialReason) {
                        QuotaDenialReason.INSUFFICIENT_DIAMONDS ->
                            "Not enough Diamonds! AI Chat needs ${quota.diamondCost} Diamonds, and you have ${quota.remainingDiamonds}. Claim your 72h free chest, share the app, redeem a coupon, or upgrade."
                        QuotaDenialReason.DAILY_LIMIT_REACHED, QuotaDenialReason.NONE ->
                            "Daily AI quota reached (${quota.usedToday}/${quota.dailyLimit} on ${quota.planTier.displayName} plan). Upgrade or wait for tomorrow's reset."
                    }
                    _chatState.value = _chatState.value.copy(
                        isGenerating = false,
                        errorMessage = denialMsg
                    )
                    return@launch
                }

                val existingConvId = _activeConversationId.value
                val isFirst = existingConvId.isNullOrBlank()
                val convId = if (isFirst) {
                    firestoreRepo.createConversation(
                        title = cleanPrompt.take(48),
                        language = aiLanguage
                    ).getOrThrow().also { _activeConversationId.value = it }
                } else {
                    existingConvId
                }

                firestoreRepo.appendMessage(
                    conversationId = convId,
                    role = "USER",
                    text = cleanPrompt,
                    updateTitleIfFirst = if (isFirst) cleanPrompt.take(48) else null
                ).getOrThrow()

                val historyPairs = existingMessages.takeLast(10).map { it.role to it.text }
                val latestText = StringBuilder()
                aiRepo.streamChat(historyPairs, cleanPrompt, aiLanguage).collect { partial ->
                    latestText.clear()
                    latestText.append(partial)
                    _chatState.value = _chatState.value.copy(
                        activeConversationId = convId,
                        streamingReply = partial
                    )
                }

                val finalReply = latestText.toString()
                firestoreRepo.appendMessage(
                    conversationId = convId,
                    role = "ASSISTANT",
                    text = finalReply
                ).getOrThrow()

                _chatState.value = _chatState.value.copy(
                    activeConversationId = convId,
                    streamingReply = "",
                    isGenerating = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatState.value = _chatState.value.copy(
                    isGenerating = false,
                    streamingReply = "",
                    errorMessage = e.localizedMessage ?: "Failed to generate reply. Tap Retry."
                )
            }
        }
    }

    fun regenerateLastReply(aiLanguage: AiLanguage, messages: List<ChatMessage>) {
        val lastUser = messages.lastOrNull { it.role == "USER" } ?: return
        val historyBeforeLastUser = messages.dropLastWhile { it.role == "ASSISTANT" }.dropLast(1)
        sendChatMessage(lastUser.text, aiLanguage, historyBeforeLastUser)
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteConversation(conversationId)
            if (_activeConversationId.value == conversationId) {
                startNewConversation()
            }
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Failed to delete chat")
            }
        }
    }

    // --- TASKS ---

    fun addTask(title: String, notes: String, category: TaskCategory, priority: TaskPriority, dueDate: String) {
        viewModelScope.launch {
            val res = firestoreRepo.addTask(title, notes, category, priority, dueDate)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Task added" else res.exceptionOrNull()?.message ?: "Could not add task"
            )
        }
    }

    fun updateTask(task: PlannerTask, title: String, notes: String, category: TaskCategory, priority: TaskPriority, dueDate: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateTask(task.id, title, notes, category, priority, dueDate, task.completed)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Task updated" else res.exceptionOrNull()?.message ?: "Could not update task"
            )
        }
    }

    fun toggleTaskCompleted(task: PlannerTask) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleTaskCompleted(task.id, !task.completed)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Could not update task")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteTask(taskId)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Could not delete task")
            }
        }
    }

    // --- REMINDERS ---

    fun addReminder(
        title: String,
        notes: String,
        category: ReminderCategory,
        triggerAtMillis: Long,
        onScheduled: (notificationId: Int) -> Unit
    ) {
        viewModelScope.launch {
            val notifId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(1)
            val res = firestoreRepo.addReminder(title, notes, category, triggerAtMillis, notifId)
            if (res.isSuccess) {
                onScheduled(notifId)
                _snackbarEvents.tryEmit("Reminder saved & notification scheduled")
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Could not save reminder")
            }
        }
    }

    fun toggleReminderCompleted(reminder: SmartReminder, onCancelAlarm: (Int) -> Unit) {
        viewModelScope.launch {
            val next = !reminder.completed
            val res = firestoreRepo.toggleReminderCompleted(reminder.id, next)
            if (res.isSuccess && next) {
                onCancelAlarm(reminder.notificationId.toInt())
            }
        }
    }

    fun deleteReminder(reminder: SmartReminder, onCancelAlarm: (Int) -> Unit) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteReminder(reminder.id)
            if (res.isSuccess) {
                onCancelAlarm(reminder.notificationId.toInt())
            }
        }
    }

    // --- LIBRARY ---

    fun saveToLibrary(itemType: LibraryItemType, title: String, summary: String, content: String, language: String) {
        viewModelScope.launch {
            val res = firestoreRepo.saveToLibrary(itemType, title, summary, content, language)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Saved to Personal Library" else res.exceptionOrNull()?.message ?: "Save failed"
            )
        }
    }

    fun toggleLibraryBookmark(item: LibraryItem) {
        viewModelScope.launch {
            firestoreRepo.toggleLibraryBookmark(item.id, !item.bookmarked)
        }
    }

    fun deleteLibraryItem(itemId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteLibraryItem(itemId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Deleted from Library" else res.exceptionOrNull()?.message ?: "Delete failed"
            )
        }
    }

    // --- FEEDBACK & ACCOUNT DELETION ---

    fun submitFeedback(category: FeedbackCategory, message: String, rating: Int) {
        viewModelScope.launch {
            val res = firestoreRepo.submitFeedback(category, message, rating)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Thank you! Feedback submitted." else res.exceptionOrNull()?.message ?: "Submission failed"
            )
        }
    }

    fun submitProblemReport(
        area: String,
        priorityLabel: String,
        description: String,
        diagnosticDetails: String,
        severityRating: Int
    ) {
        viewModelScope.launch {
            val cleanDesc = description.trim()
            if (cleanDesc.isEmpty()) {
                _snackbarEvents.tryEmit("Please describe the problem before sending.")
                return@launch
            }
            val cleanDiag = diagnosticDetails.trim().take(550)
            val appVersion = com.example.BuildConfig.VERSION_NAME
            val composed = buildString {
                appendLine("[Problem Report • Area: $area • Urgency: $priorityLabel • v$appVersion]")
                appendLine("Issue: $cleanDesc")
                if (cleanDiag.isNotBlank()) {
                    appendLine("Details: $cleanDiag")
                }
            }.trim().take(2000)

            val res = firestoreRepo.submitFeedback(
                category = FeedbackCategory.BUG,
                message = composed,
                rating = severityRating.coerceIn(1, 5)
            )
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    "Problem report sent to Admin! Thank you for reporting."
                } else {
                    res.exceptionOrNull()?.message ?: "Could not send problem report."
                }
            )
        }
    }

    fun deleteAccount(onDeleted: () -> Unit, onRequiresRecentLogin: (String) -> Unit) {
        viewModelScope.launch {
            val dataRes = firestoreRepo.deleteAllUserData(currentUserId)
            if (dataRes.isFailure) {
                _snackbarEvents.tryEmit(dataRes.exceptionOrNull()?.message ?: "Could not remove user records.")
                return@launch
            }
            val user = Firebase.auth.currentUser
            if (user == null) {
                onDeleted()
                return@launch
            }
            user.delete()
                .addOnSuccessListener { onDeleted() }
                .addOnFailureListener { e ->
                    onRequiresRecentLogin(
                        e.localizedMessage ?: "Please sign out and sign in again to confirm account deletion."
                    )
                }
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminUpdateUserPlan(targetUserId: String, tier: PlanTier) {
        viewModelScope.launch {
            val res = firestoreRepo.updateUserPlanByAdmin(targetUserId, tier)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Plan updated to ${tier.displayName}" else res.exceptionOrNull()?.message ?: "Update failed"
            )
        }
    }

    fun adminResetUserQuota(targetUserId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.resetUserDailyQuotaByAdmin(targetUserId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Daily AI quota reset to 0" else res.exceptionOrNull()?.message ?: "Reset failed"
            )
        }
    }

    fun adminDeleteUser(targetUserId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteUserProfileByAdmin(targetUserId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "User profile removed" else res.exceptionOrNull()?.message ?: "Delete failed"
            )
        }
    }

    fun adminUpdateFeedbackStatus(feedbackId: String, status: FeedbackStatus) {
        viewModelScope.launch {
            val res = firestoreRepo.updateFeedbackStatus(feedbackId, status)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Failed to update status")
            }
        }
    }

    fun adminApproveUpgrade(feedback: UserFeedback, tier: PlanTier) {
        viewModelScope.launch {
            val planRes = firestoreRepo.updateUserPlanByAdmin(feedback.userId, tier)
            if (planRes.isSuccess) {
                firestoreRepo.updateFeedbackStatus(feedback.id, FeedbackStatus.RESOLVED)
                _snackbarEvents.tryEmit("Upgraded ${feedback.userEmail.ifBlank { feedback.userId }} to ${tier.displayName}")
            } else {
                _snackbarEvents.tryEmit(planRes.exceptionOrNull()?.message ?: "Upgrade failed")
            }
        }
    }

    fun adminDeleteFeedback(feedbackId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteFeedbackByAdmin(feedbackId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Feedback deleted" else res.exceptionOrNull()?.message ?: "Delete failed"
            )
        }
    }

    fun adminGrantAdmin(targetUid: String, email: String) {
        viewModelScope.launch {
            val res = firestoreRepo.grantAdminAccess(targetUid, email)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Admin access granted" else res.exceptionOrNull()?.message ?: "Grant failed"
            )
        }
    }

    fun adminRevokeAdmin(targetUid: String) {
        viewModelScope.launch {
            val res = firestoreRepo.revokeAdminAccess(targetUid)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Admin access revoked" else res.exceptionOrNull()?.message ?: "Revoke failed"
            )
        }
    }

    fun adminCreateAnnouncement(title: String, body: String) {
        viewModelScope.launch {
            val res = firestoreRepo.createAnnouncement(title, body)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Announcement published" else res.exceptionOrNull()?.message ?: "Publish failed"
            )
        }
    }

    fun adminToggleAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            firestoreRepo.toggleAnnouncementActive(announcement.id, !announcement.active)
        }
    }

    fun adminDeleteAnnouncement(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteAnnouncement(id)
        }
    }

    fun submitUpgradeRequest(
        requestedPlan: PlanTier,
        paymentMethod: PaymentMethod,
        amountPkr: Long,
        senderAccount: String,
        transactionRef: String,
        receiptImageBase64: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.submitUpgradeRequest(
                requestedPlan = requestedPlan,
                paymentMethod = paymentMethod,
                amountPkr = amountPkr,
                senderAccount = senderAccount,
                transactionRef = transactionRef,
                receiptImageBase64 = receiptImageBase64,
                notes = notes
            )
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Successfully sent receipt to Admin!"
                else res.exceptionOrNull()?.message ?: "Could not send receipt"
            )
        }
    }

    fun adminReviewUpgradeRequest(request: UpgradeRequest, approve: Boolean, adminNote: String) {
        viewModelScope.launch {
            val res = firestoreRepo.reviewUpgradeRequestByAdmin(request, approve, adminNote)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    if (approve) "Approved! ${request.requestedPlan} plan activated & message sent to user."
                    else "Rejection reason sent to ${request.userEmail.ifBlank { request.userName }}."
                } else {
                    res.exceptionOrNull()?.message ?: "Review failed"
                }
            )
        }
    }

    fun adminDeleteUpgradeRequest(requestId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteUpgradeRequest(requestId)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Delete failed")
            }
        }
    }

    fun adminAdjustUserDiamonds(targetUserId: String, delta: Long) {
        viewModelScope.launch {
            val res = firestoreRepo.adminAdjustUserDiamonds(targetUserId, delta)
            res.onSuccess { updated ->
                val sign = if (delta >= 0) "+$delta" else "$delta"
                _snackbarEvents.tryEmit("Updated Diamonds ($sign) -> Balance: $updated")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Diamond adjustment failed")
            }
        }
    }

    fun adminSetUserDiamonds(targetUserId: String, exactBalance: Long) {
        viewModelScope.launch {
            val res = firestoreRepo.adminSetUserDiamonds(targetUserId, exactBalance)
            res.onSuccess { updated ->
                _snackbarEvents.tryEmit("User Diamond balance set to ◆ $updated")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not set Diamond balance")
            }
        }
    }

    fun adminCreateCoupon(code: String, diamondReward: Long, maxUses: Long) {
        viewModelScope.launch {
            val res = firestoreRepo.createCouponByAdmin(code, diamondReward, maxUses)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Coupon ${code.trim().uppercase()} created!"
                else res.exceptionOrNull()?.message ?: "Could not create coupon"
            )
        }
    }

    fun adminToggleCoupon(coupon: CouponCode) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleCouponActiveByAdmin(coupon.code.ifBlank { coupon.id }, !coupon.active)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.message ?: "Failed to update coupon")
            }
        }
    }

    fun adminUpdateCoupon(codeId: String, diamondReward: Long, maxUses: Long, active: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.updateCouponByAdmin(codeId, diamondReward, maxUses, active)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Coupon $codeId updated!" else res.exceptionOrNull()?.message ?: "Update failed"
            )
        }
    }

    fun adminDeleteCoupon(codeId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteCouponByAdmin(codeId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Coupon deleted" else res.exceptionOrNull()?.message ?: "Delete failed"
            )
        }
    }

    fun adminUpdatePlanSettings(
        free: Long,
        pro: Long,
        premium: Long,
        maxMb: Long,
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
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.updatePlanSettings(
                freeDailyLimit = free,
                proDailyLimit = pro,
                premiumDailyLimit = premium,
                maxFileSizeMb = maxMb,
                proPricePkr = proPricePkr,
                premiumPricePkr = premiumPricePkr,
                easypaisaNumber = easypaisaNumber,
                easypaisaTitle = easypaisaTitle,
                jazzcashNumber = jazzcashNumber,
                jazzcashTitle = jazzcashTitle,
                cardCheckoutUrl = cardCheckoutUrl,
                freeMonthlyDiamonds = freeMonthlyDiamonds,
                proPackageDiamonds = proPackageDiamonds,
                premiumPackageDiamonds = premiumPackageDiamonds,
                bonus72hDiamonds = bonus72hDiamonds,
                shareRewardDiamonds = shareRewardDiamonds
            )
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Plan quotas, Diamonds & payment config saved" else res.exceptionOrNull()?.message ?: "Save failed"
            )
        }
    }
}
