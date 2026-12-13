package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.AiLanguage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.UiState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.Live3DNeuralOrb
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.LoadingThinkingCard
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.utils.DocumentProcessor
import com.example.viewmodel.ChatScreenState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    chatState: ChatScreenState,
    messagesState: UiState<List<ChatMessage>>,
    conversationsState: UiState<List<Conversation>>,
    selectedAiLanguage: AiLanguage,
    onSelectAiLanguage: (AiLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onRegenerate: (List<ChatMessage>) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSaveMessageToLibrary: (String) -> Unit,
    onReportProblem: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var inputText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size, chatState.streamingReply) {
        if (messages.isNotEmpty() || chatState.streamingReply.isNotEmpty()) {
            val target = (messages.size + if (chatState.streamingReply.isNotEmpty()) 1 else 0).coerceAtLeast(1) - 1
            listState.animateScrollToItem(target)
        }
    }

    val quickPrompts = listOf(
        "Explain my electricity bill breakdown",
        "Write a polite leave application",
        "Study schedule for exams in Roman Urdu",
        "آج کے دن کی بہتر منصوبہ بندی کیسے کروں؟"
    )

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Header Bar
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                tonalElevation = 1.dp
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Live3DNeuralOrb(
                            orbSize = 44.dp,
                            isActivePulse = chatState.isGenerating || chatState.streamingReply.isNotEmpty(),
                            interactive = true
                        )
                        Column {
                            Text(
                                text = strings.featAiAssistant,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${selectedAiLanguage.label} • Live 3D AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = AuroraCyan
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("chat_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = "Conversation history")
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("new_chat_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.newChat)
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedAiLanguage == lang,
                            onClick = { onSelectAiLanguage(lang) },
                            label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !chatState.isGenerating && chatState.streamingReply.isBlank()) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "NEXORA AI CHAT",
                        title = strings.featAiAssistant,
                        subtitle = "Ask any question, draft messages, or get easy step-by-step answers.",
                        accentColor = AuroraCyan,
                        steps = listOf("Pick reply language", "Tap an example or type", "Save best replies"),
                        isActive = false,
                        orbSize = 68.dp
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tap a quick question to try:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        quickPrompts.forEach { prompt ->
                            Futuristic3DTiltCard(
                                accentColor = AuroraCyan,
                                cornerRadius = 16.dp,
                                onClick = { onSendMessage(prompt) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AuroraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.role == "USER"
                ChatBubbleItem(
                    text = msg.text,
                    isUser = isUser,
                    onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                    onShare = { DocumentProcessor.shareText(context, "Nexora AI Reply", msg.text) },
                    onSave = { onSaveMessageToLibrary(msg.text) },
                    onRegenerate = if (!isUser && msg == messages.lastOrNull { it.role == "ASSISTANT" }) {
                        { onRegenerate(messages) }
                    } else null
                )
            }

            if (chatState.streamingReply.isNotEmpty()) {
                item {
                    ChatBubbleItem(
                        text = chatState.streamingReply,
                        isUser = false,
                        isStreaming = true,
                        onCopy = {},
                        onShare = {},
                        onSave = {},
                        onRegenerate = null
                    )
                }
            } else if (chatState.isGenerating) {
                item {
                    LoadingThinkingCard(strings.loadingThinking)
                }
            }

            if (chatState.errorMessage != null) {
                item {
                    ErrorBannerCard(
                        message = chatState.errorMessage,
                        onRetry = if (messages.any { it.role == "USER" }) {
                            { onRegenerate(messages) }
                        } else null,
                        onReportProblem = onReportProblem
                    )
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.chatPlaceholder) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4
                )
                FilledIconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !chatState.isGenerating,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.send
                    )
                }
            }
        }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conversation History",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        onNewChat()
                        showHistorySheet = false
                    }) {
                        Text(strings.newChat)
                    }
                }
                val convs = (conversationsState as? UiState.Success)?.data ?: emptyList()
                if (convs.isEmpty()) {
                    Text(
                        text = "No past conversations yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        items(convs, key = { it.id }) { conv ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectConversation(conv.id)
                                        showHistorySheet = false
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = conv.lastMessage.ifBlank { "${conv.messageCount} messages" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete conversation"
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

@Composable
private fun ChatBubbleItem(
    text: String,
    isUser: Boolean,
    isStreaming: Boolean = false,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onRegenerate: (() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 620.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            border = if (!isUser) {
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(AuroraCyan.copy(alpha = 0.45f), AuroraJade.copy(alpha = 0.35f))
                    )
                )
            } else null,
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
            }
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }
        if (!isUser && !isStreaming) {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onSave, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", modifier = Modifier.size(16.dp))
                }
                if (onRegenerate != null) {
                    IconButton(onClick = onRegenerate, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
