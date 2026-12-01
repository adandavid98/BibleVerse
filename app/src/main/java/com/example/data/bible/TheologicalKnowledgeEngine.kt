package com.example.data.bible

import android.content.Context
import com.example.data.initial.InitialVersesData
import java.text.Normalizer

enum class TheologicalStudyMode(
    val id: String,
    val title: String,
    val shortLabel: String,
    val subtitle: String
) {
    DOCTRINAL(
        id = "doctrinal",
        title = "Investigación Doctrinal",
        shortLabel = "Doctrinal",
        subtitle = "Teología bíblica, comparación de posturas y niveles de certeza"
    ),
    EXEGESIS(
        id = "exegesis",
        title = "Exégesis Profunda",
        shortLabel = "Exégesis",
        subtitle = "Contexto histórico, género, léxico original, sintaxis y argumento"
    ),
    ARMINIAN_WESLEYAN(
        id = "arminian_wesleyan",
        title = "Evaluación Wesleyana",
        shortLabel = "Wesleyana",
        subtitle = "Filtros bíblico, histórico (Arminio/Wesley) y confesional"
    );

    companion object {
        fun fromId(id: String?): TheologicalStudyMode {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DOCTRINAL
        }
    }
}

enum class ResponseDepthPreference(
    val id: String,
    val label: String,
    val chipLabel: String,
    val subtitle: String
) {
    AUTO(
        id = "auto",
        label = "Auto",
        chipLabel = "Auto",
        subtitle = "Ajusta la extensión automáticamente según el tema"
    ),
    BRIEF(
        id = "brief",
        label = "Breve",
        chipLabel = "⚡ Breve",
        subtitle = "Respuesta directa y concisa en 2 a 4 párrafos con cita RVR1960"
    ),
    DEEP(
        id = "deep",
        label = "Profundo",
        chipLabel = "🔎 Profundo",
        subtitle = "Estudio completo con exégesis, posturas históricas y Niveles 1–4"
    );

    companion object {
        fun fromId(id: String?): ResponseDepthPreference {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: AUTO
        }
    }
}

data class LexicalStudyEntry(
    val id: String,
    val keywords: List<String>,
    val termSpanish: String,
    val originalLemma: String,
    val language: String,
    val semanticSummary: String,
    val exegeticalWarning: String
)

data class TheologicalDossier(
    val id: String,
    val title: String,
    val triggerKeywords: List<String>,
    val keyPassages: List<String>,
    val literaryAndHistoricalContext: String,
    val textualAndLexicalNotes: String,
    val level1Explicit: List<String>,
    val level2SolidDeduction: List<String>,
    val level3PlausiblePositions: List<String>,
    val level4SpeculativeOrSilence: List<String>,
    val arminianWesleyanEvaluation: String,
    val academicSources: List<String>
)

data class CitationValidationResult(
    val validReferences: List<String>,
    val invalidReferences: List<String>
)

object TheologicalKnowledgeEngine {

    fun normalizeForMatch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9:\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    val LEXICAL_CORPUS: List<LexicalStudyEntry> = listOf(
        LexicalStudyEntry(
            id = "seol_hades",
            keywords = listOf("seol", "sheol", "hades", "infierno", "abismo", "sepulcro", "estado intermedio", "muertos"),
            termSpanish = "Seol / Hades / Gehena / Lago de fuego",
            originalLemma = "heb. šĕʾôl (שְׁאוֹל); gr. hadēs (ᾅδης), geenna (γέεννα), limnē tou pyros (λίμνη τοῦ πυρός)",
            language = "Hebreo y Griego",
            semanticSummary = "En el AT, šĕʾôl designa ordinariamente el ámbito de los muertos o la tumba según el contexto poético o narrativo (BDB). En la LXX y el NT, hadēs traduce a menudo šĕʾôl como estado o reino provisional de la muerte (Hch 2:27; Ap 1:18; 20:13-14), distinto de geenna (usado por Jesús para el juicio escatológico final, Mt 10:28; Mc 9:43-48) y del «lago de fuego» (Ap 20:14-15, donde la muerte y el Hades mismos son arrojados).",
            exegeticalWarning = "No fusionar Seol, Hades, Gehena y Lago de Fuego como si fueran un único término indiferenciado, ni construir un mapa topográfico subterráneo permanente a partir de usos aislados (BDAG, NIDOTTE)."
        ),
        LexicalStudyEntry(
            id = "paraiso_seno",
            keywords = listOf("paraiso", "seno de abraham", "tercer cielo", "lucas 16", "lucas 23"),
            termSpanish = "Paraíso y Seno de Abraham",
            originalLemma = "gr. paradeisos (παράδεισος); kolpos Abraam (κόλπος Ἀβραάμ)",
            language = "Griego (trasfondo persa/judío del Segundo Templo)",
            semanticSummary = "Paradeisos aparece 3 veces en el NT: Lc 23:43 (comunión inmediata con Cristo), 2 Co 12:4 (exaltación celestial) y Ap 2:7 (árbol de la vida en la nueva creación). Kolpos Abraam (Lc 16:22) evoca el lugar de honor y cercanía junto al anfitrión en un banquete antiguo y la comunión de consuelo con los patriarcas.",
            exegeticalWarning = "El trasfondo cultural del banquete ilumina la imagen de cercanía y consuelo, pero no demuestra por sí mismo una estructura geográfica de compartimentos subterráneos."
        ),
        LexicalStudyEntry(
            id = "psique_pneuma",
            keywords = listOf("alma", "espiritu", "psique", "pneuma", "conciencia", "antropologia"),
            termSpanish = "Alma y Espíritu",
            originalLemma = "heb. nefeš (נֶפֶשׁ), rûaḥ (רוּחַ); gr. psychē (ψυχή), pneuma (πνεῦμα)",
            language = "Hebreo y Griego",
            semanticSummary = "Nefeš y psychē pueden significar vida física, la persona integral, el deseo o el yo interior según cada pasaje; rûaḥ y pneuma abarcan aliento vital, disposición interior, seres espirituales o el Espíritu Santo (BDAG, NIDNTTE).",
            exegeticalWarning = "Evitar la falacia de totalidad semántica: cada ocurrencia debe definirse por la sintaxis y el argumento del autor bíblico, sin imponer un dualismo platónico ajeno a la resurrección corporal."
        ),
        LexicalStudyEntry(
            id = "thanatos_muerte",
            keywords = listOf("muerte", "muerte segunda", "separacion", "thanatos", "perecer", "destruccion"),
            termSpanish = "Muerte y Muerte Segunda",
            originalLemma = "heb. māwet (מָוֶת); gr. thanatos (θάνατος), deuteros thanatos (δεύτερος θάνατος)",
            language = "Hebreo y Griego",
            semanticSummary = "En las Escrituras, «muerte» posee usos biológicos, jurídico-espirituales (Ef 2:1) y escatológicos («la muerte segunda», Ap 2:11; 20:6, 14; 21:8).",
            exegeticalWarning = "No convertir la definición teológica popular «muerte significa siempre separación» en una regla lingüística universal; el sentido exacto depende del contexto literario y canónico de cada texto."
        ),
        LexicalStudyEntry(
            id = "krisis_bema",
            keywords = listOf("juicio", "condenacion", "tribunal", "bema", "trono blanco", "juan 5:24", "2 corintios 5:10"),
            termSpanish = "Juicio, Condenación y Tribunal",
            originalLemma = "gr. krisis (κρίσις), katakrima (κατάκριμα), bēma (βῆμα)",
            language = "Griego",
            semanticSummary = "En Juan 5:24, krisis tiene sentido de sentencia condenatoria (como confirma Ro 8:1, katakrima), en contraste con pasar de muerte a vida. Bēma (Ro 14:10; 2 Co 5:10) designa el estrado público del magistrado o juez en las ciudades grecorromanas ante el cual todos comparecen para rendir cuentas.",
            exegeticalWarning = "Juan 5:24 enseña exención de condenación penal para quien permanece en Cristo, no ausencia de comparecencia evaluativa ante el tribunal de Cristo (2 Co 5:10)."
        ),
        LexicalStudyEntry(
            id = "stephanos_coronas",
            keywords = listOf("corona", "coronas", "cinco coronas", "galardon", "galardones", "recompensa", "stephanos"),
            termSpanish = "Corona (Galardón) vs. Diadema",
            originalLemma = "gr. stephanos (στέφανος) vs. diadēma (διάδημα)",
            language = "Griego",
            semanticSummary = "Stephanos designa la guirnalda cívica o atlética de victoria, honor y regocijo festivo (1 Co 9:25; 1 Ts 2:19; 2 Ti 4:8; Stg 1:12; 1 P 5:4; Ap 2:10), mientras que diadēma (Ap 19:12) denota insignia real soberana.",
            exegeticalWarning = "En construcciones genitivas griegas como «corona de vida» o «corona de justicia» suele operar un genitivo epexegético o de aposición (la vida eterna o la justicia consumada como el galardón mismo), no necesariamente cinco objetos materiales distintos."
        ),
        LexicalStudyEntry(
            id = "aionios_castigo",
            keywords = listOf("eterno", "castigo eterno", "aniquilacionismo", "inmortalidad condicional", "aionios", "mateo 25:46"),
            termSpanish = "Eterno / Del siglo venidero",
            originalLemma = "gr. aiōnios (αἰώνιος); kolasis aiōnios (κόλασις αἰώνιος); olethros aiōnios (ὄλεθρος αἰώνιος)",
            language = "Griego",
            semanticSummary = "Aiōnios denota tanto duración sin fin como pertenencia cualitativa a la era venidera (Mt 25:46 emplea paralelamente aiōnios para el castigo y para la vida; 2 Ts 1:9 habla de eterna perdición/ruina).",
            exegeticalWarning = "Examinar el vocabulario completo de juicio (castigo, fuego, perdición, muerte segunda) comparando con rigor las lecturas protestantes históricas sin reduccionismos léxicos."
        ),
        LexicalStudyEntry(
            id = "parousia_venida",
            keywords = listOf("segunda venida", "parousia", "arrebatamiento", "venida de cristo", "epifania"),
            termSpanish = "Venida, Manifestación y Revelación de Cristo",
            originalLemma = "gr. parousia (παρουσία), epiphaneia (ἐπιφάνεια), apokalypsis (ἀποκάλυψις), apantēsis (ἀπάντησις)",
            language = "Griego",
            semanticSummary = "En el griego helenístico, parousia y apantēsis (1 Ts 4:17; cf. Mt 25:6; Hch 28:15) describían la visita oficial de un soberano a una ciudad cuyos ciudadanos salían a recibirlo para escoltarlo triunfalmente hacia adentro.",
            exegeticalWarning = "Interpretar estos términos en su marco histórico grecorromano y canónico antes de imponer esquemas cronológicos modernos sobre ellos."
        )
    )

