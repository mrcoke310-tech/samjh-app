package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UiLanguage(val label: String, val nativeLabel: String, val isRtl: Boolean) {
    ENGLISH("English", "English", false),
    URDU("Urdu", "اردو", true),
    ROMAN_URDU("Roman Urdu", "Roman Urdu", false);

    companion object {
        fun fromRaw(raw: String?): UiLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class AiLanguage(val label: String, val promptInstruction: String) {
    AUTO("Auto (Match Prompt)", "Match the user's language automatically (English, Urdu script, or Roman Urdu)."),
    ENGLISH("English", "Respond clearly in English."),
    URDU("Urdu (اردو)", "Respond clearly in natural, respectful Urdu script (اردو)."),
    ROMAN_URDU("Roman Urdu", "Respond clearly in natural, easy-to-read Roman Urdu.");

    companion object {
        fun fromRaw(raw: String?): AiLanguage =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class PlanTier(val displayName: String, val defaultDailyLimit: Int, val priceLabel: String) {
    FREE("Free", 50, "Free"),
    PRO("Pro", 300, "PKR 1,490 / mo"),
    PREMIUM("Premium", 1500, "PKR 3,490 / mo");

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class TaskCategory(val label: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    STUDY("Study"),
    BILLS("Bills"),
    HEALTH("Health"),
    BUSINESS("Business");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ReminderCategory(val label: String) {
    PERSONAL("Personal"),
    BILL("Bill"),
    STUDY("Study"),
    IMPORTANT_DATE("Important Date");

    companion object {
        fun fromRaw(raw: String?): ReminderCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class LibraryItemType(val label: String) {
    CHAT("AI Chat"),
    DOCUMENT("Document"),
    PDF("PDF Report"),
    IMAGE("Image Analysis"),
    WRITING("Writing"),
    TRANSLATION("Translation");

    companion object {
        fun fromRaw(raw: String?): LibraryItemType =
            entries.firstOrNull { it.name == raw } ?: CHAT
    }
}

enum class AiFeatureKey(val label: String) {
    CHAT("AI Chat"),
    DOCUMENT("Document Analyzer"),
    PDF("PDF Tools"),
    IMAGE("Image Analyzer"),
    WRITING("Writing Studio"),
    TRANSLATOR("Translator"),
    VOICE("Voice Assistant"),
    FUTURISTIC("Futuristic AI Lab");

    companion object {
        fun fromRaw(raw: String?): AiFeatureKey =
            entries.firstOrNull { it.name == raw } ?: CHAT
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    EASYPAISA("Easypaisa", "Send via Easypaisa app & submit TID"),
    JAZZCASH("JazzCash", "Send via JazzCash mobile account & submit TID"),
    DEBIT_CARD("Debit / Credit Card", "Pay via configured checkout link & submit Order ID");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: EASYPAISA
    }
}

enum class UpgradeRequestStatus(val label: String) {
    PENDING("Pending Verification"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): UpgradeRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FeedbackCategory(val label: String) {
    GENERAL("General"),
    FEATURE("Feature Request"),
    BUG("Bug Report"),
    UPGRADE_REQUEST("Plan Upgrade Inquiry");

    companion object {
        fun fromRaw(raw: String?): FeedbackCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class FeedbackStatus(val label: String) {
    OPEN("Open"),
    REVIEWED("Reviewed"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): FeedbackStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val uiLanguage: String = UiLanguage.ENGLISH.name,
    val aiLanguage: String = AiLanguage.AUTO.name,
    val themeMode: String = "SYSTEM",
    val planTier: String = PlanTier.FREE.name,
    val dailyAiCount: Long = 0L,
    val dailyResetDate: String = "",
    val totalAiCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val lastMessage: String = "",
    val language: String = AiLanguage.AUTO.name,
    val bookmarked: Boolean = false,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "USER",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = TaskCategory.PERSONAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val dueDate: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = ReminderCategory.PERSONAL.name,
    val triggerAtMillis: Long = 0L,
    val notificationId: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = LibraryItemType.CHAT.name,
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val language: String = "ENGLISH",
    val bookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val feature: String = AiFeatureKey.CHAT.name,
    val dateKey: String = "",
    val count: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val category: String = FeedbackCategory.GENERAL.name,
    val message: String = "",
    val rating: Long = 5L,
    val status: String = FeedbackStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlanSettings(
    @DocumentId val id: String = "",
    val freeDailyLimit: Long = 50L,
    val proDailyLimit: Long = 300L,
    val premiumDailyLimit: Long = 1500L,
    val maxFileSizeMb: Long = 20L,
    val proPricePkr: Long = 1490L,
    val premiumPricePkr: Long = 3490L,
    val easypaisaNumber: String = "03703540363",
    val easypaisaTitle: String = "Javed Iqbal",
    val jazzcashNumber: String = "03703540363",
    val jazzcashTitle: String = "Javed Iqbal",
    val cardCheckoutUrl: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UpgradeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val requestedPlan: String = PlanTier.PRO.name,
    val paymentMethod: String = PaymentMethod.EASYPAISA.name,
    val amountPkr: Long = 1490L,
    val senderAccount: String = "",
    val transactionRef: String = "",
    val receiptImageBase64: String = "",
    val notes: String = "",
    val status: String = UpgradeRequestStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
