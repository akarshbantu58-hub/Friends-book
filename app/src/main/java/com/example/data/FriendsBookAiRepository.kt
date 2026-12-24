package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "FriendsBookAI"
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

data class AiCaptionResult(
    val caption: String,
    val hashtags: List<String>
)

class FriendsBookAiRepository {
    private val captionPackageSchema = Schema.obj(
        properties = mapOf(
            "caption" to Schema.string(description = "A crisp, natural social media caption"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 concise lowercase hashtags without the # symbol"
            )
        )
    )

    private val quickListSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.string(),
                description = "Short list of suggestions"
            )
        )
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryCaptionModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, captionPackageSchema)
    }
    private val fallbackCaptionModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, captionPackageSchema)
    }

    private val primaryListModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, quickListSchema)
    }
    private val fallbackListModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, quickListSchema)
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateCaptionAndHashtags(
        topic: String,
        tone: String = "Minimal & authentic"
    ): Result<AiCaptionResult> {
        return try {
            val prompt = "Write one engaging FriendsBook social post caption in a '$tone' tone about: $topic. " +
                "Keep the caption under 220 characters, warm and human, no clichés. " +
                "Provide 6 relevant lowercase hashtags without the # character."
            val rawJson = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
            val json = JSONObject(rawJson)
            val caption = json.getString("caption").trim()
            val tagsArray = json.getJSONArray("hashtags")
            val tags = (0 until tagsArray.length())
                .map { tagsArray.getString(it).trim().removePrefix("#").lowercase() }
                .filter { it.isNotBlank() }
                .take(8)
            Result.success(AiCaptionResult(caption = caption, hashtags = tags))
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Caption generation timed out", e)
            Result.failure(Exception("AI generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Caption generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun rewriteCaptionStreaming(
        draftCaption: String,
        style: String,
        onPartial: (String) -> Unit
    ): Result<String> {
        return try {
            val prompt = "Rewrite this social post caption in a '$style' voice. Return only the rewritten caption text (max 220 chars), no quotes:\n\n$draftCaption"
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onPartial(sb.toString())
                    }
                }
                sb.toString().trim()
            }
            if (result.isBlank()) {
                Result.failure(IllegalStateException("Model returned an empty rewrite."))
            } else {
                Result.success(result)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Rewrite timed out", e)
            Result.failure(Exception("Rewrite timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Rewrite failed", e)
            Result.failure(e)
        }
    }

    suspend fun suggestHashtags(caption: String): Result<List<String>> {
        return suggestStringList(
            "Suggest 8 concise, trending lowercase hashtags (without # symbol) for this FriendsBook post caption: \"$caption\""
        )
    }

    suspend fun suggestReplies(contextMessage: String): Result<List<String>> {
        return suggestStringList(
            "Generate 3 brief, friendly, natural DM/comment replies (max 10 words each) to this message on a social app: \"$contextMessage\""
        )
    }

    suspend fun suggestSearchIdeas(query: String): Result<List<String>> {
        return suggestStringList(
            "Suggest 5 concise photo discovery topics or hashtags (without #) related to \"$query\" for an Explore feed."
        )
    }

    private suspend fun suggestStringList(prompt: String): Result<List<String>> {
        return try {
            val rawJson = runWithFallback(primaryListModel, fallbackListModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Model returned empty suggestions."))
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val list = (0 until arr.length()).map { arr.getString(it).trim() }.filter { it.isNotBlank() }
            Result.success(list)
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Suggestions timed out", e)
            Result.failure(Exception("AI suggestions timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Suggestions failed", e)
            Result.failure(e)
        }
    }
}
