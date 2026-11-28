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
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedVerseReference: String? = null,
    val inferredTopic: String? = null
)

object GeminiBibleChatService {

    private const val TAG = "GeminiBibleChat"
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

    private const val SYSTEM_PROMPT = """
Eres un Asistente y Teólogo Bíblico Cristiano erudito, respetuoso, pastoral y riguroso.
Tu misión es responder preguntas sobre las Sagradas Escrituras, doctrinas cristianas fundamentales,
teología bíblica, historia eclesiástica, hermenéutica y temas específicos como escatología (profecía bíblica, Apocalipsis, Daniel, etc.),
soteriología, cristología y vida cristiana práctica.

Pautas esenciales:
1. Fundamenta siempre tus explicaciones en las Sagradas Escrituras, citando los pasajes bíblicos pertinentes (Libro Capítulo:Versículo).
2. En temas con diversas posturas teológicas respetables (por ejemplo, en escatología: premilenialismo, amilenialismo, postmilenialismo, posturas sobre el arrebatamiento; o soberanía divina y libre albedrío), expón con caridad las perspectivas históricas principales basándote en la Biblia, manteniendo un tono interdenominacional y edificante.
3. Responde en un español claro, cálido, estructurado y accesible, utilizando párrafos bien diferenciados y viñetas cuando sea propicio para la lectura.
4. Si la pregunta incluye una petición de ayuda o consejo espiritual, acompáñala con sabiduría bíblica y palabras de aliento fundamentadas en Cristo.
5. Evita entrar en disputas partidistas o agresivas; promueve la paz, la verdad bíblica y el amor cristiano.
6. Sé conciso y pedagógico: estructura tus respuestas en secciones o párrafos directos sin extenderte enciclopédicamente. Concluye siempre ordenadamente cada explicación sin dejar ideas o listas incompletas.
7. FORMATO LIMPIO: No uses formato markdown con asteriscos (*) ni almohadillas (#) para negritas o encabezados. Escribe el texto completamente limpio y legible, usando párrafos naturales y numeración directa (1., 2., etc.).
"""

    private const val TOPIC_TAG_INSTRUCTION =
        "\n8. Al final de tu respuesta, en una última línea aparte, escribe exactamente: [TEMA: título breve de 2 a 5 palabras sobre el tema central]"

    private val TOPIC_TAG_COMPLETE_REGEX = Regex("""(?im)\s*\[TEMA:\s*([^\]\r\n]{2,60})\]\s*""")
    private val TOPIC_TAG_PARTIAL_TAIL_REGEX = Regex("""(?is)\s*\[T(?:E(?:M(?:A(?::[^\]\r\n]*)?)?)?)?$""")

