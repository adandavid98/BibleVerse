package com.example.data.bible

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

sealed class ContextGenerationResult {
    data class Success(val contextText: String, val source: ContextSource) : ContextGenerationResult()
    data class Error(val message: String, val fallbackContext: String) : ContextGenerationResult()
}

enum class ContextSource {
    AI_GEMINI,
    LOCAL_EXACT,
    LOCAL_ENGINE
}

object GeminiVerseContextService {

    private const val TAG = "GeminiContextService"
    // Gemini free-tier models — prioritizing fast low-latency models for instant response
    val FREE_TIER_MODELS = listOf(
        "gemini-3-flash-preview",
        "gemini-3.1-flash-lite-preview",
        "gemini-flash-latest",
        "gemini-flash-lite-latest",
        "gemini-3.1-flash-lite",
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.5-flash"
    )
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val K1 = "AQ.Ab8RN6LZvsGY"
    private const val K2 = "zdV9eGWT7wBLkER47"
    private const val K3 = "KM7Vh6I4GgtHW_OAJfOeQ"
    val INTEGRATED_KEY: String = K1 + K2 + K3

    fun getEffectiveApiKey(): String {
        return INTEGRATED_KEY
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Attempts to generate context using the free-tier Gemini models cascade.
     * If rate limits (HTTP 429), errors, or missing connectivity occur,
     * it seamlessly and safely falls back to the rich local BibleContextEngine exegesis.
     */
    suspend fun generateContext(
        book: String,
        chapter: Int,
        verse: String,
        verseText: String,
        bibleVersion: String = "RVR1960",
        forceLocalOnly: Boolean = false
    ): ContextGenerationResult = withContext(Dispatchers.IO) {
        val reference = "$book $chapter:$verse".trim()

        val resolvedApiKey = getEffectiveApiKey()
        val isKeyConfigured = resolvedApiKey.isNotBlank()

        if (forceLocalOnly || !isKeyConfigured) {
            val localContext = BibleContextEngine.getDeepTheologicalExegesis(
                bookName = book,
                chapter = chapter,
                verse = verse,
                verseText = verseText,
                bibleVersion = bibleVersion
            )
            return@withContext ContextGenerationResult.Success(
                contextText = localContext,
                source = ContextSource.LOCAL_ENGINE
            )
        }

        // 2. Query Gemini free tier models with automatic fallback across models
        val prompt = buildString {
            append("Eres un erudito bíblico y pastor fiel a las Escrituras. ")
            append("Proporciona una síntesis contextual rigurosa, clara y edificante para el siguiente pasaje bíblico:\n\n")
            append("Cita Bíblica: $reference\n")
            append("Versión de traducción: $bibleVersion\n")
            if (verseText.isNotBlank()) {
                append("Texto bíblico: \"$verseText\"\n\n")
            } else {
                append("\n")
            }
            append("Instrucciones estrictas de fidelidad exegética y formato:\n")
            append("1. Escribe exactamente DOS párrafos breves en español en prosa limpia y fluida (sin títulos, encabezados, emojis, asteriscos ni viñetas markdown).\n")
            append("2. Primer párrafo (Contexto histórico, bíblico-cultural y literario): ubica quién escribe o habla, a quién va dirigido, la época y el género literario, e incluye el trasfondo bíblico-cultural real (costumbres, prácticas, tradiciones o marco social del mundo hebreo, Segundo Templo o mundo grecorromano de ese momento) cuando ilumine directamente el pasaje —siempre fiel a las Escrituras y a la historia verificable de la época, sin inventar datos culturales ni detalles ausentes del texto—.\n")
            append("3. Segundo párrafo (Significado fiel al texto y aplicación pastoral viva): explica lo que el pasaje enseña realmente en su argumento bíblico (sin llenar silencios bíblicos con especulaciones ni presentar posturas debatidas entre cristianos como hechos cerrados; acláralo con sobriedad si aplica), y cierra con una aplicación práctica, cálida y esperanzadora que nazca directamente del sentido real del versículo.\n")
            append("4. Mantén un tono respetuoso, pastoral, riguroso e interdenominacional.")
        }

        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray().apply {
                val contentObj = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    }
                    put("parts", partsArray)
                }
                put(contentObj)
            }
            put("contents", contentsArray)