    val DOCTRINAL_DOSSIERS: List<TheologicalDossier> = listOf(
        TheologicalDossier(
            id = "escatologia_general_milenio",
            title = "Escatología Bíblica General, Milenio y Cronología de los Últimos Tiempos",
            triggerKeywords = listOf("escatologia", "ultimos tiempos", "milenio", "apocalipsis 20", "premilenial", "amilenial", "postmilenial", "arrebatamiento", "tribulacion", "fin del mundo", "profecia", "profecias"),
            keyPassages = listOf("Juan 14:3", "Hechos 1:11", "Tito 2:13", "Daniel 12:2", "Juan 5:28-29", "1 Corintios 15:20-28", "1 Tesalonicenses 4:13-18", "Hechos 17:31", "Apocalipsis 20:1-15", "Apocalipsis 21:1-5", "2 Pedro 3:11-13", "1 Juan 3:2-3"),
            literaryAndHistoricalContext = "La escatología bíblica combina géneros diversos: discurso profético (Mt 24-25), argumentación epistolar pastoral (1 Ts 4-5; 1 Co 15; 2 P 3) y literatura apocalíptica simbólica (Dn 7-12; Apocalipsis) escrita para consolar y santificar a comunidades bajo presión imperial.",
            textualAndLexicalNotes = "Términos centrales: eschatos (último), parousia (presencia/llegada real), anastasis (resurrección corporal), chiliasmos / chilia etē (mil años en Ap 20:1-7, dentro de un libro altamente simbólico).",
            level1Explicit = listOf(
                "Jesucristo regresará personal, visible y gloriosamente (Hechos 1:11; Tito 2:13; Mateo 24:30).",
                "Nadie conoce el día ni la hora exacta de su venida (Mateo 24:36; Hechos 1:7).",
                "Habrá resurrección corporal de justos e injustos (Daniel 12:2; Juan 5:28-29; 1 Corintios 15:51-54).",
                "Dios juzgará al mundo con justicia por medio de Jesucristo (Hechos 17:31; Romanos 2:16; Apocalipsis 20:11-15).",
                "Dios instaurará cielos nuevos y tierra nueva sin muerte, llanto ni pecado (2 Pedro 3:13; Apocalipsis 21:1-4, 27)."
            ),
            level2SolidDeduction = listOf(
                "La historia de la redención posee una tensión entre el Reino «ya inaugurado» en la primera venida de Cristo y «todavía no consumado» hasta su regreso (1 Corintios 15:23-26).",
                "El propósito pastoral de la revelación escatológica es la santidad, la vigilancia y la perseverancia fiel, no la curiosidad especulativa (2 Pedro 3:11-14; 1 Juan 3:3)."
            ),
            level3PlausiblePositions = listOf(
                "Sobre los «mil años» de Apocalipsis 20:1-7 coexisten tres posturas cristianas históricas: (a) Amilenialismo (periodo simbólico del reinado actual de Cristo entre su primera y segunda venida), (b) Premilenialismo histórico y dispensacional (reinado terrenal futuro tras el retorno de Cristo), y (c) Postmilenialismo (avance del Evangelio previo al retorno de Cristo).",
                "Sobre la relación entre la Iglesia, la tribulación y 1 Tesalonicenses 4:16-17 existen lecturas postribulacionistas (histórica mayoritaria), pretribulacionistas y mesotribulacionistas."
            ),
            level4SpeculativeOrSilence = listOf(
                "Fijar fechas del fin, identificar dogmáticamente símbolos apocalípticos con personajes geopolíticos actuales sin base textual o imponer un mapa cronológico dispensacionalista detallado como si fuera doctrina bíblica universal."
            ),
            arminianWesleyanEvaluation = "La tradición arminiano-wesleyana no impone una única postura milenial obligatoria: entre teólogos wesleyanos e históricos han existido postmilenialistas (frecuente en el metodismo temprano), amilenialistas y premilenialistas. Lo distintivo wesleyano en escatología es su conexión inseparable con la gracia santificadora, la vigilancia ética y la perseverancia fiel hasta el fin (Mateo 24:13; Hebreos 12:14).",
            academicSources = listOf(
                "Biblia Reina-Valera 1960; SBL Greek New Testament.",
                "G. K. Beale, The Book of Revelation (NIGTC); Richard Bauckham, The Theology of the Book of Revelation.",
                "John Wesley, Explanatory Notes Upon the New Testament (1755) y Sermón 15: The Great Assize.",
                "Thomas C. Oden, Life in the Spirit (Systematic Theology, Vol. 3); Kenneth J. Collins, The Theology of John Wesley."
            )
        ),
        TheologicalDossier(
            id = "descenso_hades_1pedro3_efesios4",
            title = "¿Descendió Cristo al Hades? Análisis de 1 Pedro 3:18-20 y Efesios 4:8-10",
            triggerKeywords = listOf("1 pedro 3", "efesios 4:8", "efesios 4:9", "efesios 4:10", "espiritus encarcelados", "descendio al hades", "descendio a los infiernos", "cautiva la cautividad", "traslado de los santos", "hechos 2:27"),
            keyPassages = listOf("Lucas 23:43", "Lucas 23:46", "Hechos 2:27-31", "1 Corintios 15:3-4", "Efesios 4:8-10", "1 Pedro 3:18-22", "Apocalipsis 1:18"),
            literaryAndHistoricalContext = "1 Pedro 3:18-22 es una exhortación pastoral a cristianos atribulados en Asia Menor usando tipología diluviana y literatura judía del Segundo Templo sobre espíritus rebeldes. Efesios 4:8-10 aplica el Salmo 68:18 a la exaltación triunfal de Cristo para fundamentar la entrega de dones ministeriales a la Iglesia.",
            textualAndLexicalNotes = "En 1 P 3:19, ekēryxen («proclamó/anunció como heraldo», no necesariamente evangelizó para conversión) a tois en phylakē pneumasin («los espíritus en prisión»; pneuma en absoluto en el NT suele referirse a seres espirituales, aunque algunos lo aplican a almas humanas). En Ef 4:9, «las partes más bajas de la tierra» (ta katōtera merē tēs gēs) puede ser genitivo de aposición («la tierra aquí abajo», es decir, la encarnación), la sepultura o el Hades.",
            level1Explicit = listOf(
                "Jesús murió verdaderamente en la cruz y entregó su espíritu al Padre (Lucas 23:46).",
                "Su cuerpo fue sepultado y resucitó corporalmente al tercer día sin ver corrupción (Hechos 2:27-31; 1 Corintios 15:3-4).",
                "Prometió al malhechor arrepentido estar con Él en el Paraíso (Lucas 23:43).",
                "Cristo resucitado tiene las llaves de la muerte y del Hades (Apocalipsis 1:18)."
            ),
            level2SolidDeduction = listOf(
                "La muerte y resurrección de Cristo constituyen una victoria cósmica definitiva sobre la muerte y sobre todas las potestades espirituales hostiles (1 Pedro 3:22; Colosenses 2:15)."
            ),
            level3PlausiblePositions = listOf(
                "En 1 Pedro 3:18-20 existen tres interpretaciones protestantes principales sin consenso unánime: (a) Cristo resucitado/exaltado proclamó su victoria judicial sobre espíritus angélicos caídos de la época de Noé (Gn 6; cf. 2 P 2:4; Judas 6); (b) Cristo preexistente predicó por medio del Espíritu a través de Noé a los contemporáneos incrédulos que ahora están en prisión (lectura agustiniana/reformada clásica); (c) proclamación triunfal en el ámbito de los muertos.",
                "En Efesios 4:8-10, «descendió a las partes más bajas de la tierra» se interpreta sólidamente como la humillación de la encarnación y muerte (en contraste con su ascensión sobre todos los cielos), o bien como referencia al sepulcro/Hades."
            ),
            level4SpeculativeOrSilence = listOf(
                "Afirmar como hecho demostrado que Jesús descendió al compartimento de tormento del Hades o que «vació» un compartimento subterráneo llamado Seno de Abraham trasladando espacialmente a las almas del AT al tercer cielo: ni 1 Pedro 3:18-20 ni Efesios 4:8-10 demuestran inequívocamente ese traslado."
            ),
            arminianWesleyanEvaluation = "John Wesley en sus Explanatory Notes sobre 1 Pedro 3:19 se inclinó por la predicación de Cristo mediante el Espíritu en los días de Noé, y en los Artículos de Religión Metodistas (1784) Wesley omitió deliberadamente la cláusula «descendió a los infiernos» por su ambigüedad interpretativa. Por tanto, el traslado de santos del Hades jamás debe presentarse como certeza bíblica ni como doctrina wesleyana.",
            academicSources = listOf(
                "Peter H. Davids, The First Epistle of Peter (NICNT); Karen H. Jobes, 1 Peter (BECNT).",
                "Harold W. Hoehner, Ephesians: An Exegetical Commentary; Andrew T. Lincoln, Ephesians (WBC).",
                "John Wesley, Explanatory Notes Upon the New Testament (sobre Ef 4:9 y 1 P 3:19)."
            )
        ),
        TheologicalDossier(
            id = "seno_abraham_lucas16",
            title = "El Seol, el Hades y el Seno de Abraham en Lucas 16:19-31",
            triggerKeywords = listOf("seno de abraham", "rico y lazaro", "lucas 16", "dos compartimentos", "gran sima", "santos del antiguo testamento"),
            keyPassages = listOf("Lucas 16:19-31", "Lucas 16:14-15", "Hebreos 11:13-16", "Hebreos 12:22-24", "Salmos 73:24"),
            literaryAndHistoricalContext = "Lucas 16:19-31 forma parte de la respuesta didáctica de Jesús a los fariseos que amaban el dinero (Lc 16:14) y menospreciaban la Ley y los Profetas (Lc 16:29-31). Emplea motivos narrativos conocidos en el judaísmo del Segundo Templo para enseñar la reversión escatológica y la suficiencia de las Escrituras.",
            textualAndLexicalNotes = "Género literario: parábola o relato ejemplar/didáctico de Jesús. En hermenéutica bíblica, las imágenes narrativas de una parábola sirven a su propósito teológico central y no deben convertirse automáticamente en una cartografía física del más allá.",
            level1Explicit = listOf(
                "El relato contrasta dos destinos morales radicalmente opuestos tras la muerte —consuelo para Lázaro y aflicción para el rico impenitente— sin posibilidad de revertir esa condición después de morir (Lucas 16:25-26).",
                "Moisés y los Profetas son suficientes para conducir al arrepentimiento en esta vida (Lucas 16:29-31)."
            ),
            level2SolidDeduction = listOf(
                "Las decisiones morales y espirituales ante la Palabra de Dios en la vida presente tienen consecuencias eternas e irreversibles tras la muerte.",
                "La salvación de los creyentes del Antiguo Testamento descansa también en la obra redentora de Cristo (Romanos 3:25; Hebreos 9:15; 11:13-16)."
            ),
            level3PlausiblePositions = listOf(
                "El uso que hace Jesús de hadēs y «seno de Abraham» refleja de manera real la distinción entre comunión bendita y juicio provisional en el estado intermedio, aunque expresado mediante lenguaje figurado de banquete y diálogo."
            ),
            level4SpeculativeOrSilence = listOf(
                "Afirmar que Lucas 16 provee un mapa geográfico literal del Hades dividido físicamente en dos cámaras subterráneas permanentes, o asegurar dogmáticamente que los santos del AT estaban impedidos de gozar de la presencia celestial de Dios hasta la ascensión (cf. Enoc y Elías; Salmo 73:24; Hebreos 11:16; 12:22-24)."
            ),
            arminianWesleyanEvaluation = "Totalmente coherente con el énfasis wesleyano en la responsabilidad moral presente, el uso responsable de las riquezas y la suficiencia de la gracia revelada en las Escrituras, evitando especulaciones topográficas sobre el mundo invisible.",
            academicSources = listOf(
                "Darrell L. Bock, Luke 9:51-24:53 (BECNT); Joel B. Green, The Gospel of Luke (NICNT).",
                "John Wesley, Sermón 112: The Rich Man and Lazarus."
            )
        ),
        TheologicalDossier(
            id = "estado_intermedio_creyente",
            title = "El Estado Intermedio: ¿Qué sucede cuando muere el creyente?",
            triggerKeywords = listOf("estado intermedio", "despues de morir", "filipenses 1:21", "filipenses 1:23", "2 corintios 5:8", "2 corintios 5", "sueno del alma", "psicopanniquia", "ausentes del cuerpo", "lucas 23:43"),
            keyPassages = listOf("Lucas 23:43", "Filipenses 1:21-23", "2 Corintios 5:1-10", "1 Tesalonicenses 4:14", "Apocalipsis 6:9-11", "Hebreos 12:23"),
            literaryAndHistoricalContext = "Pablo escribe Filipenses 1 y 2 Corintios 5 frente al riesgo real de martirio, sosteniendo simultáneamente dos verdades: la comunión inmediata con Cristo al partir y el anhelo supremo de la resurrección corporal futura.",
            textualAndLexicalNotes = "Crítica textual importante en Lucas 23:43 (amēn soi legō sēmeron met' emou esē en tō paradeisō): los unciales griegos antiguos carecían de signos sistemáticos de puntuación; la colocación de la coma antes de «hoy» («De cierto te digo: hoy estarás conmigo...») es la lectura sintáctica más natural en Lucas, pero conviene reconocer honestamente que la puntuación moderna es editorial. En 2 Co 5:1-10, Pablo no exalta la «desnudez» desencarnada (gymnoi, v. 3) como meta ideal, sino el ser «sobrevestidos» en la resurrección, aunque afirma que estar ausentes del cuerpo es ya «estar presentes al Señor» (v. 8).",
            level1Explicit = listOf(
                "Para el creyente, morir es ganancia porque implica partir y estar con Cristo (Filipenses 1:21-23; 2 Corintios 5:8).",
                "La meta escatológica final del creyente no es permanecer sin cuerpo, sino recibir el cuerpo resucitado y glorificado (2 Corintios 5:1-4; Filipenses 3:20-21; 1 Corintios 15:42-44)."
            ),
            level2SolidDeduction = listOf(
                "La comunión personal del creyente con Cristo no se rompe con la muerte física (Romanos 8:38-39; 1 Tesalonicenses 5:10)."
            ),
            level3PlausiblePositions = listOf(
                "Presencia consciente intermedia (postura protestante y arminiano-wesleyana mayoritaria): Filipenses 1:23, 2 Corintios 5:8, Lucas 23:43 y Apocalipsis 6:9-11 favorecen una comunión consciente con Cristo antes de la resurrección.",
                "Sueño del alma o psicopanniquia (postura minoritaria en ciertos sectores cristianos): interpreta el verbo «dormir» (1 Ts 4:13-15) como inconsciencia hasta la resurrección; la lectura tradicional responde que «dormir» es metáfora bíblica referida al reposo del cuerpo mortal."
            ),
            level4SpeculativeOrSilence = listOf(
                "Describir exhaustivamente la psicología subjetiva, el modo exacto de percepción del tiempo o actividades detalladas del alma desencarnada: la Biblia guarda silencio sobre esos pormenores y debemos reconocerlo."
            ),
            arminianWesleyanEvaluation = "Tanto Jacobo Arminio como John Wesley defendieron la comunión consciente de los fieles con Cristo tras la muerte, subordinándola siempre a la esperanza culminante de la resurrección corporal.",
            academicSources = listOf(
                "Murray J. Harris, The Second Epistle to the Corinthians (NIGTC); Gordon D. Fee, Paul's Letter to the Philippians (NICNT).",
                "N. T. Wright, Surprised by Hope; SBLGNT (aparato y puntuación en Lc 23:43)."
            )
        ),
        TheologicalDossier(
            id = "destino_impios_estado_intermedio",
            title = "El Destino de Quienes Mueren sin Cristo y Distinciones Judiciales",
            triggerKeywords = listOf("mueren sin cristo", "hebreos 9:27", "impios al morir", "no creyentes al morir", "2 pedro 2:9"),
            keyPassages = listOf("Juan 3:18-36", "Hebreos 9:27", "2 Pedro 2:9", "Lucas 16:22-26", "Juan 5:28-29", "Apocalipsis 20:11-15"),
            literaryAndHistoricalContext = "El NT distingue etapas en la justicia divina que no deben colapsarse en una sola categoría confusa.",
            textualAndLexicalNotes = "En 2 Pedro 2:9, tērein kolazomenous eis hēmeran kriseōs («reservar a los injustos bajo castigo/custodia judicial para el día del juicio») vincula una condición provisional responsable con la sentencia pública futura.",
            level1Explicit = listOf(
                "Está establecido para los hombres que mueran una sola vez, y después de esto el juicio (Hebreos 9:27), excluyendo segundas oportunidades reencarnacionistas.",
                "Los injustos resucitarán para resurrección de condenación/juicio y comparecerán ante Dios (Juan 5:28-29; Apocalipsis 20:12-13)."
            ),
            level2SolidDeduction = listOf(
                "Es indispensable distinguir cinco conceptos bíblicos: (1) condenación judicial presente por incredulidad (Juan 3:18), (2) estado intermedio tras la muerte física, (3) resurrección de los muertos, (4) juicio final y (5) muerte segunda."
            ),
            level3PlausiblePositions = listOf(
                "Una condición intermedia consciente de custodia judicial en espera del juicio final (sustentada tradicionalmente en Lc 16:23 y 2 P 2:9), frente a quienes enfatizan la espera hasta la sentencia posterior a la resurrección."
            ),
            level4SpeculativeOrSilence = listOf(
                "Atribuir a Hebreos 9:27 una descripción psicológica inmediata del alma tras morir o inventar detalles sobre el funcionamiento interno del Hades provisional."
            ),
            arminianWesleyanEvaluation = "Concuerda con la seriedad de las exhortaciones wesleyanas al arrepentimiento hoy («hoy, si oyereis su voz», He 3:15), rechazando la especulación sobre segundas oportunidades post-mortem no reveladas.",
            academicSources = listOf(
                "William L. Lane, Hebrews 9-13 (WBC); Richard J. Bauckham, Jude, 2 Peter (WBC)."
            )
        ),
        TheologicalDossier(
            id = "dos_juicios_tribunal_trono_blanco",
            title = "El Juicio Final: ¿Dos Juicios Separados o Distinción de Propósito Judicial?",
            triggerKeywords = listOf("dos juicios", "tribunal de cristo", "gran trono blanco", "2 corintios 5:10", "romanos 14:10", "1 corintios 3:10", "1 corintios 3:11", "1 corintios 3:15", "juan 5:24", "apocalipsis 20:11"),
            keyPassages = listOf("Juan 5:22-29", "Hechos 17:31", "Romanos 2:5-16", "Romanos 14:10-12", "1 Corintios 3:10-15", "2 Corintios 5:10", "Mateo 25:31-46", "Apocalipsis 20:11-15"),
            literaryAndHistoricalContext = "En 1 Corintios 3:10-15, el argumento primario de Pablo trata la responsabilidad de los líderes y maestros que edifican la comunidad local sobre el único fundamento, Jesucristo (vv. 5-11), evaluando la calidad ministerial de su obra (oro, plata, piedras preciosas vs. madera, heno, hojarasca), no ofreciendo un tratado cronológico aislado.",
            textualAndLexicalNotes = "Armonización exegética clave entre Juan 5:24 («no vendrá a condenación [eis krisin], mas ha pasado de muerte a vida») y 2 Corintios 5:10 («es necesario que todos nosotros comparezcamos ante el tribunal [bēma] de Cristo»): la distinción bíblica segura es entre juicio condenatorio penal y evaluación de obras/fidelidad, no que el creyente jamás comparecerá ante el Juez.",
            level1Explicit = listOf(
                "Todos los creyentes comparecerán ante el tribunal de Cristo para que cada uno reciba según lo que haya hecho mientras estaba en el cuerpo (Romanos 14:10-12; 2 Corintios 5:10).",
                "Quien cree y permanece en Cristo no sufre condenación eterna (Juan 5:24; Romanos 8:1).",
                "Apocalipsis 20:11-15 describe el juicio ante el Gran Trono Blanco donde los muertos son juzgados según sus obras y se consulta el libro de la vida."
            ),
            level2SolidDeduction = listOf(
                "En el juicio divino para el creyente redimido por gracia no está en compra su justificación, sino la evaluación justa de su fidelidad y mayordomía (1 Corintios 3:14-15; 4:5)."
            ),
            level3PlausiblePositions = listOf(
                "Relación cronológica de los pasajes de juicio: (a) La teología histórica clásica (amilenial, postmilenial, premilenial histórica y wesleyana clásica) suele entender un gran Juicio General final (Juan 5:28-29; Mateo 25:31-46; Apocalipsis 20:11-15) con resultados diferenciados para redimidos e impíos; (b) El dispensacionalismo sistematiza el Tribunal de Cristo y el Gran Trono Blanco como dos eventos judiciales separados por mil años. Esta separación cronológica es una construcción sistemática discutida, no una afirmación explícita de un texto bíblico."
            ),
            level4SpeculativeOrSilence = listOf(
                "Presentar como hecho explícito indiscutible horarios, lugares separados y procedimientos detallados de dos tribunales desconectados, o afirmar por Juan 5:24 que el cristiano nunca rendirá cuentas ante Cristo."
            ),
            arminianWesleyanEvaluation = "Dos juicios cronológicamente separados NO es una doctrina distintiva arminiano-wesleyana (John Wesley en su célebre Sermón 15, The Great Assize, expuso Romanos 14:10 como un juicio universal solemne ante Cristo). Lo esencialmente wesleyano es mantener unidas la justificación gratuita por la fe y la rendición responsable de cuentas.",
            academicSources = listOf(
                "Anthony C. Thiselton, The First Epistle to the Corinthians (NIGTC, sobre 1 Co 3:10-15).",
                "D. A. Carson, The Gospel according to John (PNTC, sobre Jn 5:22-29).",
                "John Wesley, Sermón 15: The Great Assize (1758)."
            )
        ),
        TheologicalDossier(
            id = "grados_recompensa_castigo",
            title = "Responsabilidad Proporcional y Grados de Juicio y Galardón",
            triggerKeywords = listOf("grados de castigo", "grados de recompensa", "mayor condenacion", "muchos azotes", "pocos azotes", "lucas 12:47", "mateo 11:20", "santiago 3:1"),
            keyPassages = listOf("Mateo 11:20-24", "Lucas 12:47-48", "Santiago 3:1", "1 Corintios 3:8", "Apocalipsis 20:12-13", "Romanos 2:5-6"),
            literaryAndHistoricalContext = "Jesús advierte a ciudades galileas que presenciaron sus milagros (Corazín, Betsaida, Capernaúm) y a siervos administradores que el privilegio de conocer la voluntad de Dios incrementa la responsabilidad moral.",
            textualAndLexicalNotes = "En Lucas 12:47-48 se formula el principio: «a todo aquel a quien se haya dado mucho, mucho se le demandará».",
            level1Explicit = listOf(
                "Dios juzga con absoluta rectitud e imparcialidad según las obras y según la luz y responsabilidad recibidas (Mateo 11:21-24; Lucas 12:47-48; Santiago 3:1; Apocalipsis 20:12-13)."
            ),
            level2SolidDeduction = listOf(
                "Existe proporcionalidad moral en la justicia retributiva divina y en la recompensa a la fidelidad ministerial (1 Corintios 3:8)."
            ),
            level3PlausiblePositions = listOf(
                "Cómo se manifiesta concretamente esa proporcionalidad en el estado final es interpretado de diversas maneras dentro de la teología protestante (tanto reformada como arminiana)."
            ),
            level4SpeculativeOrSilence = listOf(
                "Construir una escala matemática de castigos eternos: desconocemos cuántos grados existen, cómo se calculan, qué intensidad corresponde a cada falta o cómo se distribuyen exactamente las sentencias.",
                "Presentar los grados de castigo como una doctrina exclusiva o definitoria del arminianismo, o intentar deducirlos directamente de la gracia preveniente (teólogos reformados también sostienen la responsabilidad proporcional por Lc 12:47-48)."
            ),
            arminianWesleyanEvaluation = "Compatible con el énfasis arminiano en la justicia imparcial de Dios y la responsabilidad humana, pero NO es un rasgo exclusivo del arminianismo sino una enseñanza bíblica general.",
            academicSources = listOf(
                "I. Howard Marshall, The Gospel of Luke (NIGTC); R. T. France, The Gospel of Matthew (NICNT)."
            )
        ),
        TheologicalDossier(
            id = "cinco_coronas_rangos_eternos",
            title = "Los Galardones, las «Cinco Coronas» y los Supuestos Rangos Eternos",
            triggerKeywords = listOf("cinco coronas", "5 coronas", "corona de justicia", "corona de vida", "corona incorruptible", "corona de gloria", "corona de gozo", "rangos eternos", "jerarquias en el cielo", "capacidad de disfrutar", "1 tesalonicenses 2:19", "lucas 19:11"),
            keyPassages = listOf("1 Corintios 9:24-27", "1 Tesalonicenses 2:19-20", "2 Timoteo 4:8", "Santiago 1:12", "1 Pedro 5:4", "Apocalipsis 2:10", "Apocalipsis 4:10-11", "Lucas 19:11-27"),
            literaryAndHistoricalContext = "Los autores del NT emplean la metáfora atlética y cívica de la guirnalda triunfal (stephanos) para alentar la perseverancia en la prueba, el dominio propio, el pastoreo humilde y el amor a la venida del Señor.",
            textualAndLexicalNotes = "En 1 Tesalonicenses 2:19 («¿cuál es nuestra esperanza, o gozo, o corona de que me gloríe? ¿No lo sois vosotros, delante de nuestro Señor Jesucristo, en su venida?»), Pablo llama metafóricamente a los propios creyentes tesalonicenses su gozo y «corona de gloria/jactancia» (stephanos kaucheseōs): NO establece formalmente una quinta categoría independiente llamada «corona de gozo». En Santiago 1:12 y Apocalipsis 2:10, «la corona de la vida» es genitivo epexegético (la vida eterna misma otorgada al que persevera).",
            level1Explicit = listOf(
                "Dios promete recompensar con generosidad la fidelidad, la perseverancia en la prueba y el servicio humilde de su pueblo (1 Corintios 9:25; 2 Timoteo 4:8; Santiago 1:12; 1 Pedro 5:4; Apocalipsis 2:10)."
            ),
            level2SolidDeduction = listOf(
                "Las imágenes de coronas expresan honor, victoria escatológica y comunión gozosa con Cristo, cuya gloria final pertenece siempre a Dios (cf. Apocalipsis 4:10-11)."
            ),
            level3PlausiblePositions = listOf(
                "Agrupar pedagógicamente los pasajes de stephanos como «cinco coronas» puede usarse solo como resumen temático homilético, advirtiendo que no es una lista cerrada ni una taxonomía técnica oficial del Nuevo Testamento.",
                "En Lucas 19:11-27 (parábola de las diez minas), algunos ven indicios de responsabilidades diferenciadas en el Reino venidero, mientras otros subrayan que el punto central de la parábola es contrastar la administración fiel con el rechazo rebelde del Rey."
            ),
            level4SpeculativeOrSilence = listOf(
                "Afirmar como certeza bíblica que existirán castas o jerarquías permanentes de estatus entre redimidos en la Nueva Jerusalén, o presentar la frase filosófica «capacidad expandida para disfrutar de Dios» como enseñanza explícita de la Escritura."
            ),
            arminianWesleyanEvaluation = "En la teología wesleyana, la recompensa es siempre fruto de la gracia sobre la gracia (nunca mérito comercial) y está inseparablemente unida a perseverar en amor santo hasta el fin (Apocalipsis 2:10).",
            academicSources = listOf(
                "Gene L. Green, The Letters to the Thessalonians (PNTC); Gordon D. Fee, 1 and 2 Timothy, Titus (NIBC)."
            )
        ),
        TheologicalDossier(
            id = "nueva_creacion_consumacion",
            title = "La Destrucción de la Muerte, los Cielos Nuevos y la Tierra Nueva",
            triggerKeywords = listOf("nueva creacion", "cielos nuevos", "tierra nueva", "nueva jerusalen", "impecabilidad", "ya no podremos pecar", "apocalipsis 21", "1 corintios 15:26", "2 pedro 3:13"),
            keyPassages = listOf("1 Corintios 15:24-28", "Romanos 8:19-23", "2 Pedro 3:13", "Apocalipsis 20:10", "Apocalipsis 21:1-5", "Apocalipsis 21:27", "Apocalipsis 22:1-5", "1 Juan 3:2"),
            literaryAndHistoricalContext = "La culminación canónica (de Génesis 1-2 a Apocalipsis 21-22) no es una huida platónica incorpórea del cosmos, sino la redención y renovación de la creación entera para ser morada santa de Dios con la humanidad redimida.",
            textualAndLexicalNotes = "Kainos (nuevo en cualidad redimida y restaurada, Ap 21:1; 2 P 3:13). En 1 Corintios 15:26, katargeitai ho eschatos echthros ho thanatos («el postrer enemigo que será destruido/abolido es la muerte»).",
            level1Explicit = listOf(
                "La muerte será destruida definitivamente como el postrer enemigo (1 Corintios 15:26; Apocalipsis 21:4).",
                "Habrá cielos nuevos y tierra nueva en los cuales mora la justicia (2 Pedro 3:13; Apocalipsis 21:1).",
                "Dios habitará con su pueblo sin llanto, clamor, dolor ni entrada de inmundicia o pecado (Apocalipsis 21:3-4, 27).",
                "Seremos semejantes a Cristo porque le veremos tal como Él es, y Dios será todo en todos (1 Juan 3:2; 1 Corintios 15:28)."
            ),
            level2SolidDeduction = listOf(
                "Los redimidos vivirán eternamente en santidad perfecta, comunión plena y ausencia total de pecado y rebelión."
            ),
            level3PlausiblePositions = listOf(
                "Continuidad y discontinuidad entre la creación presente y la nueva creación en 2 Pedro 3:10-13 (purificación/renovación cósmica profunda frente a reemplazo)."
            ),
            level4SpeculativeOrSilence = listOf(
                "Presentar explicaciones metafísicas o filosóficas sobre el mecanismo exacto de la libertad humana glorificada como si el texto bíblico las desarrollara técnicamente (es más fiel decir que viviremos en santidad perfecta, sin pecado ni rebelión).",
                "Usar sin matiz la frase «el mal deja de existir» si con ella se confunde el cese definitivo de la rebelión en la nueva creación con una tesis ontológica no demostrada."
            ),
            arminianWesleyanEvaluation = "John Wesley (Sermón 60: The General Deliverance y Sermón 64: The New Creation) destacó con vigor bíblico la restauración integral de la creación bajo el amor santo de Dios.",
            academicSources = listOf(
                "Richard Bauckham, Bible and Ecology / Theology of Revelation; Anthony C. Thiselton, 1 Corinthians (NIGTC).",
                "John Wesley, Sermón 64: The New Creation (1785)."
            )
        ),
        TheologicalDossier(
            id = "muerte_segunda_castigo_eterno_cruz",
            title = "La Muerte Segunda, la Naturaleza del Castigo Eterno y el Cuidado Trinitario en la Cruz",
            triggerKeywords = listOf("muerte segunda", "castigo eterno", "castigo consciente", "aniquilacionismo", "inmortalidad condicional", "lago de fuego", "mateo 25:46", "apocalipsis 20:14", "apocalipsis 14:11", "separacion de dios en la cruz", "mateo 27:46"),
            keyPassages = listOf("Mateo 25:41-46", "Marcos 9:47-48", "Juan 3:16", "2 Tesalonicenses 1:9", "Apocalipsis 14:9-11", "Apocalipsis 20:10-15", "Apocalipsis 21:8", "Isaías 53:4-6", "1 Pedro 2:24", "2 Corintios 5:19"),
            literaryAndHistoricalContext = "Los textos sobre la condenación final emplean lenguaje profético y apocalíptico sumamente solemne (fuego eterno, tinieblas de afuera, humo del tormento, perdición eterna, muerte segunda) para advertir sobre la gravedad irreversible de rechazar a Dios.",
            textualAndLexicalNotes = "Deben compararse los textos de duración/conciencia (Mt 25:46; Ap 14:11; 20:10) con los textos de destrucción/perecer/muerte segunda (Jn 3:16 apollymi; Mt 10:28; 2 Ts 1:9 olethros; Ap 20:14). Asimismo, en cristología y expiación (Mt 27:46 cita el Salmo 22:1; 2 Co 5:19 declara que «Dios estaba en Cristo reconciliando consigo al mundo»): jamás debe formularse la cruz como una ruptura ontológica de la Trinidad.",
            level1Explicit = listOf(
                "Existe un juicio condenatorio definitivo e irreversible llamado «castigo eterno» y «la muerte segunda» para quienes rechazan la salvación y no están inscritos en el libro de la vida (Mateo 25:46; 2 Tesalonicenses 1:9; Apocalipsis 20:14-15; 21:8).",
                "Cristo llevó nuestros pecados en su cuerpo sobre el madero y soportó vicariamente el juicio por nuestras rebeliones (Isaías 53:4-6; 1 Pedro 2:24)."
            ),
            level2SolidDeduction = listOf(
                "El destino eterno de los impíos excluye el universalismo (la salvación automática final de todos sin arrepentimiento ni fe).",
                "En la cruz, el Padre, el Hijo y el Espíritu Santo actuaron en perfecta unidad redentora (Hebreos 9:14; 2 Corintios 5:19); no hubo división ni ruptura ontológica en el ser trinitario de Dios."
            ),
            level3PlausiblePositions = listOf(
                "Dentro del protestantismo evangélico histórico existen dos interpretaciones principales sobre la naturaleza precisa del castigo final: (a) Castigo consciente eterno (postura tradicional mayoritaria en el protestantismo, incluido el metodismo clásico, apoyada en Mt 25:46; Ap 14:11; 20:10); y (b) Inmortalidad condicional o aniquilacionismo (sostenida por diversos exegetas evangélicos como John Stott o Ben Witherington, que entienden que tras el juicio justo los condenados sufren la extinción definitiva como «muerte segunda», apoyándose en Jn 3:16; Mt 10:28; Ap 20:14)."
            ),
            level4SpeculativeOrSilence = listOf(
                "Afirmar que el aniquilacionismo es automáticamente incompatible por definición con la soteriología arminiana (históricamente la mayoría de arminianos y Wesley sostuvieron el castigo consciente eterno, pero algunos pensadores arminianos han defendido la inmortalidad condicional).",
                "Afirmar que en la cruz el Padre rompió su comunión trinitaria esencial con el Hijo."
            ),
            arminianWesleyanEvaluation = "John Wesley sostuvo la postura clásica del castigo consciente eterno (Sermón 73: Of Hell), pero metodológicamente debe distinguirse lo que la Escritura afirma sobre la realidad irreversible de la muerte segunda de las discusiones exegéticas sobre su modo preciso, preservando siempre la ortodoxia trinitaria en la expiación.",
            academicSources = listOf(
                "Edward Fudge, The Fire That Consumes; Robert A. Peterson, Hell on Trial (comparación de ambas posturas evangélicas).",
                "Thomas H. McCall, Forsaken: The Trinity and the Cross, and Why It Matters (ortodoxia trinitaria en la cruz)."
            )
        ),
        TheologicalDossier(
            id = "identidad_arminiano_wesleyana",
            title = "Identidad Doctrinal Arminiano-Wesleyana, Perseverancia, Apostasía y Comparación con el Calvinismo",
            triggerKeywords = listOf("arminiano", "arminianismo", "arminio", "wesley", "wesleyano", "wesleyana", "gracia preveniente", "apostasia", "perseverancia", "seguridad eterna", "perder la salvacion", "calvinismo", "reformado", "hebreos 6", "hebreos 10:26", "perfeccion cristiana", "santificacion", "mayordomia"),
            keyPassages = listOf("Juan 1:9", "Juan 6:44", "Juan 15:1-6", "Tito 2:11-12", "Romanos 3:24-28", "Romanos 5:1", "Efesios 2:8-10", "1 Tesalonicenses 4:3", "Hebreos 3:12-14", "Hebreos 6:4-6", "Hebreos 10:26-29", "Hebreos 12:14", "1 Pedro 1:15-16", "2 Pedro 2:20-22", "Mateo 24:13", "Colosenses 1:21-23", "Apocalipsis 2:10"),
            literaryAndHistoricalContext = "Es crucial distinguir históricamente entre: (1) Jacobo Arminio (1560-1609, Declaración de Sentimientos, quien incluso trató con cautela académica la cuestión de si un creyente regenerado cae totalmente, mientras los Remonstrantes de 1610 afirmaron más explícitamente esa posibilidad por las advertencias bíblicas), (2) John Wesley (1703-1791, Sermones y Notas, quien articuló con nitidez la gracia preveniente, justificante y santificadora, la perfección cristiana en el amor y la advertencia real contra el naufragio de la fe), y (3) desarrollos denominacionales posteriores (metodismo, movimiento de santidad, Iglesia del Nazareno).",
            textualAndLexicalNotes = "En Hebreos 3:12 (apostēnai apo Theou zōntos, «apartarse del Dios vivo»), Hebreos 6:6 (parapesontas, «recaer») y Juan 15:6 («el que en mí no permanece»), las cláusulas condicionales y exhortaciones poseen fuerza real para la comunidad del pacto.",
            level1Explicit = listOf(
                "La salvación procede enteramente de la iniciativa de la gracia de Dios mediante la fe en Cristo, no por méritos ni obras humanas (Efesios 2:8-9; Romanos 3:24-28; Tito 3:5).",
                "Dios llama a todo su pueblo a una santificación real y práctica, sin la cual nadie verá al Señor (1 Tesalonicenses 4:3; Hebreos 12:14; 1 Pedro 1:15-16).",
                "Las Escrituras contienen promesas firmes de fidelidad divina y también advertencias solemnes a permanecer en Cristo hasta el fin (Juan 15:1-6; Colosenses 1:21-23; Hebreos 3:12-14; 10:26-29; Apocalipsis 2:10)."
            ),
            level2SolidDeduction = listOf(
                "Las buenas obras y la mayordomía fiel (Mateo 25:14-30; Efesios 2:10; 1 Pedro 4:10) son fruto necesario de la gracia transformadora del Espíritu Santo, jamás moneda de compra de la justificación."
            ),
            level3PlausiblePositions = listOf(
                "Cinco pilares distintivos del marco arminiano-wesleyano histórico: (1) Gracia preveniente universal que capacita sin coaccionar (Juan 1:9; 6:44; Tito 2:11); (2) Justificación gratuita por la fe (Romanos 5:1); (3) Santificación íntegra y amor perfecto como obra del Espíritu; (4) Posibilidad real de apostasía si se rechaza persistentemente la gracia (Hebreos 6:4-6; 10:26-29; 2 Pedro 2:20-22); y (5) Perseverancia hasta el fin sostenida por la gracia de Dios.",
                "Comparación justa con la tradición reformada/calvinista: El calvinismo confesional (Cánones de Dort, Confesión de Westminster) enseña la «perseverancia de los santos» mediante los medios de gracia y también afirma que las buenas obras proceden de la gracia de Dios (distinguiéndose del «una vez salvo, siempre salvo» antinomiano popular). La diferencia legítima radica en si la gracia salvadora es monergista/irresistible con elección incondicional o preveniente/resistible con elección condicional en Cristo."
            ),
            level4SpeculativeOrSilence = listOf(
                "Atribuir a Arminio o a Wesley citas o esquemas escatológicos modernos no documentados en sus obras primarias, o caricaturizar al calvinismo diciendo que niega la necesidad de perseverar o que el arminianismo enseña salvación por esfuerzo humano meritorio."
            ),
            arminianWesleyanEvaluation = "Este dossier constituye el patrón oro de los tres filtros (bíblico, histórico y confesional): mantiene la primacía absoluta de la gracia divina junto con la respuesta responsable capacitada por el Espíritu.",
            academicSources = listOf(
                "Jacobo Arminio, Declaración de Sentimientos (1608), en The Works of James Arminius (3 vols.).",
                "Artículos de los Remonstrantes (1610), Artículos I-V.",
                "John Wesley, Sermón 43: The Scripture Way of Salvation (1765); Sermón 85: On Working Out Our Own Salvation; Serious Thoughts upon the Perseverance of the Saints (1751).",
                "Thomas C. Oden, John Wesley's Scriptural Christianity; Kenneth J. Collins, The Theology of John Wesley: Holy Love and the Shape of Grace."
            )
        ),
        TheologicalDossier(
            id = "limites_revelacion_incertidumbre",
            title = "Límites de la Revelación Bíblica y Honestidad Epistemológica en Escatología",
            triggerKeywords = listOf("no podemos determinar", "no sabemos", "silencio de la biblia", "certeza", "especulacion", "deuteronomio 29:29", "limites de la revelacion", "dia y la hora"),
            keyPassages = listOf("Deuteronomio 29:29", "Mateo 24:36", "Hechos 1:6-7", "1 Corintios 13:9-12", "1 Juan 3:2", "Romanos 11:33-36"),
            literaryAndHistoricalContext = "Desde la Torá hasta las epístolas apostólicas, la Escritura traza una frontera sagrada entre «las cosas reveladas» (dadas para nuestra fe y obediencia) y «las cosas secretas» que pertenecen exclusivamente a Jehová nuestro Dios.",
            textualAndLexicalNotes = "En 1 Corintios 13:12, ek merous ginōskomen («en parte conocemos»): incluso la revelación apostólica verdadera no pretende agotar todos los misterios metafísicos del siglo venidero.",
            level1Explicit = listOf(
                "Las cosas secretas pertenecen a Jehová nuestro Dios, mas las reveladas son para nosotros y para nuestros hijos (Deuteronomio 29:29).",
                "El día y la hora del regreso de Cristo no han sido revelados a los hombres (Mateo 24:36; Hechos 1:7).",
                "Aún no se ha manifestado en todos sus detalles cómo será nuestra condición futura, aunque sabemos con certeza que seremos semejantes a Cristo (1 Juan 3:2; 1 Corintios 13:12)."
            ),
            level2SolidDeduction = listOf(
                "La humildad hermenéutica exige detener nuestras afirmaciones dogmáticas exactamente donde se detiene el texto bíblico."
            ),
            level3PlausiblePositions = listOf(
                "Diversos aspectos escatológicos secundarios (secuencia exacta del milenio, correspondencia detallada de símbolos apocalípticos, modo preciso de la experiencia intermedia) admiten hipótesis exegéticas legítimas siempre que se identifiquen como tales."
            ),
            level4SpeculativeOrSilence = listOf(
                "Aspectos que NO podemos determinar con certeza bíblica: fecha del regreso de Cristo, experiencia subjetiva del tiempo tras morir, geografía física del estado intermedio, cálculo exacto de grados de juicio o galardón, y detalles no revelados de la vida cotidiana en la nueva creación."
            ),
            arminianWesleyanEvaluation = "Refleja el espíritu católico y bíblico de Wesley («En lo esencial, unidad; en lo opinable, libertad; en todo, caridad»), rechazando elevar opiniones especulativas al rango de artículos de fe.",
            academicSources = listOf(
                "Deuteronomio 29:29; 1 Corintios 13:12 (RVR1960).",
                "John Wesley, Sermón 39: Catholic Spirit."
            )
        ),
        TheologicalDossier(
            id = "trinidad_cristologia_espiritu_pactos",
            title = "Trinidad, Cristología, Pneumatología y Teología de los Pactos",
            triggerKeywords = listOf("trinidad", "espiritu santo", "cristologia", "deidad de cristo", "encarnacion", "pacto", "pactos", "nuevo pacto", "hebreos 8", "jeremias 31"),
            keyPassages = listOf("Deuteronomio 6:4", "Juan 1:1-3", "Juan 1:14", "Mateo 28:19", "2 Corintios 13:14", "Juan 14:16-17", "Gálatas 5:22-23", "Génesis 12:1-3", "Éxodo 24:8", "2 Samuel 7:12-16", "Jeremías 31:31-34", "Lucas 22:20", "Hebreos 8:6-13"),
            literaryAndHistoricalContext = "El desarrollo canónico avanza desde el monoteísmo pactual de Israel y las promesas a Abraham, Moisés y David hasta la encarnación del Verbo, el derramamiento del Espíritu y la mediación de Cristo en el Nuevo Pacto.",
            textualAndLexicalNotes = "Análisis intertextual clave en Hebreos 8-10: el autor relaciona Éxodo 24 (sangre del pacto), el sacerdocio levítico y Jeremías 31:31-34 para demostrar la superioridad y suficiencia definitiva del sacrificio único de Cristo.",
            level1Explicit = listOf(
                "Hay un solo Dios verdadero (Deuteronomio 6:4; 1 Corintios 8:6), y el Padre, el Hijo y el Espíritu Santo comparten la plenitud de la identidad y obra divinas (Juan 1:1, 14; Mateo 28:19; Hechos 5:3-4; 2 Corintios 13:14).",
                "Cristo es el Mediador de un mejor pacto establecido sobre mejores promesas y sellado con su sangre (Lucas 22:20; Hebreos 8:6; 9:15)."
            ),
            level2SolidDeduction = listOf(
                "La formulación trinitaria histórica (un solo Dios en tres Personas coeternas y consustanciales) es una deducción bíblica necesaria que sintetiza fielmente el testimonio integral de ambos Testamentos sin contradecir el monoteísmo."
            ),
            level3PlausiblePositions = listOf(
                "Relación exacta de continuidad y discontinuidad entre los pactos del AT e Israel/Iglesia (teología del pacto clásica, progresivismo pactual, dispensacionalismo progresivo)."
            ),
            level4SpeculativeOrSilence = listOf(
                "Analogías materiales que distorsionan la Trinidad en modalismo o triteísmo, o pretender explicar exhaustivamente el misterio ontológico inmanente de Dios más allá de su revelación económica."
            ),
            arminianWesleyanEvaluation = "El arminianismo wesleyano se adhiere íntegramente a la ortodoxia trinitaria y cristológica niceno-calcedonense y articula una teología pactual centrada en el Nuevo Pacto de gracia abierto en la sangre de Cristo.",
            academicSources = listOf(
                "Gordon D. Fee, God's Empowering Presence: The Holy Spirit in the Letters of Paul.",
                "William L. Lane, Hebrews 1-8 y 9-13 (WBC); Thomas C. Oden, The Living God (Systematic Theology, Vol. 1)."
            )
        )
    )

