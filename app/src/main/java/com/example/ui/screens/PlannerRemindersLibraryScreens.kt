package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.i18n.LocalAppStrings
import com.example.model.LibraryItem
import com.example.model.LibraryItemType
import com.example.model.PlannerTask
import com.example.model.ReminderCategory
import com.example.model.SmartReminder
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.UiState
import com.example.notifications.ReminderScheduler
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.utils.DocumentProcessor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PlannerHubScreen(
    tasksState: UiState<List<PlannerTask>>,
    remindersState: UiState<List<SmartReminder>>,
    todayDateKey: String,
    onAddTask: (String, String, TaskCategory, TaskPriority, String) -> Unit,
    onUpdateTask: (PlannerTask, String, String, TaskCategory, TaskPriority, String) -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddReminder: (String, String, ReminderCategory, Long, (Int) -> Unit) -> Unit,
    onToggleReminder: (SmartReminder, (Int) -> Unit) -> Unit,
    onDeleteReminder: (SmartReminder, (Int) -> Unit) -> Unit,
    initialTab: Int = 0
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.featDailyPlanner, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Rounded.Checklist, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.featSmartReminders, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Rounded.Alarm, contentDescription = null) }
                )
            }
            if (selectedTab == 0) {
                DailyPlannerContent(
                    tasksState = tasksState,
                    todayDateKey = todayDateKey,
                    onAddTask = onAddTask,
                    onUpdateTask = onUpdateTask,
                    onToggleTask = onToggleTask,
                    onDeleteTask = onDeleteTask
                )
            } else {
                SmartRemindersContent(
                    remindersState = remindersState,
                    onAddReminder = onAddReminder,
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder
                )
            }
        }
    }
}

