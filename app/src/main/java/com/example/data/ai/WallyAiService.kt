package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "WallyAiService"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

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

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class WallyAiService {

    private fun buildSystemInstruction(): Content = content {
        text(
            "You are Wally, a practical personal finance helper. " +
                "Give short, clear, actionable advice tailored to the user's currency, income, budget goal, and category spending. " +
                "Use 3-5 concise bullet points with real numbers from their context."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 768
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction()
        )

    // Use ultra-fast Flash-Lite with MINIMAL thinking for responsive interactive chat & tips
    private val fastPrimaryModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(fastPrimaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fast primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Fast primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildAlternatingHistory(history: List<ChatTurn>): List<Content> {
        val cleaned = mutableListOf<ChatTurn>()
        for (turn in history.takeLast(8)) {
            if (turn.text.isBlank()) continue
            if (cleaned.isEmpty()) {
                // Gemini chat history must start with a user turn
                if (turn.isUser) cleaned.add(turn)
            } else if (cleaned.last().isUser != turn.isUser) {
                cleaned.add(turn)
            }
        }
        // History passed before sendMessageStream() must end with a model turn so the new user prompt alternates cleanly
        if (cleaned.lastOrNull()?.isUser == true) {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
    }

    fun streamFinancialChat(
        history: List<ChatTurn>,
        userMessage: String,
        financialContext: String
    ): Flow<String> = flow {
        val promptWithContext = buildString {
            appendLine("[Monthly Snapshot]")
            appendLine(financialContext)
            appendLine()
            appendLine("[Question]")
            append(userMessage)
        }

        val firebaseHistory = buildAlternatingHistory(history)

        var emittedAny = false
        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = firebaseHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emittedAny = true
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (!emittedAny && fullText.isNotBlank()) {
            emit(fullText)
        }
    }

    fun streamSavingsOptimizationTips(financialContext: String): Flow<String> = flow {
        val prompt = buildString {
            appendLine("Give 3 short, practical tips to optimize savings for this month:")
            appendLine(financialContext)
        }
        var emittedAny = false
        val fullText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emittedAny = true
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (!emittedAny && fullText.isNotBlank()) {
            emit(fullText)
        }
    }
}