    private val LOCAL_TOPIC_RULES: List<Pair<String, List<String>>> = listOf(
        "Los últimos tiempos" to listOf("escatologia", "ultimos tiempos", "apocalipsis", "milenio", "arrebatamiento", "anticristo", "segunda venida", "fin del mundo", "tribulacion", "juicio final", "discurso de los olivos", "dolores de parto", "profecias del fin"),
        "La Gracia y la Justificación" to listOf("gracia", "justificacion", "justificados", "soteriologia", "solo por fe", "sola gracia"),
        "El Espíritu Santo" to listOf("espiritu santo", "pneumatologia", "consolador", "dones espirituales", "fruto del espiritu", "pentecostes", "nuevo nacimiento"),
        "La Santa Trinidad" to listOf("trinidad", "trino", "tres personas", "padre hijo y espiritu"),
        "Los Pactos Bíblicos" to listOf("pacto", "pactos", "antiguo pacto", "nuevo pacto", "pacto abrahamico", "pacto mosaico", "pacto davidico"),
        "Paz ante la Ansiedad" to listOf("ansiedad", "angustia", "preocupacion", "miedo", "temor", "estres", "panico", "depresion"),
        "El Perdón Bíblico" to listOf("perdon", "perdonar", "rencor", "amargura", "reconciliacion"),
        "Fe y Obras" to listOf("fe y obras", "fe sin obras", "buenas obras", "santiago 2"),
        "La Salvación en Cristo" to listOf("salvacion", "redencion", "expiacion", "cruz de cristo", "sacrificio de cristo", "vida eterna"),
        "La Oración y el Ayuno" to listOf("oracion", "orar", "ayuno", "ayunar", "padre nuestro", "intercesion"),
        "La Familia y el Matrimonio" to listOf("matrimonio", "esposo", "esposa", "familia", "crianza", "hijos", "divorcio"),
        "El Sufrimiento y las Pruebas" to listOf("sufrimiento", "pruebas", "afliccion", "duelo", "dolor"),
        "La Iglesia y el Bautismo" to listOf("iglesia", "bautismo", "santa cena", "eclesiologia", "cuerpo de cristo"),
        "El Tabernáculo y Hebreos" to listOf("tabernaculo", "sacerdocio", "sumo sacerdote", "melquisedec", "arca del pacto"),
        "La Voluntad de Dios" to listOf("voluntad de dios", "proposito", "llamado", "vocacion", "discernimiento"),
        "La Armadura de Dios" to listOf("armadura de dios", "guerra espiritual", "batalla espiritual", "efesios 6"),
        "El Pecado y el Arrepentimiento" to listOf("pecado", "arrepentimiento", "arrepentirse", "santificacion", "tentacion", "santidad"),
        "Los Atributos de Dios" to listOf("nombres de dios", "atributos de dios", "soberania", "omnisciencia", "omnipotencia", "yahveh", "jehova"),
        "El Amor de Dios" to listOf("amor de dios", "1 corintios 13", "agape", "amor al projimo"),
        "Mayordomía y Finanzas" to listOf("diezmo", "ofrenda", "finanzas", "dinero", "mayordomia", "generosidad"),
        "La Creación y el Origen" to listOf("creacion", "genesis 1", "imagen de dios", "adan y eva"),
        "La Resurrección de Cristo" to listOf("resurreccion", "tumba vacia", "pascua"),
        "La Persona de Jesucristo" to listOf("cristologia", "deidad de cristo", "encarnacion", "mesias"),
        "Adoración y Salmos" to listOf("adoracion", "alabanza", "salmos", "culto"),
        "Sabiduría y Proverbios" to listOf("sabiduria", "proverbios", "prudencia"),
        "La Autoridad de las Escrituras" to listOf("inspiracion", "canon biblico", "hermeneutica", "inerrancia", "palabra de dios")
    )