@Composable
fun DailyPlannerContent(
    tasksState: UiState<List<PlannerTask>>,
    todayDateKey: String,
    onAddTask: (String, String, TaskCategory, TaskPriority, String) -> Unit,
    onUpdateTask: (PlannerTask, String, String, TaskCategory, TaskPriority, String) -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showWeekly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val weekEndKey = remember(todayDateKey) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 7)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addTask)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                Hologram3DHeaderBanner(
                    badge = "SMART DAILY PLANNER",
                    title = strings.featDailyPlanner,
                    subtitle = "Keep your daily and weekly tasks neat and easy to track.",
                    accentColor = AuroraCyan,
                    steps = listOf("Tap + to add task", "Filter Today or Week", "Tick box when done"),
                    orbSize = 56.dp
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !showWeekly,
                        onClick = { showWeekly = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.dailyView) }
                    SegmentedButton(
                        selected = showWeekly,
                        onClick = { showWeekly = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.weeklyView) }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            when (tasksState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading tasks...") }
                is UiState.Error -> item { ErrorBannerCard(message = tasksState.message) }
                is UiState.Success -> {
                    val filtered = tasksState.data.filter { task ->
                        val dateOk = if (!showWeekly) {
                            task.dueDate == todayDateKey || task.dueDate.isBlank()
                        } else {
                            task.dueDate >= todayDateKey && task.dueDate <= weekEndKey
                        }
                        val catOk = selectedCategory == null || task.category == selectedCategory?.name
                        dateOk && catOk
                    }
                    val completedCount = filtered.count { it.completed }
                    val progress = if (filtered.isEmpty()) 0f else completedCount.toFloat() / filtered.size

                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Progress: $completedCount of ${filtered.size} completed",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Checklist,
                                title = strings.featDailyPlanner,
                                subtitle = strings.emptyTasks,
                                actionLabel = strings.addTask,
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { task ->
                            val priority = TaskPriority.fromRaw(task.priority)
                            val priorityColor = when (priority) {
                                TaskPriority.HIGH -> RoseError
                                TaskPriority.MEDIUM -> AmberWarning
                                TaskPriority.LOW -> EmeraldSuccess
                            }
                            Futuristic3DTiltCard(
                                accentColor = priorityColor,
                                cornerRadius = 18.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = task.completed,
                                        onCheckedChange = { onToggleTask(task) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                            maxLines = 2
                                        )
                                        if (task.notes.isNotBlank()) {
                                            Text(
                                                text = task.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                        Text(
                                            text = "${TaskCategory.fromRaw(task.category).label} • ${priority.label} • ${task.dueDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = priorityColor
                                        )
                                    }
                                    IconButton(onClick = { editingTask = task }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                                    }
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task")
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

    if (showCreateDialog || editingTask != null) {
        TaskEditorDialog(
            initialTask = editingTask,
            defaultDate = todayDateKey,
            onDismiss = { showCreateDialog = false; editingTask = null },
            onSave = { title, notes, cat, prio, date ->
                val target = editingTask
                if (target == null) {
                    onAddTask(title, notes, cat, prio, date)
                } else {
                    onUpdateTask(target, title, notes, cat, prio, date)
                }
                showCreateDialog = false
                editingTask = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initialTask: PlannerTask?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskCategory, TaskPriority, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var category by remember { mutableStateOf(TaskCategory.fromRaw(initialTask?.category)) }
    var priority by remember { mutableStateOf(TaskPriority.fromRaw(initialTask?.priority)) }
    var dueDate by remember { mutableStateOf(initialTask?.dueDate?.ifBlank { defaultDate } ?: defaultDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "New Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaskCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes, category, priority, dueDate) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartRemindersContent(
    remindersState: UiState<List<SmartReminder>>,
    onAddReminder: (String, String, ReminderCategory, Long, (Int) -> Unit) -> Unit,
    onToggleReminder: (SmartReminder, (Int) -> Unit) -> Unit,
    onDeleteReminder: (SmartReminder, (Int) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        showAddDialog = true
    }

    fun requestOrOpenReminderDialog() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        showAddDialog = true
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { requestOrOpenReminderDialog() },
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addReminder)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "SMART TIME ALERTS",
                        title = strings.featSmartReminders,
                        subtitle = "Set quick alerts for bills, calls, medicines, or study times.",
                        accentColor = AuroraJade,
                        steps = listOf("Tap + to add alert", "Pick how soon", "Get notified on time"),
                        orbSize = 56.dp
                    )
                }

            when (remindersState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading reminders...") }
                is UiState.Error -> item { ErrorBannerCard(message = remindersState.message) }
                is UiState.Success -> {
                    val reminders = remindersState.data
                    if (reminders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Alarm,
                                title = strings.featSmartReminders,
                                subtitle = strings.emptyReminders,
                                actionLabel = strings.addReminder,
                                onAction = { requestOrOpenReminderDialog() }
                            )
                        }
                    } else {
                        val formatter = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
                        items(reminders, key = { it.id }) { item ->
                            Futuristic3DTiltCard(
                                accentColor = if (item.completed) EmeraldSuccess else AuroraJade,
                                cornerRadius = 18.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.completed,
                                        onCheckedChange = {
                                            onToggleReminder(item) { notifId ->
                                                ReminderScheduler.cancelReminder(context, notifId)
                                            }
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (item.completed) TextDecoration.LineThrough else null
                                        )
                                        if (item.notes.isNotBlank()) {
                                            Text(
                                                text = item.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${ReminderCategory.fromRaw(item.category).label} • ${formatter.format(Date(item.triggerAtMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(onClick = {
                                        onDeleteReminder(item) { notifId ->
                                            ReminderScheduler.cancelReminder(context, notifId)
                                        }
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder")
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

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(ReminderCategory.PERSONAL) }
        var delayMinutes by remember { mutableIntStateOf(60) }
        val presets = listOf(15 to "15 min", 60 to "1 hr", 180 to "3 hrs", 1440 to "Tomorrow")

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addReminder) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reminder Title") },
                        placeholder = { Text("e.g., Pay electricity bill") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReminderCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                        }
                    }
                    Text("Remind me in:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { (mins, label) ->
                            FilterChip(
                                selected = delayMinutes == mins,
                                onClick = { delayMinutes = mins },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
                        onAddReminder(title, notes, category, triggerAt) { notifId ->
                            ReminderScheduler.scheduleReminder(
                                context = context,
                                notificationId = notifId,
                                title = title.trim(),
                                notes = notes.trim(),
                                category = category.label,
                                triggerAtMillis = triggerAt
                            )
                        }
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Schedule") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PersonalLibraryScreen(
    libraryState: UiState<List<LibraryItem>>,
    onBack: () -> Unit,
    onToggleBookmark: (LibraryItem) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<LibraryItemType?>(null) }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    var activeItem by remember { mutableStateOf<LibraryItem?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val item = activeItem
        if (uri != null && item != null) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write("${item.title}\n\n${item.content}".toByteArray(Charsets.UTF_8))
            }
        }
    }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SamajhSubTopBar(
                    title = strings.featSavedHistory,
                    subtitle = "Private encrypted cloud library",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            item {
                Hologram3DHeaderBanner(
                    badge = "PRIVATE SAVED VAULT",
                    title = strings.featSavedHistory,
                    subtitle = "All your saved AI answers, study notes & reports in one safe place.",
                    accentColor = EmeraldSuccess,
                    steps = listOf("Search or filter", "Tap any card to read", "Share or export"),
                    orbSize = 60.dp
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = bookmarkedOnly,
                        onClick = { bookmarkedOnly = !bookmarkedOnly },
                        label = { Text("Bookmarked") }
                    )
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("All") }
                    )
                    LibraryItemType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
            }

            when (libraryState) {
                is UiState.Loading -> item { LoadingThinkingCard("Loading library...") }
                is UiState.Error -> item { ErrorBannerCard(message = libraryState.message) }
                is UiState.Success -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = libraryState.data.filter { item ->
                        val typeOk = selectedType == null || item.itemType == selectedType?.name
                        val bmOk = !bookmarkedOnly || item.bookmarked
                        val searchOk = q.isEmpty() ||
                            item.title.lowercase().contains(q) ||
                            item.content.lowercase().contains(q)
                        typeOk && bmOk && searchOk
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Bookmarks,
                                title = strings.featSavedHistory,
                                subtitle = strings.emptyLibrary
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            Futuristic3DTiltCard(
                                accentColor = AuroraCyan,
                                cornerRadius = 18.dp,
                                onClick = { activeItem = item },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = LibraryItemType.fromRaw(item.itemType).label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onToggleBookmark(item) }) {
                                        Icon(
                                            imageVector = if (item.bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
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

    activeItem?.let { item ->
        AlertDialog(
            onDismissRequest = { activeItem = null },
            title = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    item {
                        Text(item.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { DocumentProcessor.shareText(context, item.title, item.content) }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                    Button(onClick = { exportLauncher.launch("${item.title.take(24).replace(" ", "_")}.txt") }) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeItem = null }) { Text("Close") }
            }
        )
    }
}
