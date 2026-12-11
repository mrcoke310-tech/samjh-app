package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalAppStrings
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.LibraryItemType
import com.example.model.PlanTier
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AiOutputCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import com.example.utils.DocumentProcessor
import com.example.viewmodel.SamajhToolsViewModel

@Composable
fun FuturisticLabScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    toolsViewModel: SamajhToolsViewModel,
    aiLanguage: AiLanguage,
    maxFileSizeMb: Int,
    todayDateKey: String,
    onNavigateToSubscription: () -> Unit,
    onNavigateToPlanner: () -> Unit,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val tier = PlanTier.fromRaw(profile?.planTier)
    val hasPaidAccess = tier == PlanTier.PRO || tier == PlanTier.PREMIUM || isAdmin

    val toolOutput by toolsViewModel.toolOutput.collectAsStateWithLifecycle()
    val loadedMedia by toolsViewModel.loadedMedia.collectAsStateWithLifecycle()
    val isLoadingMedia by toolsViewModel.isLoadingMedia.collectAsStateWithLifecycle()
    val mediaLoadError by toolsViewModel.mediaLoadError.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        toolsViewModel.resetOutput()
        toolsViewModel.clearMedia()
    }

    val modes = listOf(
        "Decision Brain",
        "Workflow Architect",
        "Pitch & Negotiation",
        "Contract Risk Scanner"
    )
    var selectedMode by remember { mutableIntStateOf(0) }

    var decisionTopic by remember { mutableStateOf("") }
    var decisionConstraints by remember { mutableStateOf("") }

    var workflowGoal by remember { mutableStateOf("") }

    var pitchScenario by remember { mutableStateOf("") }
    var pitchOpponent by remember { mutableStateOf("Client / Investor") }

    var contractFocus by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
        }
    }

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = "Futuristic AI Lab",
                subtitle = "Pro & Premium Next-Gen AI Workspace (${tier.displayName})",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(DeepPurple, ElectricBlue)))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White)
                                Text(
                                    "Futuristic Paid AI Suite",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Text(
                                "Deep reasoning Multi-Agent Strategist, Auto-Schedule Workflow Architect (writes directly to your Planner), Live Negotiation Coach, and Forensic Document Risk Scanner.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            if (!hasPaidAccess) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Pro or Premium Plan Required",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                "Upgrade to Pro or Premium using Easypaisa, JazzCash, or Debit Card to unlock all 4 Futuristic AI Lab engines and 300–1500 daily AI requests.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("• Multi-Agent Decision Brain (3 expert perspectives + 30-day roadmap)", style = MaterialTheme.typography.bodySmall)
                                Text("• AI Workflow & Auto-Schedule Architect (auto-saves structured tasks)", style = MaterialTheme.typography.bodySmall)
                                Text("• Live Pitch & Negotiation Simulator (with script + objection counters)", style = MaterialTheme.typography.bodySmall)
                                Text("• Forensic Contract & Receipt Risk Scanner (Red/Amber/Green flags)", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = onNavigateToSubscription,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("futuristic_upgrade_cta")
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Upgrade via Easypaisa / JazzCash / Card")
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        modes.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = selectedMode == idx,
                                onClick = {
                                    selectedMode = idx
                                    toolsViewModel.resetOutput()
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("futuristic_mode_$idx")
                            )
                        }
                    }
                }

                when (selectedMode) {
                    0 -> {
                        item {
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Multi-Agent Decision Brain", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Simulate a 3-advisor council (Growth Strategist, Risk Analyst, Execution Coach) on any career, study, family, or business decision.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = decisionTopic,
                                        onValueChange = { decisionTopic = it },
                                        label = { Text("Decision or Dilemma") },
                                        placeholder = { Text("e.g., Should I launch an e-commerce store or freelance agency with PKR 150,000?") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("decision_topic_input")
                                    )
                                    OutlinedTextField(
                                        value = decisionConstraints,
                                        onValueChange = { decisionConstraints = it },
                                        label = { Text("Budget, Timeline & Constraints (Optional)") },
                                        placeholder = { Text("e.g., 2 hours/day free, 3 months runway, living in Lahore") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            val prompt = """
                                                Analyze this high-stakes user decision using 3 distinct expert perspectives, then deliver a unified recommendation and a concrete 30-day execution roadmap:
                                                
                                                DECISION: ${decisionTopic.trim()}
                                                CONSTRAINTS: ${decisionConstraints.ifBlank { "None specified" }}
                                                
                                                Format clearly with:
                                                1. **Strategist (Upside & Opportunity)**
                                                2. **Risk Officer (Hidden Traps, Costs & Mitigation)**
                                                3. **Execution Coach (First 7 Days & 30-Day Milestones)**
                                                4. **Final Verdict & Confidence Score**
                                            """.trimIndent()
                                            toolsViewModel.runFuturisticTool(
                                                prompt = prompt,
                                                domainHint = "Multi-Agent Decision Brain",
                                                aiLanguage = aiLanguage
                                            )
                                        },
                                        enabled = decisionTopic.isNotBlank() && toolOutput !is UiState.Loading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_decision_brain_btn")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Run Multi-Agent Council")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("AI Workflow & Auto-Schedule Architect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Describe any big goal — SamajhAI breaks it into 5-6 prioritized actionable tasks and saves them straight into your Daily Planner.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = workflowGoal,
                                        onValueChange = { workflowGoal = it },
                                        label = { Text("Your Goal or Project") },
                                        placeholder = { Text("e.g., Prepare for IELTS in 14 days, or Launch my Shopify brand this week") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("workflow_goal_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                toolsViewModel.generateAndSaveWorkflowTasks(
                                                    goal = workflowGoal,
                                                    aiLanguage = aiLanguage,
                                                    todayDateKey = todayDateKey
                                                )
                                            },
                                            enabled = workflowGoal.isNotBlank() && toolOutput !is UiState.Loading,
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("run_workflow_architect_btn")
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Auto-Build Planner")
                                        }
                                        OutlinedButton(
                                            onClick = onNavigateToPlanner,
                                            modifier = Modifier.height(50.dp)
                                        ) {
                                            Text("Open Planner")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Live Pitch & Negotiation Simulator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Practice salary raises, freelance rate negotiations, vendor deals, or investor pitches with ready-to-say counter-scripts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("Client / Investor", "HR / Hiring Manager", "Supplier / Vendor", "Landlord / Broker").forEach { role ->
                                            FilterChip(
                                                selected = pitchOpponent == role,
                                                onClick = { pitchOpponent = role },
                                                label = { Text(role) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = pitchScenario,
                                        onValueChange = { pitchScenario = it },
                                        label = { Text("Your Offer, Draft Pitch, or Objection") },
                                        placeholder = { Text("e.g., Client says PKR 60,000 is too high and wants it for 25,000. How do I defend my rate?") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("pitch_scenario_input")
                                    )
                                    Button(
                                        onClick = {
                                            val prompt = """
                                                Act as an elite Negotiation Coach & Counterpart Simulator ($pitchOpponent).
                                                User situation/pitch: ${pitchScenario.trim()}
                                                
                                                Deliver:
                                                1. **Likely Counterpart Reaction & Toughest Objections**
                                                2. **Word-for-Word Winning Response Script** (respectful, persuasive, high-trust)
                                                3. **Walk-Away Floor & Anchor Strategy**
                                                4. **Pitch Strength Score (1-10) & 3 Instant Upgrades**
                                            """.trimIndent()
                                            toolsViewModel.runFuturisticTool(
                                                prompt = prompt,
                                                domainHint = "Pitch & Negotiation Simulator ($pitchOpponent)",
                                                aiLanguage = aiLanguage
                                            )
                                        },
                                        enabled = pitchScenario.isNotBlank() && toolOutput !is UiState.Loading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_pitch_sim_btn")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Simulate & Coach Me")
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Forensic Contract & Receipt Risk Scanner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Upload any agreement photo, rental contract, freelance scope, invoice, or PDF (max ${maxFileSizeMb}MB) to scan for hidden clauses, penalties, or anomalies.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Photo")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                filePicker.launch(arrayOf("application/pdf", "image/*"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("PDF / File")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val uri = DocumentProcessor.createTempCameraUri(context)
                                                pendingCameraUri = uri
                                                cameraLauncher.launch(uri)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Camera")
                                        }
                                    }

                                    if (isLoadingMedia) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                    mediaLoadError?.let { ErrorBannerCard(message = it) }

                                    loadedMedia?.let { media ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                media.bitmaps.firstOrNull()?.let { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = "Uploaded document preview",
                                                        modifier = Modifier
                                                            .size(56.dp)
                                                            .clip(RoundedCornerShape(8.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(media.fileName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        "${media.pageCount} page(s) • ${"%.1f".format(media.sizeBytes / (1024f * 1024f))} MB",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = contractFocus,
                                        onValueChange = { contractFocus = it },
                                        label = { Text("Specific Worry or Clause to Inspect (Optional)") },
                                        placeholder = { Text("e.g., Check cancellation penalty, hidden fees, or payment terms") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = {
                                            val prompt = """
                                                Perform a rigorous Forensic Risk & Anomaly Audit on the attached document/receipt/contract.
                                                Never invent numbers or clauses not visible in the document; state clearly if any portion is blurry or missing.
                                                User focus: ${contractFocus.ifBlank { "Full risk & fairness audit" }}
                                                
                                                Structure output as:
                                                - **RED FLAGS (High Risk / Hidden Traps / Unfair Clauses)**
                                                - **AMBER ITEMS (Clarify Before Signing / Ambiguous Terms)**
                                                - **GREEN / VERIFIED ITEMS (Amounts, Dates, Parties & Fair Protections)**
                                                - **Suggested Revisions or Questions to Ask**
                                            """.trimIndent()
                                            toolsViewModel.runMultimodalTool(
                                                feature = AiFeatureKey.FUTURISTIC,
                                                prompt = prompt,
                                                domainHint = "Forensic Contract & Risk Scanner",
                                                aiLanguage = aiLanguage
                                            )
                                        },
                                        enabled = loadedMedia != null && toolOutput !is UiState.Loading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_risk_scanner_btn")
                                    ) {
                                        Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Scan Document for Risks")
                                    }
                                }
                            }
                        }
                    }
                }

                when (val out = toolOutput) {
                    is UiState.Loading -> item { LoadingThinkingCard(strings.loadingThinking) }
                    is UiState.Error -> item { ErrorBannerCard(message = out.message) }
                    is UiState.Success -> item {
                        AiOutputCard(
                            title = "Futuristic AI Lab — ${modes[selectedMode]}",
                            content = out.data,
                            onSaveToLibrary = {
                                val type = if (selectedMode == 3) LibraryItemType.DOCUMENT else LibraryItemType.WRITING
                                onSaveToLibrary(type, "AI Lab: ${modes[selectedMode]}", out.data)
                            }
                        )
                    }
                    null -> Unit
                }
            }
        }
    }
}
