package com.example.data.bible

import android.util.Log
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

internal sealed class GeminiStreamOutcome {
    data class Success(val text: String, val modelName: String) : GeminiStreamOutcome()
    data class Exhausted(val lastHttpCode: Int, val lastErrorMessage: String) : GeminiStreamOutcome()
}

internal object GeminiStreamHelper {

    val FREE_TIER_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-flash-lite-latest",
        "gemini-3-flash-preview",
        "gemini-3.1-flash-lite-preview",
        "gemini-3.1-flash-lite"
    )

    val NON_STREAM_FALLBACK_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-flash-lite-latest",
        "gemini-3-flash-preview",
        "gemini-3.1-flash-lite-preview"
    )

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    fun supportsZeroThinkingBudget(modelName: String): Boolean {
        return modelName.contains("gemini-3-flash") ||
            modelName.contains("gemini-3.1-flash-lite") ||
            (modelName.contains("gemini-3.5-flash") && !modelName.contains("lite"))
    }

    fun supportsLowThinkingLevel(modelName: String): Boolean {
        return modelName.contains("gemini-4-hydrogen") ||
            modelName.contains("gemini-3.8-flash")
    }

    fun buildModelPayload(baseRequestJson: String, modelName: String): String {
        val json = JSONObject(baseRequestJson)
        val genCfg = json.optJSONObject("generationConfig")
        if (supportsLowThinkingLevel(modelName)) {
            genCfg?.put(
                "thinkingConfig",
                JSONObject().apply { put("thinkingLevel", "low") }
            )
            if (genCfg != null && genCfg.optInt("maxOutputTokens", 0) < 4096) {
                genCfg.put("maxOutputTokens", 4096)
            }
        } else if (supportsZeroThinkingBudget(modelName)) {
            genCfg?.put(
                "thinkingConfig",
                JSONObject().apply { put("thinkingBudget", 0) }
            )
        }
        return json.toString()
    }

    internal data class SseLineResult(
        val textDelta: String,
        val finishReason: String?
    )

    internal fun parseSseDataLine(jsonStr: String): SseLineResult? {
        if (jsonStr.isBlank() || jsonStr == "[DONE]") return null
        val jsonObj = JSONObject(jsonStr)
        val candidates = jsonObj.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val firstCandidate = candidates.getJSONObject(0)
        val finishReason = if (firstCandidate.isNull("finishReason")) {
            null
        } else {
            firstCandidate.optString("finishReason", "").takeIf { it.isNotBlank() && it != "null" }
        }
        val content = firstCandidate.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val deltaBuilder = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (!part.optBoolean("thought", false)) {
                    val chunkText = part.optString("text", "")
                    if (chunkText.isNotEmpty()) {
                        deltaBuilder.append(chunkText)
                    }
                }
            }
        }
        return SseLineResult(textDelta = deltaBuilder.toString(), finishReason = finishReason)
    }

    internal fun extractNonStreamResponse(responseBody: String): SseLineResult? {
        if (responseBody.isBlank()) return null
        val jsonObj = JSONObject(responseBody)
        val candidates = jsonObj.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val firstCandidate = candidates.getJSONObject(0)
        val finishReason = if (firstCandidate.isNull("finishReason")) {
            null
        } else {
            firstCandidate.optString("finishReason", "").takeIf { it.isNotBlank() && it != "null" }
        }
        val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts") ?: return null
        val textBuilder = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            if (!part.optBoolean("thought", false)) {
                val partText = part.optString("text", "")
                if (partText.isNotEmpty()) {
                    textBuilder.append(partText)
                }
            }
        }
        return SseLineResult(textDelta = textBuilder.toString(), finishReason = finishReason)
    }

    suspend fun streamWithFallback(
        client: OkHttpClient,
        apiKey: String,
        baseRequestJson: String,
        tag: String,
        models: List<String> = FREE_TIER_MODELS,
        chunkTransform: (String) -> String = { it },
        onReset: (suspend () -> Unit)? = null,
        onChunk: suspend (String) -> Unit
    ): GeminiStreamOutcome {
        var lastHttpCode = 0
        var lastErrorMessage = ""
        var bestMaxTokensResult: GeminiStreamOutcome.Success? = null
        var hasEmittedToUi = false
        var uiDisplayedText = ""
        var bestPartialResult: GeminiStreamOutcome.Success? = null

        for (modelName in models) {
            val modelAccumulated = StringBuilder()
            var emittedAnyChunk = false
            val streamLiveToUi = !hasEmittedToUi
            var finishReason: String? = null
            try {
                val payload = buildModelPayload(baseRequestJson, modelName)
                val requestBody = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
                val url = "$BASE_URL/$modelName:streamGenerateContent?alt=sse&key=$apiKey"

                val httpRequest = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", apiKey)
                    .addHeader("Accept", "text/event-stream")
                    .post(requestBody)
                    .build()

                client.newCall(httpRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        val responseBody = response.body
                        if (responseBody != null) {
                            BufferedReader(InputStreamReader(responseBody.byteStream(), Charsets.UTF_8)).use { reader ->
                                var line: String?
                                while (reader.readLine().also { line = it } != null) {
                                    val currentLine = line?.trim() ?: continue
                                    if (!currentLine.startsWith("data:")) continue
                                    val jsonStr = currentLine.removePrefix("data:").trim()
                                    if (jsonStr.isEmpty() || jsonStr == "[DONE]") continue
                                    try {
                                        val parsed = parseSseDataLine(jsonStr) ?: continue
                                        if (parsed.finishReason != null) {
                                            finishReason = parsed.finishReason
                                        }
                                        if (parsed.textDelta.isNotEmpty()) {
                                            val transformed = chunkTransform(parsed.textDelta)
                                            if (transformed.isNotEmpty()) {
                                                modelAccumulated.append(transformed)
                                                if (streamLiveToUi) {
                                                    emittedAnyChunk = true
                                                    hasEmittedToUi = true
                                                    onChunk(transformed)
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Log.w(tag, "Error parsing SSE chunk from $modelName: ${e.message}")
                                    }
                                }
                            }
                        }

                        val accumulatedText = modelAccumulated.toString()
                        if (emittedAnyChunk) {
                            uiDisplayedText = accumulatedText
                        }

                        if (finishReason == "STOP" && accumulatedText.isNotBlank()) {
                            if (!emittedAnyChunk) {
                                if (hasEmittedToUi) {
                                    onReset?.invoke()
                                }
                                onChunk(accumulatedText)
                            }
                            Log.i(tag, "Response streamed completely with model: $modelName")
                            return GeminiStreamOutcome.Success(accumulatedText, modelName)
                        }

                        if (finishReason == "MAX_TOKENS" && accumulatedText.isNotBlank()) {
                            if (accumulatedText.length >= 400) {
                                if (!emittedAnyChunk) {
                                    if (hasEmittedToUi) {
                                        onReset?.invoke()
                                    }
                                    onChunk(accumulatedText)
                                }
                                Log.i(tag, "Returning substantial MAX_TOKENS response (${accumulatedText.length} chars) from $modelName")
                                return GeminiStreamOutcome.Success(accumulatedText, modelName)
                            }
                            Log.w(tag, "Model $modelName hit MAX_TOKENS (${accumulatedText.length} chars); checking next fallback...")
                            if (accumulatedText.length > (bestMaxTokensResult?.text?.length ?: 0)) {
                                bestMaxTokensResult = GeminiStreamOutcome.Success(accumulatedText, modelName)
                            }
                        } else {
                            Log.w(
                                tag,
                                "Model $modelName stream ended incomplete (finishReason=$finishReason, chars=${accumulatedText.length}); trying next fallback..."
                            )
                        }

                        if (accumulatedText.isNotBlank() && accumulatedText.length > (bestPartialResult?.text?.length ?: 0)) {
                            bestPartialResult = GeminiStreamOutcome.Success(accumulatedText, modelName)
                        }
                    } else {
                        lastHttpCode = response.code
                        lastErrorMessage = response.body?.string() ?: ""
                        Log.w(tag, "Model $modelName stream returned HTTP ${response.code}: $lastErrorMessage")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(tag, "Exception streaming with model $modelName: ${e.message}")
                val partial = modelAccumulated.toString()
                if (partial.isNotEmpty()) {
                    if (emittedAnyChunk) {
                        uiDisplayedText = partial
                    }
                    if (partial.length > (bestPartialResult?.text?.length ?: 0)) {
                        bestPartialResult = GeminiStreamOutcome.Success(partial, modelName)
                    }
                }
            }
        }

        // Non-streaming fallback in case SSE connections were dropped or unstable on the network
        val nonStreamClient = client.newBuilder()
            .readTimeout(35, TimeUnit.SECONDS)
            .build()
        for (modelName in NON_STREAM_FALLBACK_MODELS) {
            try {
                val payload = buildModelPayload(baseRequestJson, modelName)
                val requestBody = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
                val url = "$BASE_URL/$modelName:generateContent?key=$apiKey"

                val httpRequest = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", apiKey)
                    .post(requestBody)
                    .build()

                nonStreamClient.newCall(httpRequest).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful && bodyStr.isNotBlank()) {
                        val parsed = extractNonStreamResponse(bodyStr)
                        val transformed = parsed?.textDelta?.let(chunkTransform).orEmpty()
                        if (parsed?.finishReason == "STOP" && transformed.isNotBlank()) {
                            Log.i(tag, "Response completed via non-streaming fallback with model: $modelName")
                            if (hasEmittedToUi) {
                                onReset?.invoke()
                            }
                            onChunk(transformed)
                            return GeminiStreamOutcome.Success(transformed, modelName)
                        }
                        if (parsed?.finishReason == "MAX_TOKENS" && transformed.length > (bestMaxTokensResult?.text?.length ?: 0)) {
                            bestMaxTokensResult = GeminiStreamOutcome.Success(transformed, modelName)
                        }
                    } else if (!response.isSuccessful) {
                        lastHttpCode = response.code
                        lastErrorMessage = bodyStr
                        Log.w(tag, "Model $modelName non-stream returned HTTP ${response.code}: $bodyStr")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(tag, "Exception in non-streaming fallback with $modelName: ${e.message}")
            }
        }

        if (bestMaxTokensResult != null) {
            val best = bestMaxTokensResult!!
            if (hasEmittedToUi && uiDisplayedText != best.text) {
                onReset?.invoke()
                onChunk(best.text)
            } else if (!hasEmittedToUi) {
                onChunk(best.text)
            }
            return best
        }

        if (bestPartialResult != null && bestPartialResult!!.text.length >= 250) {
            val bestPartial = bestPartialResult!!
            if (hasEmittedToUi && uiDisplayedText != bestPartial.text) {
                onReset?.invoke()
                onChunk(bestPartial.text)
            } else if (!hasEmittedToUi) {
                onChunk(bestPartial.text)
            }
            return bestPartial
        }

        return GeminiStreamOutcome.Exhausted(lastHttpCode, lastErrorMessage)
    }
}
