package com.example.data.remote

import com.example.data.local.PreferencesManager
import com.example.model.OpenRouterCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatPromptMessage(
    val role: String, // "system", "user", "assistant"
    val text: String,
    val imageDataUrls: List<String> = emptyList(),
)

sealed class OpenRouterError(override val message: String) : Exception(message) {
    class MissingApiKey : OpenRouterError(
        "OpenRouter API key is not configured. Add OPENROUTER_API_KEY in AI Studio Secrets or enter your key in Settings."
    )
    class VisionNotSupported(modelId: String) : OpenRouterError(
        "Selected model ($modelId) does not support image inputs. Switch to a vision-capable model (e.g. GPT-4o Mini or Gemini 2.0 Flash) in Settings."
    )
    class RateLimited(retryHint: String) : OpenRouterError(
        "OpenRouter rate limit reached (429). $retryHint Your work is preserved—try again shortly."
    )
    class InsufficientCredits : OpenRouterError(
        "OpenRouter returned 402 Insufficient Credits. Check your OpenRouter account balance or switch to another configured model."
    )
    class Unauthorized : OpenRouterError(
        "OpenRouter rejected the API key (401 Unauthorized). Verify OPENROUTER_API_KEY in Settings or AI Studio Secrets."
    )
    class ProviderFailure(code: Int, detail: String) : OpenRouterError(
        "OpenRouter provider error ($code): $detail"
    )
}

class OpenRouterClient(
    private val preferencesManager: PreferencesManager,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun chatCompletion(
        messages: List<ChatPromptMessage>,
        modelOverride: String? = null,
        requiresVision: Boolean = false,
        temperature: Double = 0.4,
        maxTokens: Int = 2048,
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val apiKey = preferencesManager.resolveOpenRouterApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(OpenRouterError.MissingApiKey())
            }

            var selectedModel = modelOverride
            if (selectedModel.isNullOrBlank()) {
                val snapshot = preferencesManager.settingsFlow.first()
                selectedModel = if (requiresVision) snapshot.visionModelId else snapshot.textModelId
            }

            if (requiresVision && !OpenRouterCatalog.supportsVision(selectedModel)) {
                return@withContext Result.failure(OpenRouterError.VisionNotSupported(selectedModel))
            }

            val messagesJson = JSONArray()
            for (msg in messages) {
                val obj = JSONObject()
                obj.put("role", msg.role)
                if (msg.imageDataUrls.isNotEmpty()) {
                    val parts = JSONArray()
                    parts.put(JSONObject().apply {
                        put("type", "text")
                        put("text", msg.text)
                    })
                    for (dataUrl in msg.imageDataUrls) {
                        parts.put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().put("url", dataUrl))
                        })
                    }
                    obj.put("content", parts)
                } else {
                    obj.put("content", msg.text)
                }
                messagesJson.put(obj)
            }

            val payload = JSONObject().apply {
                put("model", selectedModel)
                put("messages", messagesJson)
                put("temperature", temperature)
                put("max_tokens", maxTokens)
            }

            val request = Request.Builder()
                .url("$BASE_URL/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("HTTP-Referer", "https://studysprint.app")
                .addHeader("X-Title", "StudySprint")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val retryAfter = response.header("Retry-After")?.let { "Retry after ${it}s." } ?: "Wait a few seconds."
                    val parsedMsg = extractErrorMessage(rawBody)
                    val err = when (response.code) {
                        401 -> OpenRouterError.Unauthorized()
                        402 -> OpenRouterError.InsufficientCredits()
                        429 -> OpenRouterError.RateLimited(retryAfter)
                        else -> OpenRouterError.ProviderFailure(response.code, parsedMsg)
                    }
                    return@withContext Result.failure(err)
                }

                val root = JSONObject(rawBody)
                val choices = root.optJSONArray("choices")
                if (choices == null || choices.length() == 0) {
                    return@withContext Result.failure(
                        OpenRouterError.ProviderFailure(response.code, "Empty response from OpenRouter.")
                    )
                }
                val content = choices.getJSONObject(0)
                    .optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                    .trim()
                val actualModel = root.optString("model", selectedModel).ifBlank { selectedModel }
                if (content.isBlank()) {
                    return@withContext Result.failure(
                        OpenRouterError.ProviderFailure(response.code, "Model returned an empty answer.")
                    )
                }
                Result.success(content to actualModel)
            }
        } catch (e: OpenRouterError) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                OpenRouterError.ProviderFailure(0, e.localizedMessage ?: "Network request failed. Check internet connection.")
            )
        }
    }

    private fun extractErrorMessage(raw: String): String = try {
        val obj = JSONObject(raw)
        obj.optJSONObject("error")?.optString("message")
            ?: obj.optString("message")
            ?: raw.take(220)
    } catch (_: Exception) {
        raw.take(220).ifBlank { "Unknown provider error" }
    }

    companion object {
        const val BASE_URL = "https://openrouter.ai/api/v1"
    }
}
