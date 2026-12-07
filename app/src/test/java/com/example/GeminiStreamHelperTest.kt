package com.example

import com.example.data.bible.GeminiStreamHelper
import com.example.data.bible.GeminiStreamOutcome
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GeminiStreamHelperTest {

    private fun sseResponse(request: okhttp3.Request, body: String): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("text/event-stream; charset=utf-8".toMediaType()))
            .build()
    }

    private fun jsonResponse(request: okhttp3.Request, body: String): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("application/json; charset=utf-8".toMediaType()))
            .build()
    }

    @Test
    fun zeroThinkingBudget_excludesFlashLite35ModelsThatRejectIt() {
        assertTrue(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-3.1-flash-lite-preview"))
        assertTrue(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-3-flash-preview"))
        assertTrue(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-3.1-flash-lite"))
        assertTrue(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-3.5-flash"))
        assertFalse(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-3.5-flash-lite"))
        assertFalse(GeminiStreamHelper.supportsZeroThinkingBudget("gemini-flash-lite-latest"))
        assertTrue(GeminiStreamHelper.supportsLowThinkingLevel("gemini-4-hydrogen"))
        assertTrue(GeminiStreamHelper.supportsLowThinkingLevel("gemini-3.8-flash"))

        val basePayload = """{"contents":[],"generationConfig":{"temperature":0.2,"maxOutputTokens":1200}}"""
        val hydrogenPayload = org.json.JSONObject(GeminiStreamHelper.buildModelPayload(basePayload, "gemini-4-hydrogen"))
        val hydrogenCfg = hydrogenPayload.getJSONObject("generationConfig")
        assertEquals("low", hydrogenCfg.getJSONObject("thinkingConfig").getString("thinkingLevel"))
        assertEquals(4096, hydrogenCfg.getInt("maxOutputTokens"))
    }

    @Test
    fun streamWithFallback_rejectsTruncatedSseWithoutFinishReasonAndResetsBuffer() = runBlocking {
        val emitted = StringBuilder()
        var resetCount = 0

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            when {
                url.contains("model-truncated:streamGenerateContent") -> {
                    // Simulates premature SSE EOF mid-sentence with no finishReason
                    val partialSse = """
                        data: {"candidates":[{"content":{"parts":[{"text":"En relación con el concepto del «yugo» ("}],"role":"model"},"index":0}]}

                    """.trimIndent() + "\n"
                    sseResponse(req, partialSse)
                }
                url.contains("model-complete:streamGenerateContent") -> {
                    val completeSse = """
                        data: {"candidates":[{"content":{"parts":[{"text":"1. Respuesta completa. "}],"role":"model"},"index":0}]}

                        data: {"candidates":[{"content":{"parts":[{"text":"Conclusión fiel."}],"role":"model"},"finishReason":"STOP","index":0}]}

                    """.trimIndent() + "\n"
                    sseResponse(req, completeSse)
                }
                else -> sseResponse(req, "")
            }
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val basePayload = """{"contents":[],"generationConfig":{"temperature":0.2,"maxOutputTokens":8192}}"""

        val outcome = GeminiStreamHelper.streamWithFallback(
            client = client,
            apiKey = "test-key",
            baseRequestJson = basePayload,
            tag = "Test",
            models = listOf("model-truncated", "model-complete"),
            onReset = {
                resetCount++
                emitted.setLength(0)
            },
            onChunk = { chunk -> emitted.append(chunk) }
        )

        assertTrue(outcome is GeminiStreamOutcome.Success)
        val success = outcome as GeminiStreamOutcome.Success
        assertEquals("model-complete", success.modelName)
        assertEquals("1. Respuesta completa. Conclusión fiel.", success.text)
        assertEquals("1. Respuesta completa. Conclusión fiel.", emitted.toString())
        assertEquals(1, resetCount)
    }

    @Test
    fun streamWithFallback_fallsBackToNonStreamingWhenAllStreamsDrop() = runBlocking {
        val emitted = StringBuilder()
        var resetCount = 0

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            if (url.contains(":streamGenerateContent")) {
                val droppedSse = """
                    data: {"candidates":[{"content":{"parts":[{"text":"Fragmento cortado "}],"role":"model"},"index":0}]}

                """.trimIndent() + "\n"
                sseResponse(req, droppedSse)
            } else {
                val completeJson = """
                    {"candidates":[{"content":{"parts":[{"text":"Explicación completa vía generateContent."}],"role":"model"},"finishReason":"STOP","index":0}]}
                """.trimIndent()
                jsonResponse(req, completeJson)
            }
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val basePayload = """{"contents":[],"generationConfig":{"temperature":0.2,"maxOutputTokens":8192}}"""

        val outcome = GeminiStreamHelper.streamWithFallback(
            client = client,
            apiKey = "test-key",
            baseRequestJson = basePayload,
            tag = "Test",
            models = listOf("gemini-3.1-flash-lite-preview"),
            onReset = {
                resetCount++
                emitted.setLength(0)
            },
            onChunk = { chunk -> emitted.append(chunk) }
        )

        assertTrue(outcome is GeminiStreamOutcome.Success)
        val success = outcome as GeminiStreamOutcome.Success
        assertEquals("Explicación completa vía generateContent.", success.text)
        assertEquals("Explicación completa vía generateContent.", emitted.toString())
        assertTrue(resetCount >= 1)
    }

    @Test
    fun streamWithFallback_buffersConsecutiveFallbacksAndResetsOnlyOnce() = runBlocking {
        val emitted = StringBuilder()
        var resetCount = 0

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            when {
                url.contains("model-1:streamGenerateContent") -> {
                    sseResponse(
                        req,
                        """data: {"candidates":[{"content":{"parts":[{"text":"Parcial modelo 1 "}],"role":"model"},"index":0}]}""" + "\n\n"
                    )
                }
                url.contains("model-2:streamGenerateContent") -> {
                    sseResponse(
                        req,
                        """data: {"candidates":[{"content":{"parts":[{"text":"Parcial modelo 2 "}],"role":"model"},"index":0}]}""" + "\n\n"
                    )
                }
                url.contains("model-3:streamGenerateContent") -> {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Unavailable")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .build()
                }
                url.contains("model-4:streamGenerateContent") -> {
                    val completeSse = """
                        data: {"candidates":[{"content":{"parts":[{"text":"Respuesta final "}],"role":"model"},"index":0}]}

                        data: {"candidates":[{"content":{"parts":[{"text":"completa."}],"role":"model"},"finishReason":"STOP","index":0}]}

                    """.trimIndent() + "\n"
                    sseResponse(req, completeSse)
                }
                else -> sseResponse(req, "")
            }
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val basePayload = """{"contents":[],"generationConfig":{"temperature":0.2,"maxOutputTokens":8192}}"""

        val outcome = GeminiStreamHelper.streamWithFallback(
            client = client,
            apiKey = "test-key",
            baseRequestJson = basePayload,
            tag = "Test",
            models = listOf("model-1", "model-2", "model-3", "model-4"),
            onReset = {
                resetCount++
                emitted.setLength(0)
            },
            onChunk = { chunk -> emitted.append(chunk) }
        )

        assertTrue(outcome is GeminiStreamOutcome.Success)
        val success = outcome as GeminiStreamOutcome.Success
        assertEquals("model-4", success.modelName)
        assertEquals("Respuesta final completa.", success.text)
        assertEquals("Respuesta final completa.", emitted.toString())
        assertEquals(1, resetCount)
    }

    @Test
    fun streamWithFallback_preservesSubstantialPartialWhenAllSubsequentModelsFail() = runBlocking {
        val emitted = StringBuilder()
        var resetCount = 0
        val substantialPartial = "A".repeat(260)

        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            if (url.contains("model-partial:streamGenerateContent")) {
                sseResponse(
                    req,
                    """data: {"candidates":[{"content":{"parts":[{"text":"$substantialPartial"}],"role":"model"},"index":0}]}""" + "\n\n"
                )
            } else {
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Unavailable")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
        }

        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val basePayload = """{"contents":[],"generationConfig":{"temperature":0.2,"maxOutputTokens":8192}}"""

        val outcome = GeminiStreamHelper.streamWithFallback(
            client = client,
            apiKey = "test-key",
            baseRequestJson = basePayload,
            tag = "Test",
            models = listOf("model-partial", "model-unavailable"),
            onReset = {
                resetCount++
                emitted.setLength(0)
            },
            onChunk = { chunk -> emitted.append(chunk) }
        )

        assertTrue(outcome is GeminiStreamOutcome.Success)
        val success = outcome as GeminiStreamOutcome.Success
        assertEquals("model-partial", success.modelName)
        assertEquals(substantialPartial, success.text)
        assertEquals(substantialPartial, emitted.toString())
        assertEquals(0, resetCount)
    }

    @Test
    fun parseSseDataLine_handlesExplicitJsonNullFinishReason() {
        val line = """{"candidates":[{"content":{"parts":[{"text":"Hola"}],"role":"model"},"finishReason":null,"index":0}]}"""
        val parsed = GeminiStreamHelper.parseSseDataLine(line)
        assertEquals("Hola", parsed?.textDelta)
        assertNull(parsed?.finishReason)
    }
}