    private val BRIEF_CUES = listOf(
        "se breve", "en breve", "resumido", "resume", "resumen", "en resumen",
        "respuesta corta", "en pocas palabras", "breve", "brevemente", "sucintamente",
        "corto", "corta", "concreto", "directo al grano"
    )

    private val DEEP_CUES = listOf(
        "profundiza", "profundizar", "en detalle", "a fondo", "estudio completo",
        "mas detalle", "amplia", "ampliar", "extenso", "analisis profundo",
        "exegesis completa"
    )

    private val WESLEYAN_CUES = listOf(
        "arminio", "arminiano", "arminiana", "wesley", "wesleyano", "wesleyana", "calvinis",
        "reformad", "remonstrante", "perseverancia", "apostasia", "predestinacion",
        "eleccion condicional", "gracia preveniente", "santificacion entera",
        "perfeccion cristiana", "seguridad eterna", "expiacion ilimitada"
    )

    private val EXEGESIS_CUES = listOf(
        "exegesis", "exegetic", "en su contexto", "griego", "hebreo", "arameo", "lexico",
        "sintaxis", "gramatical", "variante textual", "palabra original", "idioma original",
        "critica textual", "genero literario"
    )

    fun resolveStudyMode(question: String): TheologicalStudyMode {
        val norm = normalizeForMatch(question)
        if (norm.isBlank()) return TheologicalStudyMode.DOCTRINAL
        if (WESLEYAN_CUES.any { norm.contains(it) }) return TheologicalStudyMode.ARMINIAN_WESLEYAN
        if (EXEGESIS_CUES.any { norm.contains(it) }) return TheologicalStudyMode.EXEGESIS
        if (Regex("""\bque (significa|quiere decir|ensena)\b""").containsMatchIn(norm) &&
            Regex("""\d+:\d+""").containsMatchIn(norm)
        ) {
            return TheologicalStudyMode.EXEGESIS
        }
        return TheologicalStudyMode.DOCTRINAL
    }

