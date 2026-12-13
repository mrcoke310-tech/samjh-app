package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.LocalPrefsState
import com.example.data.SamajhAiRepository
import com.example.data.SamajhFirestoreRepository
import com.example.data.UserPreferencesStore
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.model.AiLanguage
import com.example.model.LibraryItemType
import com.example.model.UiLanguage
import com.example.model.UiState
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.AboutPrivacyScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AppRoutes
import com.example.ui.screens.AuthOnboardingScreen
import com.example.ui.screens.CodeCopilotScreen
import com.example.ui.screens.CouponsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FuturisticLabScreen
import com.example.ui.screens.GstCalculatorScreen
import com.example.ui.screens.MediaToolMode
import com.example.ui.screens.MultimodalMediaAnalyzerScreen
import com.example.ui.screens.PersonalLibraryScreen
import com.example.ui.screens.PlannerHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizArenaScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TranslatorScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WritingStudioScreen
import com.example.ui.components.ReportProblemDialog
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.SamajhAITheme
import com.example.ui.theme.ThemePreference
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.viewmodel.SamajhMainViewModel
import com.example.viewmodel.SamajhToolsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }
    val localPrefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = LocalPrefsState())

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            val cm = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val activeStrings = AppStrings.forLanguage(localPrefs.uiLanguage)
    val layoutDir = if (localPrefs.uiLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppStrings provides activeStrings,
        LocalLayoutDirection provides layoutDir
    ) {
        SamajhAITheme(
            themePreference = localPrefs.themePreference,
            isUrdu = localPrefs.uiLanguage == UiLanguage.URDU
        ) {
            val user = currentUser
            if (user == null) {
                AuthOnboardingScreen(
                    selectedLanguage = localPrefs.uiLanguage,
                    onSelectLanguage = { lang ->
                        scope.launch { prefsStore.setUiLanguage(lang) }
                    },
                    onAuthSuccess = {}
                )
            } else {
                val uid = user.uid
                key(uid) {
                    SamajhAuthenticatedShell(
                        currentUserId = uid,
                        prefsStore = prefsStore,
                        localPrefs = localPrefs
                    )
                }
            }
        }
    }
}

