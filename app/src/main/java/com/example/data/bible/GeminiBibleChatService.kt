package com.example.data.bible

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedVerseReference: String? = null,
    val inferredTopic: String? = null,
    val studyMode: TheologicalStudyMode = TheologicalStudyMode.DOCTRINAL
)

object GeminiBibleChatService {

    private const val TAG = "GeminiBibleChat"
    val FREE_TIER_MODELS: List<String> = GeminiStreamHelper.FREE_TIER_MODELS
    private const val K1 = "AQ.Ab8RN6LZvsGY"
    private const val K2 = "zdV9eGWT7wBLkER47"
    private const val K3 = "KM7Vh6I4GgtHW_OAJfOeQ"
    val INTEGRATED_KEY: String = K1 + K2 + K3

    fun getEffectiveApiKey(): String {
        return INTEGRATED_KEY
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val TOPIC_TAG_COMPLETE_REGEX = Regex("""(?im)\s*\[TEMA:\s*([^\]\r\n]{2,60})\]\s*""")
    private val TOPIC_TAG_PARTIAL_TAIL_REGEX = Regex("""(?is)\s*\[T(?:E(?:M(?:A(?::[^\]\r\n]*)?)?)?)?$""")

    private val LOCAL_TOPIC_RULES: List<Pair<String, List<String>>> = listOf(
        "Cristo y el Estado Intermedio" to listOf("estado intermedio", "seno de abraham", "espiritus encarcelados", "descendio al hades", "1 pedro 3", "efesios 4 8", "lucas 16", "sueno del alma"),
        "El Juicio y los Galardones" to listOf("dos juicios", "tribunal de cristo", "gran trono blanco", "cinco coronas", "grados de castigo", "muerte segunda", "castigo eterno", "aniquilacionismo", "inmortalidad condicional"),
        "Teología Arminiano-Wesleyana" to listOf("arminiano", "arminianismo", "arminio", "wesley", "wesleyano", "wesleyana", "gracia preveniente", "apostasia", "perseverancia", "perfeccion cristiana"),
        "Escatología Bíblica" to listOf("escatologia", "ultimos tiempos", "apocalipsis", "milenio", "arrebatamiento", "anticristo", "segunda venida", "fin del mundo", "tribulacion", "juicio final", "discurso de los olivos", "dolores de parto", "profecias del fin", "nueva creacion", "cielos nuevos"),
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
        studyMode: TheologicalStudyMode = TheologicalStudyMode.DOCTRINAL,
        depthPreference: ResponseDepthPreference = ResponseDepthPreference.AUTO,
        context: Context? = null,
        forceOffline: Boolean = false,
        onReset: (suspend () -> Unit)? = null,
        onChunk: suspend (String) -> Unit
    ): ChatMessage = withContext(Dispatchers.IO) {
        val resolvedApiKey = getEffectiveApiKey()
        val isKeyConfigured = resolvedApiKey.isNotBlank() && !forceOffline

        val effectiveMode = TheologicalKnowledgeEngine.inferBestModeIfAuto(studyMode, userQuestion)

        if (!isKeyConfigured) {
            val localResponse = TheologicalKnowledgeEngine.generateRigorousOfflineResponse(
                context = context,
                question = userQuestion,
                mode = effectiveMode,
                depthPreference = depthPreference
            )
            onChunk(localResponse)
            return@withContext ChatMessage(
                text = localResponse,
                isUser = false,
                suggestedVerseReference = extractFirstBibleReference(localResponse),
                studyMode = effectiveMode
            )
        }
        val effectiveDepth = TheologicalKnowledgeEngine.resolveEffectiveDepth(
            question = userQuestion,
            mode = effectiveMode,
            preferredDepth = depthPreference
        )

        // Pre-response RAG step: retrieve verified RVR1960 texts, lexical entries, and hermeneutical dossiers
        val ragResearchContext = TheologicalKnowledgeEngine.buildRagResearchContext(
            context = context,
            userQuestion = userQuestion,
            recentHistory = history,
            mode = effectiveMode,
            depthPreference = depthPreference
        )

        val effectiveSystemPrompt = TheologicalKnowledgeEngine.buildMasterSystemPrompt(
            mode = effectiveMode,
            requestTopicTag = requestTopicTag,
            effectiveDepth = effectiveDepth
        )

        val enrichedUserTurn = buildString {
            append(ragResearchContext)
            append("\n\nCONSULTA DEL USUARIO (Enfoque: ${effectiveMode.title}):\n")
            append(userQuestion)
        }

        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray()

            // Build recent chat history (limit last 6 messages, ensuring first turn is always user role)
            val recentMessages = history.takeLast(6).dropWhile { !it.isUser }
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

            // Current user message enriched with verified RAG dossier
            val currentMessageObj = JSONObject().apply {
                put("role", "user")
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", enrichedUserTurn) })
                }
                put("parts", partsArray)
            }
            contentsArray.put(currentMessageObj)

            put("contents", contentsArray)

            // Master Theological System Instruction
            val systemInstructionObj = JSONObject().apply {
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", effectiveSystemPrompt) })
                }
                put("parts", partsArray)
            }
            put("systemInstruction", systemInstructionObj)