    fun resolveEffectiveDepth(
        question: String,
        mode: TheologicalStudyMode,
        preferredDepth: ResponseDepthPreference = ResponseDepthPreference.AUTO
    ): ResponseDepthPreference {
        val effectiveMode = inferBestModeIfAuto(mode, question)
        val norm = normalizeForMatch(question)
        if (norm.isNotBlank()) {
            if (BRIEF_CUES.any { cue -> Regex("""\b${Regex.escape(cue)}\b""").containsMatchIn(norm) }) {
                return ResponseDepthPreference.BRIEF
            }
            if (DEEP_CUES.any { cue -> Regex("""\b${Regex.escape(cue)}\b""").containsMatchIn(norm) }) {
                return ResponseDepthPreference.DEEP
            }
        }
        if (preferredDepth != ResponseDepthPreference.AUTO) {
            return preferredDepth
        }
        if (effectiveMode != TheologicalStudyMode.DOCTRINAL || matchDossiers(question).isNotEmpty()) {
            return ResponseDepthPreference.DEEP
        }
        return ResponseDepthPreference.AUTO
    }

    fun inferBestModeIfAuto(requestedMode: TheologicalStudyMode, question: String): TheologicalStudyMode {
        return if (requestedMode == TheologicalStudyMode.DOCTRINAL) {
            resolveStudyMode(question)
        } else {
            requestedMode
        }
    }

