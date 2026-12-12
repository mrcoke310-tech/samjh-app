package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.UiState
import com.example.ui.components.AiOutputCard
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
import com.example.utils.DocumentProcessor
import com.example.viewmodel.SamajhToolsViewModel

enum class MediaToolMode { DOCUMENT, PDF, IMAGE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultimodalMediaAnalyzerScreen(
    mode: MediaToolMode,
    toolsViewModel: SamajhToolsViewModel,
    aiLanguage: AiLanguage,
    maxFileSizeMb: Int,
    onBack: () -> Unit,
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val loadedMedia by toolsViewModel.loadedMedia.collectAsStateWithLifecycle()
    val isLoadingMedia by toolsViewModel.isLoadingMedia.collectAsStateWithLifecycle()
    val mediaLoadError by toolsViewModel.mediaLoadError.collectAsStateWithLifecycle()
    val toolOutput by toolsViewModel.toolOutput.collectAsStateWithLifecycle()

    LaunchedEffect(mode) {
        toolsViewModel.resetOutput()
        toolsViewModel.clearMedia()
    }

    val title = when (mode) {
        MediaToolMode.DOCUMENT -> strings.featDocAnalyzer
        MediaToolMode.PDF -> strings.featPdfTools
        MediaToolMode.IMAGE -> strings.featImageAnalyzer
    }

    val accentColor = when (mode) {
        MediaToolMode.DOCUMENT -> AuroraCyan
        MediaToolMode.PDF -> AmberWarning
        MediaToolMode.IMAGE -> EmeraldSuccess
    }

    val actions = when (mode) {
        MediaToolMode.DOCUMENT -> listOf(
            "Full Summary",
            "Explain Difficult Terms",
            "Extract Dates & Amounts",
            "Translate Document",
            "Ask Question"
        )
        MediaToolMode.PDF -> listOf(
            "Executive Summary",
            "Generate Study Notes",
            "Key Dates & Figures",
            "Translate PDF",
            "Ask Question"
        )
        MediaToolMode.IMAGE -> listOf(
            "Explain Everything",
            "Extract Text (OCR)",
            "Explain Chart / Diagram",
            "Homework / Study Help",
            "Ask Question"
        )
    }

    var selectedAction by remember(mode) { mutableStateOf(actions.first()) }
    var customQuestion by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            toolsViewModel.loadMediaFromUri(context, uri, maxFileSizeMb)
        }
    }

    val exportReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = (toolOutput as? UiState.Success)?.data
        if (uri != null && !text.isNullOrBlank()) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(text.toByteArray(Charsets.UTF_8))
            }
        }
    }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SamajhSubTopBar(
                    title = title,
                    subtitle = "Max ${maxFileSizeMb}MB • Clear & accurate reading",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Hologram3DHeaderBanner(
                            badge = when (mode) {
                                MediaToolMode.DOCUMENT -> "NEXORA DOC SCANNER"
                                MediaToolMode.PDF -> "NEXORA PDF SCANNER"
                                MediaToolMode.IMAGE -> "NEXORA PHOTO VISION"
                            },
                            title = title,
                            subtitle = when (mode) {
                                MediaToolMode.PDF -> "Upload any PDF to get an easy summary, key dates, or study notes."
                                MediaToolMode.IMAGE -> "Pick a photo or snap a picture to read text or explain diagrams."
                                MediaToolMode.DOCUMENT -> "Scan bills, letters, or forms and understand every detail clearly."
                            },
                            accentColor = accentColor,
                            steps = listOf("Pick photo or PDF", "Choose what to do", "Tap Analyze"),
                            isActive = isLoadingMedia || toolOutput is UiState.Loading,
                            orbSize = 68.dp
                        )
                    }

                    item {
                        Futuristic3DTiltCard(accentColor = accentColor) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = when (mode) {
                                        MediaToolMode.PDF -> "1. Choose a PDF file (up to 5 pages)"
                                        MediaToolMode.IMAGE -> "1. Pick an image or take a photo"
                                        MediaToolMode.DOCUMENT -> "1. Pick a PDF, image, or camera photo"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (mode != MediaToolMode.PDF) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.testTag("pick_image_button")
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Gallery")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val uri = DocumentProcessor.createTempCameraUri(context)
                                                pendingCameraUri = uri
                                                cameraLauncher.launch(uri)
                                            },
                                            modifier = Modifier.testTag("capture_camera_button")
                                        ) {
                                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Camera")
                                        }
                                    }
                                    if (mode != MediaToolMode.IMAGE) {
                                        Button(
                                            onClick = {
                                                val mimeTypes = if (mode == MediaToolMode.PDF) {
                                                    arrayOf("application/pdf")
                                                } else {
                                                    arrayOf("application/pdf", "image/*")
                                                }
                                                pdfPicker.launch(mimeTypes)
                                            },
                                            modifier = Modifier.testTag("pick_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (mode == MediaToolMode.PDF) "Pick PDF" else "Files / PDF")
                                        }
                                    }
                                }
                                if (isLoadingMedia) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                                if (mediaLoadError != null) {
                                    ErrorBannerCard(message = mediaLoadError!!)
                                }
                            }
                        }
                    }

                    if (loadedMedia != null) {
                        val media = loadedMedia!!
                        item {
                            Futuristic3DTiltCard(accentColor = EmeraldSuccess) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${media.fileName} • ${media.pageCount} page(s) ready",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        media.bitmaps.forEachIndexed { idx, bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Page ${idx + 1}",
                                                modifier = Modifier
                                                    .height(140.dp)
                                                    .width(108.dp)
                                                    .clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (!isLoadingMedia) {
                        item {
                            EmptyStateCard(
                                icon = when (mode) {
                                    MediaToolMode.PDF -> Icons.Rounded.PictureAsPdf
                                    MediaToolMode.IMAGE -> Icons.Rounded.Image
                                    MediaToolMode.DOCUMENT -> Icons.Rounded.Description
                                },
                                title = "No file selected yet",
                                subtitle = "Pick a photo, document, or PDF above to begin."
                            )
                        }
                    }

                    item {
                        Futuristic3DTiltCard(accentColor = AuroraJade) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "2. Choose What AI Should Do",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    actions.forEach { act ->
                                        FilterChip(
                                            selected = selectedAction == act,
                                            onClick = { selectedAction = act },
                                            label = { Text(act) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customQuestion,
                                    onValueChange = { customQuestion = it },
                                    label = { Text("3. Optional question") },
                                    placeholder = { Text("e.g., What is the due date and total amount?") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 4
                                )
                                Button(
                                    onClick = {
                                        val featureKey = when (mode) {
                                            MediaToolMode.DOCUMENT -> AiFeatureKey.DOCUMENT
                                            MediaToolMode.PDF -> AiFeatureKey.PDF
                                            MediaToolMode.IMAGE -> AiFeatureKey.IMAGE
                                        }
                                        val prompt = buildString {
                                            append("Action requested: $selectedAction.\n")
                                            if (customQuestion.isNotBlank()) {
                                                append("User question: ${customQuestion.trim()}\n")
                                            }
                                            append("Strict rule: Only report text, numbers, dates, and visual elements clearly visible. If anything is blurry, cut off, or uncertain, explicitly mark it as [Unclear / Not visible]. Do not invent details.")
                                        }
                                        toolsViewModel.runMultimodalTool(
                                            feature = featureKey,
                                            prompt = prompt,
                                            domainHint = "Multimodal $title",
                                            aiLanguage = aiLanguage
                                        )
                                    },
                                    enabled = loadedMedia != null && toolOutput !is UiState.Loading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("analyze_media_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    val modeCost = when (mode) {
                                        MediaToolMode.DOCUMENT -> AiFeatureKey.DOCUMENT.diamondCost
                                        MediaToolMode.PDF -> AiFeatureKey.PDF.diamondCost
                                        MediaToolMode.IMAGE -> AiFeatureKey.IMAGE.diamondCost
                                    }
                                    Text("Analyze with Nexora AI (◆ $modeCost)")
                                }
                            }
                        }
                    }

            when (val out = toolOutput) {
                is UiState.Loading -> {
                    item { LoadingThinkingCard(strings.loadingThinking) }
                }
                is UiState.Error -> {
                    item { ErrorBannerCard(message = out.message) }
                }
                is UiState.Success -> {
                    item {
                        val libType = when (mode) {
                            MediaToolMode.DOCUMENT -> LibraryItemType.DOCUMENT
                            MediaToolMode.PDF -> LibraryItemType.PDF
                            MediaToolMode.IMAGE -> LibraryItemType.IMAGE
                        }
                        AiOutputCard(
                            title = "$selectedAction Result",
                            content = out.data,
                            onSaveToLibrary = {
                                val docTitle = "${loadedMedia?.fileName ?: title} — $selectedAction"
                                onSaveToLibrary(libType, docTitle, out.data)
                            },
                            extraActions = {
                                if (mode == MediaToolMode.PDF || mode == MediaToolMode.DOCUMENT) {
                                    OutlinedButton(
                                        onClick = {
                                            exportReportLauncher.launch("NexoraAI_Report_${System.currentTimeMillis()}.txt")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Download report", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Export")
                                    }
                                }
                            }
                        )
                    }
                }
                null -> Unit
            }
                }
            }
        }
    }
}
