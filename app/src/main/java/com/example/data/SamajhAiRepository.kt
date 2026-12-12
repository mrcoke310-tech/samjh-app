package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.firebase.AppCheckAttestationException
import com.example.firebase.ensureValidAppCheckToken
import com.example.model.AiLanguage
import com.example.utils.AiTextFormatter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "SamajhAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class SamajhAiRepository {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = 4096
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isAppCheckFailure(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        return "app check" in message || "appcheck" in message
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isAppCheckFailure(e) || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        systemPrompt: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        return runPairWithFallback(primary, fallback, block)
    }

    private suspend fun <T> runPairWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        ensureValidAppCheckToken(forceRefresh = false).onFailure { err ->
            throw err
        }
        return try {
            executePair(primary, fallback, block)
        } catch (e: Exception) {
            if (!isAppCheckFailure(e)) {
                throw e
            }
            Log.w(TAG, "Server rejected App Check token; force-refreshing token and retrying once", e)
            val refreshResult = ensureValidAppCheckToken(forceRefresh = true)
            refreshResult.onFailure { refreshErr ->
                throw refreshErr
            }
            try {
                executePair(primary, fallback, block)
            } catch (retryErr: Exception) {
                if (isAppCheckFailure(retryErr)) {
                    throw AppCheckAttestationException(
                        "Firebase App Check rejected this app build (${retryErr.message ?: "invalid token"}). Please update to the latest APK built with Firebase App Check reCAPTCHA configuration.",
                        retryErr
                    )
                }
                throw retryErr
            }
        }
    }

    private suspend fun <T> executePair(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun baseSystemInstruction(aiLanguage: AiLanguage, domainHint: String = ""): String = """
        You are Nexora AI ("Next-Gen Intelligence. Effortless Clarity."), a futuristic, empathetic, and practical everyday AI workspace for students, developers, professionals, freelancers, and business owners.
        Language requirement: ${aiLanguage.promptInstruction}
        Accuracy & Honesty: Never fabricate facts, dates, amounts, or text that is not visible or stated. If something in a document or image is blurry, incomplete, or uncertain, clearly state that it is unclear.
        Formatting: Write super clean plain text with short section headings and the bullet dot (•). NEVER use raw Markdown characters like *, **, ###, ^, ~~, _, or backtick clutter in answers.
        ${if (domainHint.isNotBlank()) "Task context: $domainHint" else ""}
    """.trimIndent()

    fun streamChat(
        history: List<Pair<String, String>>,
        userMessage: String,
        aiLanguage: AiLanguage
    ): Flow<String> = flow {
        val systemPrompt = baseSystemInstruction(
            aiLanguage,
            "Provide conversational, helpful answers with thoughtful follow-up suggestions when helpful."
        )
        val chatHistory: List<Content> = history.map { (role, text) ->
            content(role = if (role == "USER") "user" else "model") { text(text) }
        }
        val fullReply = runWithFallback(systemPrompt) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiTextFormatter.cleanResponse(buffer.toString()))
                }
            }
            buffer.toString()
        }
        if (fullReply.isBlank()) {
            throw IllegalStateException("Nexora AI returned an empty response. Please retry.")
        }
    }

    fun streamTextGeneration(
        prompt: String,
        aiLanguage: AiLanguage,
        domainHint: String
    ): Flow<String> = flow {
        val systemPrompt = baseSystemInstruction(aiLanguage, domainHint)
        val fullText = runWithFallback(systemPrompt) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiTextFormatter.cleanResponse(buffer.toString()))
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Nexora AI returned an empty response. Please retry.")
        }
    }

    fun streamMultimodalAnalysis(
        bitmaps: List<Bitmap>,
        prompt: String,
        aiLanguage: AiLanguage,
        domainHint: String
    ): Flow<String> = flow {
        val systemPrompt = baseSystemInstruction(aiLanguage, domainHint)
        val multimodalContent = content {
            bitmaps.forEach { bitmap ->
                image(bitmap)
            }
            text(prompt)
        }
        val fullText = runWithFallback(systemPrompt) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiTextFormatter.cleanResponse(buffer.toString()))
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Could not extract a response from the provided media.")
        }
    }

    suspend fun generateQuickVoiceReply(
        history: List<Pair<String, String>>,
        spokenText: String,
        aiLanguage: AiLanguage
    ): String {
        val systemPrompt = baseSystemInstruction(
            aiLanguage,
            "Respond concisely and naturally as a spoken voice assistant (2-4 short sentences unless detail is asked). Never claim a reminder or task was created unless the user explicitly sees confirmation from the app."
        )
        val chatHistory: List<Content> = history.map { (role, text) ->
            content(role = if (role == "USER") "user" else "model") { text(text) }
        }
        val response = runWithFallback(systemPrompt) { model ->
            val chat = model.startChat(history = chatHistory)
            chat.sendMessage(spokenText)
        }
        return response.text?.takeIf { it.isNotBlank() }?.let { AiTextFormatter.cleanResponse(it) }
            ?: throw IllegalStateException("Voice assistant received an empty response.")
    }

    fun streamFuturisticTool(
        prompt: String,
        aiLanguage: AiLanguage,
        domainHint: String
    ): Flow<String> = flow {
        val systemPrompt = baseSystemInstruction(aiLanguage, domainHint)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.MEDIUM, systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.LOW, systemPrompt)
        val fullText = runPairWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiTextFormatter.cleanResponse(buffer.toString()))
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Nexora AI returned an empty analysis. Please retry.")
        }
    }

    fun streamCodeCopilot(
        language: String,
        mode: String,
        prompt: String,
        codeSnippet: String,
        aiLanguage: AiLanguage
    ): Flow<String> = flow {
        val systemPrompt = baseSystemInstruction(
            aiLanguage,
            "You are the Nexora AI Code Copilot. Deliver clean, production-quality $language code for the task '$mode', with concise step-by-step explanation and edge-case notes."
        )
        val composedPrompt = buildString {
            appendLine("Target Language/Stack: $language")
            appendLine("Action Mode: $mode")
            appendLine("Task / Question: ${prompt.trim()}")
            if (codeSnippet.isNotBlank()) {
                appendLine()
                appendLine("Provided Code:")
                appendLine(codeSnippet.trim())
            }
        }
        val fullText = runWithFallback(systemPrompt) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(composedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(AiTextFormatter.cleanResponse(buffer.toString(), preserveCodeBlocks = true))
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Code Copilot returned an empty response. Please retry.")
        }
    }

    suspend fun generateInteractiveQuizJson(
        topic: String,
        difficulty: String,
        questionCount: Int,
        aiLanguage: AiLanguage
    ): String {
        val quizItemSchema = Schema.obj(
            properties = mapOf(
                "question" to Schema.string(description = "Clear multiple choice question text"),
                "options" to Schema.array(
                    items = Schema.string(),
                    description = "Exactly 4 answer choices"
                ),
                "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                "explanation" to Schema.string(description = "Concise 1-2 sentence explanation of why the answer is correct")
            )
        )
        val quizSchema = Schema.obj(
            properties = mapOf(
                "quizTitle" to Schema.string(description = "Short title of the quiz"),
                "questions" to Schema.array(
                    items = quizItemSchema,
                    description = "List of multiple-choice questions"
                )
            )
        )
        val systemPrompt = """
            You are Nexora AI Quiz Architect.
            Generate accurate, engaging multiple-choice questions with 4 distinct options and a clear explanation.
            Language requirement: ${aiLanguage.promptInstruction}
        """.trimIndent()

        fun quizConfig(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }

        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPrompt) }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPrompt) }
        )

        val prompt = "Create a $difficulty level quiz on \"$topic\" with exactly $questionCount multiple-choice questions (4 options each)."
        val jsonString = runPairWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Quiz Arena returned an empty response. Please retry.")
        }
        return jsonString
    }

    suspend fun generateDailyBriefing(
        pendingTasks: List<String>,
        upcomingReminders: List<String>,
        aiLanguage: AiLanguage
    ): String {
        val systemPrompt = baseSystemInstruction(
            aiLanguage,
            "Give a concise, motivating Daily Briefing (3-5 bullet points): top priority focus, reminder alertness, and one practical productivity tip."
        )
        val prompt = buildString {
            appendLine("Create my personalized daily briefing.")
            appendLine("Pending tasks (${pendingTasks.size}): ${pendingTasks.take(8).joinToString("; ").ifBlank { "None" }}")
            appendLine("Upcoming reminders (${upcomingReminders.size}): ${upcomingReminders.take(8).joinToString("; ").ifBlank { "None" }}")
        }
        val response = runWithFallback(systemPrompt) { model ->
            model.generateContent(prompt)
        }
        return response.text?.takeIf { it.isNotBlank() }?.let { AiTextFormatter.cleanResponse(it) }
            ?: throw IllegalStateException("Unable to build daily briefing right now.")
    }

    suspend fun generateStructuredWorkflow(
        goal: String,
        aiLanguage: AiLanguage
    ): String {
        val systemPrompt = """
            You are the Nexora AI Workflow Architect.
            Return ONLY valid raw JSON (no markdown fences, no commentary) as an array of 4 to 6 actionable task objects:
            [{"title":"...","notes":"...","category":"PERSONAL|WORK|STUDY|BILLS|HEALTH|BUSINESS","priority":"LOW|MEDIUM|HIGH"}]
            Keep title <= 90 chars and notes <= 250 chars.
            Language for title and notes: ${aiLanguage.promptInstruction}
        """.trimIndent()
        val response = runWithFallback(systemPrompt) { model ->
            model.generateContent("Break down this goal into structured planner tasks: $goal")
        }
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Workflow Architect returned empty output.")
    }
}