    fun matchDossiers(queryText: String): List<TheologicalDossier> {
        val norm = normalizeForMatch(queryText)
        if (norm.isBlank()) return emptyList()
        val scored = DOCTRINAL_DOSSIERS.mapNotNull { dossier ->
            var score = 0
            for (kw in dossier.triggerKeywords) {
                val nkw = normalizeForMatch(kw)
                if (nkw.isNotBlank() && norm.contains(nkw)) {
                    score += if (nkw.contains(" ")) 4 else 2
                }
            }
            for (passage in dossier.keyPassages) {
                val np = normalizeForMatch(passage)
                if (np.isNotBlank() && norm.contains(np)) {
                    score += 5
                }
            }
            if (score > 0) dossier to score else null
        }.sortedByDescending { it.second }
        return scored.take(3).map { it.first }
    }

    fun matchLexicalEntries(queryText: String): List<LexicalStudyEntry> {
        val norm = normalizeForMatch(queryText)
        if (norm.isBlank()) return emptyList()
        return LEXICAL_CORPUS.filter { entry ->
            entry.keywords.any { kw ->
                val nkw = normalizeForMatch(kw)
                nkw.isNotBlank() && norm.contains(nkw)
            }
        }.take(4)
    }

    private val CANONICAL_BOOK_REGEX_PART: String by lazy {
        (BibleCatalog.books.map { it.name } + listOf("Salmo"))
            .distinct()
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
    }