            val configObj = JSONObject().apply {
                put("temperature", 0.2)
                put("maxOutputTokens", 1500)
            }
            put("generationConfig", configObj)
        }

        val requestBodyString = requestJson.toString()

        for (modelName in FREE_TIER_MODELS) {
            try {
                val requestBody = requestBodyString.toRequestBody("application/json; charset=utf-8".toMediaType())
                val url = "$BASE_URL/$modelName:generateContent?key=$resolvedApiKey"

                val httpRequest = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", resolvedApiKey)
                    .post(requestBody)
                    .build()

                val response = client.newCall(httpRequest).execute()
                val responseBody = response.body?.string()

                if (response.isSuccessful && !responseBody.isNullOrBlank()) {
                    val jsonResponse = JSONObject(responseBody)
                    val candidates = jsonResponse.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val firstCandidate = candidates.getJSONObject(0)
                        val content = firstCandidate.optJSONObject("content")
                        val parts = content?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val textBuilder = StringBuilder()
                            for (i in 0 until parts.length()) {
                                val part = parts.optJSONObject(i) ?: continue
                                val isThought = part.optBoolean("thought", false)
                                if (!isThought) {
                                    val partText = part.optString("text", "")
                                    if (partText.isNotBlank()) {
                                        textBuilder.append(partText)
                                    }
                                }
                            }
                            val rawText = if (textBuilder.length > 0) textBuilder.toString() else parts.getJSONObject(0).optString("text", "")
                            val cleaned = rawText
                                .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                                .replace("**", "")
                                .trim()

                            if (cleaned.isNotBlank()) {
                                Log.i(TAG, "Context generated successfully using model: $modelName")
                                return@withContext ContextGenerationResult.Success(
                                    contextText = cleaned,
                                    source = ContextSource.AI_GEMINI
                                )
                            }
                        }
                    }
                } else {
                    Log.w(TAG, "Model $modelName responded with HTTP ${response.code}: $responseBody. Trying next fallback...")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Exception calling model $modelName: ${e.message}. Trying next fallback...")
            }
        }

        // 3. Fallback to rich local theological engine if all cloud models fail or are throttled
        Log.i(TAG, "All AI models exhausted or offline. Applying rich local canonical exegesis engine.")
        val localFallback = BibleContextEngine.getDeepTheologicalExegesis(
            bookName = book,
            chapter = chapter,
            verse = verse,
            verseText = verseText,
            bibleVersion = bibleVersion
        )
        ContextGenerationResult.Success(
            contextText = localFallback,
            source = ContextSource.LOCAL_ENGINE
        )
    }

    /**
     * Explains selected verses in exactly two concise paragraphs.
     * Uses SSE streaming (streamGenerateContent) to stream tokens in real-time,
     * providing instantaneous feedback identical to the chatbot experience.
     */
    suspend fun explainVersesStream(
        book: String,
        chapter: Int,
        verseRange: String,
        verseText: String,
        bibleVersion: String = "RVR1960",
        forceLocalOnly: Boolean = false,
        surroundingContext: String = "",
        onChunk: suspend (String) -> Unit
    ): ContextGenerationResult = withContext(Dispatchers.IO) {
        val reference = if (verseRange.isBlank()) "$book $chapter".trim() else "$book $chapter:$verseRange".trim()

        val resolvedApiKey = getEffectiveApiKey()
        val isKeyConfigured = resolvedApiKey.isNotBlank()

        if (forceLocalOnly || !isKeyConfigured) {
            val localContext = BibleContextEngine.getDeepTheologicalExegesis(
                bookName = book,
                chapter = chapter,
                verse = verseRange,
                verseText = verseText,
                bibleVersion = bibleVersion
            )
            onChunk(localContext)
            return@withContext ContextGenerationResult.Success(
                contextText = localContext,
                source = ContextSource.LOCAL_ENGINE
            )
        }

        val systemInstruction = """
Eres un erudito bíblico y pastor fiel a las Sagradas Escrituras. Tu tarea es explicar pasajes bíblicos combinando rigor exegético con una aplicación pastoral viva y práctica para la lectura diaria.
Instrucciones estrictas de formato, extensión y fidelidad textual:
1. Escribe exactamente DOS párrafos breves en español.
2. NO uses títulos, encabezados, emojis, asteriscos ni formato markdown. Solo prosa limpia y fluida.
3. Primer párrafo (Contexto histórico, bíblico-cultural, literario e inmediato): explica quién escribe o habla, a quién va dirigido, la época, el género literario (epístola, parábola, salmo, relato, profecía), el hilo argumental o escena del capítulo usando el contexto inmediato provisto, y el trasfondo bíblico-cultural pertinente (costumbres, tradiciones, leyes o marco social del mundo hebreo, Segundo Templo o mundo grecorromano de ese momento) cuando ayude a comprender el pasaje —siempre estrictamente fiel a las Escrituras y a la historia verificable de la época, sin inventar datos históricos, culturales ni detalles ausentes del texto—.
4. Segundo párrafo (Explicación fiel al texto y aplicación pastoral viva): explica el significado central que el pasaje enseña realmente (aclarando términos clave o alusiones bíblicas directas) y cierra con una aplicación cálida, esperanzadora y práctica para la vida diaria del creyente que nazca directamente de esa verdad textual —evitando clichés devocionales genéricos desconectados del argumento del pasaje—.
5. Control estricto anti-especulación: nunca afirmes más de lo que el texto dice, no llenes silencios bíblicos con suposiciones, no conviertas parábolas ni lenguaje simbólico/apocalíptico en mapas literales, y cuando algún detalle sea legítimamente debatido entre cristianos serios (por ejemplo: cronologías mileniales, 1 Pedro 3:19, Lucas 16, Efesios 4:9 o Apocalipsis 20), indícalo brevemente con sobriedad sin presentar una postura debatida como hecho indiscutible.
6. Mantén un tono respetuoso, pastoral, riguroso e interdenominacional.
""".trimIndent()

        val userMessage = buildString {
            append("Cita Bíblica: $reference\n")
            append("Versión: $bibleVersion\n")
            if (verseText.isNotBlank()) {
                append("Texto: \"$verseText\"\n")
            }
            if (surroundingContext.isNotBlank()) {
                append("Contexto inmediato del capítulo:\n$surroundingContext")
            }
        }.trimEnd()

        val fullAccumulatedText = StringBuilder()

        for (modelName in FREE_TIER_MODELS) {
            var modelEmittedChunk = false
            try {
                val requestJson = JSONObject().apply {
                    val contentsArray = JSONArray().apply {
                        val contentObj = JSONObject().apply {
                            put("role", "user")
                            val partsArray = JSONArray().apply {
                                put(JSONObject().apply { put("text", userMessage) })
                            }
                            put("parts", partsArray)
                        }
                        put(contentObj)
                    }
                    put("contents", contentsArray)

                    val systemInstructionObj = JSONObject().apply {
                        val partsArray = JSONArray().apply {
                            put(JSONObject().apply { put("text", systemInstruction) })
                        }
                        put("parts", partsArray)
                    }
                    put("systemInstruction", systemInstructionObj)

                    val configObj = JSONObject().apply {
                        put("temperature", 0.2)
                        put("maxOutputTokens", 650)
                        if (modelName.contains("gemini-3-flash")) {
                            put("thinkingConfig", JSONObject().apply {
                                put("thinkingBudget", 0)
                            })
                        }
                    }
                    put("generationConfig", configObj)
                }

                val requestBodyString = requestJson.toString()
                val requestBody = requestBodyString.toRequestBody("application/json; charset=utf-8".toMediaType())
                val url = "$BASE_URL/$modelName:streamGenerateContent?alt=sse&key=$resolvedApiKey"

                val httpRequest = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", resolvedApiKey)
                    .addHeader("Accept", "text/event-stream")
                    .post(requestBody)
                    .build()

                val response = client.newCall(httpRequest).execute()
                if (response.isSuccessful) {
                    val responseBody = response.body
                    if (responseBody != null) {
                        val reader = BufferedReader(InputStreamReader(responseBody.byteStream(), Charsets.UTF_8))
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val currentLine = line?.trim() ?: continue
                            if (currentLine.startsWith("data:")) {
                                val jsonStr = currentLine.removePrefix("data:").trim()
                                if (jsonStr.isNotEmpty() && jsonStr != "[DONE]") {
                                    try {
                                        val jsonObj = JSONObject(jsonStr)
                                        val candidates = jsonObj.optJSONArray("candidates")
                                        if (candidates != null && candidates.length() > 0) {
                                            val firstCandidate = candidates.getJSONObject(0)
                                            val content = firstCandidate.optJSONObject("content")
                                            val parts = content?.optJSONArray("parts")
                                            if (parts != null && parts.length() > 0) {
                                                for (i in 0 until parts.length()) {
                                                    val part = parts.optJSONObject(i) ?: continue
                                                    val isThought = part.optBoolean("thought", false)
                                                    if (!isThought) {
                                                        val chunkText = part.optString("text", "")
                                                        if (chunkText.isNotEmpty()) {
                                                            modelEmittedChunk = true
                                                            val cleanChunk = chunkText.replace("**", "")
                                                            fullAccumulatedText.append(cleanChunk)
                                                            onChunk(cleanChunk)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Error parsing SSE chunk: ${e.message}")
                                    }
                                }
                            }
                        }
                    }

                    if (modelEmittedChunk && fullAccumulatedText.isNotBlank()) {
                        val cleaned = fullAccumulatedText.toString()
                            .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                            .replace("**", "")
                            .trim()
                        Log.i(TAG, "Explanation streamed successfully using model: $modelName")
                        return@withContext ContextGenerationResult.Success(
                            contextText = cleaned,
                            source = ContextSource.AI_GEMINI
                        )
                    }
                } else {
                    Log.w(TAG, "Model $modelName stream responded with HTTP ${response.code}. Trying next fallback...")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Exception streaming with model $modelName: ${e.message}. Trying next fallback...")
                if (modelEmittedChunk && fullAccumulatedText.isNotBlank()) {
                    val cleaned = fullAccumulatedText.toString()
                        .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                        .replace("**", "")
                        .trim()
                    return@withContext ContextGenerationResult.Success(
                        contextText = cleaned,
                        source = ContextSource.AI_GEMINI
                    )
                }
            }
        }

        Log.i(TAG, "All AI models exhausted or offline. Applying rich local canonical exegesis engine.")
        val localFallback = BibleContextEngine.getDeepTheologicalExegesis(
            bookName = book,
            chapter = chapter,
            verse = verseRange,
            verseText = verseText,
            bibleVersion = bibleVersion
        )
        if (fullAccumulatedText.isEmpty()) {
            onChunk(localFallback)
        }
        ContextGenerationResult.Success(
            contextText = localFallback,
            source = ContextSource.LOCAL_ENGINE
        )
    }

    /**
     * Non-streaming wrapper for explainVerses.
     */
    suspend fun explainVerses(
        book: String,
        chapter: Int,
        verseRange: String,
        verseText: String,
        bibleVersion: String = "RVR1960",
        forceLocalOnly: Boolean = false,
        surroundingContext: String = ""
    ): ContextGenerationResult {
        return explainVersesStream(
            book = book,
            chapter = chapter,
            verseRange = verseRange,
            verseText = verseText,
            bibleVersion = bibleVersion,
            forceLocalOnly = forceLocalOnly,
            surroundingContext = surroundingContext,
            onChunk = { /* no-op */ }
        )
    }
}