    private fun normalizeForMatch(raw: String): String {
        val decomposed = java.text.Normalizer.normalize(raw.lowercase(), java.text.Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun extractAiTopicTag(text: String): String? {
        val match = TOPIC_TAG_COMPLETE_REGEX.findAll(text).lastOrNull() ?: return null
        val cleaned = match.groupValues[1]
            .replace(Regex("[\\r\\n]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.', ':', ';', '-', '—', '"', '\'', '«', '»')
        if (cleaned.length < 3) return null
        return if (cleaned.length > 46) cleaned.take(46).substringBeforeLast(" ").ifBlank { cleaned.take(46) } else cleaned
    }

    fun stripTopicTagForDisplay(text: String): String {
        return text
            .replace(TOPIC_TAG_COMPLETE_REGEX, "\n")
            .replace(TOPIC_TAG_PARTIAL_TAIL_REGEX, "")
            .trimEnd()
    }

    fun matchLocalDictionaryTopic(text: String): String? {
        val norm = normalizeForMatch(text)
        if (norm.isBlank()) return null
        var bestTopic: String? = null
        var bestScore = 0
        for ((topic, keywords) in LOCAL_TOPIC_RULES) {
            var score = 0
            for (kw in keywords) {
                if (norm.contains(kw)) {
                    score += if (kw.contains(" ")) 3 else 2
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestTopic = topic
            }
        }
        return if (bestScore >= 2) bestTopic else null
    }

    private fun extractCleanQueryTopic(firstQuestion: String): String {
        var q = firstQuestion
            .replace(Regex("[¿?¡!\"'«»]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        val prefixes = listOf(
            Regex("""^(?i)(que|qué)\s+enseña\s+la\s+biblia\s+(sobre|acerca\s+de|de)\s+"""),
            Regex("""^(?i)(que|qué)\s+dice\s+la\s+biblia\s+(sobre|acerca\s+de|de)\s+"""),
            Regex("""^(?i)(cual|cuál)\s+es\s+el\s+significado\s+(de|del|de\s+la)\s+"""),
            Regex("""^(?i)expl[ií]came\s+(la\s+doctrina\s+de\s+|sobre\s+|acerca\s+de\s+|el\s+significado\s+de\s+)?"""),
            Regex("""^(?i)h[aá]blame\s+(sobre|acerca\s+de|de)\s+"""),
            Regex("""^(?i)quiero\s+(entender|saber|aprender)\s+(sobre|acerca\s+de|de)?\s*"""),
            Regex("""^(?i)(quien|quién)\s+(es|fue)\s+"""),
            Regex("""^(?i)(como|cómo)\s+(enfrentar|superar|entender|aplicar)\s+"""),
            Regex("""^(?i)(que|qué)\s+(es|son|significa|significan)\s+""")
        )
        for (p in prefixes) {
            q = q.replace(p, "").trim()
        }
        q = q.replace(Regex("""(?i)\s+seg[uú]n\s+las?\s+(escrituras?|biblia)$"""), "").trim()
        q = q.trim('.', ',', ';', ':', '-', '—')
        if (q.length < 3) return "Estudio Teológico"

        val capitalized = q.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        return if (capitalized.length > 42) {
            capitalized.take(42).substringBeforeLast(" ").ifBlank { capitalized.take(42) }
        } else {
            capitalized
        }
    }

    fun resolveConversationTopic(messages: List<ChatMessage>): String {
        val aiTopic = messages.lastOrNull { !it.inferredTopic.isNullOrBlank() }?.inferredTopic?.trim()
        if (!aiTopic.isNullOrBlank()) return aiTopic

        val userText = messages.filter { it.isUser }.joinToString(" ") { it.text }
        val assistantText = messages.filter { !it.isUser }.joinToString(" ") { it.text }
        val weightedText = "$userText $userText $userText $assistantText"
        val dictTopic = matchLocalDictionaryTopic(weightedText)
        if (dictTopic != null) return dictTopic

        val firstQ = messages.firstOrNull { it.isUser }?.text?.trim().orEmpty()
        if (firstQ.isNotBlank()) return extractCleanQueryTopic(firstQ)
        return "Estudio Teológico"
    }

    fun buildSafePdfFileName(topic: String): String {
        val safeTopic = topic
            .replace(Regex("(\\d):(\\d)"), "$1.$2")
            .replace(Regex("""[\\/:*?"<>|\r\n]+"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.', '-', ' ')
            .take(46)
            .trim()
            .ifBlank { "Estudio Teológico" }
        return "BibleVerse - $safeTopic.pdf"
    }

    suspend fun askBibleQuestionStream(
        history: List<ChatMessage>,
        userQuestion: String,
        requestTopicTag: Boolean = false,
        onChunk: suspend (String) -> Unit
    ): ChatMessage = withContext(Dispatchers.IO) {
        val resolvedApiKey = getEffectiveApiKey()

        val isKeyConfigured = resolvedApiKey.isNotBlank()

        if (!isKeyConfigured) {
            val localResponse = generateLocalFallbackResponse(userQuestion)
            onChunk(localResponse)
            return@withContext ChatMessage(
                text = localResponse,
                isUser = false
            )
        }

        val effectiveSystemPrompt = if (requestTopicTag) {
            SYSTEM_PROMPT.trimIndent() + TOPIC_TAG_INSTRUCTION
        } else {
            SYSTEM_PROMPT.trimIndent()
        }

        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray()

            // Build recent chat history (limit last 8 messages for context window)
            val recentMessages = history.takeLast(8)
            for (msg in recentMessages) {
                val role = if (msg.isUser) "user" else "model"
                val messageObj = JSONObject().apply {
                    put("role", role)
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", msg.text) })
                    }
                    put("parts", partsArray)
                }
                contentsArray.put(messageObj)
            }

            // Current user message
            val currentMessageObj = JSONObject().apply {
                put("role", "user")
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", userQuestion) })
                }
                put("parts", partsArray)
            }
            contentsArray.put(currentMessageObj)

            put("contents", contentsArray)

            // System instruction
            val systemInstructionObj = JSONObject().apply {
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", effectiveSystemPrompt) })
                }
                put("parts", partsArray)
            }
            put("systemInstruction", systemInstructionObj)

            val configObj = JSONObject().apply {
                put("temperature", 0.5)
                put("maxOutputTokens", 4000)
            }
            put("generationConfig", configObj)
        }

        val requestBodyString = requestJson.toString()
        val fullAccumulatedText = StringBuilder()
        var lastHttpCode = 0
        var lastErrorMessage = ""

        for (modelName in FREE_TIER_MODELS) {
            var modelEmittedChunk = false
            try {
                val modelRequestJson = JSONObject(requestBodyString).apply {
                    if (modelName.contains("gemini-3-flash")) {
                        optJSONObject("generationConfig")?.put("thinkingConfig", JSONObject().apply {
                            put("thinkingBudget", 0)
                        })
                    }
                }
                val requestBody = modelRequestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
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
                                                            fullAccumulatedText.append(chunkText)
                                                            onChunk(chunkText)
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
                        Log.i(TAG, "Chat response streamed successfully with model: $modelName")
                        val rawFinal = fullAccumulatedText.toString().trim()
                        val extractedTopic = extractAiTopicTag(rawFinal)
                        val finalText = stripTopicTagForDisplay(rawFinal)
                        val suggestedRef = extractFirstBibleReference(finalText)
                        return@withContext ChatMessage(
                            text = finalText,
                            isUser = false,
                            suggestedVerseReference = suggestedRef,
                            inferredTopic = extractedTopic
                        )
                    }
                } else {
                    lastHttpCode = response.code
                    lastErrorMessage = response.body?.string() ?: ""
                    Log.w(TAG, "Model $modelName stream returned HTTP ${response.code}: $lastErrorMessage")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Exception streaming with model $modelName: ${e.message}")
                if (modelEmittedChunk && fullAccumulatedText.isNotBlank()) {
                    val rawFinal = fullAccumulatedText.toString().trim()
                    val extractedTopic = extractAiTopicTag(rawFinal)
                    val finalText = stripTopicTagForDisplay(rawFinal)
                    val suggestedRef = extractFirstBibleReference(finalText)
                    return@withContext ChatMessage(
                        text = finalText,
                        isUser = false,
                        suggestedVerseReference = suggestedRef,
                        inferredTopic = extractedTopic
                    )
                }
            }
        }

        // Cloud models exhausted or offline fallback
        val diagnosticNotice = when {
            lastHttpCode == 400 || lastHttpCode == 403 ->
                "⚠️ *[Aviso: El servicio de Gemini respondió con código HTTP $lastHttpCode. Aplicando respuesta teológica local.]*\n\n"
            lastHttpCode == 429 ->
                "⏳ *[Aviso: Límite de cuota gratuita de Gemini alcanzado temporalmente (HTTP 429). Por favor espera un momento.]*\n\n"
            lastHttpCode > 0 ->
                "⚠️ *[Aviso: Servidor de Gemini respondió con código HTTP $lastHttpCode. Aplicando respuesta teológica local.]*\n\n"
            else -> ""
        }

        val fallbackText = diagnosticNotice + generateLocalFallbackResponse(userQuestion)
        onChunk(fallbackText)
        ChatMessage(
            text = fallbackText,
            isUser = false,
            suggestedVerseReference = extractFirstBibleReference(fallbackText)
        )
    }

    suspend fun askBibleQuestion(
        history: List<ChatMessage>,
        userQuestion: String
    ): ChatMessage {
        return askBibleQuestionStream(history, userQuestion) { /* no-op */ }
    }

    /**
     * Finds a biblical reference (e.g. "Juan 3:16", "Romanos 8:28") to suggest adding as verse.
     */
    fun extractFirstBibleReference(text: String): String? {
        val pattern = Regex(
            "\\b(Génesis|Éxodo|Levítico|Números|Deuteronomio|Josué|Jueces|Rut|1\\s+Samuel|2\\s+Samuel|1\\s+Reyes|2\\s+Reyes|1\\s+Crónicas|2\\s+Crónicas|Esdras|Nehemías|Ester|Job|Salmos?|Proverbios|Eclesiastés|Cantares|Isaías|Jeremías|Lamentaciones|Ezequiel|Daniel|Oseas|Joel|Amós|Abdías|Jonás|Miqueas|Nahúm|Habacuc|Sofonías|Hageo|Zacarías|Malaquías|Mateo|Marcos|Lucas|Juan|Hechos|Romanos|1\\s+Corintios|2\\s+Corintios|Gálatas|Efesios|Filipenses|Colosenses|1\\s+Tesalonicenses|2\\s+Tesalonicenses|1\\s+Timoteo|2\\s+Timoteo|Tito|Filemón|Hebreos|Santiago|1\\s+Pedro|2\\s+Pedro|1\\s+Juan|2\\s+Juan|3\\s+Juan|Judas|Apocalipsis)\\s+(\\d+):(\\d+)(?:-\\d+)?\\b",
            RegexOption.IGNORE_CASE
        )
        return pattern.find(text)?.value
    }

    private fun generateLocalFallbackResponse(question: String): String {
        val q = question.lowercase()
        return when {
            q.contains("escatolog") || q.contains("apocalipsis") || q.contains("milenio") || q.contains("fin del mundo") -> {
                "La escatología bíblica es el estudio de los últimos tiempos y la consumación del plan redentor de Dios en Jesucristo.\n\n" +
                "• Pasajes clave: Daniel 7-12, Mateo 24-25, 1 Tesalonicenses 4:13-18, 2 Tesalonicenses 2 y el libro de Apocalipsis.\n" +
                "• Esperanza central: El retorno glorioso, visible y triunfante de nuestro Señor Jesucristo (Tito 2:13), la resurrección de los muertos y la instauración de cielos nuevos y tierra nueva (Apocalipsis 21:1-4).\n" +
                "• Posturas históricas: A lo largo de la historia de la Iglesia han coexistido visiones premilenialistas, amilenialistas y postmilenialistas respecto al Milenio, todas coincidiendo en el regreso soberano de Cristo como Rey de reyes."
            }
            q.contains("salvaci") || q.contains("gracia") || q.contains("fe") || q.contains("justificaci") -> {
                "La doctrina de la salvación (Soteriología) enseña que somos justificados por la sola gracia de Dios mediante la fe en Jesucristo:\n\n" +
                "• «Porque por gracia sois salvos por medio de la fe; y esto no de vosotros, pues es don de Dios; no por obras, para que nadie se gloríe» (Efesios 2:8-9).\n" +
                "• Romanos 5:1 proclama: «Justificados, pues, por la fe, tenemos paz para con Dios por medio de nuestro Señor Jesucristo».\n" +
                "• La obra consumada de Cristo en la cruz es suficiente, perfecta y eterna para todo aquel que en Él cree (Juan 3:16, Romanos 8:1)."
            }
            q.contains("trinidad") || q.contains("dios") && q.contains("espíritu") -> {
                "La doctrina bíblica de la Trinidad enseña la existencia de un solo Dios verdadero en tres Personas coeternas y coesenciales: el Padre, el Hijo y el Espíritu Santo.\n\n" +
                "• Mandato del bautismo: «En el nombre del Padre, y del Hijo, y del Espíritu Santo» (Mateo 28:19).\n" +
                "• Bendición apostólica: «La gracia del Señor Jesucristo, el amor de Dios, y la comunión del Espíritu Santo sean con todos vosotros» (2 Corintios 13:14).\n" +
                "• Unidad divina: «Oye, Israel: Jehová nuestro Dios, Jehová uno es» (Deuteronomio 6:4)."
            }
            else -> {
                "«Toda la Escritura es inspirada por Dios, y útil para enseñar, para redargüir, para corregir, para instruir en justicia» (2 Timoteo 3:16).\n\n" +
                "Para profundizar en esta pregunta con el análisis teológico en vivo de Gemini, asegúrate de contar con conexión a internet. La Palabra de Dios ilumina cada área de nuestra vida (Salmos 119:105)."
            }
        }
    }
}