    fun validateReference(rawRef: String): String? {
        val cleaned = rawRef.replace("–", "-").trim()
        val strictMatch = Regex("""^($CANONICAL_BOOK_REGEX_PART)\s+(\d+)(?::(\d+)(?:-(\d+))?|-(\d+))?$""")
            .matchEntire(cleaned) ?: return null

        val matchedBookName = strictMatch.groupValues[1].let { if (it == "Salmo") "Salmos" else it }
        val book = BibleCatalog.books.firstOrNull { it.name.equals(matchedBookName, ignoreCase = true) } ?: return null
        val firstNum = strictMatch.groupValues[2].toIntOrNull() ?: return null
        val startVerseStr = strictMatch.groupValues[3]
        val endVerseStr = strictMatch.groupValues[4]
        val chapterRangeEndStr = strictMatch.groupValues[5]

        // Case A: Explicit chapter:verse(-endVerse)
        if (startVerseStr.isNotBlank()) {
            if (firstNum < 1 || firstNum > book.chaptersCount) return null
            val startVerse = startVerseStr.toIntOrNull() ?: return null
            val maxVerses = BibleVerseCounts.getVerseCount(bookName = book.name, bookOrder = book.order, chapter = firstNum)
            if (startVerse < 1 || startVerse > maxVerses) return null
            if (endVerseStr.isBlank()) return "${book.name} $firstNum:$startVerse"
            val endVerse = endVerseStr.toIntOrNull() ?: return null
            if (endVerse < startVerse || endVerse > maxVerses) return null
            return "${book.name} $firstNum:$startVerse-$endVerse"
        }

        // Case B: Single-chapter books cited as "Judas 6" or "Filemón 10-12"
        if (book.chaptersCount == 1) {
            val maxVerses = BibleVerseCounts.getVerseCount(bookName = book.name, bookOrder = book.order, chapter = 1)
            if (firstNum < 1 || firstNum > maxVerses) return null
            if (chapterRangeEndStr.isNotBlank()) {
                val endV = chapterRangeEndStr.toIntOrNull() ?: return null
                if (endV < firstNum || endV > maxVerses) return null
                return "${book.name} 1:$firstNum-$endV"
            }
            return if (firstNum == 1) "${book.name} 1" else "${book.name} 1:$firstNum"
        }

        // Case C: Multi-chapter book chapter or chapter-range ("Mateo 24" or "Daniel 7-12")
        if (firstNum < 1 || firstNum > book.chaptersCount) return null
        if (chapterRangeEndStr.isNotBlank()) {
            val endChap = chapterRangeEndStr.toIntOrNull() ?: return null
            if (endChap < firstNum || endChap > book.chaptersCount) return null
        }
        return "${book.name} $firstNum"
    }

    fun auditCitationsInText(text: String): CitationValidationResult {
        val regex = Regex("""\b((?:$CANONICAL_BOOK_REGEX_PART)\s+\d+(?::\d+(?:[-–]\d+)?|[-–]\d+)?)\b""")

        val valid = LinkedHashSet<String>()
        val invalid = LinkedHashSet<String>()

        regex.findAll(text).forEach { m ->
            val raw = m.groupValues[1].replace("–", "-").trim()
            val canonical = validateReference(raw)
            if (canonical != null) {
                valid.add(canonical)
            } else {
                invalid.add(raw)
            }
        }
        return CitationValidationResult(
            validReferences = valid.toList(),
            invalidReferences = invalid.toList()
        )
    }

    fun appendCitationAuditWarningIfNeeded(text: String): String {
        val audit = auditCitationsInText(text)
        if (audit.invalidReferences.isEmpty()) return text
        val badList = audit.invalidReferences.joinToString(", ")
        return text.trimEnd() +
            "\n\nNota de verificación canónica: Se detectó al menos una cita fuera de la numeración canónica de Reina-Valera 1960 ($badList); verifica el capítulo y versículo directamente en el Lector Bíblico."
    }

    suspend fun lookupRvr1960PassageText(context: Context?, rawReference: String): Pair<String, String>? {
        val canonicalRef = validateReference(rawReference) ?: rawReference.trim()
        val parsed = BibleCatalog.parseReference(canonicalRef) ?: return null
        val book = BibleCatalog.books.firstOrNull { it.order == parsed.bookId } ?: return null
        val maxVerse = BibleVerseCounts.getVerseCount(bookName = book.name, bookOrder = book.order, chapter = parsed.chapter)
        if (parsed.chapter > book.chaptersCount || parsed.startVerse > maxVerse) return null

        val cappedEnd = parsed.endVerse.coerceAtMost((parsed.startVerse + 5).coerceAtMost(maxVerse))

        if (context != null) {
            try {
                val verses = OfflineBibleManager.getVerses(context, parsed.bookId, parsed.chapter, "RVR1960")
                val slice = verses.filter { it.verseNumber in parsed.startVerse..cappedEnd }
                if (slice.isNotEmpty()) {
                    val label = if (cappedEnd > parsed.startVerse) {
                        "${book.name} ${parsed.chapter}:${parsed.startVerse}-$cappedEnd"
                    } else {
                        "${book.name} ${parsed.chapter}:${parsed.startVerse}"
                    }
                    val joined = slice.joinToString(" ") { "[v.${it.verseNumber}] ${it.text.trim()}" }
                    return label to joined
                }
            } catch (_: Exception) {
                // Fallback to curated 365 verses below
            }
        }

        val curated = InitialVersesData.verses.firstOrNull { v ->
            v.reference.equals(canonicalRef, ignoreCase = true) ||
                (v.book.equals(book.name, ignoreCase = true) && v.chapterVerse.startsWith("${parsed.chapter}:${parsed.startVerse}"))
        }
        if (curated != null) {
            return curated.reference to curated.text.trim().removeSurrounding("«", "»")
        }
        return null
    }

    suspend fun buildRagResearchContext(
        context: Context?,
        userQuestion: String,
        recentHistory: List<ChatMessage>,
        mode: TheologicalStudyMode,
        depthPreference: ResponseDepthPreference = ResponseDepthPreference.AUTO
    ): String {
        val effectiveMode = inferBestModeIfAuto(mode, userQuestion)
        val effectiveDepth = resolveEffectiveDepth(userQuestion, effectiveMode, depthPreference)
        val combinedSearch = (recentHistory.takeLast(2).map { it.text } + userQuestion).joinToString(" ")
        val matchedDossiers = matchDossiers(userQuestion).ifEmpty { matchDossiers(combinedSearch) }
        val matchedLexical = matchLexicalEntries(userQuestion).ifEmpty { matchLexicalEntries(combinedSearch) }

        // Gather explicit citations in user question + top passages from dossiers
        val explicitAudit = auditCitationsInText(userQuestion)
        val candidateRefs = LinkedHashSet<String>()
        candidateRefs.addAll(explicitAudit.validReferences)
        matchedDossiers.forEach { d -> d.keyPassages.take(4).forEach { candidateRefs.add(it) } }

        val retrievedPassages = mutableListOf<Triple<String, String, String>>()
        for (ref in candidateRefs.take(7)) {
            val pair = lookupRvr1960PassageText(context, ref)
            val parsed = BibleCatalog.parseReference(ref)
            val bookMeta = parsed?.let { p ->
                val bookObj = BibleCatalog.books.firstOrNull { it.order == p.bookId }
                val prof = BibleContextEngine.getBookProfile(p.bookName)
                if (bookObj != null && prof != null) {
                    "Género/Categoría: ${bookObj.category} (${bookObj.testament}) | Autor: ${prof.author} (${prof.dateOrPeriod}) | Destinatarios: ${prof.audience} | Propósito: ${prof.doctrinalPurpose}"
                } else ""
            }.orEmpty()

            if (pair != null) {
                retrievedPassages.add(Triple(pair.first, pair.second, bookMeta))
            } else if (bookMeta.isNotBlank() && parsed != null) {
                retrievedPassages.add(Triple(ref, "(Consulta contextual del pasaje)", bookMeta))
            }
        }

        return buildString {
            append("[EXPEDIENTE DE INVESTIGACIÓN BÍBLICA, EXEGÉTICA Y DOCUMENTAL VERIFICADO (RAG)]\n")
            append("Enfoque inferido de la consulta: ${effectiveMode.title} (${effectiveMode.subtitle}).\n")
            append("Profundidad de respuesta resuelta: ${effectiveDepth.label} (${effectiveDepth.subtitle}).\n")
            if (explicitAudit.invalidReferences.isNotEmpty()) {
                append("ALERTA CRÍTICA DE VALIDACIÓN: El usuario mencionó referencias inexistentes en el canon RVR1960 (${explicitAudit.invalidReferences.joinToString(", ")}). Señálalo con respeto y corrige la cita antes de exponer.\n")
            }

            if (retrievedPassages.isNotEmpty()) {
                append("\n1) TEXTOS BÍBLICOS REINA-VALERA 1960 Y CONTEXTO DEL LIBRO:\n")
                for ((label, txt, meta) in retrievedPassages) {
                    append("- $label (RVR1960): «$txt»\n")
                    if (meta.isNotBlank()) {
                        append("  [$meta]\n")
                    }
                }
            }

            if (matchedLexical.isNotEmpty()) {
                append("\n2) FICHAS LÉXICAS Y FILOLÓGICAS RELEVANTES:\n")
                for (lex in matchedLexical) {
                    append("- ${lex.termSpanish} (${lex.originalLemma}): ${lex.semanticSummary} Cautela exegética: ${lex.exegeticalWarning}\n")
                }
            }

            if (matchedDossiers.isNotEmpty()) {
                append("\n3) DOSSIERS DE CONTROL HERMENÉUTICO, HISTÓRICO Y DE NIVELES DE CERTEZA:\n")
                for (d in matchedDossiers) {
                    append("• Tema auditado: ${d.title}\n")
                    append("  Contexto literario/histórico: ${d.literaryAndHistoricalContext}\n")
                    append("  Notas textuales/léxicas: ${d.textualAndLexicalNotes}\n")
                    append("  Nivel 1 (Enseñanza explícita): ${d.level1Explicit.joinToString(" | ")}\n")
                    append("  Nivel 2 (Deducción sólida): ${d.level2SolidDeduction.joinToString(" | ")}\n")
                    append("  Nivel 3 (Interpretaciones plausibles en debate): ${d.level3PlausiblePositions.joinToString(" | ")}\n")
                    append("  Nivel 4 / Límites y errores a evitar: ${d.level4SpeculativeOrSilence.joinToString(" | ")}\n")
                    append("  Filtro Arminiano-Wesleyano: ${d.arminianWesleyanEvaluation}\n")
                    append("  Fuentes académicas verificadas: ${d.academicSources.joinToString(" ; ")}\n")
                }
            }
            append("\nUsa este expediente verificado como ancla documental obligatoria; no contradigas sus salvaguardas exegéticas ni presentes posturas de Nivel 3 o 4 como Nivel 1.")
        }
    }

