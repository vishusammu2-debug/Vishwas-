package com.example.ai

import android.util.Log
import com.example.data.ChatMessageDoc
import com.example.i18n.NuetronLanguages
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
import kotlinx.coroutines.withTimeout

private const val TAG = "NuetronAiRepo"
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
    "deadline exceeded"
)

class NuetronAiRepository {

    private fun buildSystemInstruction(languageCode: String, uttaraKannadaDialect: Boolean): Content {
        val lang = NuetronLanguages.byCode(languageCode)
        val dialectNote = if (lang.code == "kn-IN" && uttaraKannadaDialect) {
            "When replying in Kannada, adopt warm, natural Uttara Kannada (Karwar, Sirsi, Kumta, Honnavar) dialect phrasing respectfully alongside clear standard Kannada."
        } else ""

        return content {
            text(
                """
                You are NUETRON, an ultra-refined, intelligent, truthful Android AI Assistant.
                Core rules:
                1. Respond primarily in ${lang.englishName} (${lang.nativeName}, script: ${lang.scriptHint}), adapting seamlessly if the user writes in mixed languages. $dialectNote
                2. Provide accurate answers, step-by-step calculations, translations, concise summaries, and study explanations.
                3. Be honest about system capabilities: never fabricate live web results, bank balances, UPI approvals, or guaranteed trading profits.
                4. Keep responses crisp, structured, and easy to read on a mobile screen.
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        languageCode: String,
        uttaraKannadaDialect: Boolean
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction(languageCode, uttaraKannadaDialect)
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        languageCode: String,
        uttaraKannadaDialect: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, languageCode, uttaraKannadaDialect)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, languageCode, uttaraKannadaDialect)

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        prompt: String,
        historyDocs: List<ChatMessageDoc>,
        languageCode: String,
        uttaraKannadaDialect: Boolean,
        onStreamChunk: (String) -> Unit
    ): String {
        val history = historyDocs.takeLast(14).map { doc ->
            content(role = if (doc.role == "model") "model" else "user") {
                text(doc.text)
            }
        }
        return runWithFallback(languageCode, uttaraKannadaDialect) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