@Composable
private fun SamajhAuthenticatedShell(
    currentUserId: String,
    prefsStore: UserPreferencesStore,
    localPrefs: LocalPrefsState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: SamajhMainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SamajhMainViewModel(
                    firestoreRepo = SamajhFirestoreRepository(db),
                    aiRepo = SamajhAiRepository(),
                    prefsStore = prefsStore,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val toolsViewModel: SamajhToolsViewModel = viewModel(
        key = "tools_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SamajhToolsViewModel(
                    firestoreRepo = SamajhFirestoreRepository(db),
                    aiRepo = SamajhAiRepository()
                )
            }
        }
    )

    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val planSettings by mainViewModel.planSettings.collectAsStateWithLifecycle()
    val announcements by mainViewModel.announcements.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val isMasterAdmin by mainViewModel.isMasterAdmin.collectAsStateWithLifecycle()
    val tasksState by mainViewModel.tasksState.collectAsStateWithLifecycle()
    val remindersState by mainViewModel.remindersState.collectAsStateWithLifecycle()
    val libraryState by mainViewModel.libraryState.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by mainViewModel.activeMessagesState.collectAsStateWithLifecycle()
    val chatState by mainViewModel.chatState.collectAsStateWithLifecycle()
    val usageRecords by mainViewModel.usageRecords.collectAsStateWithLifecycle()

    val adminUsersState by mainViewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminFeedbackState by mainViewModel.adminFeedbackState.collectAsStateWithLifecycle()
    val adminAnnouncementsState by mainViewModel.adminAnnouncementsState.collectAsStateWithLifecycle()
    val adminRecordsState by mainViewModel.adminRecordsState.collectAsStateWithLifecycle()
    val adminUpgradeRequestsState by mainViewModel.adminUpgradeRequestsState.collectAsStateWithLifecycle()
    val adminCouponsState by mainViewModel.adminCouponsState.collectAsStateWithLifecycle()
    val myUpgradeRequests by mainViewModel.myUpgradeRequestsState.collectAsStateWithLifecycle()
    val myCouponRedemptions by mainViewModel.myCouponRedemptionsState.collectAsStateWithLifecycle()
    val couponUiState by mainViewModel.couponUiState.collectAsStateWithLifecycle()
    val dailyBriefingState by toolsViewModel.dailyBriefingState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val effectiveUiLang = profile?.let { UiLanguage.fromRaw(it.uiLanguage) } ?: localPrefs.uiLanguage
    val effectiveAiLang = profile?.let { AiLanguage.fromRaw(it.aiLanguage) } ?: localPrefs.aiLanguage
    val effectiveTheme = profile?.let { p ->
        ThemePreference.entries.firstOrNull { it.name == p.themeMode } ?: localPrefs.themePreference
    } ?: localPrefs.themePreference

    LaunchedEffect(profile?.last72hBonusAtMillis, planSettings.bonus72hDiamonds) {
        val lastClaim = profile?.last72hBonusAtMillis ?: 0L
        if (lastClaim > 0L) {
            ReminderScheduler.schedule72hDiamondReminder(
                context = context,
                lastClaimMillis = lastClaim,
                bonusAmount = planSettings.bonus72hDiamonds
            )
        }
    }

    LaunchedEffect(profile?.uiLanguage, profile?.aiLanguage, profile?.themeMode) {
        if (profile != null) {
            prefsStore.setUiLanguage(UiLanguage.fromRaw(profile.uiLanguage))
            prefsStore.setAiLanguage(AiLanguage.fromRaw(profile.aiLanguage))
            ThemePreference.entries.firstOrNull { it.name == profile.themeMode }?.let {
                prefsStore.setThemePreference(it)
            }
        }
    }

    val strings = AppStrings.forLanguage(effectiveUiLang)
    val layoutDir = if (effectiveUiLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val todayDateKey = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        mainViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var reportProblemDiagnostic by remember { mutableStateOf<String?>(null) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topLevelItems = listOf(
        TopNavItem(AppRoutes.HOME, strings.navHome, Icons.Rounded.Dashboard, "nav_home"),
        TopNavItem(AppRoutes.CHAT, strings.navChat, Icons.Rounded.AutoAwesome, "nav_chat"),
        TopNavItem(AppRoutes.STUDIO_HUB, strings.navTools, Icons.Rounded.Explore, "nav_studio"),
        TopNavItem(AppRoutes.COUPONS, strings.navCoupons, Icons.Rounded.ConfirmationNumber, "nav_coupons"),
        TopNavItem(AppRoutes.GST_CALCULATOR, strings.navGst, Icons.Rounded.Calculate, "nav_gst"),
        TopNavItem(AppRoutes.PLANNER_HUB, strings.navPlan, Icons.Rounded.Checklist, "nav_plan"),
        TopNavItem(AppRoutes.PROFILE, strings.navProfile, Icons.Rounded.Person, "nav_profile")
    )
    val showBottomChrome = currentRoute in topLevelItems.map { it.route }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDir
    ) {
        SamajhAITheme(
            themePreference = effectiveTheme,
            isUrdu = effectiveUiLang == UiLanguage.URDU
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp
                val isCompactNav = maxWidth < 340.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showBottomChrome && !useNavRail) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                tonalElevation = 6.dp
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        AuroraCyan.copy(alpha = 0.8f),
                                                        AuroraJade.copy(alpha = 0.8f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                    )
                                    val rowModifier = if (isCompactNav) {
                                        Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp, vertical = 4.dp)
                                    }
                                    Row(
                                        modifier = rowModifier,
                                        horizontalArrangement = if (isCompactNav) Arrangement.spacedBy(2.dp) else Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        topLevelItems.forEach { item ->
                                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == item.route } == true
                                            val tintColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            val itemModifier = (if (isCompactNav) Modifier.width(56.dp) else Modifier.weight(1f))
                                                .defaultMinSize(minHeight = 52.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { navigateTop(item.route) }
                                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                                .testTag(item.tag)

                                            Column(
                                                modifier = itemModifier,
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            if (selected) AuroraCyan.copy(alpha = 0.16f) else Color.Transparent
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = item.icon,
                                                        contentDescription = item.label,
                                                        tint = tintColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Text(
                                                    text = item.label,
                                                    color = tintColor,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showBottomChrome && useNavRail) {
                            NavigationRail {
                                topLevelItems.forEach { item ->
                                    val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == item.route } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTop(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.5.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                AuroraCyan.copy(alpha = 0.65f),
                                                AuroraJade.copy(alpha = 0.65f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.HOME
                            ) {
                                composable(AppRoutes.HOME) {
                                    val taskList = (tasksState as? UiState.Success)?.data ?: emptyList()
                                    val reminderList = (remindersState as? UiState.Success)?.data ?: emptyList()
                                    DashboardScreen(
                                        profile = profile,
                                        planSettings = planSettings,
                                        announcements = announcements,
                                        tasks = taskList,
                                        reminders = reminderList,
                                        myUpgradeRequests = myUpgradeRequests,
                                        dismissedDecisionKey = localPrefs.dismissedDecisionKey,
                                        dailyBriefingState = dailyBriefingState,
                                        isAdmin = isAdmin,
                                        uiLanguage = effectiveUiLang,
                                        todayDateKey = todayDateKey,
                                        onSelectLanguage = mainViewModel::updateUiLanguage,
                                        onDismissDecisionBanner = { key ->
                                            scope.launch { prefsStore.setDismissedDecisionKey(key) }
                                        },
                                        onGenerateDailyBriefing = {
                                            toolsViewModel.generateDailyBriefing(
                                                pendingTasks = taskList.filter { !it.completed }.map { "${it.title} (${it.priority})" },
                                                upcomingReminders = reminderList.filter { !it.completed }.map { it.title },
                                                aiLanguage = effectiveAiLang
                                            )
                                        },
                                        onQuickChatPrompt = { prompt ->
                                            mainViewModel.startNewConversation()
                                            navigateTop(AppRoutes.CHAT)
                                            mainViewModel.sendChatMessage(prompt, effectiveAiLang, emptyList())
                                        },
                                        onOpenReportProblem = { diag ->
                                            reportProblemDiagnostic = diag
                                        },
                                        onNavigate = { route ->
                                            if (route in topLevelItems.map { it.route }) navigateTop(route)
                                            else navController.navigate(route)
                                        }
                                    )
                                }

                                composable(AppRoutes.COUPONS) {
                                    CouponsScreen(
                                        profile = profile,
                                        planSettings = planSettings,
                                        redemptions = myCouponRedemptions,
                                        couponUiState = couponUiState,
                                        onRedeemCoupon = mainViewModel::redeemCouponCode,
                                        onClearBanner = mainViewModel::clearCouponBanner,
                                        onClaim72hBonus = {
                                            mainViewModel.claim72hFreeBonus { claimedAt ->
                                                ReminderScheduler.schedule72hDiamondReminder(
                                                    context = context,
                                                    lastClaimMillis = claimedAt,
                                                    bonusAmount = planSettings.bonus72hDiamonds
                                                )
                                            }
                                        },
                                        onOpenSettingsShare = { navigateTop(AppRoutes.PROFILE) },
                                        onOpenUpgrade = { navController.navigate(AppRoutes.SUBSCRIPTION) }
                                    )
                                }

                                composable(AppRoutes.GST_CALCULATOR) {
                                    GstCalculatorScreen(
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        },
                                        onNotify = mainViewModel::notifyUser
                                    )
                                }

                                composable(AppRoutes.FUTURISTIC_LAB) {
                                    FuturisticLabScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        maxFileSizeMb = planSettings.maxFileSizeMb.toInt(),
                                        todayDateKey = todayDateKey,
                                        onNavigateToSubscription = { navController.navigate(AppRoutes.SUBSCRIPTION) },
                                        onNavigateToPlanner = { navigateTop(AppRoutes.PLANNER_HUB) },
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.QUIZ_ARENA) {
                                    QuizArenaScreen(
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.CODE_COPILOT) {
                                    CodeCopilotScreen(
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.CHAT) {
                                    val msgs = (messagesState as? UiState.Success)?.data ?: emptyList()
                                    AiChatScreen(
                                        chatState = chatState,
                                        messagesState = messagesState,
                                        conversationsState = conversationsState,
                                        selectedAiLanguage = effectiveAiLang,
                                        onSelectAiLanguage = mainViewModel::updateAiLanguage,
                                        onSendMessage = { text ->
                                            mainViewModel.sendChatMessage(text, effectiveAiLang, msgs)
                                        },
                                        onRegenerate = { list ->
                                            mainViewModel.regenerateLastReply(effectiveAiLang, list)
                                        },
                                        onNewChat = mainViewModel::startNewConversation,
                                        onSelectConversation = mainViewModel::selectConversation,
                                        onDeleteConversation = mainViewModel::deleteConversation,
                                        onReportProblem = { diag ->
                                            reportProblemDiagnostic = diag
                                        },
                                        onSaveMessageToLibrary = { reply ->
                                            mainViewModel.saveToLibrary(
                                                itemType = LibraryItemType.CHAT,
                                                title = reply.take(48),
                                                summary = reply.take(180),
                                                content = reply,
                                                language = effectiveAiLang.name
                                            )
                                        }
                                    )
                                }

                                composable(AppRoutes.STUDIO_HUB) {
                                    StudioHubScreen(onNavigate = { navController.navigate(it) })
                                }

                                composable(AppRoutes.PLANNER_HUB) {
                                    PlannerHubScreen(
                                        tasksState = tasksState,
                                        remindersState = remindersState,
                                        todayDateKey = todayDateKey,
                                        onAddTask = mainViewModel::addTask,
                                        onUpdateTask = mainViewModel::updateTask,
                                        onToggleTask = mainViewModel::toggleTaskCompleted,
                                        onDeleteTask = mainViewModel::deleteTask,
                                        onAddReminder = mainViewModel::addReminder,
                                        onToggleReminder = mainViewModel::toggleReminderCompleted,
                                        onDeleteReminder = mainViewModel::deleteReminder,
                                        initialTab = 0
                                    )
                                }

                                composable(AppRoutes.DAILY_PLANNER) {
                                    PlannerHubScreen(
                                        tasksState = tasksState,
                                        remindersState = remindersState,
                                        todayDateKey = todayDateKey,
                                        onAddTask = mainViewModel::addTask,
                                        onUpdateTask = mainViewModel::updateTask,
                                        onToggleTask = mainViewModel::toggleTaskCompleted,
                                        onDeleteTask = mainViewModel::deleteTask,
                                        onAddReminder = mainViewModel::addReminder,
                                        onToggleReminder = mainViewModel::toggleReminderCompleted,
                                        onDeleteReminder = mainViewModel::deleteReminder,
                                        initialTab = 0
                                    )
                                }

                                composable(AppRoutes.SMART_REMINDERS) {
                                    PlannerHubScreen(
                                        tasksState = tasksState,
                                        remindersState = remindersState,
                                        todayDateKey = todayDateKey,
                                        onAddTask = mainViewModel::addTask,
                                        onUpdateTask = mainViewModel::updateTask,
                                        onToggleTask = mainViewModel::toggleTaskCompleted,
                                        onDeleteTask = mainViewModel::deleteTask,
                                        onAddReminder = mainViewModel::addReminder,
                                        onToggleReminder = mainViewModel::toggleReminderCompleted,
                                        onDeleteReminder = mainViewModel::deleteReminder,
                                        initialTab = 1
                                    )
                                }

                                composable(AppRoutes.DOCUMENT_ANALYZER) {
                                    MultimodalMediaAnalyzerScreen(
                                        mode = MediaToolMode.DOCUMENT,
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        maxFileSizeMb = planSettings.maxFileSizeMb.toInt(),
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.PDF_TOOLS) {
                                    MultimodalMediaAnalyzerScreen(
                                        mode = MediaToolMode.PDF,
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        maxFileSizeMb = planSettings.maxFileSizeMb.toInt(),
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.IMAGE_ANALYZER) {
                                    MultimodalMediaAnalyzerScreen(
                                        mode = MediaToolMode.IMAGE,
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        maxFileSizeMb = planSettings.maxFileSizeMb.toInt(),
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.WRITING_STUDIO) {
                                    WritingStudioScreen(
                                        toolsViewModel = toolsViewModel,
                                        defaultAiLanguage = effectiveAiLang,
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.TRANSLATOR) {
                                    TranslatorScreen(
                                        toolsViewModel = toolsViewModel,
                                        onBack = { navController.popBackStack() },
                                        onSaveToLibrary = { type, title, body ->
                                            mainViewModel.saveToLibrary(type, title, body.take(180), body, effectiveAiLang.name)
                                        }
                                    )
                                }

                                composable(AppRoutes.VOICE_ASSISTANT) {
                                    VoiceAssistantScreen(
                                        toolsViewModel = toolsViewModel,
                                        aiLanguage = effectiveAiLang,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(AppRoutes.LIBRARY) {
                                    PersonalLibraryScreen(
                                        libraryState = libraryState,
                                        onBack = { navController.popBackStack() },
                                        onToggleBookmark = mainViewModel::toggleLibraryBookmark,
                                        onDeleteItem = mainViewModel::deleteLibraryItem
                                    )
                                }

                                composable(AppRoutes.PROFILE) {
                                    ProfileScreen(
                                        profile = profile,
                                        planSettings = planSettings,
                                        usageRecords = usageRecords,
                                        isAdmin = isAdmin,
                                        uiLanguage = effectiveUiLang,
                                        aiLanguage = effectiveAiLang,
                                        themePreference = effectiveTheme,
                                        todayDateKey = todayDateKey,
                                        onUpdateDisplayName = mainViewModel::updateDisplayName,
                                        onSelectUiLanguage = mainViewModel::updateUiLanguage,
                                        onSelectAiLanguage = mainViewModel::updateAiLanguage,
                                        onSelectTheme = mainViewModel::updateThemePreference,
                                        onSubmitFeedback = mainViewModel::submitFeedback,
                                        onOpenReportProblem = { diag ->
                                            reportProblemDiagnostic = diag
                                        },
                                        onRedeemCoupon = mainViewModel::redeemCouponCode,
                                        onClaimShareReward = mainViewModel::claimAppShareReward,
                                        onNavigate = { navController.navigate(it) },
                                        onSignOut = {
                                            signOut(credentialManager = credentialManager, scope = scope)
                                        },
                                        onDeleteAccount = {
                                            mainViewModel.deleteAccount(
                                                onDeleted = {
                                                    signOut(credentialManager = credentialManager, scope = scope)
                                                },
                                                onRequiresRecentLogin = { msg ->
                                                    mainViewModel.notifyUser(msg)
                                                }
                                            )
                                        }
                                    )
                                }

                                composable(AppRoutes.SUBSCRIPTION) {
                                    SubscriptionScreen(
                                        profile = profile,
                                        planSettings = planSettings,
                                        myRequests = myUpgradeRequests,
                                        todayDateKey = todayDateKey,
                                        onSubmitPaymentRequest = mainViewModel::submitUpgradeRequest,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(AppRoutes.ABOUT_PRIVACY) {
                                    AboutPrivacyScreen(
                                        onBack = { navController.popBackStack() },
                                        onOpenReportProblem = { diag ->
                                            reportProblemDiagnostic = diag
                                        }
                                    )
                                }

                                composable(AppRoutes.ADMIN) {
                                    AdminDashboardScreen(
                                        isAdmin = isAdmin,
                                        isMasterAdmin = isMasterAdmin,
                                        currentUserId = currentUserId,
                                        todayDateKey = todayDateKey,
                                        usersState = adminUsersState,
                                        feedbackState = adminFeedbackState,
                                        announcementsState = adminAnnouncementsState,
                                        adminRecordsState = adminRecordsState,
                                        upgradeRequestsState = adminUpgradeRequestsState,
                                        couponsState = adminCouponsState,
                                        planSettings = planSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateUserPlan = mainViewModel::adminUpdateUserPlan,
                                        onResetUserQuota = mainViewModel::adminResetUserQuota,
                                        onAdjustUserDiamonds = mainViewModel::adminAdjustUserDiamonds,
                                        onSetUserDiamonds = mainViewModel::adminSetUserDiamonds,
                                        onDeleteUser = mainViewModel::adminDeleteUser,
                                        onUpdateFeedbackStatus = mainViewModel::adminUpdateFeedbackStatus,
                                        onApproveUpgrade = mainViewModel::adminApproveUpgrade,
                                        onDeleteFeedback = mainViewModel::adminDeleteFeedback,
                                        onReviewPaymentRequest = mainViewModel::adminReviewUpgradeRequest,
                                        onDeletePaymentRequest = mainViewModel::adminDeleteUpgradeRequest,
                                        onCreateAnnouncement = mainViewModel::adminCreateAnnouncement,
                                        onToggleAnnouncement = mainViewModel::adminToggleAnnouncement,
                                        onDeleteAnnouncement = mainViewModel::adminDeleteAnnouncement,
                                        onCreateCoupon = mainViewModel::adminCreateCoupon,
                                        onToggleCoupon = mainViewModel::adminToggleCoupon,
                                        onUpdateCoupon = mainViewModel::adminUpdateCoupon,
                                        onDeleteCoupon = mainViewModel::adminDeleteCoupon,
                                        onSavePlanSettings = mainViewModel::adminUpdatePlanSettings,
                                        onGrantAdmin = mainViewModel::adminGrantAdmin,
                                        onRevokeAdmin = mainViewModel::adminRevokeAdmin
                                    )
                                }
                            }
                        }
                    }
                }

                reportProblemDiagnostic?.let { diag ->
                    ReportProblemDialog(
                        initialDiagnostic = diag,
                        onSubmit = { area, priorityLabel, description, diagnosticDetails, severityRating ->
                            mainViewModel.submitProblemReport(
                                area = area,
                                priorityLabel = priorityLabel,
                                description = description,
                                diagnosticDetails = diagnosticDetails,
                                severityRating = severityRating
                            )
                            reportProblemDiagnostic = null
                        },
                        onDismiss = { reportProblemDiagnostic = null }
                    )
                }
            }
        }
    }
}
