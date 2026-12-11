package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.i18n.LocalAppStrings
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.FeedbackCategory
import com.example.model.PaymentMethod
import com.example.model.PlanSettings
import com.example.model.PlanTier
import com.example.model.UiLanguage
import com.example.model.UpgradeRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UsageRecord
import com.example.model.UserProfile
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.FuturisticHudBadge
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.QuotaProgressCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ThemePreference
import com.example.utils.DocumentProcessor
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile?,
    planSettings: PlanSettings,
    usageRecords: List<UsageRecord>,
    isAdmin: Boolean,
    uiLanguage: UiLanguage,
    aiLanguage: AiLanguage,
    themePreference: ThemePreference,
    todayDateKey: String,
    onUpdateDisplayName: (String) -> Unit,
    onSelectUiLanguage: (UiLanguage) -> Unit,
    onSelectAiLanguage: (AiLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSubmitFeedback: (FeedbackCategory, String, Int) -> Unit,
    onNavigate: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    val tier = PlanTier.fromRaw(profile?.planTier)
    val dailyLimit = when (tier) {
        PlanTier.FREE -> planSettings.freeDailyLimit
        PlanTier.PRO -> planSettings.proDailyLimit
        PlanTier.PREMIUM -> planSettings.premiumDailyLimit
    }
    val usedToday = if (profile?.dailyResetDate == todayDateKey) profile.dailyAiCount else 0L

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrow = maxWidth < 360.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "2090 PROFILE HUB",
                        title = "Your Profile & Preferences",
                        subtitle = "Change language, dark mode, check your daily limit, or manage your plan.",
                        accentColor = ElectricBlue,
                        steps = listOf("Pick language & theme", "Check daily usage", "Open Vault or Upgrade"),
                        orbSize = 60.dp
                    )
                }

                item {
                    Futuristic3DTiltCard(accentColor = ElectricBlue) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (!profile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(DeepPurple, ElectricBlue))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Profile avatar",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName?.ifBlank { "Nexora AI User" } ?: "Nexora AI User",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile?.email ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tier.displayName} Plan • ${profile?.totalAiCount ?: 0L} Total AI Requests",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = { showEditNameDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit display name")
                            }
                        }
                    }
                }

                item {
                    QuotaProgressCard(
                        used = usedToday,
                        limit = dailyLimit,
                        planName = tier.displayName,
                        onUpgradeClick = { onNavigate(AppRoutes.SUBSCRIPTION) }
                    )
                }

                if (usageRecords.isNotEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Recent Feature Usage", style = MaterialTheme.typography.titleSmall)
                                val grouped = usageRecords.groupBy { AiFeatureKey.fromRaw(it.feature) }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    grouped.forEach { (feature, records) ->
                                        val sum = records.sumOf { it.count }
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Text(
                                                text = "${feature.label}: $sum",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Futuristic3DTiltCard(accentColor = CyanAccent) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(strings.uiLanguageLabel, style = MaterialTheme.typography.titleSmall)
                            LanguageSelectorRow(selected = uiLanguage, onSelect = onSelectUiLanguage)

                            Text(strings.aiLanguageLabel, style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AiLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = aiLanguage == lang,
                                        onClick = { onSelectAiLanguage(lang) },
                                        label = { Text(lang.label) }
                                    )
                                }
                            }

                            Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    ThemePreference.SYSTEM to strings.systemMode,
                                    ThemePreference.LIGHT to strings.lightMode,
                                    ThemePreference.DARK to strings.darkMode
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = themePreference == mode,
                                        onClick = { onSelectTheme(mode) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(AppRoutes.LIBRARY) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Bookmarks, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.featSavedHistory)
                        }

                        OutlinedButton(
                            onClick = { onNavigate(AppRoutes.SUBSCRIPTION) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.upgradePlan)
                        }

                        OutlinedButton(
                            onClick = { showFeedbackDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Feedback, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Send Feedback")
                        }

                        if (isAdmin) {
                            Button(
                                onClick = { onNavigate(AppRoutes.ADMIN) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_dashboard_button")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.adminDashboard)
                            }
                        }
                    }
                }

                item {
                    if (isNarrow) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.signOut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("delete_account_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.deleteAccount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.signOut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("delete_account_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.deleteAccount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Update Display Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(nameInput)
                        showEditNameDialog = false
                    },
                    enabled = nameInput.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFeedbackDialog) {
        var category by remember { mutableStateOf(FeedbackCategory.GENERAL) }
        var message by remember { mutableStateOf("") }
        var rating by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Share Feedback") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FeedbackCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { r ->
                            FilterChip(selected = rating == r, onClick = { rating = r }, label = { Text("$r★") })
                        }
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Your feedback") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitFeedback(category, message, rating)
                        showFeedbackDialog = false
                    },
                    enabled = message.isNotBlank()
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = "Delete Account Permanently?",
            message = "This removes your Nexora AI profile, chats, planner tasks, reminders, and personal library from Firestore.",
            confirmText = strings.deleteAccount,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteAccount()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun SubscriptionScreen(
    profile: UserProfile?,
    planSettings: PlanSettings,
    myRequests: List<UpgradeRequest>,
    todayDateKey: String,
    onSubmitPaymentRequest: (
        requestedPlan: PlanTier,
        paymentMethod: PaymentMethod,
        amountPkr: Long,
        senderAccount: String,
        transactionRef: String,
        receiptImageBase64: String,
        notes: String
    ) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val currentTier = PlanTier.fromRaw(profile?.planTier)
    val usedToday = if (profile?.dailyResetDate == todayDateKey) profile.dailyAiCount else 0L
    val currentLimit = when (currentTier) {
        PlanTier.FREE -> planSettings.freeDailyLimit
        PlanTier.PRO -> planSettings.proDailyLimit
        PlanTier.PREMIUM -> planSettings.premiumDailyLimit
    }

    val jazzCashNumber = planSettings.jazzcashNumber.ifBlank { "03703540363" }

    var selectedPlanForCheckout by remember { mutableStateOf<PlanTier?>(null) }
    var sentConfirmationPlan by remember { mutableStateOf<PlanTier?>(null) }
    var previewReceiptBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val latestReviewed = myRequests.firstOrNull {
        it.status == UpgradeRequestStatus.APPROVED.name || it.status == UpgradeRequestStatus.REJECTED.name
    }

    val plans = listOf(
        Triple(
            PlanTier.FREE,
            planSettings.freeDailyLimit to "Free",
            listOf(
                "${planSettings.freeDailyLimit} AI requests every day",
                "Core tools: Neural Chat, Doc/PDF/Vision Analyzer, Quiz Arena, Code Copilot, Translator, Voice & Planner",
                "Up to ${planSettings.maxFileSizeMb}MB document & PDF uploads + Private Cloud Library"
            )
        ),
        Triple(
            PlanTier.PRO,
            planSettings.proDailyLimit to "PKR ${planSettings.proPricePkr} / mo",
            listOf(
                "${planSettings.proDailyLimit} AI requests every day",
                "Unlocks Futuristic AI Lab (6 engines: Decision Brain, Workflow Architect, Pitch Simulator & more)",
                "Priority multimodal PDF, Document & Code generation"
            )
        ),
        Triple(
            PlanTier.PREMIUM,
            planSettings.premiumDailyLimit to "PKR ${planSettings.premiumPricePkr} / mo",
            listOf(
                "${planSettings.premiumDailyLimit} AI requests every day (Maximum capacity)",
                "Full Futuristic AI Lab + Forensic Contract & Receipt Risk Scanner",
                "Maximum priority across all Nexora AI engines"
            )
        )
    )

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.upgradePlan,
                subtitle = "JazzCash Payment & Receipt Upload",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LiveCyberHorizonBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "2090 JAZZCASH UPGRADE",
                        title = "Simple JazzCash Upgrade",
                        subtitle = "Send payment to the Admin JazzCash number and upload your receipt screenshot.",
                        accentColor = CyanAccent,
                        steps = listOf("Copy number", "Send payment", "Upload receipt"),
                        orbSize = 64.dp
                    )
                }

                if (latestReviewed != null) {
                    item {
                        val isApproved = latestReviewed.status == UpgradeRequestStatus.APPROVED.name
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isApproved) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isApproved) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (isApproved) EmeraldSuccess else MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = if (isApproved) {
                                            "Message from Admin: ${latestReviewed.requestedPlan} Plan Approved!"
                                        } else {
                                            "Message from Admin: ${latestReviewed.requestedPlan} Receipt Rejected"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isApproved) EmeraldSuccess else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = if (isApproved) {
                                        latestReviewed.adminNote.ifBlank { "Your payment receipt has been verified and your plan is active." }
                                    } else {
                                        "Rejection Reason: ${latestReviewed.adminNote.ifBlank { "Please upload a clearer receipt screenshot." }}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isApproved) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!isApproved) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedPlanForCheckout = PlanTier.fromRaw(latestReviewed.requestedPlan)
                                                .takeIf { it != PlanTier.FREE } ?: PlanTier.PRO
                                        }
                                    ) {
                                        Text("Upload New Receipt")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    QuotaProgressCard(
                        used = usedToday,
                        limit = currentLimit,
                        planName = currentTier.displayName,
                        onUpgradeClick = {}
                    )
                }

                // Minimal JazzCash-only instruction & Admin JazzCash Number card
                item {
                    Futuristic3DTiltCard(accentColor = CyanAccent) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FuturisticHudBadge(
                                text = "ADMIN JAZZCASH",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                accentColor = CyanAccent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "JazzCash Number",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = jazzCashNumber,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(onClick = { clipboard.setText(AnnotatedString(jazzCashNumber)) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JazzCash number")
                                }
                            }
                            Text(
                                text = "Instruction: Send your selected plan payment to this Admin JazzCash number, then choose a plan below and upload your receipt screenshot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(plans) { (tier, limitAndPrice, perks) ->
                    val (limit, priceText) = limitAndPrice
                    val isCurrent = tier == currentTier
                    Futuristic3DTiltCard(
                        accentColor = if (isCurrent) EmeraldSuccess else DeepPurple
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tier.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("$limit AI requests / day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text(priceText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            perks.forEach { perk ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Text(perk, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (isCurrent || tier == PlanTier.FREE) {
                                OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (isCurrent) "Current Active Plan" else "Included Free Tier")
                                }
                            } else {
                                Button(
                                    onClick = { selectedPlanForCheckout = tier },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_${tier.name.lowercase()}_button")
                                ) {
                                    Text("Select ${tier.displayName} & Upload Receipt")
                                }
                            }
                        }
                    }
                }

                if (myRequests.isNotEmpty()) {
                    item {
                        Text(
                            "My Uploaded Receipts & Admin Messages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(myRequests, key = { it.id }) { req ->
                        val status = UpgradeRequestStatus.fromRaw(req.status)
                        val badgeColor = when (status) {
                            UpgradeRequestStatus.APPROVED -> EmeraldSuccess
                            UpgradeRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
                            UpgradeRequestStatus.PENDING -> AmberWarning
                        }
                        val thumbBitmap = remember(req.receiptImageBase64) {
                            DocumentProcessor.decodeBase64Bitmap(req.receiptImageBase64)
                        }
                        Futuristic3DTiltCard(
                            accentColor = badgeColor,
                            cornerRadius = 18.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${req.requestedPlan} Plan • PKR ${req.amountPkr} (JazzCash)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        status.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap.asImageBitmap(),
                                        contentDescription = "Uploaded payment receipt",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { previewReceiptBitmap = thumbBitmap },
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                if (req.adminNote.isNotBlank()) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (status == UpgradeRequestStatus.REJECTED) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (status == UpgradeRequestStatus.REJECTED) {
                                                "Rejection Reason: ${req.adminNote}"
                                            } else {
                                                "Admin Message: ${req.adminNote}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Minimalist JazzCash-Only Checkout Dialog: Admin JazzCash Number + Instruction + Upload Receipt Only
    selectedPlanForCheckout?.let { targetPlan ->
        val amountPkr = if (targetPlan == PlanTier.PREMIUM) planSettings.premiumPricePkr else planSettings.proPricePkr
        var receiptBase64 by remember { mutableStateOf("") }
        var receiptBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
        var receiptError by remember { mutableStateOf<String?>(null) }
        var isEncodingReceipt by remember { mutableStateOf(false) }

        val galleryPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isEncodingReceipt = true
                    receiptError = null
                    val res = DocumentProcessor.encodeReceiptImageToBase64(context, uri)
                    isEncodingReceipt = false
                    res.onSuccess { encoded ->
                        receiptBase64 = encoded
                        receiptBitmap = DocumentProcessor.decodeBase64Bitmap(encoded)
                    }.onFailure { err ->
                        receiptError = err.localizedMessage ?: "Unable to process selected receipt."
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { selectedPlanForCheckout = null },
            title = { Text("${targetPlan.displayName} Plan — PKR $amountPkr") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Admin JazzCash Number",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = jazzCashNumber,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { clipboard.setText(AnnotatedString(jazzCashNumber)) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JazzCash number", modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = "Send PKR $amountPkr to this JazzCash number, then upload your payment receipt below.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingReceipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("upload_receipt_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (receiptBitmap == null) "Upload Receipt Below" else "Change Receipt Screenshot")
                    }

                    if (isEncodingReceipt) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    receiptError?.let { ErrorBannerCard(message = it) }

                    receiptBitmap?.let { bmp ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = EmeraldSuccess.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                        Text("Receipt Selected ✓", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = {
                                        receiptBase64 = ""
                                        receiptBitmap = null
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove receipt", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected receipt from gallery",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitPaymentRequest(
                            targetPlan,
                            PaymentMethod.JAZZCASH,
                            amountPkr,
                            profile?.displayName?.ifBlank { "Nexora AI User" } ?: "Nexora AI User",
                            "",
                            receiptBase64,
                            ""
                        )
                        selectedPlanForCheckout = null
                        sentConfirmationPlan = targetPlan
                    },
                    enabled = !isEncodingReceipt && receiptBase64.isNotBlank(),
                    modifier = Modifier.testTag("submit_payment_request_button")
                ) {
                    Text("Send Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPlanForCheckout = null }) { Text("Cancel") }
            }
        )
    }

    sentConfirmationPlan?.let { submittedPlan ->
        AlertDialog(
            onDismissRequest = { sentConfirmationPlan = null },
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(36.dp)) },
            title = { Text("Receipt Sent to Admin!") },
            text = {
                Text(
                    "Your ${submittedPlan.displayName} JazzCash receipt has been sent to Admin. Once verified, your plan activates automatically and you will see Admin's message here."
                )
            },
            confirmButton = {
                Button(onClick = { sentConfirmationPlan = null }) {
                    Text("OK")
                }
            }
        )
    }

    previewReceiptBitmap?.let { bmp ->
        AlertDialog(
            onDismissRequest = { previewReceiptBitmap = null },
            title = { Text("Uploaded Receipt Preview") },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Receipt full preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {
                Button(onClick = { previewReceiptBitmap = null }) { Text("Close") }
            }
        )
    }
}
