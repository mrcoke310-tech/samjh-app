package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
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
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.QuotaProgressCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ThemePreference
import com.example.utils.DocumentProcessor
import kotlinx.coroutines.launch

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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Identity Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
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
                            text = profile?.displayName?.ifBlank { "SamajhAI User" } ?: "SamajhAI User",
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

        // Quota & Usage Stats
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
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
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

        // Language & Theme Preferences
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // Shortcuts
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

        // Account Security & Sign Out
        item {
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
                    Text(strings.signOut)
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
                    Text(strings.deleteAccount)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FeedbackCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
            message = "This removes your SamajhAI profile, chats, planner tasks, reminders, and personal library from Firestore.",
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
    val jazzCashTitle = planSettings.jazzcashTitle.ifBlank { "Javed Iqbal" }
    val easypaisaNumber = planSettings.easypaisaNumber.ifBlank { "03703540363" }
    val easypaisaTitle = planSettings.easypaisaTitle.ifBlank { "Javed Iqbal" }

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
                "All 11 core tools: AI Chat, Doc/PDF/Image Analyzer, Writing, 11-Lang Translator, Voice, Planner & Reminders",
                "Up to ${planSettings.maxFileSizeMb}MB document & PDF uploads + Private Cloud Library"
            )
        ),
        Triple(
            PlanTier.PRO,
            planSettings.proDailyLimit to "PKR ${planSettings.proPricePkr} / mo",
            listOf(
                "${planSettings.proDailyLimit} AI requests every day",
                "Unlocks Futuristic AI Lab: Multi-Agent Decision Brain & Auto-Schedule Workflow Architect",
                "Live Pitch & Negotiation Simulator + Priority Multimodal Analysis",
                "Pay via JazzCash / Easypaisa ($jazzCashNumber • $jazzCashTitle) & upload receipt"
            )
        ),
        Triple(
            PlanTier.PREMIUM,
            planSettings.premiumDailyLimit to "PKR ${planSettings.premiumPricePkr} / mo",
            listOf(
                "${planSettings.premiumDailyLimit} AI requests every day (Maximum capacity)",
                "Full Futuristic AI Lab + Forensic Contract & Receipt Risk Scanner (Deep Reasoning)",
                "Heavy PDF, Business & Freelance priority workflows",
                "Pay via JazzCash / Easypaisa ($jazzCashNumber • $jazzCashTitle) & upload receipt"
            )
        )
    )

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.upgradePlan,
                subtitle = "Pay to $jazzCashNumber ($jazzCashTitle) & Upload Receipt",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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

            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Direct Payment Account (JazzCash / Easypaisa)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "JazzCash Number: $jazzCashNumber",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Account Name: $jazzCashTitle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(onClick = { clipboard.setText(AnnotatedString(jazzCashNumber)) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy payment number")
                            }
                        }
                        Text(
                            text = "Select Pro or Premium below, send payment via Easypaisa/JazzCash, and upload your receipt from Gallery. Admin verifies your receipt and activates your plan.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            items(plans) { (tier, limitAndPrice, perks) ->
                val (limit, priceText) = limitAndPrice
                val isCurrent = tier == currentTier
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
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
                    val method = PaymentMethod.fromRaw(req.paymentMethod)
                    val badgeColor = when (status) {
                        UpgradeRequestStatus.APPROVED -> EmeraldSuccess
                        UpgradeRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
                        UpgradeRequestStatus.PENDING -> AmberWarning
                    }
                    val thumbBitmap = remember(req.receiptImageBase64) {
                        DocumentProcessor.decodeBase64Bitmap(req.receiptImageBase64)
                    }
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${req.requestedPlan} Plan • PKR ${req.amountPkr} (${method.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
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
                            if (req.transactionRef.isNotBlank()) {
                                Text("Ref/TID: ${req.transactionRef} • Sender: ${req.senderAccount}", style = MaterialTheme.typography.bodySmall)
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

    selectedPlanForCheckout?.let { targetPlan ->
        val amountPkr = if (targetPlan == PlanTier.PREMIUM) planSettings.premiumPricePkr else planSettings.proPricePkr
        var selectedMethod by remember { mutableStateOf(PaymentMethod.EASYPAISA) }
        var senderAccount by remember { mutableStateOf(profile?.displayName ?: "") }
        var transactionRef by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Always display JazzCash number & Name clearly when any plan is selected
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Send PKR $amountPkr to This Account:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "JazzCash Number: $jazzCashNumber",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Account Name: $jazzCashTitle",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(onClick = { clipboard.setText(AnnotatedString(jazzCashNumber)) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JazzCash number", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                "Pay via Easypaisa or JazzCash to $jazzCashNumber ($jazzCashTitle), then upload your receipt from Gallery below.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Text("Paid Via:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val icon = when (method) {
                                PaymentMethod.EASYPAISA, PaymentMethod.JAZZCASH -> Icons.Rounded.AccountBalanceWallet
                                PaymentMethod.DEBIT_CARD -> Icons.Rounded.CreditCard
                            }
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(method.label) },
                                modifier = Modifier.testTag("payment_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedMethod == PaymentMethod.EASYPAISA && easypaisaNumber != jazzCashNumber) {
                        Text(
                            "Easypaisa Alt Number: $easypaisaNumber ($easypaisaTitle)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (selectedMethod == PaymentMethod.DEBIT_CARD) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "For security, never type raw card numbers or CVV here. Complete checkout via the secure link or upload your payment confirmation screenshot.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (planSettings.cardCheckoutUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            try {
                                                val url = planSettings.cardCheckoutUrl
                                                if (url.startsWith("https://") || url.startsWith("http://")) {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            } catch (_: Exception) {}
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Card Checkout")
                                    }
                                }
                            }
                        }
                    }

                    // Upload Receipt from Gallery (Zero-permission Photo Picker)
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingReceipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_receipt_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (receiptBitmap == null) "Upload Receipt from Gallery" else "Change Receipt Screenshot")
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
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = senderAccount,
                        onValueChange = { senderAccount = it },
                        label = { Text("Your Name / Sender Account (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_sender_input")
                    )

                    OutlinedTextField(
                        value = transactionRef,
                        onValueChange = { transactionRef = it },
                        label = {
                            Text(
                                if (receiptBase64.isNotBlank()) "Transaction ID / TID (Optional)"
                                else "Transaction ID / TID (Required if no image)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_tid_input")
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Note to Admin (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitPaymentRequest(
                            targetPlan,
                            selectedMethod,
                            amountPkr,
                            senderAccount,
                            transactionRef,
                            receiptBase64,
                            notes
                        )
                        selectedPlanForCheckout = null
                        sentConfirmationPlan = targetPlan
                    },
                    enabled = !isEncodingReceipt && (receiptBase64.isNotBlank() || transactionRef.isNotBlank()),
                    modifier = Modifier.testTag("submit_payment_request_button")
                ) {
                    Text("Send Receipt to Admin")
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
            title = { Text("Successfully Sent Receipt to Admin!") },
            text = {
                Text(
                    "Your ${submittedPlan.displayName} plan payment receipt has been sent to Admin with your account details. Once Admin verifies and approves (or responds), you will receive their message here and on your Home screen."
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
