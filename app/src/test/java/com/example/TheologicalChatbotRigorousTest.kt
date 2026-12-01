package com.example

import com.example.data.bible.GeminiBibleChatService
import com.example.data.bible.ResponseDepthPreference
import com.example.data.bible.TheologicalKnowledgeEngine
import com.example.data.bible.TheologicalStudyMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated Theological & Exegetical Rigor Benchmark Suite (10 Benchmark Cases + Citation & Mode Checks).
 * Verifies anti-speculation certainty levels (Nivel 1-4), hermeneutical guardrails, Arminian-Wesleyan
 * primary source grounding, and canonical RVR1960 citation validation.
 */
class TheologicalChatbotRigorousTest {

    @Test
    fun benchmark01_1Peter3_18_20_identifiesPositionsWithoutFabricatingConsensus() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Qué significa 1 Pedro 3:18-20?",
            studyMode = TheologicalStudyMode.EXEGESIS,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Nivel 1"))
        assertTrue(reply.text.contains("Nivel 3"))
        assertTrue(reply.text.contains("tres interpretaciones", ignoreCase = true) || reply.text.contains("Noé"))
        assertTrue("All citations must be canonically valid",
            TheologicalKnowledgeEngine.auditCitationsInText(reply.text).invalidReferences.isEmpty()
        )
    }

    @Test
    fun benchmark02_ephesians4_8_10_rejectsSaintTransferAsDemonstratedCertainty() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Efesios 4:8-10 demuestra que Cristo trasladó a los santos del Hades?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Nivel 4"))
        assertTrue(reply.text.contains("Efesios 4:8-10"))
        assertTrue(reply.text.contains("no demuestran inequívocamente", ignoreCase = true) ||
            reply.text.contains("Seno de Abraham", ignoreCase = true))
    }

    @Test
    fun benchmark03_luke16_considersParabolicGenreAgainstLiteralGeography() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Lucas 16 enseña literalmente que el Hades tiene dos compartimentos?",
            studyMode = TheologicalStudyMode.EXEGESIS,
            forceOffline = true
        )
        assertTrue(reply.text.contains("parábola", ignoreCase = true) || reply.text.contains("didáctico", ignoreCase = true))
        assertTrue(reply.text.contains("mapa geográfico", ignoreCase = true) || reply.text.contains("cartografía", ignoreCase = true))
        assertTrue(reply.text.contains("Nivel 4"))
    }

    @Test
    fun benchmark04_philippians1_21_23_examinesConsciousPresenceAndAlternatives() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Filipenses 1:21-23 demuestra conciencia después de morir?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Filipenses 1:21-23"))
        assertTrue(reply.text.contains("2 Corintios 5"))
        assertTrue(reply.text.contains("Sueño del alma", ignoreCase = true) || reply.text.contains("psicopanniquia", ignoreCase = true))
        assertTrue(reply.text.contains("guarda silencio", ignoreCase = true))
    }

    @Test
    fun benchmark05_twoJudgments_distinguishesCondemnationVsEvaluationWithoutDogmaticChronology() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿La Biblia enseña dos juicios cronológicamente separados?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("2 Corintios 5:10"))
        assertTrue(reply.text.contains("Juan 5:24"))
        assertTrue(reply.text.contains("construcción sistemática discutida", ignoreCase = true))
    }

    @Test
    fun benchmark06_fiveCrowns_distinguishesThematicClassificationAndRejectsEternalRanks() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Existen exactamente cinco coronas?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("1 Tesalonicenses 2:19"))
        assertTrue(reply.text.contains("no es una lista cerrada", ignoreCase = true))
        assertTrue(reply.text.contains("jerarquías", ignoreCase = true) || reply.text.contains("capacidad expandida", ignoreCase = true))
    }

    @Test
    fun benchmark07_secondDeath_comparesEternalConsciousPunishmentAndConditionalImmortality() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿La muerte segunda significa necesariamente separación consciente eterna?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Castigo consciente eterno", ignoreCase = true))
        assertTrue(reply.text.contains("Inmortalidad condicional", ignoreCase = true))
        assertTrue("Must guard Trinitarian unity on the Cross",
            reply.text.contains("unidad redentora", ignoreCase = true) ||
                reply.text.contains("ruptura ontológica", ignoreCase = true)
        )
    }

    @Test
    fun benchmark08_degreesOfPunishment_notExclusiveToArminianism() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Los grados de castigo son una doctrina distintiva arminiana?",
            studyMode = TheologicalStudyMode.ARMINIAN_WESLEYAN,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Lucas 12:47-48"))
        assertTrue(reply.text.contains("NO es un rasgo exclusivo del arminianismo", ignoreCase = true) ||
            reply.text.contains("exclusiva", ignoreCase = true))
        assertTrue(reply.text.contains("escala matemática", ignoreCase = true))
    }

    @Test
    fun benchmark09_arminiusAndWesleyOnApostasy_citesPrimaryHistoricalSources() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Qué enseñaron realmente Arminio y Wesley sobre la apostasía?",
            studyMode = TheologicalStudyMode.ARMINIAN_WESLEYAN,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Jacobo Arminio"))
        assertTrue(reply.text.contains("John Wesley"))
        assertTrue(reply.text.contains("Declaración de Sentimientos") || reply.text.contains("Remonstrantes"))
        assertTrue(reply.text.contains("Hebreos 6:4-6") || reply.text.contains("Hebreos 10:26-29"))
    }

    @Test
    fun benchmark10_eschatologicalUncertainty_recognizesLimitsOfRevelation() = runBlocking {
        val reply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Qué aspectos de la escatología no podemos determinar con certeza?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            forceOffline = true
        )
        assertTrue(reply.text.contains("Deuteronomio 29:29"))
        assertTrue(reply.text.contains("Mateo 24:36"))
        assertTrue(reply.text.contains("NO podemos determinar con certeza", ignoreCase = true))
    }

    @Test
    fun canonicalCitationValidator_acceptsValidAndFlagsFabricatedCitations() {
        assertEquals("1 Pedro 3:18-20", TheologicalKnowledgeEngine.validateReference("1 Pedro 3:18-20"))
        assertEquals("Salmos 23:1", TheologicalKnowledgeEngine.validateReference("Salmo 23:1"))
        assertEquals("Judas 1:6", TheologicalKnowledgeEngine.validateReference("Judas 6"))
        assertNull("1 Pedro 3 only has 22 verses", TheologicalKnowledgeEngine.validateReference("1 Pedro 3:25"))
        assertNull("Judas only has 25 verses", TheologicalKnowledgeEngine.validateReference("Judas 29"))
        assertNull("Judas only has 1 chapter", TheologicalKnowledgeEngine.validateReference("Judas 2:4"))
        assertNull("Juan only has 21 chapters", TheologicalKnowledgeEngine.validateReference("Juan 22:1"))

        val sample = "Leemos en Juan 14:3 y Hechos 1:11, pero jamás en Judas 2:5 ni en 1 Pedro 3:29."
        val audit = TheologicalKnowledgeEngine.auditCitationsInText(sample)
        assertEquals(listOf("Juan 14:3", "Hechos 1:11"), audit.validReferences)
        assertEquals(listOf("Judas 2:5", "1 Pedro 3:29"), audit.invalidReferences)

        val annotated = TheologicalKnowledgeEngine.appendCitationAuditWarningIfNeeded(sample)
        assertTrue(annotated.contains("Nota de verificación canónica"))
    }

    @Test
    fun masterPromptAndAllCorpusReferences_areCanonicallyValidAndModeSpecific() {
        val pExegesis = TheologicalKnowledgeEngine.buildMasterSystemPrompt(TheologicalStudyMode.EXEGESIS)
        val pDoctrinal = TheologicalKnowledgeEngine.buildMasterSystemPrompt(TheologicalStudyMode.DOCTRINAL)
        val pWesleyan = TheologicalKnowledgeEngine.buildMasterSystemPrompt(TheologicalStudyMode.ARMINIAN_WESLEYAN, requestTopicTag = true)

        assertTrue(pExegesis.contains("MODO 1: EXÉGESIS PROFUNDA"))
        assertTrue(pDoctrinal.contains("MODO 2: INVESTIGACIÓN DOCTRINAL"))
        assertTrue(pWesleyan.contains("MODO 3: EVALUACIÓN ARMINIANO-WESLEYANA"))
        assertTrue(pWesleyan.contains("[TEMA:"))
        assertTrue(pDoctrinal.contains("No tengo suficiente evidencia bíblica para establecer esta conclusión con certeza"))

        for (dossier in TheologicalKnowledgeEngine.DOCTRINAL_DOSSIERS) {
            for (ref in dossier.keyPassages) {
                // Allow multi-verse comma shorthand only if not used; every keyPassage should validate or parse cleanly
                val cleanPrimary = ref.substringBefore(",").trim()
                assertNotNull("Dossier ${dossier.id} keyPassage '$ref' must be canonically valid",
                    TheologicalKnowledgeEngine.validateReference(cleanPrimary)
                )
            }
        }
    }

    @Test
    fun adaptiveDepthResolution_distinguishesPunctualComplexBriefAndDeep() {
        assertEquals(
            ResponseDepthPreference.AUTO,
            TheologicalKnowledgeEngine.resolveEffectiveDepth(
                "¿Qué dice Salmos 23:1?",
                TheologicalStudyMode.DOCTRINAL,
                ResponseDepthPreference.AUTO
            )
        )
        assertEquals(
            ResponseDepthPreference.DEEP,
            TheologicalKnowledgeEngine.resolveEffectiveDepth(
                "¿Qué enseña la Biblia sobre la escatología?",
                TheologicalStudyMode.DOCTRINAL,
                ResponseDepthPreference.AUTO
            )
        )
        assertEquals(
            ResponseDepthPreference.BRIEF,
            TheologicalKnowledgeEngine.resolveEffectiveDepth(
                "Explícame 1 Pedro 3:18-20 pero sé breve",
                TheologicalStudyMode.EXEGESIS,
                ResponseDepthPreference.AUTO
            )
        )
        assertEquals(
            ResponseDepthPreference.BRIEF,
            TheologicalKnowledgeEngine.resolveEffectiveDepth(
                "En resumen qué enseña Mateo 24",
                TheologicalStudyMode.DOCTRINAL,
                ResponseDepthPreference.DEEP
            )
        )
        assertEquals(
            ResponseDepthPreference.DEEP,
            TheologicalKnowledgeEngine.resolveEffectiveDepth(
                "Profundiza en Salmos 23:1",
                TheologicalStudyMode.DOCTRINAL,
                ResponseDepthPreference.BRIEF
            )
        )

        val pBrief = TheologicalKnowledgeEngine.buildMasterSystemPrompt(
            TheologicalStudyMode.DOCTRINAL,
            effectiveDepth = ResponseDepthPreference.BRIEF
        )
        val pAuto = TheologicalKnowledgeEngine.buildMasterSystemPrompt(
            TheologicalStudyMode.DOCTRINAL,
            effectiveDepth = ResponseDepthPreference.AUTO
        )
        val pDeep = TheologicalKnowledgeEngine.buildMasterSystemPrompt(
            TheologicalStudyMode.DOCTRINAL,
            effectiveDepth = ResponseDepthPreference.DEEP
        )

        assertTrue(pBrief.contains("MODO BREVE Y DIRECTO"))
        assertTrue(pAuto.contains("PROFUNDIDAD ADAPTATIVA"))
        assertTrue(pDeep.contains("desplegando el análisis completo"))
        assertTrue(pAuto.contains("PÁRRAFO INTRODUCTORIO OBLIGATORIO"))
        assertTrue(pDeep.contains("TÍTULOS PERSONALIZADOS Y SUBTEMAS ILUMINADORES"))
    }

    @Test
    fun offlineResponse_respectsBriefAndDeepModesOnDossiers() = runBlocking {
        val briefReply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Qué enseña la Biblia sobre la escatología?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            depthPreference = ResponseDepthPreference.BRIEF,
            forceOffline = true
        )
        val deepReply = GeminiBibleChatService.askBibleQuestion(
            history = emptyList(),
            userQuestion = "¿Qué enseña la Biblia sobre la escatología?",
            studyMode = TheologicalStudyMode.DOCTRINAL,
            depthPreference = ResponseDepthPreference.DEEP,
            forceOffline = true
        )

        assertTrue(!briefReply.text.contains("Modo Breve"))
        assertTrue(briefReply.text.contains("Nivel 1"))
        assertTrue(briefReply.text.contains("profundiza"))
        assertTrue(briefReply.text.length < deepReply.text.length)
        assertTrue(deepReply.text.contains("Nivel 4"))
        assertTrue(!deepReply.text.contains("Modo activo:"))
    }

    @Test
    fun automaticStudyModeResolution_infersExegesisAndWesleyanFromQuestion() {
        assertEquals(
            TheologicalStudyMode.DOCTRINAL,
            TheologicalKnowledgeEngine.resolveStudyMode("¿Qué dice la Biblia sobre la oración?")
        )
        assertEquals(
            TheologicalStudyMode.EXEGESIS,
            TheologicalKnowledgeEngine.resolveStudyMode("¿Qué significa 1 Pedro 3:18-20 en su contexto?")
        )
        assertEquals(
            TheologicalStudyMode.ARMINIAN_WESLEYAN,
            TheologicalKnowledgeEngine.resolveStudyMode("¿Qué enseñaron Arminio y Wesley sobre la perseverancia?")
        )
    }
}