            val configObj = JSONObject().apply {
                put("temperature", 0.2)
                put("maxOutputTokens", 8192)
            }
            put("generationConfig", configObj)
        }

        val requestBodyString = requestJson.toString()
        val outcome = GeminiStreamHelper.streamWithFallback(
            client = client,
            apiKey = resolvedApiKey,
            baseRequestJson = requestBodyString,
            tag = TAG,
            models = FREE_TIER_MODELS,
            onReset = onReset,
            onChunk = onChunk
        )

        if (outcome is GeminiStreamOutcome.Success) {
            val rawFinal = outcome.text.trim()
            val extractedTopic = extractAiTopicTag(rawFinal)
            val strippedText = stripTopicTagForDisplay(rawFinal)
            val finalText = TheologicalKnowledgeEngine.appendCitationAuditWarningIfNeeded(strippedText)
            val suggestedRef = extractFirstBibleReference(finalText)
            return@withContext ChatMessage(
                text = finalText,
                isUser = false,
                suggestedVerseReference = suggestedRef,
                inferredTopic = extractedTopic,
                studyMode = effectiveMode
            )
        }

        val exhausted = outcome as GeminiStreamOutcome.Exhausted
        val lastHttpCode = exhausted.lastHttpCode

        // Cloud models exhausted or offline fallback: use rigorous RAG dossier offline engine
        val diagnosticNotice = when {
            lastHttpCode == 400 || lastHttpCode == 403 ->
                "[Aviso: El servicio en línea respondió con HTTP $lastHttpCode. Mostrando investigación del motor teológico verificado local.]\n\n"
            lastHttpCode == 429 ->
                "[Aviso: Límite temporal de cuota alcanzado (HTTP 429). Mostrando investigación del motor teológico verificado local.]\n\n"
            lastHttpCode > 0 ->
                "[Aviso: Servidor en línea respondió con HTTP $lastHttpCode. Mostrando investigación del motor teológico verificado local.]\n\n"
            else -> ""
        }

        val fallbackBody = TheologicalKnowledgeEngine.generateRigorousOfflineResponse(
            context = context,
            question = userQuestion,
            mode = effectiveMode,
            depthPreference = depthPreference
        )
        val fallbackText = diagnosticNotice + fallbackBody
        onChunk(fallbackText)
        ChatMessage(
            text = fallbackText,
            isUser = false,
            suggestedVerseReference = extractFirstBibleReference(fallbackText),
            studyMode = effectiveMode
        )
    }

    suspend fun askBibleQuestion(
        history: List<ChatMessage>,
        userQuestion: String,
        studyMode: TheologicalStudyMode = TheologicalStudyMode.DOCTRINAL,
        depthPreference: ResponseDepthPreference = ResponseDepthPreference.AUTO,
        context: Context? = null,
        forceOffline: Boolean = false
    ): ChatMessage {
        return askBibleQuestionStream(
            history = history,
            userQuestion = userQuestion,
            studyMode = studyMode,
            depthPreference = depthPreference,
            context = context,
            forceOffline = forceOffline
        ) { /* no-op */ }
    }

    /**
     * Finds the first canonically valid biblical reference (verified against 66-book RVR1960 chapter/verse counts).
     */
    fun extractFirstBibleReference(text: String): String? {
        val audit = TheologicalKnowledgeEngine.auditCitationsInText(text)
        return audit.validReferences.firstOrNull { it.contains(":") }
            ?: audit.validReferences.firstOrNull()
    }
}