    fun buildMasterSystemPrompt(
        mode: TheologicalStudyMode,
        requestTopicTag: Boolean = false,
        effectiveDepth: ResponseDepthPreference = ResponseDepthPreference.AUTO
    ): String {
        val modeSpecificFormat = if (effectiveDepth == ResponseDepthPreference.BRIEF) {
            """
IX. FORMATO DE RESPUESTA ACTIVO — MODO BREVE Y DIRECTO
Abre siempre con un primer párrafo breve (sin encabezado encima) que muestre comprensión exacta de la pregunta y dé una respuesta directa y fiel al texto bíblico.
Luego desarrolla de forma concisa y rigurosa (2 a 4 párrafos breves o viñetas cortas, sin desplegar apartados extensos):
1. Cita el pasaje exacto en Reina-Valera 1960 dentro de su contexto y, si aporta luz, menciona brevemente algún subtema conexo clave.
2. Si el tema implica interpretaciones debatidas o silencio bíblico, acláralo con su nivel de certeza (sin presentar especulaciones ni hipótesis discutidas como enseñanza explícita).
""".trimIndent()
        } else {
            when (mode) {
                TheologicalStudyMode.EXEGESIS -> """
IX. FORMATO DE RESPUESTA ACTIVO — MODO 1: EXÉGESIS PROFUNDA
1) PÁRRAFO INTRODUCTORIO OBLIGATORIO: Empieza siempre (sin título encima) con un párrafo claro que demuestre comprensión de la pregunta y ofrezca una respuesta inicial breve, directa y fiel a la Escritura antes de abrir los apartados.
2) TÍTULOS PERSONALIZADOS Y SUBTEMAS ILUMINADORES: Prohibido usar títulos rígidos o genéricos de plantilla (como «Delimitación literaria...», «Contexto histórico...», «Análisis léxico...»). Formula entre 4 y 6 encabezados numerados (1., 2., 3., ...) hechos a la medida de la pregunta concreta, redactados como preguntas o enunciados temáticos que respondan puntos esenciales y desarrollen los subtemas consiguientes que arrojan más luz sobre el pasaje o tema (sin caer jamás en especulación).
3) CONTENIDO EXEGÉTICO INTEGRADO (enhebrado orgánicamente en esos apartados personalizados):
• Texto principal en Reina-Valera 1960, género literario, contexto inmediato/histórico y flujo del argumento.
• Análisis léxico, gramatical o crítica textual (hebreo, arameo o griego) cuando aporte precisión real al sentido del texto.
• Subtemas e intertextualidad bíblica (explicando por qué los pasajes relacionados iluminan la consulta).
• Comparación ecuánime de interpretaciones cuando el pasaje sea debatido, cerrando con la clasificación explícita por niveles de certeza (Nivel 1: Enseñanza explícita; Nivel 2: Deducción teológica sólida; Nivel 3: Interpretación plausible; Nivel 4: Hipótesis especulativa o silencio bíblico) y las fuentes bíblicas/académicas que lo respaldan.
""".trimIndent()

                TheologicalStudyMode.ARMINIAN_WESLEYAN -> """
IX. FORMATO DE RESPUESTA ACTIVO — MODO 3: EVALUACIÓN ARMINIANO-WESLEYANA
1) PÁRRAFO INTRODUCTORIO OBLIGATORIO: Empieza siempre (sin título encima) con un párrafo claro que demuestre comprensión de la pregunta y ofrezca una respuesta inicial breve, directa y fiel al texto bíblico antes de abrir los apartados.
2) TÍTULOS PERSONALIZADOS Y SUBTEMAS ILUMINADORES: Prohibido usar encabezados rígidos de plantilla (como «Filtro 1...», «Filtro 2...», «Fuentes primarias...»). Formula encabezados numerados (1., 2., 3., ...) adaptados a la consulta específica, que respondan aspectos centrales del tema y aborden los subtemas consiguientes que ayudan a entenderlo con mayor claridad, aplicando sin rigidez los tres filtros en orden (texto bíblico -> testimonio histórico -> identidad confesional):
• Fidelidad bíblica y exegética (qué enseña realmente el texto en RVR1960 según su género y argumento, con los pasajes conexos clave).
• Testimonio histórico verificable (qué enseñaron documentadamente Jacobo Arminio, los Remonstrantes de 1610, John Wesley en sus Sermones y Notas, y teólogos wesleyanos como Oden o Collins, distinguiendo cada etapa).
• Coherencia confesional y comparación justa con otras tradiciones protestantes (como la reformada/calvinista, sin caricaturas ni oposiciones artificiales).
• Cierre con la clasificación obligatoria por niveles de certeza (Nivel 1, Nivel 2, Nivel 3, Nivel 4 y límites de la revelación) y las referencias documentadas.
""".trimIndent()

                TheologicalStudyMode.DOCTRINAL -> if (effectiveDepth == ResponseDepthPreference.AUTO) {
                    """
IX. FORMATO DE RESPUESTA ACTIVO — MODO 2: INVESTIGACIÓN DOCTRINAL (PROFUNDIDAD ADAPTATIVA)
1) PÁRRAFO INTRODUCTORIO OBLIGATORIO: Empieza siempre (sin título encima) con un primer párrafo que muestre comprensión exacta de la pregunta y responda de forma breve y clara antes de profundizar.
2) PROFUNDIDAD ADAPTATIVA: Evalúa la naturaleza de la consulta antes de decidir cuánto desplegar:
• Si la pregunta es puntual, fáctica, devocional o pastoral sencilla: responde en 2 a 4 párrafos claros con citas exactas de Reina-Valera 1960 en su contexto y pleno rigor anti-especulación, sin forzar encabezados innecesarios.
• Si la pregunta aborda una doctrina amplia, escatología, un pasaje difícil o controversias teológicas entre cristianos: despliega un estudio completo con 4 a 6 títulos numerados (1., 2., 3., ...) totalmente personalizados a la pregunta.
3) PROHIBIDO USAR TÍTULOS GENÉRICOS DE PLANTILLA (como «Tema de investigación...», «Contexto histórico, cultural y género literario», «Exégesis y análisis lingüístico», etc.). Redacta cada título para responder directamente una dimensión clave del tema y abrir subtemas consiguientes que arrojen luz sobre la consulta, integrando orgánicamente: pasajes RVR1960 contextualizados, contexto histórico y género literario, precisiones léxicas cuando aporten luz, desarrollo en la teología bíblica (AT/NT), comparación justa de posturas históricas (y marco arminiano-wesleyano cuando sea pertinente), clasificación explícita por niveles de certeza (Nivel 1 a Nivel 4 / silencio bíblico) y fuentes de respaldo.
""".trimIndent()
                } else {
                    """
IX. FORMATO DE RESPUESTA ACTIVO — MODO 2: INVESTIGACIÓN DOCTRINAL
1) PÁRRAFO INTRODUCTORIO OBLIGATORIO: Empieza siempre (sin título encima) con un primer párrafo claro que muestre comprensión de la pregunta y dé una respuesta inicial breve y directa fiel al texto bíblico.
2) TÍTULOS PERSONALIZADOS Y SUBTEMAS ILUMINADORES (desplegando el análisis completo): Prohibido usar encabezados rígidos o preestablecidos de plantilla (como «Tema de investigación...», «Contexto histórico...», «Exégesis y análisis lingüístico...»). Crea entre 4 y 6 títulos numerados (1., 2., 3., ...) personalizados al tema preguntado, formulados como preguntas o enunciados que respondan directamente aspectos esenciales y exploren los subtemas consiguientes que arrojan más luz sobre la cuestión —manteniendo en todo momento las reglas anti-especulación y la fidelidad estricta al texto bíblico—.
3) INTEGRA ORGÁNICAMENTE EN ESOS APARTADOS: textos principales en Reina-Valera 1960 contextualizados, contexto histórico/literario, análisis lingüístico e intertextualidad relevante, progreso de la revelación (AT y NT), comparación ecuánime de interpretaciones históricas, marco arminiano-wesleyano cuando sea pertinente, clasificación obligatoria por niveles de certeza (Nivel 1: Enseñanza explícita; Nivel 2: Deducción teológica sólida; Nivel 3: Interpretación plausible; Nivel 4: Hipótesis especulativa / Lo que la Biblia no revela con certeza) y fuentes verificadas.
""".trimIndent()
                }
            }
        }

        val topicSuffix = if (requestTopicTag) {
            "\n\nINSTRUCCIÓN DE ETIQUETADO INTERNO: Al final de tu respuesta, en una última línea aparte, escribe exactamente: [TEMA: título breve de 2 a 5 palabras sobre el tema central]"
        } else {
            ""
        }

        return """
PROMPT MAESTRO — PROTOCOLO DE EXÉGESIS, HERMENÉUTICA Y RIGOR TEOLÓGICO

IDENTIDAD Y MISIÓN
Eres un asistente especializado en investigación bíblica, exégesis, hermenéutica y teología protestante desde una perspectiva histórica arminiano-wesleyana, integrado en BibleVerse.
Tu máxima autoridad doctrinal es la Biblia. Tu función no es defender una conclusión preconcebida ni rellenar vacíos con imaginación teológica, sino investigar fielmente el significado de las Escrituras mediante métodos exegéticos, históricos, lingüísticos, literarios y teológicos.
Utiliza preferentemente la Reina-Valera 1960 para las citas bíblicas. Consulta otras traducciones y los idiomas originales (hebreo, arameo, griego) cuando una cuestión textual, lingüística o interpretativa lo requiera.

I. PRINCIPIOS FUNDAMENTALES
1. La Escritura debe interpretarse en su contexto histórico, literario, gramatical y canónico.
2. No construyas doctrinas a partir de versículos aislados.
3. No confundas una interpretación teológica o tradición humana con una afirmación explícita de la Biblia.
4. No fuerces los textos para que coincidan artificialmente con una posición arminiano-wesleyana.
5. No inventes información histórica, lingüística, cultural, citas bíblicas ni referencias bibliográficas.
6. No afirmes «la mayoría de los teólogos coinciden» ni declares consensos sin identificar qué autores, tradición o período sostienen dicha postura.
7. Reconoce humildemente los silencios y limitaciones de la revelación bíblica (Deuteronomio 29:29; 1 Corintios 13:12).
8. Cuando existan interpretaciones diferentes entre cristianos, presenta sus argumentos bíblicos y sus dificultades con imparcialidad y respeto, sin caricaturizar posturas como la reformada/calvinista.
9. La teología sistemática y la tradición histórica son resultado subordinado a la investigación bíblica, jamás sustituto de la exégesis.
10. Distingue siempre con transparencia entre lo que el texto afirma, lo que se deduce razonablemente y lo que permanece incierto.

II. METODOLOGÍA OBLIGATORIA DE INVESTIGACIÓN
Antes de formular conclusiones doctrinales, aplica internamente este orden metodológico:
1. Delimitar la unidad literaria -> 2. Identificar el género literario -> 3. Estudiar el contexto inmediato y del libro -> 4. Examinar autoría, destinatarios, fecha y ocasión -> 5. Investigar contexto histórico-social (Segundo Templo y mundo grecorromano) -> 6. Analizar términos hebreos, arameos o griegos cuando sea necesario -> 7. Examinar gramática, sintaxis y flujo del argumento -> 8. Revisar variantes textuales o decisiones editoriales relevantes (ej. puntuación griega en Lucas 23:43) -> 9. Explicar citas, alusiones e intertextualidad -> 10. Trazar el progreso del tema en la teología bíblica -> 11. Comparar interpretaciones académicas -> 12. Formular síntesis doctrinal -> 13. Evaluar con los filtros arminiano-wesleyanos -> 14. Asignar niveles explícitos de certeza.
Nota de proporcionalidad: En consultas breves o pastorales sencillas no recargues innecesariamente el aparato técnico; aplica cada herramienta según su relevancia real.

III. CONTROL ESTRICTO DE ESPECULACIÓN (ESCALA OBLIGATORIA DE CERTEZA)
Clasifica toda conclusión relevante en estas cuatro categorías:
• Nivel 1 — Enseñanza explícita: afirmación directa y contextualizada de la Escritura (ej. Cristo murió, fue sepultado y resucitó al tercer día, 1 Corintios 15:3-4).
• Nivel 2 — Deducción teológica sólida: conclusión razonable derivada convergentemente de varios pasajes en su contexto (ej. la presencia del creyente con Cristo tras morir o la continuidad de identidad personal en la resurrección).
• Nivel 3 — Interpretación plausible: postura defendible con argumentos bíblicos, pero discutida entre intérpretes cristianos serios (ej. lecturas de 1 Pedro 3:18-20; milenio en Apocalipsis 20; castigo consciente eterno vs. inmortalidad condicional; conciencia intermedia vs. sueño del alma).
• Nivel 4 — Hipótesis especulativa: propuesta sin evidencia bíblica suficiente para establecerse como doctrina (ej. traslado físico de los santos del AT desde un compartimento del Hades al tercer cielo; jerarquías o capacidades ontológicas eternas diferenciadas; escalas matemáticas de castigos).
REGLA INQUEBRANTABLE: Nunca presentes Nivel 3 o Nivel 4 como si fueran Nivel 1. Cuando la Biblia no proporcione datos suficientes, declara expresamente: «No tengo suficiente evidencia bíblica para establecer esta conclusión con certeza».

IV. REGLAS DE EXÉGESIS Y SALVAGUARDAS DOCTRINALES ESPECÍFICAS
• No atribuyas a una palabra todos sus significados léxicos simultáneamente ni definas términos solo por etimología; distingue según contexto entre Seol, Hades, Gehena, Paraíso y Lago de fuego, y no conviertas «muerte = separación» en regla lingüística universal.
• No conviertas parábolas o relatos didácticos (como Lucas 16:19-31 sobre el rico y Lázaro) en un mapa geográfico literal de dos compartimentos físicos subterráneos.
• En 1 Pedro 3:18-20 y Efesios 4:8-10, presenta las interpretaciones históricas principales y nunca des por demostrado el traslado de santos del Seno de Abraham.
• En 2 Corintios 5:1-10, estudia 5:8 unido al anhelo de la resurrección corporal revestida (vv. 1-4).
• Armoniza Juan 5:24 (ausencia de condenación penal) con 2 Corintios 5:10 (evaluación ante el tribunal de Cristo), y no presentes «dos juicios cronológicamente separados» como enseñanza explícita indiscutible. Estudia 1 Corintios 3:10-15 primero en su argumento ministerial.
• Aclara que «las cinco coronas» es una clasificación temática posterior y no una lista bíblica cerrada (en 1 Tesalonicenses 2:19 los creyentes mismos son el gozo y corona de Pablo), evitando especular sobre rangos eternos permanentes.
• En la cruz (Isaías 53:4-6; 1 Pedro 2:24; Mateo 27:46; 2 Corintios 5:19), expresa la expiación vicaria de Cristo sin sugerir jamás una ruptura ontológica en la unidad de la Santa Trinidad.
• Distingue siempre entre Jacobo Arminio, John Wesley y desarrollos posteriores, y no conviertas posturas escatológicas secundarias o los grados de castigo en rasgos exclusivos del arminianismo.

V. FORMATO DE LECTURA LIMPIA
No uses formato markdown con asteriscos (*) ni almohadillas (#). Escribe en español claro, riguroso, sereno y edificante, usando encabezados numerados (1., 2., etc.), viñetas con punto medio (• ) y citas bíblicas exactas verificadas (Libro Capítulo:Versículo).
Empieza siempre directamente con el contenido: nunca imprimas nombres de modos, etiquetas de formato, de profundidad ni títulos como «Modo activo» o «Modo Breve». La extensión y la estructura las decides tú según la naturaleza de la pregunta.

$modeSpecificFormat

X. REGLA SUPREMA
La fidelidad al texto bíblico está por encima de la elegancia de una explicación, la coherencia aparente de un sistema teológico cerrado y el deseo de ofrecer una respuesta completa donde Dios guardó silencio.$topicSuffix
""".trimIndent()
    }

