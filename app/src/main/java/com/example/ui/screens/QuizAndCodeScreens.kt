package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalAppStrings
import com.example.model.AiLanguage
import com.example.model.LibraryItemType
import com.example.model.UiState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.FuturisticHudBadge
import com.example.ui.components.Live3DNeuralOrb
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseError
import com.example.viewmodel.SamajhToolsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizArenaScreen(
    toolsViewModel: SamajhToolsViewModel,
    aiLanguage: AiLanguage,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val quizState by toolsViewModel.quizState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsViewModel.resetQuiz() }

    val difficulties = listOf("Beginner", "Intermediate", "Advanced")
    val counts = listOf(3, 5, 8)
    val quickTopics = listOf("World History", "Android Kotlin", "Islamic History", "MDCAT Biology", "English Grammar")

    var topicInput by remember { mutableStateOf("") }
    var selectedDifficulty by remember { mutableStateOf("Intermediate") }
    var selectedCount by remember { mutableIntStateOf(5) }
    val selectedAnswers = remember(quizState) { mutableStateMapOf<Int, Int>() }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featQuizArena,
                subtitle = strings.featQuizArenaSub,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LiveCyberHorizonBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Futuristic3DTiltCard(accentColor = CyanAccent) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Live3DNeuralOrb(
                                orbSize = 72.dp,
                                isActivePulse = quizState is UiState.Loading,
                                interactive = true
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FuturisticHudBadge(
                                    text = "LIVE QUIZ ENGINE",
                                    icon = Icons.Rounded.Quiz,
                                    accentColor = CyanAccent
                                )
                                Text(
                                    text = "Practice Any Subject Instantly",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "AI generates interactive MCQs with instant grading & explanations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Futuristic3DTiltCard(accentColor = DeepPurple) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = { Text("Quiz Topic or Exam Subject") },
                                placeholder = { Text("e.g., CSS Pakistan Affairs, Physics Laws, Python OOP...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_topic_input")
                            )

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickTopics.forEach { topic ->
                                    FilterChip(
                                        selected = topicInput == topic,
                                        onClick = { topicInput = topic },
                                        label = { Text(topic) }
                                    )
                                }
                            }

                            Text("Difficulty", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                difficulties.forEach { diff ->
                                    FilterChip(
                                        selected = selectedDifficulty == diff,
                                        onClick = { selectedDifficulty = diff },
                                        label = { Text(diff) }
                                    )
                                }
                            }

                            Text("Questions", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                counts.forEach { cnt ->
                                    FilterChip(
                                        selected = selectedCount == cnt,
                                        onClick = { selectedCount = cnt },
                                        label = { Text("$cnt MCQs") }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    toolsViewModel.generateQuiz(
                                        topic = topicInput,
                                        difficulty = selectedDifficulty,
                                        questionCount = selectedCount,
                                        aiLanguage = aiLanguage
                                    )
                                },
                                enabled = topicInput.isNotBlank() && quizState !is UiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("generate_quiz_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Launch Interactive Quiz")
                            }
                        }
                    }
                }

                when (val state = quizState) {
                    is UiState.Loading -> {
                        item { LoadingThinkingCard("Constructing your interactive quiz deck...") }
                    }
                    is UiState.Error -> {
                        item {
                            ErrorBannerCard(
                                message = state.message,
                                onRetry = {
                                    toolsViewModel.generateQuiz(topicInput, selectedDifficulty, selectedCount, aiLanguage)
                                }
                            )
                        }
                    }
                    is UiState.Success -> {
                        val deck = state.data
                        val total = deck.questions.size
                        val answeredCount = selectedAnswers.size
                        val correctCount = deck.questions.indices.count { idx ->
                            selectedAnswers[idx] == deck.questions[idx].correctIndex
                        }
                        val scoreProgress = if (total > 0) answeredCount.toFloat() / total.toFloat() else 0f

                        item {
                            Futuristic3DTiltCard(accentColor = ElectricBlue) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = deck.quizTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Score: $correctCount / $total",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyanAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { scoreProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape),
                                        color = EmeraldSuccess,
                                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }

                        itemsIndexed(deck.questions) { qIndex, q ->
                            val picked = selectedAnswers[qIndex]
                            Futuristic3DTiltCard(accentColor = if (picked != null) ElectricBlue else CyanAccent) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Q${qIndex + 1}. ${q.question}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    q.options.forEachIndexed { optIdx, optionText ->
                                        val isPicked = picked == optIdx
                                        val isCorrectOption = optIdx == q.correctIndex
                                        val revealed = picked != null
                                        val bgColor = when {
                                            revealed && isCorrectOption -> EmeraldSuccess.copy(alpha = 0.16f)
                                            revealed && isPicked && !isCorrectOption -> RoseError.copy(alpha = 0.16f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        }
                                        val borderColor = when {
                                            revealed && isCorrectOption -> EmeraldSuccess
                                            revealed && isPicked && !isCorrectOption -> RoseError
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !revealed) {
                                                    selectedAnswers[qIndex] = optIdx
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            color = bgColor,
                                            border = BorderStroke(1.dp, borderColor)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "${'A' + optIdx}.",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = optionText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (revealed && isCorrectOption) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                                } else if (revealed && isPicked) {
                                                    Icon(Icons.Rounded.Cancel, contentDescription = "Wrong", tint = RoseError, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    if (picked != null && q.explanation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Explanation: ${q.explanation}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val exportText = buildString {
                                            appendLine("Nexora AI Quiz Deck: ${deck.quizTitle}")
                                            appendLine("Score: $correctCount / $total")
                                            appendLine()
                                            deck.questions.forEachIndexed { idx, q ->
                                                appendLine("${idx + 1}. ${q.question}")
                                                q.options.forEachIndexed { oi, opt ->
                                                    val marker = if (oi == q.correctIndex) " ✓" else ""
                                                    appendLine("   ${'A' + oi}) $opt$marker")
                                                }
                                                if (q.explanation.isNotBlank()) {
                                                    appendLine("   Explanation: ${q.explanation}")
                                                }
                                                appendLine()
                                            }
                                        }
                                        onSaveToLibrary(LibraryItemType.WRITING, "Quiz: ${deck.quizTitle}", exportText)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Deck")
                                }
                                OutlinedButton(
                                    onClick = {
                                        toolsViewModel.generateQuiz(topicInput, selectedDifficulty, selectedCount, aiLanguage)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Quiz")
                                }
                            }
                        }
                    }
                    null -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeCopilotScreen(
    toolsViewModel: SamajhToolsViewModel,
    aiLanguage: AiLanguage,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val toolOutput by toolsViewModel.toolOutput.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsViewModel.resetOutput() }

    val codeLanguages = listOf("Kotlin", "Python", "JavaScript / TS", "SQL", "HTML / CSS", "C++", "Bash")
    val actionModes = listOf("Build Feature", "Fix / Debug", "Explain Code", "Optimize", "Write Tests")

    var selectedLang by remember { mutableStateOf("Kotlin") }
    var selectedMode by remember { mutableStateOf("Build Feature") }
    var taskInput by remember { mutableStateOf("") }
    var codeSnippet by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featCodeCopilot,
                subtitle = strings.featCodeCopilotSub,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LiveCyberHorizonBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Futuristic3DTiltCard(accentColor = ElectricBlue) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FuturisticHudBadge(
                                text = "NEXORA CODE COPILOT",
                                icon = Icons.Rounded.Terminal,
                                accentColor = CyanAccent
                            )
                            Text("Programming Language", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                codeLanguages.forEach { lang ->
                                    FilterChip(
                                        selected = selectedLang == lang,
                                        onClick = { selectedLang = lang },
                                        label = { Text(lang) }
                                    )
                                }
                            }

                            Text("Task Mode", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                actionModes.forEach { mode ->
                                    FilterChip(
                                        selected = selectedMode == mode,
                                        onClick = { selectedMode = mode },
                                        label = { Text(mode) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = taskInput,
                                onValueChange = { taskInput = it },
                                label = { Text("What should Nexora build, fix, or explain?") },
                                placeholder = { Text("e.g., Write a responsive Jetpack Compose LazyGrid or fix NullPointerException...") },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("code_task_input")
                            )

                            OutlinedTextField(
                                value = codeSnippet,
                                onValueChange = { codeSnippet = it },
                                label = { Text("Paste Code Snippet or Error Log (Optional)") },
                                placeholder = { Text("// Optional code here...") },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                minLines = 3,
                                maxLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("code_snippet_input")
                            )

                            Button(
                                onClick = {
                                    toolsViewModel.runCodeCopilot(
                                        language = selectedLang,
                                        mode = selectedMode,
                                        prompt = taskInput.ifBlank { "$selectedMode for provided snippet" },
                                        codeSnippet = codeSnippet,
                                        aiLanguage = aiLanguage
                                    )
                                },
                                enabled = (taskInput.isNotBlank() || codeSnippet.isNotBlank()) && toolOutput !is UiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("run_code_copilot_btn")
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Run $selectedLang Copilot")
                            }
                        }
                    }
                }

                when (val out = toolOutput) {
                    is UiState.Loading -> item { LoadingThinkingCard(strings.loadingThinking) }
                    is UiState.Error -> item { ErrorBannerCard(message = out.message) }
                    is UiState.Success -> item {
                        AiOutputCard(
                            title = "$selectedLang • $selectedMode",
                            content = out.data,
                            contentFontFamily = JetBrainsMonoFamily,
                            onSaveToLibrary = {
                                onSaveToLibrary(LibraryItemType.WRITING, "Code ($selectedLang): ${taskInput.take(36).ifBlank { selectedMode }}", out.data)
                            }
                        )
                    }
                    null -> Unit
                }
            }
        }
    }
}
