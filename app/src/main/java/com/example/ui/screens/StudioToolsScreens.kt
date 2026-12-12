package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalAppStrings
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.LibraryItemType
import com.example.model.UiState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.DashboardModuleCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.Live3DNeuralOrb
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.viewmodel.SamajhToolsViewModel
import java.util.Locale

@Composable
fun StudioHubScreen(onNavigate: (String) -> Unit) {
    val strings = LocalAppStrings.current
    val items = listOf(
        DashboardTile("Pro AI Lab", "6 Smart Tools • Decisions, Tasks, Pitch, Contracts, Budget & Ideas", Icons.Rounded.Bolt, DiamondGoldBright, "hub_futuristic", AppRoutes.FUTURISTIC_LAB, AiFeatureKey.FUTURISTIC.diamondCost),
        DashboardTile(strings.featQuizArena, strings.featQuizArenaSub, Icons.Rounded.Quiz, AuroraCyan, "hub_quiz", AppRoutes.QUIZ_ARENA, AiFeatureKey.QUIZ.diamondCost),
        DashboardTile(strings.featCodeCopilot, strings.featCodeCopilotSub, Icons.Rounded.Code, CelestialAzure, "hub_code", AppRoutes.CODE_COPILOT, AiFeatureKey.CODE.diamondCost),
        DashboardTile(strings.featDocAnalyzer, strings.featDocAnalyzerSub, Icons.Rounded.Description, CelestialAzure, "hub_doc", AppRoutes.DOCUMENT_ANALYZER, AiFeatureKey.DOCUMENT.diamondCost),
        DashboardTile(strings.featPdfTools, strings.featPdfToolsSub, Icons.Rounded.PictureAsPdf, Color(0xFFDC2626), "hub_pdf", AppRoutes.PDF_TOOLS, AiFeatureKey.PDF.diamondCost),
        DashboardTile(strings.featImageAnalyzer, strings.featImageAnalyzerSub, Icons.Rounded.ImageSearch, AuroraCyan, "hub_image", AppRoutes.IMAGE_ANALYZER, AiFeatureKey.IMAGE.diamondCost),
        DashboardTile(strings.featWritingStudio, strings.featWritingStudioSub, Icons.Rounded.EditNote, AuroraJade, "hub_writing", AppRoutes.WRITING_STUDIO, AiFeatureKey.WRITING.diamondCost),
        DashboardTile(strings.featTranslator, strings.featTranslatorSub, Icons.Rounded.Translate, EmeraldSuccess, "hub_translator", AppRoutes.TRANSLATOR, AiFeatureKey.TRANSLATOR.diamondCost),
        DashboardTile(strings.featVoiceAssistant, strings.featVoiceAssistantSub, Icons.Rounded.Mic, CelestialAzure, "hub_voice", AppRoutes.VOICE_ASSISTANT, AiFeatureKey.VOICE.diamondCost),
        DashboardTile(strings.featSavedHistory, strings.featSavedHistorySub, Icons.Rounded.Bookmarks, Color(0xFF0D9488), "hub_library", AppRoutes.LIBRARY)
    )

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                maxWidth < 340.dp -> 1
                else -> 2
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "NEXORA AI • STUDIO",
                        title = "All AI Tools in One Place",
                        subtitle = "Pick any card below — every tool is guided step by step and super easy to use.",
                        accentColor = AuroraCyan,
                        steps = listOf("Tap a tool", "Enter text or file", "Get instant AI result"),
                        orbSize = 68.dp
                    )
                }
                val rows = items.chunked(columns)
                items(rows.size) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, tile ->
                            DashboardModuleCard(
                                title = tile.title,
                                subtitle = tile.subtitle,
                                icon = tile.icon,
                                accentColor = tile.color,
                                tag = tile.tag,
                                phaseSeed = (rowIdx * columns + colIdx) * 0.7f,
                                diamondCost = tile.diamondCost,
                                onClick = { onNavigate(tile.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingStudioScreen(
    toolsViewModel: SamajhToolsViewModel,
    defaultAiLanguage: AiLanguage,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val toolOutput by toolsViewModel.toolOutput.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsViewModel.resetOutput() }

    val templates = listOf(
        "Professional Email",
        "Leave Application",
        "CV / Resume",
        "Cover Letter",
        "Complaint Letter",
        "Business Proposal",
        "WhatsApp Message",
        "Social Media Caption",
        "Product Description",
        "Grammar Correction"
    )
    val tones = listOf("Professional", "Polite & Formal", "Friendly", "Persuasive", "Concise")
    val outputLanguages = listOf(AiLanguage.ENGLISH, AiLanguage.URDU, AiLanguage.ROMAN_URDU)

    var selectedTemplate by remember { mutableStateOf(templates.first()) }
    var selectedTone by remember { mutableStateOf(tones.first()) }
    var selectedLang by remember {
        mutableStateOf(
            if (defaultAiLanguage == AiLanguage.AUTO) AiLanguage.ENGLISH else defaultAiLanguage
        )
    }
    var contextInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featWritingStudio,
                subtitle = "10 everyday templates in English, Urdu & Roman Urdu",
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
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "EASY WRITER • 3D STUDIO",
                        title = strings.featWritingStudio,
                        subtitle = "Create ready-to-send emails, CVs, applications, or posts in seconds.",
                        accentColor = AuroraJade,
                        steps = listOf("Pick template", "Add short details", "Tap Generate"),
                        isActive = toolOutput is UiState.Loading,
                        orbSize = 66.dp
                    )
                }

                item {
                    Futuristic3DTiltCard(accentColor = AuroraJade) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("1. Choose What to Write", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                templates.forEach { tmpl ->
                                    FilterChip(
                                        selected = selectedTemplate == tmpl,
                                        onClick = { selectedTemplate = tmpl },
                                        label = { Text(tmpl) }
                                    )
                                }
                            }

                            Text("2. Tone & Output Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tones.forEach { tone ->
                                    FilterChip(
                                        selected = selectedTone == tone,
                                        onClick = { selectedTone = tone },
                                        label = { Text(tone) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                outputLanguages.forEach { lang ->
                                    FilterChip(
                                        selected = selectedLang == lang,
                                        onClick = { selectedLang = lang },
                                        label = { Text(lang.label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = contextInput,
                                onValueChange = { contextInput = it },
                                label = { Text("3. Briefly describe what you want written") },
                                placeholder = {
                                    Text(
                                        if (selectedTemplate == "Grammar Correction") {
                                            "Paste paragraph to fix grammar..."
                                        } else {
                                            "e.g., 2-day sick leave email to my manager..."
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("writing_input_field"),
                                minLines = 3,
                                maxLines = 8
                            )

                            Button(
                                onClick = {
                                    val prompt = """
                                        Create a $selectedTemplate in a $selectedTone tone.
                                        Details provided by user:
                                        ${contextInput.trim()}
                                        Make it ready to send/use, clean, and well-structured.
                                    """.trimIndent()
                                    toolsViewModel.runTextTool(
                                        feature = AiFeatureKey.WRITING,
                                        prompt = prompt,
                                        domainHint = "AI Writing Studio ($selectedTemplate)",
                                        aiLanguage = selectedLang
                                    )
                                },
                                enabled = contextInput.isNotBlank() && toolOutput !is UiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("writing_generate_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Write $selectedTemplate (◆ ${AiFeatureKey.WRITING.diamondCost})")
                            }
                        }
                    }
                }

                when (val out = toolOutput) {
                    is UiState.Loading -> item { LoadingThinkingCard(strings.loadingThinking) }
                    is UiState.Error -> item { ErrorBannerCard(message = out.message) }
                    is UiState.Success -> item {
                        AiOutputCard(
                            title = "$selectedTemplate ($selectedTone)",
                            content = out.data,
                            onSaveToLibrary = {
                                onSaveToLibrary(LibraryItemType.WRITING, "$selectedTemplate — ${selectedLang.label}", out.data)
                            }
                        )
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
fun TranslatorScreen(
    toolsViewModel: SamajhToolsViewModel,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val toolOutput by toolsViewModel.toolOutput.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsViewModel.resetOutput() }

    val supportedLanguages = listOf(
        "Urdu", "English", "Roman Urdu", "Arabic", "Hindi",
        "Punjabi", "Pashto", "Sindhi", "French", "German", "Spanish"
    )
    var sourceLang by remember { mutableStateOf("English") }
    var targetLang by remember { mutableStateOf("Urdu") }
    var sourceText by remember { mutableStateOf("") }
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featTranslator,
                subtitle = "11 languages with voice playback",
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
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "UNIVERSAL TRANSLATOR",
                        title = strings.featTranslator,
                        subtitle = "Translate between 11 languages accurately and tap the speaker icon to hear it.",
                        accentColor = EmeraldSuccess,
                        steps = listOf("Pick languages", "Type or paste text", "Tap Translate"),
                        isActive = toolOutput is UiState.Loading,
                        orbSize = 66.dp
                    )
                }

                item {
                    Futuristic3DTiltCard(accentColor = EmeraldSuccess) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { showSourceMenu = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(sourceLang, maxLines = 1) }
                                    DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                                        supportedLanguages.forEach { lang ->
                                            DropdownMenuItem(
                                                text = { Text(lang) },
                                                onClick = { sourceLang = lang; showSourceMenu = false }
                                            )
                                        }
                                    }
                                }

                                IconButton(onClick = {
                                    val tmp = sourceLang
                                    sourceLang = targetLang
                                    targetLang = tmp
                                }) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap languages")
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { showTargetMenu = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(targetLang, maxLines = 1) }
                                    DropdownMenu(expanded = showTargetMenu, onDismissRequest = { showTargetMenu = false }) {
                                        supportedLanguages.forEach { lang ->
                                            DropdownMenuItem(
                                                text = { Text(lang) },
                                                onClick = { targetLang = lang; showTargetMenu = false }
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = sourceText,
                                onValueChange = { sourceText = it },
                                label = { Text("Enter text in $sourceLang") },
                                placeholder = { Text("Type or paste anything to translate...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("translator_input_field"),
                                minLines = 4,
                                maxLines = 8
                            )

                            Button(
                                onClick = {
                                    val prompt = """
                                        Translate the following text accurately from $sourceLang into $targetLang.
                                        Preserve meaning, tone, and politeness. Provide the translation first, and if helpful, a brief pronunciation note when translating to Urdu/Arabic/Pashto/Sindhi.
                                        Text:
                                        ${sourceText.trim()}
                                    """.trimIndent()
                                    toolsViewModel.runTextTool(
                                        feature = AiFeatureKey.TRANSLATOR,
                                        prompt = prompt,
                                        domainHint = "Translator ($sourceLang -> $targetLang)",
                                        aiLanguage = AiLanguage.AUTO
                                    )
                                },
                                enabled = sourceText.isNotBlank() && toolOutput !is UiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("translate_button")
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Translate to $targetLang (◆ ${AiFeatureKey.TRANSLATOR.diamondCost})")
                            }
                        }
                    }
                }

                when (val out = toolOutput) {
                    is UiState.Loading -> item { LoadingThinkingCard(strings.loadingThinking) }
                    is UiState.Error -> item { ErrorBannerCard(message = out.message) }
                    is UiState.Success -> item {
                        AiOutputCard(
                            title = "$sourceLang → $targetLang",
                            content = out.data,
                            onSaveToLibrary = {
                                onSaveToLibrary(LibraryItemType.TRANSLATION, "$sourceLang → $targetLang", out.data)
                            },
                            extraActions = {
                                IconButton(
                                    onClick = {
                                        if (ttsReady) {
                                            val locale = when (targetLang) {
                                                "Urdu" -> Locale.forLanguageTag("ur")
                                                "Arabic" -> Locale.forLanguageTag("ar")
                                                "Hindi" -> Locale.forLanguageTag("hi-IN")
                                                "French" -> Locale.FRENCH
                                                "German" -> Locale.GERMAN
                                                "Spanish" -> Locale.forLanguageTag("es")
                                                else -> Locale.ENGLISH
                                            }
                                            tts.language = locale
                                            tts.speak(out.data, TextToSpeech.QUEUE_FLUSH, null, "nexora_translate")
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen")
                                }
                            }
                        )
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
fun VoiceAssistantScreen(
    toolsViewModel: SamajhToolsViewModel,
    aiLanguage: AiLanguage,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val history by toolsViewModel.voiceHistory.collectAsStateWithLifecycle()
    val status by toolsViewModel.voiceStatus.collectAsStateWithLifecycle()

    var autoSpeak by remember { mutableStateOf(true) }
    var typedInput by remember { mutableStateOf("") }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { s -> ttsReady = s == TextToSpeech.SUCCESS }
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    fun speakOut(text: String) {
        if (autoSpeak && ttsReady) {
            tts.language = if (aiLanguage == AiLanguage.URDU) Locale.forLanguageTag("ur") else Locale.ENGLISH
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nexora_voice")
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                toolsViewModel.sendVoicePrompt(spoken, aiLanguage) { reply -> speakOut(reply) }
            }
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Nexora AI...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            permissionNotice = "System speech recognizer is unavailable on this device. You can type below."
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            launchSpeechRecognizer()
        } else {
            permissionNotice = "Microphone permission was denied. You can enable it in Settings or type below."
        }
    }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featVoiceAssistant,
                subtitle = "Hands-free 3D Voice Core • ◆ ${AiFeatureKey.VOICE.diamondCost} per query",
                onBack = onBack,
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Speak", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = autoSpeak, onCheckedChange = { autoSpeak = it })
                    }
                }
            )
        }
    ) { innerPadding ->
        LiveCyberHorizonBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (permissionNotice != null) {
                    ErrorBannerCard(message = permissionNotice!!)
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (history.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Mic,
                                title = "Tap the 3D Voice Core and speak",
                                subtitle = "Supports English, Urdu & Roman Urdu voice queries with spoken answers."
                            )
                        }
                    }
                    items(history) { (role, text) ->
                        val isUser = role == "USER"
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isUser) "You" else "Nexora AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(text = text, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (!isUser) {
                                    IconButton(onClick = { speakOut(text) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Replay voice")
                                    }
                                }
                            }
                        }
                    }
                    if (status is UiState.Loading) {
                        item { LoadingThinkingCard(strings.loadingThinking) }
                    } else if (status is UiState.Error) {
                        item { ErrorBannerCard(message = (status as UiState.Error).message) }
                    }
                }

                // Live 3D Interactive Voice Orb Trigger
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("voice_mic_button")
                            .clickable {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchSpeechRecognizer()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Live3DNeuralOrb(
                            orbSize = 112.dp,
                            isActivePulse = status is UiState.Loading,
                            interactive = false
                        )
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Tap to speak",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = { Text("Or type a voice query...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    FilledIconButton(
                        onClick = {
                            val msg = typedInput.trim()
                            if (msg.isNotEmpty()) {
                                typedInput = ""
                                toolsViewModel.sendVoicePrompt(msg, aiLanguage) { reply -> speakOut(reply) }
                            }
                        },
                        enabled = typedInput.isNotBlank() && status !is UiState.Loading,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}