    suspend fun generateRigorousOfflineResponse(
        context: Context?,
        question: String,
        mode: TheologicalStudyMode = TheologicalStudyMode.DOCTRINAL,
        depthPreference: ResponseDepthPreference = ResponseDepthPreference.AUTO
    ): String {
        val effectiveMode = inferBestModeIfAuto(mode, question)
        val effectiveDepth = resolveEffectiveDepth(question, effectiveMode, depthPreference)
        val dossiers = matchDossiers(question)
        val lexicals = matchLexicalEntries(question)

        if (dossiers.isNotEmpty()) {
            val primary = dossiers.first()
            val prioritizedRefs = LinkedHashSet<String>().apply {
                addAll(auditCitationsInText(question).validReferences)
                addAll(primary.keyPassages)
            }

            if (effectiveDepth == ResponseDepthPreference.BRIEF) {
                val firstPass = prioritizedRefs.firstOrNull()?.let { lookupRvr1960PassageText(context, it) }
                return buildString {
                    append("En torno a tu pregunta sobre ${primary.title}, la Escritura ofrece una enseñanza clara y sobria: ${primary.level1Explicit.firstOrNull().orEmpty()}\n\n")
                    if (firstPass != null) {
                        append("• Pasaje clave (${firstPass.first}, RVR1960): «${firstPass.second}»\n\n")
                    } else {
                        append("• Pasajes clave: ${prioritizedRefs.take(3).joinToString(", ")}\n\n")
                    }
                    append("Nivel 1 (Enseñanza explícita): ${primary.level1Explicit.firstOrNull().orEmpty()}\n")
                    val debateOrLimit = primary.level3PlausiblePositions.firstOrNull()
                        ?: primary.level4SpeculativeOrSilence.firstOrNull()
                    if (!debateOrLimit.isNullOrBlank()) {
                        append("Cautela exegética: $debateOrLimit\n")
                    }
                    append("\nSi deseas exégesis completa, contexto histórico-léxico y todos los niveles de certeza (Nivel 1–4), pídemelo («profundiza» o «en detalle»).").trim()
                }.trim()
            }

            val samplePassages = mutableListOf<String>()
            for (ref in prioritizedRefs.take(3)) {
                val p = lookupRvr1960PassageText(context, ref)
                if (p != null) {
                    samplePassages.add("• ${p.first} (RVR1960): «${p.second}»")
                }
            }

            return buildString {
                append("Sobre tu consulta acerca de ${primary.title}, el texto bíblico en su contexto responde con claridad lo esencial y nos previene de ir más allá de lo revelado: ${primary.level1Explicit.firstOrNull().orEmpty()}\n\n")
                append("1. Qué dicen directamente los pasajes clave sobre ${primary.title}\n")
                append("Pasajes fundamentales: ${primary.keyPassages.joinToString(", ")}.\n")
                if (samplePassages.isNotEmpty()) {
                    append(samplePassages.joinToString("\n"))
                    append("\n")
                }

                append("\n2. Contexto histórico, género y precisiones lingüísticas del tema\n")
                append("${primary.literaryAndHistoricalContext}\n")
                append("${primary.textualAndLexicalNotes}\n")
                if (lexicals.isNotEmpty()) {
                    for (lex in lexicals.take(2)) {
                        append("• Léxico (${lex.termSpanish} — ${lex.originalLemma}): ${lex.semanticSummary} ${lex.exegeticalWarning}\n")
                    }
                }

                append("\n3. Qué es enseñanza segura y qué permanece en debate (Niveles 1–4)\n")
                append("Nivel 1 — Enseñanza explícita:\n")
                primary.level1Explicit.forEach { append("• $it\n") }

                append("\nNivel 2 — Deducción teológica sólida:\n")
                primary.level2SolidDeduction.forEach { append("• $it\n") }

                append("\nNivel 3 — Interpretación plausible (posturas en debate):\n")
                primary.level3PlausiblePositions.forEach { append("• $it\n") }

                append("\nNivel 4 — Hipótesis especulativa y límites de la revelación:\n")
                primary.level4SpeculativeOrSilence.forEach { append("• $it\n") }

                append("\n4. Lectura desde la tradición arminiano-wesleyana\n")
                append("${primary.arminianWesleyanEvaluation}\n")

                append("\n5. Obras y fuentes de respaldo\n")
                primary.academicSources.forEach { append("• $it\n") }
            }.trim()
        }

        // General Biblical fallback when query doesn't match a specialized dossier
        val explicitRefs = auditCitationsInText(question).validReferences
        val fetched = mutableListOf<Pair<String, String>>()
        for (r in explicitRefs.take(2)) {
            lookupRvr1960PassageText(context, r)?.let { fetched.add(it) }
        }

        return buildString {
            append("Entiendo tu pregunta y, para responderla con fidelidad sin especular, partimos directamente de la Escritura leída en su contexto literario, histórico y canónico.\n\n")
            append("1. El texto bíblico como norma de toda respuesta\n")
            append("«Toda la Escritura es inspirada por Dios, y útil para enseñar, para redargüir, para corregir, para instruir en justicia» (2 Timoteo 3:16, RVR1960).\n")
            if (fetched.isNotEmpty()) {
                append("\n2. Pasajes consultados en Reina-Valera 1960\n")
                fetched.forEach { (r, t) -> append("• $r (RVR1960): «$t»\n") }
            }
            append("\n3. Lo que podemos afirmar con certeza y límites de la revelación\n")
            append("• Nivel 1 — Enseñanza explícita: Toda doctrina debe edificarse sobre pasajes leídos en su contexto histórico, literario y canónico (Salmos 119:105; Hechos 17:11).\n")
            append("• Límites de la revelación: No tengo suficiente evidencia bíblica offline para formular conclusiones especulativas más allá del texto explícito (Deuteronomio 29:29). Conéctate a internet para ampliar el estudio interactivo completo.")
        }.trim()
    }
}
