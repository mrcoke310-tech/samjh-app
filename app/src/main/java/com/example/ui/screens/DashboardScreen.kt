package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.i18n.LocalAppStrings
import com.example.model.AiFeatureKey
import com.example.model.Announcement
import com.example.model.NexoraEconomy
import com.example.model.PlanSettings
import com.example.model.PlanTier
import com.example.model.PlannerTask
import com.example.model.SmartReminder
import com.example.model.UiLanguage
import com.example.model.UiState
import com.example.model.UpgradeRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UserProfile
import com.example.ui.components.DashboardModuleCard
import com.example.ui.components.DiamondWalletPill
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.FuturisticHudBadge
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.Live3DDiamondIcon
import com.example.ui.components.Live3DNeuralOrb
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.QuotaProgressCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess

data class DashboardTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val tag: String,
    val route: String,
    val diamondCost: Long? = null
)

object AppRoutes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val STUDIO_HUB = "studio_hub"
    const val PLANNER_HUB = "planner_hub"
    const val PROFILE = "profile"
    const val DOCUMENT_ANALYZER = "document_analyzer"
    const val PDF_TOOLS = "pdf_tools"
    const val IMAGE_ANALYZER = "image_analyzer"
    const val WRITING_STUDIO = "writing_studio"
    const val TRANSLATOR = "translator"
    const val VOICE_ASSISTANT = "voice_assistant"
    const val QUIZ_ARENA = "quiz_arena"
    const val CODE_COPILOT = "code_copilot"
    const val DAILY_PLANNER = "daily_planner"
    const val SMART_REMINDERS = "smart_reminders"
    const val LIBRARY = "library"
    const val SUBSCRIPTION = "subscription"
    const val ADMIN = "admin"
    const val FUTURISTIC_LAB = "futuristic_lab"
    const val ABOUT_PRIVACY = "about_privacy"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profile: UserProfile?,
    planSettings: PlanSettings,
    announcements: List<Announcement>,
    tasks: List<PlannerTask>,
    reminders: List<SmartReminder>,
    myUpgradeRequests: List<UpgradeRequest>,
    dismissedDecisionKey: String,
    dailyBriefingState: UiState<String>?,
    isAdmin: Boolean,
    uiLanguage: UiLanguage,
    todayDateKey: String,
    onSelectLanguage: (UiLanguage) -> Unit,
    onDismissDecisionBanner: (String) -> Unit,
    onGenerateDailyBriefing: () -> Unit,
    onQuickChatPrompt: (String) -> Unit,
    onClaim72hBonus: () -> Unit,
    onRedeemCoupon: (String) -> Unit,
    onClaimShareReward: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val displayName = profile?.displayName?.ifBlank { "Friend" } ?: "Friend"
    val tier = PlanTier.fromRaw(profile?.planTier)
    val diamondBalance = profile?.diamondBalance ?: tier.defaultDiamonds
    val limit = when (tier) {
        PlanTier.FREE -> planSettings.freeDailyLimit
        PlanTier.PRO -> planSettings.proDailyLimit
        PlanTier.PREMIUM -> planSettings.premiumDailyLimit
    }
    val usedToday = if (profile?.dailyResetDate == todayDateKey) profile.dailyAiCount else 0L
    val pendingTasksCount = tasks.count { !it.completed }
    val activeRemindersCount = reminders.count { !it.completed }

    var searchQuery by remember { mutableStateOf("") }
    var couponCodeInput by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onClaim72hBonus()
    }

    val shareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        onClaimShareReward()
    }

    val quickPrompts = listOf(
        "Study Plan" to "Help me create a focused 3-hour study timetable for today with short breaks.",
        "Freelance Proposal" to "Write a winning short freelance client proposal that highlights reliability and fast delivery.",
        "Budget Helper" to "Help me organize a simple monthly household budget and highlight easy savings.",
        "Urdu Letter" to "Ek formal Urdu darkhwast likh dein jo crisp aur respectful ho."
    )

    val allTiles = listOf(
        DashboardTile(strings.featAiAssistant, strings.featAiAssistantSub, Icons.Rounded.AutoAwesome, AuroraJade, "tile_ai_chat", AppRoutes.CHAT, AiFeatureKey.CHAT.diamondCost),
        DashboardTile("Pro AI Lab", "6 Smart Tools • Decisions, Tasks, Pitch, Contracts, Budget & Ideas", Icons.Rounded.Bolt, DiamondGoldBright, "tile_futuristic_lab", AppRoutes.FUTURISTIC_LAB, AiFeatureKey.FUTURISTIC.diamondCost),
        DashboardTile(strings.featQuizArena, strings.featQuizArenaSub, Icons.Rounded.Quiz, AuroraCyan, "tile_quiz_arena", AppRoutes.QUIZ_ARENA, AiFeatureKey.QUIZ.diamondCost),
        DashboardTile(strings.featCodeCopilot, strings.featCodeCopilotSub, Icons.Rounded.Code, CelestialAzure, "tile_code_copilot", AppRoutes.CODE_COPILOT, AiFeatureKey.CODE.diamondCost),
        DashboardTile(strings.featDocAnalyzer, strings.featDocAnalyzerSub, Icons.Rounded.Description, CelestialAzure, "tile_doc_analyzer", AppRoutes.DOCUMENT_ANALYZER, AiFeatureKey.DOCUMENT.diamondCost),
        DashboardTile(strings.featPdfTools, strings.featPdfToolsSub, Icons.Rounded.PictureAsPdf, Color(0xFFDC2626), "tile_pdf_tools", AppRoutes.PDF_TOOLS, AiFeatureKey.PDF.diamondCost),
        DashboardTile(strings.featImageAnalyzer, strings.featImageAnalyzerSub, Icons.Rounded.ImageSearch, AuroraCyan, "tile_image_analyzer", AppRoutes.IMAGE_ANALYZER, AiFeatureKey.IMAGE.diamondCost),
        DashboardTile(strings.featWritingStudio, strings.featWritingStudioSub, Icons.Rounded.EditNote, AuroraJade, "tile_writing_studio", AppRoutes.WRITING_STUDIO, AiFeatureKey.WRITING.diamondCost),
        DashboardTile(strings.featTranslator, strings.featTranslatorSub, Icons.Rounded.Translate, EmeraldSuccess, "tile_translator", AppRoutes.TRANSLATOR, AiFeatureKey.TRANSLATOR.diamondCost),
        DashboardTile(strings.featVoiceAssistant, strings.featVoiceAssistantSub, Icons.Rounded.Mic, CelestialAzure, "tile_voice_assistant", AppRoutes.VOICE_ASSISTANT, AiFeatureKey.VOICE.diamondCost),
        DashboardTile(strings.featDailyPlanner, strings.featDailyPlannerSub, Icons.Rounded.Checklist, AmberWarning, "tile_daily_planner", AppRoutes.DAILY_PLANNER),
        DashboardTile(strings.featSmartReminders, strings.featSmartRemindersSub, Icons.Rounded.Alarm, Color(0xFFEA580C), "tile_smart_reminders", AppRoutes.SMART_REMINDERS),
        DashboardTile(strings.featSavedHistory, strings.featSavedHistorySub, Icons.Rounded.Bookmarks, Color(0xFF0D9488), "tile_saved_history", AppRoutes.LIBRARY),
        DashboardTile(strings.featProfile, strings.featProfileSub, Icons.Rounded.Person, Color(0xFF64748B), "tile_profile", AppRoutes.PROFILE),
        DashboardTile(strings.featAboutPrivacy, strings.featAboutPrivacySub, Icons.Rounded.Info, AuroraCyan, "tile_about_privacy", AppRoutes.ABOUT_PRIVACY)
    )

    val filteredTiles = remember(allTiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allTiles
        else allTiles.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isUltraCompact = maxWidth < 340.dp
            val columns = when {
                maxWidth >= 920.dp -> 4
                maxWidth >= 600.dp -> 3
                isUltraCompact -> 1
                else -> 2
            }
            val heroOrbSize = if (isUltraCompact) 66.dp else 88.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1160.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.goodGreeting}, $displayName",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.appName} • ${strings.tagline}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DiamondWalletPill(
                                diamonds = diamondBalance,
                                onClick = { onNavigate(AppRoutes.SUBSCRIPTION) }
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clickable { onNavigate(AppRoutes.SUBSCRIPTION) }
                                    .testTag("plan_badge_button")
                            ) {
                                Text(
                                    text = tier.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    LanguageSelectorRow(
                        selected = uiLanguage,
                        onSelect = onSelectLanguage
                    )
                }

                val latestDecision = myUpgradeRequests.firstOrNull {
                    it.status == UpgradeRequestStatus.APPROVED.name || it.status == UpgradeRequestStatus.REJECTED.name
                }
                val decisionKey = latestDecision?.let { "${it.id}_${it.status}_${it.adminNote}" } ?: ""
                if (latestDecision != null && decisionKey.isNotBlank() && decisionKey != dismissedDecisionKey) {
                    val approved = latestDecision.status == UpgradeRequestStatus.APPROVED.name
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (approved) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_payment_decision_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (approved) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (approved) EmeraldSuccess else MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = if (approved) {
                                                "Plan Approved: ${latestDecision.requestedPlan} Active!"
                                            } else {
                                                "Receipt Rejected (${latestDecision.requestedPlan})"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (approved) EmeraldSuccess else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    IconButton(onClick = { onDismissDecisionBanner(decisionKey) }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Dismiss message",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (approved) {
                                        "Admin Message: ${latestDecision.adminNote.ifBlank { "Your payment receipt is verified!" }}"
                                    } else {
                                        "Reason: ${latestDecision.adminNote.ifBlank { "Please resubmit a clearer receipt." }}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (approved) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!approved) {
                                    TextButton(onClick = { onNavigate(AppRoutes.SUBSCRIPTION) }) {
                                        Text("Upload New Receipt")
                                    }
                                }
                            }
                        }
                    }
                }

                if (isAdmin) {
                    item {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_admin_button")
                                .clickable { onNavigate(AppRoutes.ADMIN) },
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(AuroraJade, CelestialAzure))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin Panel",
                                        tint = Color.White
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.adminDashboard,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Manage Users, JazzCash Receipts, Quotas & Announcements",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open Admin Panel",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Live 3D Interactive Hero Banner
                item {
                    Futuristic3DTiltCard(
                        accentColor = AuroraCyan,
                        cornerRadius = 24.dp,
                        onClick = { onNavigate(AppRoutes.CHAT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hero_ask_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF041C24),
                                            Color(0xFF07313D),
                                            Color(0xFF0A4954)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FuturisticHudBadge(
                                        text = "NEXORA AI • TAP TO CHAT",
                                        icon = Icons.Rounded.AutoAwesome,
                                        accentColor = AuroraCyan
                                    )
                                    Text(
                                        text = "Ask Anything, Instantly",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.quickAskHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = AuroraCyan.copy(alpha = 0.24f)
                                    ) {
                                        Text(
                                            text = "Start ${strings.featAiAssistant} →",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Live3DNeuralOrb(
                                    orbSize = heroOrbSize,
                                    isActivePulse = dailyBriefingState is UiState.Loading,
                                    interactive = true
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEach { (chipLabel, fullPrompt) ->
                            FilterChip(
                                selected = false,
                                onClick = { onQuickChatPrompt(fullPrompt) },
                                label = { Text(chipLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                item {
                    QuotaProgressCard(
                        used = usedToday,
                        limit = limit,
                        planName = tier.displayName,
                        diamonds = diamondBalance,
                        onUpgradeClick = { onNavigate(AppRoutes.SUBSCRIPTION) }
                    )
                }

                // 72-Hour Free Diamond Chest + Coupon Redeem + Share & Earn Rewards Hub
                item {
                    val lastClaim = profile?.last72hBonusAtMillis ?: 0L
                    val now = System.currentTimeMillis()
                    val unlockAt = lastClaim + NexoraEconomy.BONUS_72H_INTERVAL_MS
                    val isBonusReady = lastClaim == 0L || now >= unlockAt
                    val remainingMs = (unlockAt - now).coerceAtLeast(0L)
                    val hoursLeft = remainingMs / 3_600_000L
                    val minsLeft = (remainingMs % 3_600_000L) / 60_000L
                    val alreadySharedToday = profile?.lastShareDate == todayDateKey

                    Futuristic3DTiltCard(accentColor = DiamondGoldBright) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Live3DDiamondIcon(
                                    size = 42.dp,
                                    primaryColor = AuroraCyan,
                                    highlightColor = DiamondGoldBright
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "72-Hour Free Diamond Chest",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBonusReady) {
                                            "Ready now! Claim +${planSettings.bonus72hDiamonds} free Diamonds (resets every 72 hours)."
                                        } else {
                                            "Next free +${planSettings.bonus72hDiamonds} ◆ chest opens in ${hoursLeft}h ${minsLeft}m"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!granted) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                return@Button
                                            }
                                        }
                                        onClaim72hBonus()
                                    },
                                    enabled = isBonusReady,
                                    modifier = Modifier.testTag("claim_72h_bonus_button")
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBonusReady) "Claim" else "${hoursLeft}h")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = couponCodeInput,
                                    onValueChange = { couponCodeInput = it.uppercase() },
                                    label = { Text("Coupon Code") },
                                    placeholder = { Text("e.g., XYZ50") },
                                    leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_coupon_input")
                                )
                                Button(
                                    onClick = {
                                        onRedeemCoupon(couponCodeInput)
                                        couponCodeInput = ""
                                    },
                                    enabled = couponCodeInput.trim().length >= 3,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("dashboard_redeem_coupon_button")
                                ) {
                                    Text("Redeem")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Try Nexora AI!")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Meet Nexora AI — smart Urdu, Roman Urdu & English AI assistant for documents, PDFs, quizzes, code & daily planning! Earn Diamonds inside."
                                        )
                                    }
                                    shareLauncher.launch(Intent.createChooser(shareIntent, "Share Nexora AI"))
                                },
                                enabled = !alreadySharedToday,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_share_earn_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (alreadySharedToday) "Share Reward Claimed Today ✓"
                                    else "Share Nexora AI & Earn +${planSettings.shareRewardDiamonds} ◆"
                                )
                            }
                        }
                    }
                }

                item {
                    Futuristic3DTiltCard(accentColor = AmberWarning) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WbSunny,
                                        contentDescription = null,
                                        tint = AmberWarning
                                    )
                                    Column {
                                        Text(
                                            "Smart AI Daily Briefing",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "$pendingTasksCount pending tasks • $activeRemindersCount reminders",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = onGenerateDailyBriefing,
                                    enabled = dailyBriefingState !is UiState.Loading,
                                    modifier = Modifier.testTag("generate_daily_briefing_button")
                                ) {
                                    Text(if (dailyBriefingState is UiState.Success) "Refresh" else "Brief Me")
                                }
                            }

                            when (dailyBriefingState) {
                                is UiState.Loading -> LoadingThinkingCard("Building your personalized daily plan...")
                                is UiState.Error -> ErrorBannerCard(message = dailyBriefingState.message)
                                is UiState.Success -> Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = dailyBriefingState.data,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                null -> Unit
                            }
                        }
                    }
                }

                if (announcements.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.announcementsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            announcements.take(2).forEach { ann ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = ann.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = ann.body,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${strings.allFeaturesTitle} • Tap Any Tool",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search any tool (Quiz, Code, PDF, Bill, Translator...)") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                val rows = filteredTiles.chunked(columns)
                items(rows.size) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEachIndexed { colIndex, tile ->
                            DashboardModuleCard(
                                title = tile.title,
                                subtitle = tile.subtitle,
                                icon = tile.icon,
                                accentColor = tile.color,
                                tag = tile.tag,
                                phaseSeed = (rowIndex * columns + colIndex) * 0.65f,
                                diamondCost = tile.diamondCost,
                                onClick = { onNavigate(tile.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
