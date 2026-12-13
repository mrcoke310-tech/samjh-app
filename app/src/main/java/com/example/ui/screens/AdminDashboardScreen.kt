package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.AdminRecord
import com.example.model.Announcement
import com.example.model.CouponCode
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.NexoraEconomy
import com.example.model.PaymentMethod
import com.example.model.PlanSettings
import com.example.model.PlanTier
import com.example.model.UiState
import com.example.model.UpgradeRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UserFeedback
import com.example.model.UserProfile
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Live3DDiamondIcon
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.utils.DocumentProcessor

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    isMasterAdmin: Boolean,
    currentUserId: String,
    todayDateKey: String,
    usersState: UiState<List<UserProfile>>,
    feedbackState: UiState<List<UserFeedback>>,
    announcementsState: UiState<List<Announcement>>,
    adminRecordsState: UiState<List<AdminRecord>>,
    upgradeRequestsState: UiState<List<UpgradeRequest>>,
    couponsState: UiState<List<CouponCode>>,
    planSettings: PlanSettings,
    onBack: () -> Unit,
    onUpdateUserPlan: (String, PlanTier) -> Unit,
    onResetUserQuota: (String) -> Unit,
    onAdjustUserDiamonds: (String, Long) -> Unit,
    onSetUserDiamonds: (String, Long) -> Unit,
    onDeleteUser: (String) -> Unit,
    onUpdateFeedbackStatus: (String, FeedbackStatus) -> Unit,
    onApproveUpgrade: (UserFeedback, PlanTier) -> Unit,
    onDeleteFeedback: (String) -> Unit,
    onReviewPaymentRequest: (UpgradeRequest, Boolean, String) -> Unit,
    onDeletePaymentRequest: (String) -> Unit,
    onCreateAnnouncement: (String, String) -> Unit,
    onToggleAnnouncement: (Announcement) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onCreateCoupon: (String, Long, Long) -> Unit,
    onToggleCoupon: (CouponCode) -> Unit,
    onUpdateCoupon: (String, Long, Long, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSavePlanSettings: (
        free: Long,
        pro: Long,
        premium: Long,
        maxMb: Long,
        proPricePkr: Long,
        premiumPricePkr: Long,
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        cardCheckoutUrl: String,
        freeMonthlyDiamonds: Long,
        proPackageDiamonds: Long,
        premiumPackageDiamonds: Long,
        bonus72hDiamonds: Long,
        shareRewardDiamonds: Long
    ) -> Unit,
    onGrantAdmin: (String, String) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    showBackButton: Boolean = true
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val allRequests = (upgradeRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingReceipts = allRequests.filter { it.status == UpgradeRequestStatus.PENDING.name }
    val pendingPaymentsCount = pendingReceipts.size

    val allFeedbackList = (feedbackState as? UiState.Success)?.data ?: emptyList()
    val openBugReports = allFeedbackList.filter {
        it.category == FeedbackCategory.BUG.name && it.status == FeedbackStatus.OPEN.name
    }
    val openBugReportsCount = openBugReports.size

    var receiptToApprove by remember { mutableStateOf<UpgradeRequest?>(null) }
    var receiptToReject by remember { mutableStateOf<UpgradeRequest?>(null) }
    var zoomReceiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedUserForReceipts by remember { mutableStateOf<UserProfile?>(null) }

    Scaffold(
        topBar = {
            if (showBackButton) {
                SamajhSubTopBar(
                    title = strings.adminDashboard,
                    subtitle = if (isMasterAdmin) "Master Admin Control (Full Privileges)" else "Verified Admin Console",
                    onBack = onBack
                )
            }
        }
    ) { innerPadding ->
        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ErrorBannerCard(
                    message = "Access denied. Admin privileges verified via Firestore security rules are required."
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (pendingPaymentsCount > 0) {
                val latestPending = pendingReceipts.first()
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTab = 2 }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "New payment receipt",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$pendingPaymentsCount New Receipt(s) Waiting for Verification",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${latestPending.userName} (${latestPending.userEmail.ifBlank { latestPending.userId }}) selected ${latestPending.requestedPlan} plan",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { selectedTab = 2 }) {
                            Text("Verify")
                        }
                    }
                }
            }

            if (openBugReportsCount > 0) {
                val latestBug = openBugReports.first()
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTab = 3 }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = "Open problem reports",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$openBugReportsCount Open Problem Report(s) from Users",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "${latestBug.userEmail.ifBlank { latestBug.userId }}: ${latestBug.message.lineSequence().firstOrNull().orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { selectedTab = 3 }) {
                            Text("Review")
                        }
                    }
                }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Analytics") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Users") })
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(if (pendingPaymentsCount > 0) "Receipts ($pendingPaymentsCount)" else "Receipts")
                    }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = {
                        Text(if (openBugReportsCount > 0) "Reports ($openBugReportsCount)" else "Reports & Feedback")
                    }
                )
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Coupons") })
                Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text("Config") })
            }

            when (selectedTab) {
                0 -> AdminAnalyticsTab(
                    todayDateKey = todayDateKey,
                    usersState = usersState,
                    feedbackState = feedbackState,
                    upgradeRequestsState = upgradeRequestsState,
                    announcementsState = announcementsState,
                    couponsState = couponsState,
                    planSettings = planSettings
                )
                1 -> AdminUsersTab(
                    currentUserId = currentUserId,
                    todayDateKey = todayDateKey,
                    usersState = usersState,
                    allRequests = allRequests,
                    onUpdateUserPlan = onUpdateUserPlan,
                    onResetUserQuota = onResetUserQuota,
                    onAdjustUserDiamonds = onAdjustUserDiamonds,
                    onSetUserDiamonds = onSetUserDiamonds,
                    onDeleteUser = onDeleteUser,
                    onOpenUserReceipts = { user -> selectedUserForReceipts = user }
                )
                2 -> AdminPaymentsTab(
                    requestsState = upgradeRequestsState,
                    onApproveClick = { req -> receiptToApprove = req },
                    onRejectClick = { req -> receiptToReject = req },
                    onZoomReceipt = { bmp -> zoomReceiptBitmap = bmp },
                    onDeleteRequest = onDeletePaymentRequest
                )
                3 -> AdminFeedbackTab(
                    feedbackState = feedbackState,
                    onUpdateStatus = onUpdateFeedbackStatus,
                    onApproveUpgrade = onApproveUpgrade,
                    onDeleteFeedback = onDeleteFeedback
                )
                4 -> AdminCouponsTab(
                    couponsState = couponsState,
                    onCreateCoupon = onCreateCoupon,
                    onToggleCoupon = onToggleCoupon,
                    onUpdateCoupon = onUpdateCoupon,
                    onDeleteCoupon = onDeleteCoupon
                )
                5 -> AdminConfigTab(
                    isMasterAdmin = isMasterAdmin,
                    announcementsState = announcementsState,
                    adminRecordsState = adminRecordsState,
                    planSettings = planSettings,
                    onCreateAnnouncement = onCreateAnnouncement,
                    onToggleAnnouncement = onToggleAnnouncement,
                    onDeleteAnnouncement = onDeleteAnnouncement,
                    onSavePlanSettings = onSavePlanSettings,
                    onGrantAdmin = onGrantAdmin,
                    onRevokeAdmin = onRevokeAdmin
                )
            }
        }
    }

    // Per-User Receipts Sheet / Dialog opened from any user card in Users Tab
    selectedUserForReceipts?.let { targetUser ->
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        val userReceipts = allRequests.filter { it.userId == targetUid }
        AlertDialog(
            onDismissRequest = { selectedUserForReceipts = null },
            title = {
                Column {
                    Text(
                        "${targetUser.displayName.ifBlank { "User" }}'s Receipts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        targetUser.email.ifBlank { targetUid },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (userReceipts.isEmpty()) {
                        Text(
                            "This user has not uploaded any payment receipts yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        userReceipts.forEach { req ->
                            AdminReceiptCard(
                                req = req,
                                onApproveClick = { receiptToApprove = req },
                                onRejectClick = { receiptToReject = req },
                                onZoomReceipt = { bmp -> zoomReceiptBitmap = bmp },
                                onDeleteRequest = { onDeletePaymentRequest(req.id) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedUserForReceipts = null }) { Text("Close") }
            }
        )
    }

    // Approve Receipt Dialog (Confirms activating Pro/Premium + sends confirmation message to user)
    receiptToApprove?.let { req ->
        var approvalMessage by remember(req.id) {
            mutableStateOf("Verified! Your ${req.requestedPlan} plan is now active.")
        }
        AlertDialog(
            onDismissRequest = { receiptToApprove = null },
            title = { Text("Approve ${req.requestedPlan} Plan?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "User: ${req.userName} (${req.userEmail.ifBlank { req.userId }})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Approving will immediately upgrade this user to ${req.requestedPlan} and send your message below.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = approvalMessage,
                        onValueChange = { approvalMessage = it },
                        label = { Text("Approval Message to User") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_approve_message_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewPaymentRequest(req, true, approvalMessage)
                        receiptToApprove = null
                    },
                    modifier = Modifier.testTag("confirm_approve_receipt_button")
                ) {
                    Text("Approve & Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToApprove = null }) { Text("Cancel") }
            }
        )
    }

    // Reject Receipt Dialog (Admin MUST type a Rejection Reason, then Send to user)
    receiptToReject?.let { req ->
        var rejectionReason by remember(req.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { receiptToReject = null },
            title = { Text("Reject ${req.requestedPlan} Receipt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "User: ${req.userName} (${req.userEmail.ifBlank { req.userId }})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Type the reason for rejection below. This exact message will be shown to the user.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        label = { Text("Rejection Reason (Required)") },
                        placeholder = { Text("e.g., Receipt is blurry, wrong amount, or TID not found") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_rejection_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewPaymentRequest(req, false, rejectionReason)
                        receiptToReject = null
                    },
                    enabled = rejectionReason.isNotBlank(),
                    modifier = Modifier.testTag("confirm_reject_receipt_button")
                ) {
                    Text("Send Rejection")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToReject = null }) { Text("Cancel") }
            }
        )
    }

    zoomReceiptBitmap?.let { bmp ->
        AlertDialog(
            onDismissRequest = { zoomReceiptBitmap = null },
            title = { Text("Uploaded Payment Receipt") },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Zoomed payment receipt",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {
                Button(onClick = { zoomReceiptBitmap = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdminAnalyticsTab(
    todayDateKey: String,
    usersState: UiState<List<UserProfile>>,
    feedbackState: UiState<List<UserFeedback>>,
    upgradeRequestsState: UiState<List<UpgradeRequest>>,
    announcementsState: UiState<List<Announcement>>,
    couponsState: UiState<List<CouponCode>>,
    planSettings: PlanSettings
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (usersState) {
            is UiState.Loading -> item { LoadingThinkingCard("Loading analytics...") }
            is UiState.Error -> item { ErrorBannerCard(usersState.message) }
            is UiState.Success -> {
                val users = usersState.data
                val totalUsers = users.size.coerceAtLeast(1)
                val totalAi = users.sumOf { it.totalAiCount }
                val activeToday = users.count { it.dailyResetDate == todayDateKey && it.dailyAiCount > 0L }
                val todayAiCalls = users.filter { it.dailyResetDate == todayDateKey }.sumOf { it.dailyAiCount }
                val freeCount = users.count { it.planTier == PlanTier.FREE.name }
                val proCount = users.count { it.planTier == PlanTier.PRO.name }
                val premiumCount = users.count { it.planTier == PlanTier.PREMIUM.name }

                val totalDiamondsHeld = users.sumOf { it.diamondBalance }
                val totalShareClaims = users.sumOf { it.shareRewardCount }
                val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
                val activeCouponsCount = coupons.count { it.active && it.usedCount < it.maxUses }
                val totalCouponRedemptions = coupons.sumOf { it.usedCount }
                val totalCouponDiamondsAwarded = coupons.sumOf { it.usedCount * it.diamondReward }

                val feedbackList = (feedbackState as? UiState.Success)?.data ?: emptyList()
                val openFeedback = feedbackList.count { it.status == FeedbackStatus.OPEN.name }
                val requests = (upgradeRequestsState as? UiState.Success)?.data ?: emptyList()
                val pendingPayments = requests.count { it.status == UpgradeRequestStatus.PENDING.name }
                val approvedRevenuePkr = requests
                    .filter { it.status == UpgradeRequestStatus.APPROVED.name }
                    .sumOf { it.amountPkr }
                val activeAnnouncements = (announcementsState as? UiState.Success)?.data?.count { it.active } ?: 0

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Total Users", "${users.size}", Modifier.weight(1f))
                        AdminMetricCard("Active Today", "$activeToday", Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Total AI Calls", "$totalAi", Modifier.weight(1f))
                        AdminMetricCard("Calls Today", "$todayAiCalls", Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Diamonds Held", "◆ $totalDiamondsHeld", Modifier.weight(1f))
                        AdminMetricCard("Share Claims", "$totalShareClaims", Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Coupon Uses", "$totalCouponRedemptions ($activeCouponsCount active)", Modifier.weight(1f))
                        AdminMetricCard("Coupon ◆ Given", "◆ $totalCouponDiamondsAwarded", Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Pending Payments", "$pendingPayments", Modifier.weight(1f))
                        AdminMetricCard("Verified PKR", "PKR $approvedRevenuePkr", Modifier.weight(1f))
                    }
                }
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Plan Tier Distribution & Feedback ($openFeedback open)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Free: $freeCount users (${(freeCount * 100) / totalUsers}%)", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(
                                progress = { freeCount.toFloat() / totalUsers.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text("Pro: $proCount users (${(proCount * 100) / totalUsers}%)", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(
                                progress = { proCount.toFloat() / totalUsers.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = AuroraCyan
                            )
                            Text("Premium: $premiumCount users (${(premiumCount * 100) / totalUsers}%)", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(
                                progress = { premiumCount.toFloat() / totalUsers.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = DiamondGoldBright
                            )
                        }
                    }
                }
                item {
                    val langGroups = users.groupBy { it.uiLanguage }
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("User Language & Economy Snapshot", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            langGroups.forEach { (lang, list) ->
                                Text("$lang: ${list.size} users", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "Active announcements: $activeAnnouncements • Starter Bonus: ◆ ${planSettings.freeMonthlyDiamonds} • 72h Chest: ◆ ${planSettings.bonus72hDiamonds} • Quotas: ${planSettings.freeDailyLimit}/${planSettings.proDailyLimit}/${planSettings.premiumDailyLimit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val emails = users.mapNotNull { it.email.takeIf { e -> e.isNotBlank() } }.distinct().joinToString("\n")
                                clipboard.setText(AnnotatedString(emails))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy User Emails")
                        }
                        Button(
                            onClick = {
                                val report = buildString {
                                    appendLine("Nexora AI Admin Report ($todayDateKey)")
                                    appendLine("Total Users: ${users.size} (Active Today: $activeToday)")
                                    appendLine("Total AI Requests: $totalAi (Today: $todayAiCalls)")
                                    appendLine("Diamonds Held: ◆ $totalDiamondsHeld | Coupon Uses: $totalCouponRedemptions (◆ $totalCouponDiamondsAwarded) | Shares: $totalShareClaims")
                                    appendLine("Plans -> Free: $freeCount | Pro: $proCount | Premium: $premiumCount")
                                    appendLine("Payments -> Pending: $pendingPayments | Approved PKR: $approvedRevenuePkr")
                                    appendLine("User Emails:")
                                    users.forEach { appendLine("- ${it.displayName} <${it.email}> [${it.planTier}, ◆ ${it.diamondBalance}]") }
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Nexora AI Admin Report - $todayDateKey")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Admin Report"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Report")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

private enum class AdminUserSort(val label: String) {
    MOST_ACTIVE("Most Active"),
    MOST_DIAMONDS("Most Diamonds"),
    MOST_TOTAL_AI("Most AI Calls"),
    NAME_ASC("Name A-Z")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersTab(
    currentUserId: String,
    todayDateKey: String,
    usersState: UiState<List<UserProfile>>,
    allRequests: List<UpgradeRequest>,
    onUpdateUserPlan: (String, PlanTier) -> Unit,
    onResetUserQuota: (String) -> Unit,
    onAdjustUserDiamonds: (String, Long) -> Unit,
    onSetUserDiamonds: (String, Long) -> Unit,
    onDeleteUser: (String) -> Unit,
    onOpenUserReceipts: (UserProfile) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var tierFilter by remember { mutableStateOf<PlanTier?>(null) }
    var sortMode by remember { mutableStateOf(AdminUserSort.MOST_ACTIVE) }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }
    var diamondEditTarget by remember { mutableStateOf<UserProfile?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search users by email, name, or UID...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tierFilter == null,
                    onClick = { tierFilter = null },
                    label = { Text("All Plans") }
                )
                PlanTier.entries.forEach { tier ->
                    FilterChip(
                        selected = tierFilter == tier,
                        onClick = { tierFilter = tier },
                        label = { Text(tier.displayName) }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sort:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AdminUserSort.entries.forEach { sort ->
                    FilterChip(
                        selected = sortMode == sort,
                        onClick = { sortMode = sort },
                        label = { Text(sort.label) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (usersState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading users...") }
                is UiState.Error -> item { ErrorBannerCard(usersState.message) }
                is UiState.Success -> {
                    val rawFiltered = usersState.data.filter { u ->
                        val q = searchQuery.trim().lowercase()
                        val matchesQuery = q.isEmpty() ||
                            u.displayName.lowercase().contains(q) ||
                            u.email.lowercase().contains(q) ||
                            u.userId.lowercase().contains(q)
                        val matchesTier = tierFilter == null || u.planTier == tierFilter?.name
                        matchesQuery && matchesTier
                    }
                    val filtered = when (sortMode) {
                        AdminUserSort.MOST_ACTIVE -> rawFiltered.sortedByDescending {
                            if (it.dailyResetDate == todayDateKey) it.dailyAiCount else 0L
                        }
                        AdminUserSort.MOST_DIAMONDS -> rawFiltered.sortedByDescending { it.diamondBalance }
                        AdminUserSort.MOST_TOTAL_AI -> rawFiltered.sortedByDescending { it.totalAiCount }
                        AdminUserSort.NAME_ASC -> rawFiltered.sortedBy { it.displayName.lowercase() }
                    }
                    val totalFilteredDiamonds = filtered.sumOf { it.diamondBalance }
                    val totalFilteredShares = filtered.sumOf { it.shareRewardCount }

                    item {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Showing ${filtered.size} / ${usersState.data.size} users • ◆ $totalFilteredDiamonds total • $totalFilteredShares shares",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                "No matching users found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                            val uid = user.userId.ifBlank { user.id }
                            val usedToday = if (user.dailyResetDate == todayDateKey) user.dailyAiCount else 0L
                            val displayEmail = user.email.ifBlank { "No email recorded" }
                            val userReceipts = allRequests.filter { it.userId == uid }
                            val pendingUserReceipts = userReceipts.count { it.status == UpgradeRequestStatus.PENDING.name }
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                user.displayName.ifBlank { "Nexora AI User" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Email,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                                Text(
                                                    displayEmail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                "Today: $usedToday • ◆ ${user.diamondBalance} • Total AI: ${user.totalAiCount} • Shares: ${user.shareRewardCount}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                "UID: $uid • Lang: ${user.uiLanguage}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            if (user.email.isNotBlank()) {
                                                IconButton(onClick = { clipboard.setText(AnnotatedString(user.email)) }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy user email")
                                                }
                                            }
                                            IconButton(onClick = { onResetUserQuota(uid) }) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset today's quota")
                                            }
                                            if (uid != currentUserId) {
                                                IconButton(onClick = { userToDelete = user }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Remove user profile",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            PlanTier.entries.forEach { tier ->
                                                FilterChip(
                                                    selected = user.planTier == tier.name,
                                                    onClick = { onUpdateUserPlan(uid, tier) },
                                                    label = { Text(tier.displayName) }
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            OutlinedButton(onClick = { onAdjustUserDiamonds(uid, -50L) }) {
                                                Text("-50 ◆")
                                            }
                                            OutlinedButton(onClick = { onAdjustUserDiamonds(uid, 50L) }) {
                                                Text("+50 ◆")
                                            }
                                            OutlinedButton(onClick = { onAdjustUserDiamonds(uid, 200L) }) {
                                                Text("+200 ◆")
                                            }
                                            OutlinedButton(
                                                onClick = { diamondEditTarget = user },
                                                modifier = Modifier.testTag("admin_edit_diamonds_btn_$uid")
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Set ◆")
                                            }
                                            OutlinedButton(
                                                onClick = { onOpenUserReceipts(user) },
                                                modifier = Modifier.testTag("user_receipts_button_$uid")
                                            ) {
                                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    if (pendingUserReceipts > 0) "Receipts (${userReceipts.size} • $pendingUserReceipts new)"
                                                    else "Receipts (${userReceipts.size})"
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
        }
    }

    diamondEditTarget?.let { target ->
        val uid = target.userId.ifBlank { target.id }
        var exactInput by remember(uid) { mutableStateOf(target.diamondBalance.toString()) }
        var deltaInput by remember(uid) { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { diamondEditTarget = null },
            title = {
                Text(
                    "Manage Diamonds • ${target.displayName.ifBlank { "User" }}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Current Balance: ◆ ${target.diamondBalance}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = deltaInput,
                        onValueChange = { deltaInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quick Add / Deduct Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val amt = deltaInput.toLongOrNull() ?: 0L
                                if (amt > 0L) {
                                    onAdjustUserDiamonds(uid, -amt)
                                    diamondEditTarget = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Deduct (-)") }
                        Button(
                            onClick = {
                                val amt = deltaInput.toLongOrNull() ?: 0L
                                if (amt > 0L) {
                                    onAdjustUserDiamonds(uid, amt)
                                    diamondEditTarget = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add (+)") }
                    }
                    OutlinedTextField(
                        value = exactInput,
                        onValueChange = { exactInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Or Set Exact Diamond Balance") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_exact_diamonds_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val exact = exactInput.toLongOrNull() ?: target.diamondBalance
                        onSetUserDiamonds(uid, exact)
                        diamondEditTarget = null
                    },
                    modifier = Modifier.testTag("admin_confirm_exact_diamonds")
                ) { Text("Set Exact") }
            },
            dismissButton = {
                TextButton(onClick = { diamondEditTarget = null }) { Text("Cancel") }
            }
        )
    }

    userToDelete?.let { target ->
        val uid = target.userId.ifBlank { target.id }
        ConfirmDangerDialog(
            title = "Remove User Profile?",
            message = "Remove Firestore profile for ${target.email.ifBlank { uid }}? They will revert to a clean Free profile if they sign in again.",
            confirmText = "Remove",
            onConfirm = {
                onDeleteUser(uid)
                userToDelete = null
            },
            onDismiss = { userToDelete = null }
        )
    }
}

@Composable
private fun AdminPaymentsTab(
    requestsState: UiState<List<UpgradeRequest>>,
    onApproveClick: (UpgradeRequest) -> Unit,
    onRejectClick: (UpgradeRequest) -> Unit,
    onZoomReceipt: (Bitmap) -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = All / Queue, 1 = Grouped By User
    var statusFilter by remember { mutableStateOf<UpgradeRequestStatus?>(null) }
    var selectedUserUidInTab by remember { mutableStateOf<String?>(null) }
    var receiptSearch by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = receiptSearch,
            onValueChange = { receiptSearch = it },
            placeholder = { Text("Search receipts by user, email, TID, or plan...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (receiptSearch.isNotEmpty()) {
                    IconButton(onClick = { receiptSearch = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("admin_receipt_search")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = viewMode == 0,
                onClick = { viewMode = 0; selectedUserUidInTab = null },
                label = { Text("All Receipts") }
            )
            FilterChip(
                selected = viewMode == 1,
                onClick = { viewMode = 1 },
                label = { Text("By User Folders") }
            )
            if (viewMode == 0) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All") }
                )
                UpgradeRequestStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (requestsState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading user receipts...") }
                is UiState.Error -> item { ErrorBannerCard(requestsState.message) }
                is UiState.Success -> {
                    val q = receiptSearch.trim().lowercase()
                    val all = requestsState.data.filter { req ->
                        q.isEmpty() ||
                            req.userName.lowercase().contains(q) ||
                            req.userEmail.lowercase().contains(q) ||
                            req.userId.lowercase().contains(q) ||
                            req.transactionRef.lowercase().contains(q) ||
                            req.requestedPlan.lowercase().contains(q)
                    }
                    val pendingCount = all.count { it.status == UpgradeRequestStatus.PENDING.name }
                    val approvedCount = all.count { it.status == UpgradeRequestStatus.APPROVED.name }
                    val approvedPkr = all.filter { it.status == UpgradeRequestStatus.APPROVED.name }.sumOf { it.amountPkr }

                    if (requestsState.data.isNotEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${all.size} receipts • Pending: $pendingCount • Approved: $approvedCount • Verified PKR $approvedPkr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (all.isEmpty()) {
                        item {
                            Text(
                                if (requestsState.data.isEmpty()) "No payment receipts uploaded yet." else "No receipts match \"$receiptSearch\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (viewMode == 1) {
                        val grouped = all.groupBy { it.userId }.entries.toList()
                        items(grouped, key = { it.key }) { (uid, list) ->
                            val first = list.first()
                            val pendingUserCount = list.count { it.status == UpgradeRequestStatus.PENDING.name }
                            val isExpanded = selectedUserUidInTab == uid
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedUserUidInTab = if (isExpanded) null else uid
                                            },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${first.userName.ifBlank { "User" }} (${list.size} receipts)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                first.userEmail.ifBlank { uid },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            if (pendingUserCount > 0) "$pendingUserCount Pending" else "Reviewed",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (pendingUserCount > 0) AmberWarning else EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (isExpanded) {
                                        list.forEach { req ->
                                            AdminReceiptCard(
                                                req = req,
                                                onApproveClick = { onApproveClick(req) },
                                                onRejectClick = { onRejectClick(req) },
                                                onZoomReceipt = onZoomReceipt,
                                                onDeleteRequest = { onDeleteRequest(req.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val itemsList = all.filter { statusFilter == null || it.status == statusFilter?.name }
                        if (itemsList.isEmpty()) {
                            item {
                                Text(
                                    "No receipts match this filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(itemsList, key = { it.id }) { req ->
                                AdminReceiptCard(
                                    req = req,
                                    onApproveClick = { onApproveClick(req) },
                                    onRejectClick = { onRejectClick(req) },
                                    onZoomReceipt = onZoomReceipt,
                                    onDeleteRequest = { onDeleteRequest(req.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReceiptCard(
    req: UpgradeRequest,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onZoomReceipt: (Bitmap) -> Unit,
    onDeleteRequest: () -> Unit
) {
    val status = UpgradeRequestStatus.fromRaw(req.status)
    val method = PaymentMethod.fromRaw(req.paymentMethod)
    val statusColor = when (status) {
        UpgradeRequestStatus.APPROVED -> EmeraldSuccess
        UpgradeRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
        UpgradeRequestStatus.PENDING -> AmberWarning
    }
    val receiptBitmap = remember(req.receiptImageBase64) {
        DocumentProcessor.decodeBase64Bitmap(req.receiptImageBase64)
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Selected Plan: ${req.requestedPlan} • PKR ${req.amountPkr}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete receipt",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(
                "User: ${req.userName} (${req.userEmail.ifBlank { req.userId }})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Method: ${method.label} • Sender: ${req.senderAccount.ifBlank { req.userName }}",
                style = MaterialTheme.typography.bodySmall
            )
            if (req.transactionRef.isNotBlank()) {
                Text(
                    "Transaction Ref / TID: ${req.transactionRef}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (receiptBitmap != null) {
                Image(
                    bitmap = receiptBitmap.asImageBitmap(),
                    contentDescription = "User uploaded payment receipt",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onZoomReceipt(receiptBitmap) },
                    contentScale = ContentScale.Crop
                )
                Text(
                    "Tap receipt screenshot to zoom full size",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (req.notes.isNotBlank()) {
                Text("User Message: ${req.notes}", style = MaterialTheme.typography.bodySmall)
            }
            if (req.adminNote.isNotBlank()) {
                Text(
                    text = if (status == UpgradeRequestStatus.REJECTED) "Rejection Reason Sent: ${req.adminNote}" else "Admin Message Sent: ${req.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApproveClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_btn_${req.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve")
                }
                OutlinedButton(
                    onClick = onRejectClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_reject_btn_${req.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reject")
                }
            }
        }
    }
}

@Composable
private fun AdminFeedbackTab(
    feedbackState: UiState<List<UserFeedback>>,
    onUpdateStatus: (String, FeedbackStatus) -> Unit,
    onApproveUpgrade: (UserFeedback, PlanTier) -> Unit,
    onDeleteFeedback: (String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<FeedbackStatus?>(null) }
    var categoryFilter by remember { mutableStateOf<FeedbackCategory?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("All Status") }
            )
            FeedbackStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st.label) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = categoryFilter == null,
                onClick = { categoryFilter = null },
                label = { Text("All Types") }
            )
            FeedbackCategory.entries.forEach { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = cat },
                    leadingIcon = if (cat == FeedbackCategory.BUG) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    label = {
                        Text(if (cat == FeedbackCategory.BUG) "Problem Reports" else cat.label)
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (feedbackState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading reports & feedback...") }
                is UiState.Error -> item { ErrorBannerCard(feedbackState.message) }
                is UiState.Success -> {
                    val allFeedback = feedbackState.data
                    val openCount = allFeedback.count { it.status == FeedbackStatus.OPEN.name }
                    val openBugCount = allFeedback.count {
                        it.category == FeedbackCategory.BUG.name && it.status == FeedbackStatus.OPEN.name
                    }
                    val resolvedCount = allFeedback.count { it.status == FeedbackStatus.RESOLVED.name }
                    val avgRating = if (allFeedback.isNotEmpty()) {
                        allFeedback.map { it.rating }.average()
                    } else 0.0
                    if (allFeedback.isNotEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Total: ${allFeedback.size} • Open Bugs: $openBugCount • Open: $openCount • Resolved: $resolvedCount • Avg: ${"%.1f".format(avgRating)}★",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    val itemsList = allFeedback.filter { fb ->
                        (statusFilter == null || fb.status == statusFilter?.name) &&
                            (categoryFilter == null || fb.category == categoryFilter?.name)
                    }
                    if (itemsList.isEmpty()) {
                        item {
                            Text(
                                "No reports or feedback items match this filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(itemsList, key = { it.id }) { fb ->
                            val isBugReport = fb.category == FeedbackCategory.BUG.name
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (isBugReport) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.BugReport,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "PROBLEM REPORT",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "${FeedbackCategory.fromRaw(fb.category).label} • ${fb.rating}★",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isBugReport) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteFeedback(fb.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete feedback",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Text(fb.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${fb.userEmail} (${fb.userId})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (fb.category == FeedbackCategory.UPGRADE_REQUEST.name && fb.status != FeedbackStatus.RESOLVED.name) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onApproveUpgrade(fb, PlanTier.PRO) }
                                            ) { Text("Grant Pro") }
                                            Button(
                                                onClick = { onApproveUpgrade(fb, PlanTier.PREMIUM) }
                                            ) { Text("Grant Premium") }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FeedbackStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = fb.status == st.name,
                                                onClick = { onUpdateStatus(fb.id, st) },
                                                label = { Text(st.label) }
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
    }
}

private enum class AdminCouponFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    EXHAUSTED("Exhausted")
}

@Composable
private fun AdminCouponsTab(
    couponsState: UiState<List<CouponCode>>,
    onCreateCoupon: (String, Long, Long) -> Unit,
    onToggleCoupon: (CouponCode) -> Unit,
    onUpdateCoupon: (String, Long, Long, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var couponCode by remember { mutableStateOf("") }
    var diamondReward by remember { mutableStateOf("50") }
    var maxUses by remember { mutableStateOf("100") }
    var statusFilter by remember { mutableStateOf(AdminCouponFilter.ALL) }
    var editingCoupon by remember { mutableStateOf<CouponCode?>(null) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Live3DDiamondIcon(
                            size = 26.dp,
                            primaryColor = AuroraCyan,
                            highlightColor = DiamondGoldBright
                        )
                        Text(
                            "Create Promo Coupon Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Create custom promo codes (e.g., XYZ50 -> 50 ◆) that each user can redeem once in the Coupons Hub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = couponCode,
                        onValueChange = { couponCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                        label = { Text("Coupon Code (A-Z, 0-9)") },
                        placeholder = { Text("e.g., XYZ50") },
                        leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_coupon_code_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = diamondReward,
                            onValueChange = { diamondReward = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Reward (◆)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_coupon_reward_input")
                        )
                        OutlinedTextField(
                            value = maxUses,
                            onValueChange = { maxUses = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Max Uses") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_coupon_max_uses_input")
                        )
                    }
                    Button(
                        onClick = {
                            val reward = diamondReward.toLongOrNull() ?: 50L
                            val limit = maxUses.toLongOrNull() ?: 100L
                            onCreateCoupon(couponCode, reward, limit)
                            couponCode = ""
                        },
                        enabled = couponCode.trim().length >= 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_create_coupon_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Coupon Code")
                    }
                }
            }
        }

        when (couponsState) {
            is UiState.Loading -> item { LoadingThinkingCard("Loading coupons...") }
            is UiState.Error -> item { ErrorBannerCard(couponsState.message) }
            is UiState.Success -> {
                val coupons = couponsState.data
                val activeCount = coupons.count { it.active && it.usedCount < it.maxUses }
                val totalClaims = coupons.sumOf { it.usedCount }
                val totalDiamondsGiven = coupons.sumOf { it.usedCount * it.diamondReward }

                if (coupons.isNotEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Total: ${coupons.size} • Active: $activeCount • Redemptions: $totalClaims • ◆ $totalDiamondsGiven Awarded",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminCouponFilter.entries.forEach { f ->
                                FilterChip(
                                    selected = statusFilter == f,
                                    onClick = { statusFilter = f },
                                    label = { Text(f.label) }
                                )
                            }
                        }
                    }
                }

                val filteredCoupons = coupons.filter { c ->
                    when (statusFilter) {
                        AdminCouponFilter.ALL -> true
                        AdminCouponFilter.ACTIVE -> c.active && c.usedCount < c.maxUses
                        AdminCouponFilter.PAUSED -> !c.active
                        AdminCouponFilter.EXHAUSTED -> c.usedCount >= c.maxUses
                    }
                }

                if (filteredCoupons.isEmpty()) {
                    item {
                        Text(
                            if (coupons.isEmpty()) "No coupon codes created yet." else "No coupons match this filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filteredCoupons, key = { it.code.ifBlank { it.id } }) { coupon ->
                        val codeId = coupon.code.ifBlank { coupon.id }
                        val maxCount = coupon.maxUses.coerceAtLeast(1L)
                        val progress = (coupon.usedCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$codeId • +${coupon.diamondReward} ◆",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Used: ${coupon.usedCount} / ${coupon.maxUses} • ${if (!coupon.active) "Paused" else if (coupon.usedCount >= coupon.maxUses) "Exhausted" else "Active"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(codeId)) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy coupon code")
                                    }
                                    IconButton(onClick = { editingCoupon = coupon }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit coupon")
                                    }
                                    IconButton(onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Nexora AI Promo Code: $codeId")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Redeem promo code $codeId inside Nexora AI Coupons Hub to unlock +${coupon.diamondReward} Free Diamonds!"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Coupon Code"))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share promo code")
                                    }
                                    Switch(checked = coupon.active, onCheckedChange = { onToggleCoupon(coupon) })
                                    IconButton(onClick = { onDeleteCoupon(codeId) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete coupon",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (coupon.active) EmeraldSuccess else AmberWarning
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingCoupon?.let { target ->
        val codeId = target.code.ifBlank { target.id }
        var editReward by remember(codeId) { mutableStateOf(target.diamondReward.toString()) }
        var editMaxUses by remember(codeId) { mutableStateOf(target.maxUses.toString()) }
        var editActive by remember(codeId) { mutableStateOf(target.active) }
        AlertDialog(
            onDismissRequest = { editingCoupon = null },
            title = { Text("Edit Coupon: $codeId") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editReward,
                        onValueChange = { editReward = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Reward (◆)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editMaxUses,
                        onValueChange = { editMaxUses = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max Uses") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Coupon Active", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = editActive, onCheckedChange = { editActive = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val r = editReward.toLongOrNull() ?: target.diamondReward
                        val m = editMaxUses.toLongOrNull() ?: target.maxUses
                        onUpdateCoupon(codeId, r, m, editActive)
                        editingCoupon = null
                    }
                ) { Text("Save Changes") }
            },
            dismissButton = {
                TextButton(onClick = { editingCoupon = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminConfigTab(
    isMasterAdmin: Boolean,
    announcementsState: UiState<List<Announcement>>,
    adminRecordsState: UiState<List<AdminRecord>>,
    planSettings: PlanSettings,
    onCreateAnnouncement: (String, String) -> Unit,
    onToggleAnnouncement: (Announcement) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSavePlanSettings: (
        free: Long,
        pro: Long,
        premium: Long,
        maxMb: Long,
        proPricePkr: Long,
        premiumPricePkr: Long,
        easypaisaNumber: String,
        easypaisaTitle: String,
        jazzcashNumber: String,
        jazzcashTitle: String,
        cardCheckoutUrl: String,
        freeMonthlyDiamonds: Long,
        proPackageDiamonds: Long,
        premiumPackageDiamonds: Long,
        bonus72hDiamonds: Long,
        shareRewardDiamonds: Long
    ) -> Unit,
    onGrantAdmin: (String, String) -> Unit,
    onRevokeAdmin: (String) -> Unit
) {
    var freeLimit by remember(planSettings) { mutableStateOf(planSettings.freeDailyLimit.toString()) }
    var proLimit by remember(planSettings) { mutableStateOf(planSettings.proDailyLimit.toString()) }
    var premiumLimit by remember(planSettings) { mutableStateOf(planSettings.premiumDailyLimit.toString()) }
    var maxMb by remember(planSettings) { mutableStateOf(planSettings.maxFileSizeMb.toString()) }

    var freeMonthlyDiamonds by remember(planSettings) { mutableStateOf(planSettings.freeMonthlyDiamonds.toString()) }
    var proPackageDiamonds by remember(planSettings) { mutableStateOf(planSettings.proPackageDiamonds.toString()) }
    var premiumPackageDiamonds by remember(planSettings) { mutableStateOf(planSettings.premiumPackageDiamonds.toString()) }
    var bonus72hDiamonds by remember(planSettings) { mutableStateOf(planSettings.bonus72hDiamonds.toString()) }
    var shareRewardDiamonds by remember(planSettings) { mutableStateOf(planSettings.shareRewardDiamonds.toString()) }

    var proPricePkr by remember(planSettings) { mutableStateOf(planSettings.proPricePkr.toString()) }
    var premiumPricePkr by remember(planSettings) { mutableStateOf(planSettings.premiumPricePkr.toString()) }
    var easypaisaNumber by remember(planSettings) { mutableStateOf(planSettings.easypaisaNumber.ifBlank { "03703540363" }) }
    var easypaisaTitle by remember(planSettings) { mutableStateOf(planSettings.easypaisaTitle.ifBlank { "Javed Iqbal" }) }
    var jazzcashNumber by remember(planSettings) { mutableStateOf(planSettings.jazzcashNumber.ifBlank { "03703540363" }) }
    var jazzcashTitle by remember(planSettings) { mutableStateOf(planSettings.jazzcashTitle.ifBlank { "Javed Iqbal" }) }
    var cardCheckoutUrl by remember(planSettings) { mutableStateOf(planSettings.cardCheckoutUrl) }

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    var delegateUid by remember { mutableStateOf("") }
    var delegateEmail by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Plan Quotas, Diamond Economy & Admin JazzCash", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Live Economy: Starter ◆ $freeMonthlyDiamonds • 72h Chest ◆ $bonus72hDiamonds • Share ◆ $shareRewardDiamonds • JazzCash: $jazzcashNumber ($jazzcashTitle)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = freeLimit, onValueChange = { freeLimit = it }, label = { Text("Free/day") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = proLimit, onValueChange = { proLimit = it }, label = { Text("Pro/day") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = premiumLimit, onValueChange = { premiumLimit = it }, label = { Text("Prem/day") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = maxMb, onValueChange = { maxMb = it }, label = { Text("Max MB") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = freeMonthlyDiamonds, onValueChange = { freeMonthlyDiamonds = it }, label = { Text("Free ◆") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = proPackageDiamonds, onValueChange = { proPackageDiamonds = it }, label = { Text("Pro ◆") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = premiumPackageDiamonds, onValueChange = { premiumPackageDiamonds = it }, label = { Text("Prem ◆") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bonus72hDiamonds, onValueChange = { bonus72hDiamonds = it }, label = { Text("72h Chest ◆") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = shareRewardDiamonds, onValueChange = { shareRewardDiamonds = it }, label = { Text("Share Reward ◆") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = proPricePkr, onValueChange = { proPricePkr = it }, label = { Text("Pro PKR") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = premiumPricePkr, onValueChange = { premiumPricePkr = it }, label = { Text("Prem PKR") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Text(
                        "Primary JazzCash Account (Shown on User Upgrade Checkout)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(value = jazzcashNumber, onValueChange = { jazzcashNumber = it }, label = { Text("Admin JazzCash Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = jazzcashTitle, onValueChange = { jazzcashTitle = it }, label = { Text("JazzCash Account Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                freeLimit = "50"
                                proLimit = "300"
                                premiumLimit = "1500"
                                maxMb = "20"
                                freeMonthlyDiamonds = NexoraEconomy.DEFAULT_FREE_DIAMONDS.toString()
                                proPackageDiamonds = NexoraEconomy.DEFAULT_PRO_DIAMONDS.toString()
                                premiumPackageDiamonds = NexoraEconomy.DEFAULT_PREMIUM_DIAMONDS.toString()
                                bonus72hDiamonds = NexoraEconomy.DEFAULT_BONUS_72H_DIAMONDS.toString()
                                shareRewardDiamonds = NexoraEconomy.DEFAULT_SHARE_DIAMONDS.toString()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Reset Recommended") }
                        Button(
                            onClick = {
                                onSavePlanSettings(
                                    freeLimit.toLongOrNull() ?: 50L,
                                    proLimit.toLongOrNull() ?: 300L,
                                    premiumLimit.toLongOrNull() ?: 1500L,
                                    maxMb.toLongOrNull() ?: 20L,
                                    proPricePkr.toLongOrNull() ?: 1490L,
                                    premiumPricePkr.toLongOrNull() ?: 3490L,
                                    easypaisaNumber,
                                    easypaisaTitle,
                                    jazzcashNumber,
                                    jazzcashTitle,
                                    cardCheckoutUrl,
                                    freeMonthlyDiamonds.toLongOrNull() ?: NexoraEconomy.DEFAULT_FREE_DIAMONDS,
                                    proPackageDiamonds.toLongOrNull() ?: NexoraEconomy.DEFAULT_PRO_DIAMONDS,
                                    premiumPackageDiamonds.toLongOrNull() ?: NexoraEconomy.DEFAULT_PREMIUM_DIAMONDS,
                                    bonus72hDiamonds.toLongOrNull() ?: NexoraEconomy.DEFAULT_BONUS_72H_DIAMONDS,
                                    shareRewardDiamonds.toLongOrNull() ?: NexoraEconomy.DEFAULT_SHARE_DIAMONDS
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save All Settings") }
                    }
                }
            }
        }

        if (isMasterAdmin) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldSuccess)
                            Text("Admin Access Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Master account (maazwali35@gmail.com) is permanently verified. Grant or revoke delegated admin access by Firebase User UID below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = delegateUid,
                            onValueChange = { delegateUid = it },
                            label = { Text("User UID (from Users tab)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = delegateEmail,
                            onValueChange = { delegateEmail = it },
                            label = { Text("Admin Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onGrantAdmin(delegateUid, delegateEmail)
                                delegateUid = ""
                                delegateEmail = ""
                            },
                            enabled = delegateUid.isNotBlank() && delegateEmail.contains("@"),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Grant Admin Privileges")
                        }

                        val admins = (adminRecordsState as? UiState.Success)?.data ?: emptyList()
                        admins.forEach { rec ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.email, style = MaterialTheme.typography.titleSmall)
                                        Text("UID: ${rec.id}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { onRevokeAdmin(rec.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Revoke admin",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publish Announcement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        onClick = {
                            onCreateAnnouncement(annTitle, annBody)
                            annTitle = ""
                            annBody = ""
                        },
                        enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish") }
                }
            }
        }

        val list = (announcementsState as? UiState.Success)?.data ?: emptyList()
        items(list, key = { it.id }) { ann ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall)
                        Text(ann.body, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = ann.active, onCheckedChange = { onToggleAnnouncement(ann) })
                    IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete announcement")
                    }
                }
            }
        }
    }
}
