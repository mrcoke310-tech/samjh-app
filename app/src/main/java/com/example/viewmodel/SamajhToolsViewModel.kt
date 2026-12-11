package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SamajhAiRepository
import com.example.data.SamajhFirestoreRepository
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.UiState
import com.example.utils.DocumentProcessor
import com.example.utils.LoadedDocumentMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray

private const val TAG = "SamajhToolsVM"

class SamajhToolsViewModel(
    private val firestoreRepo: SamajhFirestoreRepository,
    private val aiRepo: SamajhAiRepository
) : ViewModel() {

    private var activeJob: Job? = null

    private val _loadedMedia = MutableStateFlow<LoadedDocumentMedia?>(null)
    val loadedMedia: StateFlow<LoadedDocumentMedia?> = _loadedMedia.asStateFlow()

    private val _mediaLoadError = MutableStateFlow<String?>(null)
    val mediaLoadError: StateFlow<String?> = _mediaLoadError.asStateFlow()

    private val _isLoadingMedia = MutableStateFlow(false)
    val isLoadingMedia: StateFlow<Boolean> = _isLoadingMedia.asStateFlow()

    private val _toolOutput = MutableStateFlow<UiState<String>?>(null)
    val toolOutput: StateFlow<UiState<String>?> = _toolOutput.asStateFlow()

    private val _voiceHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val voiceHistory: StateFlow<List<Pair<String, String>>> = _voiceHistory.asStateFlow()

    private val _voiceStatus = MutableStateFlow<UiState<String>?>(null)
    val voiceStatus: StateFlow<UiState<String>?> = _voiceStatus.asStateFlow()

    private val _dailyBriefingState = MutableStateFlow<UiState<String>?>(null)
    val dailyBriefingState: StateFlow<UiState<String>?> = _dailyBriefingState.asStateFlow()

    fun resetOutput() {
        activeJob?.cancel()
        _toolOutput.value = null
        _mediaLoadError.value = null
    }

    fun clearMedia() {
        _loadedMedia.value = null
        _mediaLoadError.value = null
    }

    fun loadMediaFromUri(context: Context, uri: Uri, maxFileSizeMb: Int = 15) {
        viewModelScope.launch {
            _isLoadingMedia.value = true
            _mediaLoadError.value = null
            val res = DocumentProcessor.loadUriAsBitmaps(
                context = context,
                uri = uri,
                maxFileSizeMb = maxFileSizeMb,
                maxPdfPages = 5
            )
            _isLoadingMedia.value = false
            res.onSuccess { media ->
                _loadedMedia.value = media
            }.onFailure { err ->
                _mediaLoadError.value = err.localizedMessage ?: "Failed to load file"
            }
        }
    }

    fun runTextTool(
        feature: AiFeatureKey,
        prompt: String,
        domainHint: String,
        aiLanguage: AiLanguage
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _toolOutput.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(feature).getOrThrow()
                if (!quota.allowed) {
                    _toolOutput.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit} on ${quota.planTier.displayName} plan)."
                    )
                    return@launch
                }
                val buffer = StringBuilder()
                aiRepo.streamTextGeneration(prompt, aiLanguage, domainHint).collect { text ->
                    buffer.clear()
                    buffer.append(text)
                    _toolOutput.value = UiState.Success(text)
                }
                if (buffer.isEmpty()) {
                    _toolOutput.value = UiState.Error("No content generated. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text tool error for $feature", e)
                _toolOutput.value = UiState.Error(e.localizedMessage ?: "AI request failed. Please retry.")
            }
        }
    }

    fun runMultimodalTool(
        feature: AiFeatureKey,
        prompt: String,
        domainHint: String,
        aiLanguage: AiLanguage
    ) {
        val media = _loadedMedia.value
        if (media == null || media.bitmaps.isEmpty()) {
            _toolOutput.value = UiState.Error("Please upload or capture a file first.")
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _toolOutput.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(feature).getOrThrow()
                if (!quota.allowed) {
                    _toolOutput.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit} on ${quota.planTier.displayName} plan)."
                    )
                    return@launch
                }
                val buffer = StringBuilder()
                aiRepo.streamMultimodalAnalysis(media.bitmaps, prompt, aiLanguage, domainHint).collect { text ->
                    buffer.clear()
                    buffer.append(text)
                    _toolOutput.value = UiState.Success(text)
                }
                if (buffer.isEmpty()) {
                    _toolOutput.value = UiState.Error("Unable to analyze media. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Multimodal tool error for $feature", e)
                _toolOutput.value = UiState.Error(e.localizedMessage ?: "Analysis failed. Please retry.")
            }
        }
    }

    fun sendVoicePrompt(
        spokenText: String,
        aiLanguage: AiLanguage,
        onReplyReady: (String) -> Unit
    ) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _voiceStatus.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(AiFeatureKey.VOICE).getOrThrow()
                if (!quota.allowed) {
                    _voiceStatus.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit} on ${quota.planTier.displayName} plan)."
                    )
                    return@launch
                }
                val currentHistory = _voiceHistory.value
                val reply = aiRepo.generateQuickVoiceReply(currentHistory.takeLast(8), clean, aiLanguage)
                _voiceHistory.value = currentHistory + ("USER" to clean) + ("ASSISTANT" to reply)
                _voiceStatus.value = UiState.Success(reply)
                onReplyReady(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice assistant error", e)
                _voiceStatus.value = UiState.Error(e.localizedMessage ?: "Voice request failed.")
            }
        }
    }

    fun clearVoiceHistory() {
        _voiceHistory.value = emptyList()
        _voiceStatus.value = null
    }

    fun generateDailyBriefing(
        pendingTasks: List<String>,
        upcomingReminders: List<String>,
        aiLanguage: AiLanguage
    ) {
        viewModelScope.launch {
            _dailyBriefingState.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(AiFeatureKey.CHAT).getOrThrow()
                if (!quota.allowed) {
                    _dailyBriefingState.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit})."
                    )
                    return@launch
                }
                val text = aiRepo.generateDailyBriefing(pendingTasks, upcomingReminders, aiLanguage)
                _dailyBriefingState.value = UiState.Success(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily briefing error", e)
                _dailyBriefingState.value = UiState.Error(e.localizedMessage ?: "Failed to generate briefing.")
            }
        }
    }

    fun runFuturisticTool(
        prompt: String,
        domainHint: String,
        aiLanguage: AiLanguage
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _toolOutput.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(AiFeatureKey.FUTURISTIC).getOrThrow()
                if (!quota.allowed) {
                    _toolOutput.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit} on ${quota.planTier.displayName} plan)."
                    )
                    return@launch
                }
                val buffer = StringBuilder()
                aiRepo.streamFuturisticTool(prompt, aiLanguage, domainHint).collect { text ->
                    buffer.clear()
                    buffer.append(text)
                    _toolOutput.value = UiState.Success(text)
                }
                if (buffer.isEmpty()) {
                    _toolOutput.value = UiState.Error("No analysis generated. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Futuristic tool error", e)
                _toolOutput.value = UiState.Error(e.localizedMessage ?: "Futuristic tool failed. Please retry.")
            }
        }
    }

    fun generateAndSaveWorkflowTasks(
        goal: String,
        aiLanguage: AiLanguage,
        todayDateKey: String
    ) {
        val cleanGoal = goal.trim()
        if (cleanGoal.isEmpty()) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _toolOutput.value = UiState.Loading
            try {
                val quota = firestoreRepo.checkAndConsumeAiQuota(AiFeatureKey.FUTURISTIC).getOrThrow()
                if (!quota.allowed) {
                    _toolOutput.value = UiState.Error(
                        "Daily AI limit reached (${quota.usedToday}/${quota.dailyLimit})."
                    )
                    return@launch
                }
                val raw = aiRepo.generateStructuredWorkflow(cleanGoal, aiLanguage).trim()
                val startIdx = raw.indexOf('[')
                val endIdx = raw.lastIndexOf(']')
                val jsonSlice = if (startIdx >= 0 && endIdx > startIdx) raw.substring(startIdx, endIdx + 1) else raw
                val arr = JSONArray(jsonSlice)
                val createdSummary = StringBuilder("Workflow created & saved directly to your Daily Planner:\n\n")
                var savedCount = 0
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title").trim().take(140)
                    if (title.isEmpty()) continue
                    val notes = obj.optString("notes").trim().take(1000)
                    val cat = TaskCategory.fromRaw(obj.optString("category"))
                    val pri = TaskPriority.fromRaw(obj.optString("priority"))
                    val res = firestoreRepo.addTask(title, notes, cat, pri, todayDateKey)
                    if (res.isSuccess) {
                        savedCount++
                        createdSummary.append("• [${pri.label} / ${cat.label}] $title\n")
                        if (notes.isNotBlank()) createdSummary.append("  $notes\n")
                    }
                }
                if (savedCount == 0) {
                    _toolOutput.value = UiState.Error("Could not parse structured tasks from AI output. Please try rephrasing your goal.")
                } else {
                    createdSummary.append("\n$savedCount tasks added to your Daily Planner!")
                    _toolOutput.value = UiState.Success(createdSummary.toString())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workflow architect error", e)
                _toolOutput.value = UiState.Error(e.localizedMessage ?: "Workflow Architect failed. Please retry.")
            }
        }
    }
}
