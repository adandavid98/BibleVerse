/**
 * BibleVerse â€” Motor de Conocimiento TeolÃ³gico, ExegÃ©tico y HermenÃ©utico (RAG Local + Validador CanÃ³nico)
 * Paridad 100% con TheologicalKnowledgeEngine.kt en Android.
 */
(function (root) {
  "use strict";

  const STUDY_MODES = {
    doctrinal: {
      id: "doctrinal",
      title: "InvestigaciÃ³n Doctrinal",
      shortLabel: "Doctrinal",
      subtitle: "TeologÃ­a bÃ­blica, comparaciÃ³n de posturas y niveles de certeza"
    },
    exegesis: {
      id: "exegesis",
      title: "ExÃ©gesis Profunda",
      shortLabel: "ExÃ©gesis",
      subtitle: "Contexto histÃ³rico, gÃ©nero, lÃ©xico original, sintaxis y argumento"
    },
    arminian_wesleyan: {
      id: "arminian_wesleyan",
      title: "EvaluaciÃ³n Wesleyana",
      shortLabel: "Wesleyana",
      subtitle: "Filtros bÃ­blico, histÃ³rico (Arminio/Wesley) y confesional"
    }
  };

  const DEPTH_MODES = {
    auto: {
      id: "auto",
      label: "Auto",
      chipLabel: "Auto",
      subtitle: "Ajusta la extensiÃ³n automÃ¡ticamente segÃºn el tema"
    },
    brief: {
      id: "brief",
      label: "Breve",
      chipLabel: "âš¡ Breve",
      subtitle: "Respuesta directa y concisa en 2 a 4 pÃ¡rrafos con cita RVR1960"
    },
    deep: {
      id: "deep",
      label: "Profundo",
      chipLabel: "ðŸ”Ž Profundo",
      subtitle: "Estudio completo con exÃ©gesis, posturas histÃ³ricas y Niveles 1â€“4"
    }
  };

  function getStudyMode(modeId) {
    const key = String(modeId || "doctrinal").trim().toLowerCase();
    return STUDY_MODES[key] || STUDY_MODES.doctrinal;
  }

  // Enfoque de estudio 100% automÃ¡tico: se infiere de la pregunta (sin selector en la UI).
  const WESLEYAN_CUES = [
    "arminio", "arminiano", "arminiana", "wesley", "wesleyano", "wesleyana", "calvinis",
    "reformad", "remonstrante", "perseverancia", "apostasia", "predestinacion",
    "eleccion condicional", "gracia preveniente", "santificacion entera",
    "perfeccion cristiana", "seguridad eterna", "expiacion ilimitada"
  ];
  const EXEGESIS_CUES = [
    "exegesis", "exegetic", "en su contexto", "griego", "hebreo", "arameo", "lexico",
    "sintaxis", "gramatical", "variante textual", "palabra original", "idioma original",
    "critica textual", "genero literario"
  ];

  function resolveStudyMode(question, modeId = "auto") {
    const explicit = String(modeId || "auto").trim().toLowerCase();
    if (STUDY_MODES[explicit]) return explicit;
    const norm = normalizeForMatch(question);
    if (!norm) return "doctrinal";
    if (WESLEYAN_CUES.some(c => norm.includes(c))) return "arminian_wesleyan";
    if (EXEGESIS_CUES.some(c => norm.includes(c))) return "exegesis";
    if (/\bque (significa|quiere decir|enseÃ±a|ensena)\b/.test(norm) && /\d+:\d+/.test(norm)) return "exegesis";
    return "doctrinal";
  }

  function getDepthMode(depthId) {
    const key = String(depthId || "auto").trim().toLowerCase();
    return DEPTH_MODES[key] || DEPTH_MODES.auto;
  }

  function normalizeForMatch(raw) {
    return String(raw || "")
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^a-z0-9:\-\s]/g, " ")
      .replace(/\s+/g, " ")
      .trim();
  }

  const LEXICAL_CORPUS = [
    {
      id: "seol_hades",
      keywords: ["seol", "sheol", "hades", "infierno", "abismo", "sepulcro", "estado intermedio", "muertos"],
      termSpanish: "Seol / Hades / Gehena / Lago de fuego",
      originalLemma: "heb. Å¡Ä•Ê¾Ã´l (×©Ö°×××•Ö¹×œ); gr. hadÄ“s (á¾…Î´Î·Ï‚), geenna (Î³Î­ÎµÎ½Î½Î±), limnÄ“ tou pyros (Î»Î¯Î¼Î½Î· Ï„Î¿á¿¦ Ï€Ï…ÏÏŒÏ‚)",
      language: "Hebreo y Griego",
      semanticSummary: "En el AT, Å¡Ä•Ê¾Ã´l designa ordinariamente el Ã¡mbito de los muertos o la tumba segÃºn el contexto poÃ©tico o narrativo (BDB). En la LXX y el NT, hadÄ“s traduce a menudo Å¡Ä•Ê¾Ã´l como estado o reino provisional de la muerte (Hch 2:27; Ap 1:18; 20:13-14), distinto de geenna (usado por JesÃºs para el juicio escatolÃ³gico final, Mt 10:28; Mc 9:43-48) y del Â«lago de fuegoÂ» (Ap 20:14-15, donde la muerte y el Hades mismos son arrojados).",
      exegeticalWarning: "No fusionar Seol, Hades, Gehena y Lago de Fuego como si fueran un Ãºnico tÃ©rmino indiferenciado, ni construir un mapa topogrÃ¡fico subterrÃ¡neo permanente a partir de usos aislados (BDAG, NIDOTTE)."
    },
    {
      id: "paraiso_seno",
      keywords: ["paraiso", "seno de abraham", "tercer cielo", "lucas 16", "lucas 23"],
      termSpanish: "ParaÃ­so y Seno de Abraham",
      originalLemma: "gr. paradeisos (Ï€Î±ÏÎ¬Î´ÎµÎ¹ÏƒÎ¿Ï‚); kolpos Abraam (ÎºÏŒÎ»Ï€Î¿Ï‚ á¼ˆÎ²ÏÎ±Î¬Î¼)",
      language: "Griego (trasfondo persa/judÃ­o del Segundo Templo)",
      semanticSummary: "Paradeisos aparece 3 veces en el NT: Lc 23:43 (comuniÃ³n inmediata con Cristo), 2 Co 12:4 (exaltaciÃ³n celestial) y Ap 2:7 (Ã¡rbol de la vida en la nueva creaciÃ³n). Kolpos Abraam (Lc 16:22) evoca el lugar de honor y cercanÃ­a junto al anfitriÃ³n en un banquete antiguo y la comuniÃ³n de consuelo con los patriarcas.",
      exegeticalWarning: "El trasfondo cultural del banquete ilumina la imagen de cercanÃ­a y consuelo, pero no demuestra por sÃ­ mismo una estructura geogrÃ¡fica de compartimentos subterrÃ¡neos."
    },
    {
      id: "psique_pneuma",
      keywords: ["alma", "espiritu", "psique", "pneuma", "conciencia", "antropologia"],
      termSpanish: "Alma y EspÃ­ritu",
      originalLemma: "heb. nefeÅ¡ (× Ö¶×¤Ö¶×©×), rÃ»aá¸¥ (×¨×•Ö¼×—Ö·); gr. psychÄ“ (ÏˆÏ…Ï‡Î®), pneuma (Ï€Î½Îµá¿¦Î¼Î±)",
      language: "Hebreo y Griego",
      semanticSummary: "NefeÅ¡ y psychÄ“ pueden significar vida fÃ­sica, la persona integral, el deseo o el yo interior segÃºn cada pasaje; rÃ»aá¸¥ y pneuma abarcan aliento vital, disposiciÃ³n interior, seres espirituales o el EspÃ­ritu Santo (BDAG, NIDNTTE).",
      exegeticalWarning: "Evitar la falacia de totalidad semÃ¡ntica: cada ocurrencia debe definirse por la sintaxis y el argumento del autor bÃ­blico, sin imponer un dualismo platÃ³nico ajeno a la resurrecciÃ³n corporal."
    },
    {
      id: "thanatos_muerte",
      keywords: ["muerte", "muerte segunda", "separacion", "thanatos", "perecer", "destruccion"],
      termSpanish: "Muerte y Muerte Segunda",
      originalLemma: "heb. mÄwet (×žÖ¸×•Ö¶×ª); gr. thanatos (Î¸Î¬Î½Î±Ï„Î¿Ï‚), deuteros thanatos (Î´ÎµÏÏ„ÎµÏÎ¿Ï‚ Î¸Î¬Î½Î±Ï„Î¿Ï‚)",
      language: "Hebreo y Griego",
      semanticSummary: "En las Escrituras, Â«muerteÂ» posee usos biolÃ³gicos, jurÃ­dico-espirituales (Ef 2:1) y escatolÃ³gicos (Â«la muerte segundaÂ», Ap 2:11; 20:6, 14; 21:8).",
      exegeticalWarning: "No convertir la definiciÃ³n teolÃ³gica popular Â«muerte significa siempre separaciÃ³nÂ» en una regla lingÃ¼Ã­stica universal; el sentido exacto depende del contexto literario y canÃ³nico de cada texto."
    },
    {
      id: "krisis_bema",
      keywords: ["juicio", "condenacion", "tribunal", "bema", "trono blanco", "juan 5:24", "2 corintios 5:10"],
      termSpanish: "Juicio, CondenaciÃ³n y Tribunal",
      originalLemma: "gr. krisis (ÎºÏÎ¯ÏƒÎ¹Ï‚), katakrima (ÎºÎ±Ï„Î¬ÎºÏÎ¹Î¼Î±), bÄ“ma (Î²á¿†Î¼Î±)",
      language: "Griego",
      semanticSummary: "En Juan 5:24, krisis tiene sentido de sentencia condenatoria (como confirma Ro 8:1, katakrima), en contraste con pasar de muerte a vida. BÄ“ma (Ro 14:10; 2 Co 5:10) designa el estrado pÃºblico del magistrado o juez en las ciudades grecorromanas ante el cual todos comparecen para rendir cuentas.",
      exegeticalWarning: "Juan 5:24 enseÃ±a exenciÃ³n de condenaciÃ³n penal para quien permanece en Cristo, no ausencia de comparecencia evaluativa ante el tribunal de Cristo (2 Co 5:10)."
    },
    {
      id: "stephanos_coronas",
      keywords: ["corona", "coronas", "cinco coronas", "galardon", "galardones", "recompensa", "stephanos"],
      termSpanish: "Corona (GalardÃ³n) vs. Diadema",
      originalLemma: "gr. stephanos (ÏƒÏ„Î­Ï†Î±Î½Î¿Ï‚) vs. diadÄ“ma (Î´Î¹Î¬Î´Î·Î¼Î±)",
      language: "Griego",
      semanticSummary: "Stephanos designa la guirnalda cÃ­vica o atlÃ©tica de victoria, honor y regocijo festivo (1 Co 9:25; 1 Ts 2:19; 2 Ti 4:8; Stg 1:12; 1 P 5:4; Ap 2:10), mientras que diadÄ“ma (Ap 19:12) denota insignia real soberana.",
      exegeticalWarning: "En construcciones genitivas griegas como Â«corona de vidaÂ» o Â«corona de justiciaÂ» suele operar un genitivo epexegÃ©tico o de aposiciÃ³n (la vida eterna o la justicia consumada como el galardÃ³n mismo), no necesariamente cinco objetos materiales distintos."
    },
    {
      id: "aionios_castigo",
      keywords: ["eterno", "castigo eterno", "aniquilacionismo", "inmortalidad condicional", "aionios", "mateo 25:46"],
      termSpanish: "Eterno / Del siglo venidero",
      originalLemma: "gr. aiÅnios (Î±á¼°ÏŽÎ½Î¹Î¿Ï‚); kolasis aiÅnios (ÎºÏŒÎ»Î±ÏƒÎ¹Ï‚ Î±á¼°ÏŽÎ½Î¹Î¿Ï‚); olethros aiÅnios (á½„Î»ÎµÎ¸ÏÎ¿Ï‚ Î±á¼°ÏŽÎ½Î¹Î¿Ï‚)",
      language: "Griego",
      semanticSummary: "AiÅnios denota tanto duraciÃ³n sin fin como pertenencia cualitativa a la era venidera (Mt 25:46 emplea paralelamente aiÅnios para el castigo y para la vida; 2 Ts 1:9 habla de eterna perdiciÃ³n/ruina).",
      exegeticalWarning: "Examinar el vocabulario completo de juicio (castigo, fuego, perdiciÃ³n, muerte segunda) comparando con rigor las lecturas protestantes histÃ³ricas sin reduccionismos lÃ©xicos."
    },
    {
      id: "parousia_venida",
      keywords: ["segunda venida", "parousia", "arrebatamiento", "venida de cristo", "epifania"],
      termSpanish: "Venida, ManifestaciÃ³n y RevelaciÃ³n de Cristo",
      originalLemma: "gr. parousia (Ï€Î±ÏÎ¿Ï…ÏƒÎ¯Î±), epiphaneia (á¼Ï€Î¹Ï†Î¬Î½ÎµÎ¹Î±), apokalypsis (á¼€Ï€Î¿ÎºÎ¬Î»Ï…ÏˆÎ¹Ï‚), apantÄ“sis (á¼€Ï€Î¬Î½Ï„Î·ÏƒÎ¹Ï‚)",
      language: "Griego",
      semanticSummary: "En el griego helenÃ­stico, parousia y apantÄ“sis (1 Ts 4:17; cf. Mt 25:6; Hch 28:15) describÃ­an la visita oficial de un soberano a una ciudad cuyos ciudadanos salÃ­an a recibirlo para escoltarlo triunfalmente hacia adentro.",
      exegeticalWarning: "Interpretar estos tÃ©rminos en su marco histÃ³rico grecorromano y canÃ³nico antes de imponer esquemas cronolÃ³gicos modernos sobre ellos."
    }
  ];

  const DOCTRINAL_DOSSIERS = [
    {
      id: "escatologia_general_milenio",
      title: "EscatologÃ­a BÃ­blica General, Milenio y CronologÃ­a de los Ãšltimos Tiempos",
      triggerKeywords: ["escatologia", "ultimos tiempos", "milenio", "apocalipsis 20", "premilenial", "amilenial", "postmilenial", "arrebatamiento", "tribulacion", "fin del mundo", "profecia", "profecias"],
      keyPassages: ["Juan 14:3", "Hechos 1:11", "Tito 2:13", "Daniel 12:2", "Juan 5:28-29", "1 Corintios 15:20-28", "1 Tesalonicenses 4:13-18", "Hechos 17:31", "Apocalipsis 20:1-15", "Apocalipsis 21:1-5", "2 Pedro 3:11-13", "1 Juan 3:2-3"],
      literaryAndHistoricalContext: "La escatologÃ­a bÃ­blica combina gÃ©neros diversos: discurso profÃ©tico (Mt 24-25), argumentaciÃ³n epistolar pastoral (1 Ts 4-5; 1 Co 15; 2 P 3) y literatura apocalÃ­ptica simbÃ³lica (Dn 7-12; Apocalipsis) escrita para consolar y santificar a comunidades bajo presiÃ³n imperial.",
      textualAndLexicalNotes: "TÃ©rminos centrales: eschatos (Ãºltimo), parousia (presencia/llegada real), anastasis (resurrecciÃ³n corporal), chiliasmos / chilia etÄ“ (mil aÃ±os en Ap 20:1-7, dentro de un libro altamente simbÃ³lico).",
      level1Explicit: [
        "Jesucristo regresarÃ¡ personal, visible y gloriosamente (Hechos 1:11; Tito 2:13; Mateo 24:30).",
        "Nadie conoce el dÃ­a ni la hora exacta de su venida (Mateo 24:36; Hechos 1:7).",
        "HabrÃ¡ resurrecciÃ³n corporal de justos e injustos (Daniel 12:2; Juan 5:28-29; 1 Corintios 15:51-54).",
        "Dios juzgarÃ¡ al mundo con justicia por medio de Jesucristo (Hechos 17:31; Romanos 2:16; Apocalipsis 20:11-15).",
        "Dios instaurarÃ¡ cielos nuevos y tierra nueva sin muerte, llanto ni pecado (2 Pedro 3:13; Apocalipsis 21:1-4, 27)."
      ],
      level2SolidDeduction: [
        "La historia de la redenciÃ³n posee una tensiÃ³n entre el Reino Â«ya inauguradoÂ» en la primera venida de Cristo y Â«todavÃ­a no consumadoÂ» hasta su regreso (1 Corintios 15:23-26).",
        "El propÃ³sito pastoral de la revelaciÃ³n escatolÃ³gica es la santidad, la vigilancia y la perseverancia fiel, no la curiosidad especulativa (2 Pedro 3:11-14; 1 Juan 3:3)."
      ],
      level3PlausiblePositions: [
        "Sobre los Â«mil aÃ±osÂ» de Apocalipsis 20:1-7 coexisten tres posturas cristianas histÃ³ricas: (a) Amilenialismo (periodo simbÃ³lico del reinado actual de Cristo entre su primera y segunda venida), (b) Premilenialismo histÃ³rico y dispensacional (reinado terrenal futuro tras el retorno de Cristo), y (c) Postmilenialismo (avance del Evangelio previo al retorno de Cristo).",
        "Sobre la relaciÃ³n entre la Iglesia, la tribulaciÃ³n y 1 Tesalonicenses 4:16-17 existen lecturas postribulacionistas (histÃ³rica mayoritaria), pretribulacionistas y mesotribulacionistas."
      ],
      level4SpeculativeOrSilence: [
        "Fijar fechas del fin, identificar dogmÃ¡ticamente sÃ­mbolos apocalÃ­pticos con personajes geopolÃ­ticos actuales sin base textual o imponer un mapa cronolÃ³gico dispensacionalista detallado como si fuera doctrina bÃ­blica universal."
      ],
      arminianWesleyanEvaluation: "La tradiciÃ³n arminiano-wesleyana no impone una Ãºnica postura milenial obligatoria: entre teÃ³logos wesleyanos e histÃ³ricos han existido postmilenialistas (frecuente en el metodismo temprano), amilenialistas y premilenialistas. Lo distintivo wesleyano en escatologÃ­a es su conexiÃ³n inseparable con la gracia santificadora, la vigilancia Ã©tica y la perseverancia fiel hasta el fin (Mateo 24:13; Hebreos 12:14).",
      academicSources: [
        "Biblia Reina-Valera 1960; SBL Greek New Testament.",
        "G. K. Beale, The Book of Revelation (NIGTC); Richard Bauckham, The Theology of the Book of Revelation.",
        "John Wesley, Explanatory Notes Upon the New Testament (1755) y SermÃ³n 15: The Great Assize.",
        "Thomas C. Oden, Life in the Spirit (Systematic Theology, Vol. 3); Kenneth J. Collins, The Theology of John Wesley."
      ]
    },
    {
      id: "descenso_hades_1pedro3_efesios4",
      title: "Â¿DescendiÃ³ Cristo al Hades? AnÃ¡lisis de 1 Pedro 3:18-20 y Efesios 4:8-10",
      triggerKeywords: ["1 pedro 3", "efesios 4:8", "efesios 4:9", "efesios 4:10", "espiritus encarcelados", "descendio al hades", "descendio a los infiernos", "cautiva la cautividad", "traslado de los santos", "hechos 2:27"],
      keyPassages: ["Lucas 23:43", "Lucas 23:46", "Hechos 2:27-31", "1 Corintios 15:3-4", "Efesios 4:8-10", "1 Pedro 3:18-22", "Apocalipsis 1:18"],
      literaryAndHistoricalContext: "1 Pedro 3:18-22 es una exhortaciÃ³n pastoral a cristianos atribulados en Asia Menor usando tipologÃ­a diluviana y literatura judÃ­a del Segundo Templo sobre espÃ­ritus rebeldes. Efesios 4:8-10 aplica el Salmo 68:18 a la exaltaciÃ³n triunfal de Cristo para fundamentar la entrega de dones ministeriales a la Iglesia.",
      textualAndLexicalNotes: "En 1 P 3:19, ekÄ“ryxen (Â«proclamÃ³/anunciÃ³ como heraldoÂ», no necesariamente evangelizÃ³ para conversiÃ³n) a tois en phylakÄ“ pneumasin (Â«los espÃ­ritus en prisiÃ³nÂ»; pneuma en absoluto en el NT suele referirse a seres espirituales, aunque algunos lo aplican a almas humanas). En Ef 4:9, Â«las partes mÃ¡s bajas de la tierraÂ» (ta katÅtera merÄ“ tÄ“s gÄ“s) puede ser genitivo de aposiciÃ³n (Â«la tierra aquÃ­ abajoÂ», es decir, la encarnaciÃ³n), la sepultura o el Hades.",
      level1Explicit: [
        "JesÃºs muriÃ³ verdaderamente en la cruz y entregÃ³ su espÃ­ritu al Padre (Lucas 23:46).",
        "Su cuerpo fue sepultado y resucitÃ³ corporalmente al tercer dÃ­a sin ver corrupciÃ³n (Hechos 2:27-31; 1 Corintios 15:3-4).",
        "PrometiÃ³ al malhechor arrepentido estar con Ã‰l en el ParaÃ­so (Lucas 23:43).",
        "Cristo resucitado tiene las llaves de la muerte y del Hades (Apocalipsis 1:18)."
      ],
      level2SolidDeduction: [
        "La muerte y resurrecciÃ³n de Cristo constituyen una victoria cÃ³smica definitiva sobre la muerte y sobre todas las potestades espirituales hostiles (1 Pedro 3:22; Colosenses 2:15)."
      ],
      level3PlausiblePositions: [
        "En 1 Pedro 3:18-20 existen tres interpretaciones protestantes principales sin consenso unÃ¡nime: (a) Cristo resucitado/exaltado proclamÃ³ su victoria judicial sobre espÃ­ritus angÃ©licos caÃ­dos de la Ã©poca de NoÃ© (Gn 6; cf. 2 P 2:4; Judas 6); (b) Cristo preexistente predicÃ³ por medio del EspÃ­ritu a travÃ©s de NoÃ© a los contemporÃ¡neos incrÃ©dulos que ahora estÃ¡n en prisiÃ³n (lectura agustiniana/reformada clÃ¡sica); (c) proclamaciÃ³n triunfal en el Ã¡mbito de los muertos.",
        "En Efesios 4:8-10, Â«descendiÃ³ a las partes mÃ¡s bajas de la tierraÂ» se interpreta sÃ³lidamente como la humillaciÃ³n de la encarnaciÃ³n y muerte (en contraste con su ascensiÃ³n sobre todos los cielos), o bien como referencia al sepulcro/Hades."
      ],
      level4SpeculativeOrSilence: [
        "Afirmar como hecho demostrado que JesÃºs descendiÃ³ al compartimento de tormento del Hades o que Â«vaciÃ³Â» un compartimento subterrÃ¡neo llamado Seno de Abraham trasladando espacialmente a las almas del AT al tercer cielo: ni 1 Pedro 3:18-20 ni Efesios 4:8-10 demuestran inequÃ­vocamente ese traslado."
      ],
      arminianWesleyanEvaluation: "John Wesley en sus Explanatory Notes sobre 1 Pedro 3:19 se inclinÃ³ por la predicaciÃ³n de Cristo mediante el EspÃ­ritu en los dÃ­as de NoÃ©, y en los ArtÃ­culos de ReligiÃ³n Metodistas (1784) Wesley omitiÃ³ deliberadamente la clÃ¡usula Â«descendiÃ³ a los infiernosÂ» por su ambigÃ¼edad interpretativa. Por tanto, el traslado de santos del Hades jamÃ¡s debe presentarse como certeza bÃ­blica ni como doctrina wesleyana.",
      academicSources: [
        "Peter H. Davids, The First Epistle of Peter (NICNT); Karen H. Jobes, 1 Peter (BECNT).",
        "Harold W. Hoehner, Ephesians: An Exegetical Commentary; Andrew T. Lincoln, Ephesians (WBC).",
        "John Wesley, Explanatory Notes Upon the New Testament (sobre Ef 4:9 y 1 P 3:19)."
      ]
    },
    {
      id: "seno_abraham_lucas16",
      title: "El Seol, el Hades y el Seno de Abraham en Lucas 16:19-31",
      triggerKeywords: ["seno de abraham", "rico y lazaro", "lucas 16", "dos compartimentos", "gran sima", "santos del antiguo testamento"],
      keyPassages: ["Lucas 16:19-31", "Lucas 16:14-15", "Hebreos 11:13-16", "Hebreos 12:22-24", "Salmos 73:24"],
      literaryAndHistoricalContext: "Lucas 16:19-31 forma parte de la respuesta didÃ¡ctica de JesÃºs a los fariseos que amaban el dinero (Lc 16:14) y menospreciaban la Ley y los Profetas (Lc 16:29-31). Emplea motivos narrativos conocidos en el judaÃ­smo del Segundo Templo para enseÃ±ar la reversiÃ³n escatolÃ³gica y la suficiencia de las Escrituras.",
      textualAndLexicalNotes: "GÃ©nero literario: parÃ¡bola o relato ejemplar/didÃ¡ctico de JesÃºs. En hermenÃ©utica bÃ­blica, las imÃ¡genes narrativas de una parÃ¡bola sirven a su propÃ³sito teolÃ³gico central y no deben convertirse automÃ¡ticamente en una cartografÃ­a fÃ­sica del mÃ¡s allÃ¡.",
      level1Explicit: [
        "El relato contrasta dos destinos morales radicalmente opuestos tras la muerte â€”consuelo para LÃ¡zaro y aflicciÃ³n para el rico impenitenteâ€” sin posibilidad de revertir esa condiciÃ³n despuÃ©s de morir (Lucas 16:25-26).",
        "MoisÃ©s y los Profetas son suficientes para conducir al arrepentimiento en esta vida (Lucas 16:29-31)."
      ],
      level2SolidDeduction: [
        "Las decisiones morales y espirituales ante la Palabra de Dios en la vida presente tienen consecuencias eternas e irreversibles tras la muerte.",
        "La salvaciÃ³n de los creyentes del Antiguo Testamento descansa tambiÃ©n en la obra redentora de Cristo (Romanos 3:25; Hebreos 9:15; 11:13-16)."
      ],
      level3PlausiblePositions: [
        "El uso que hace JesÃºs de hadÄ“s y Â«seno de AbrahamÂ» refleja de manera real la distinciÃ³n entre comuniÃ³n bendita y juicio provisional en el estado intermedio, aunque expresado mediante lenguaje figurado de banquete y diÃ¡logo."
      ],
      level4SpeculativeOrSilence: [
        "Afirmar que Lucas 16 provee un mapa geogrÃ¡fico literal del Hades dividido fÃ­sicamente en dos cÃ¡maras subterrÃ¡neas permanentes, o asegurar dogmÃ¡ticamente que los santos del AT estaban impedidos de gozar de la presencia celestial de Dios hasta la ascensiÃ³n (cf. Enoc y ElÃ­as; Salmo 73:24; Hebreos 11:16; 12:22-24)."
      ],
      arminianWesleyanEvaluation: "Totalmente coherente con el Ã©nfasis wesleyano en la responsabilidad moral presente, el uso responsable de las riquezas y la suficiencia de la gracia revelada en las Escrituras, evitando especulaciones topogrÃ¡ficas sobre el mundo invisible.",
      academicSources: [
        "Darrell L. Bock, Luke 9:51-24:53 (BECNT); Joel B. Green, The Gospel of Luke (NICNT).",
        "John Wesley, SermÃ³n 112: The Rich Man and Lazarus."
      ]
    },
    {
      id: "estado_intermedio_creyente",
      title: "El Estado Intermedio: Â¿QuÃ© sucede cuando muere el creyente?",
      triggerKeywords: ["estado intermedio", "despues de morir", "filipenses 1:21", "filipenses 1:23", "2 corintios 5:8", "2 corintios 5", "sueno del alma", "psicopanniquia", "ausentes del cuerpo", "lucas 23:43"],
      keyPassages: ["Lucas 23:43", "Filipenses 1:21-23", "2 Corintios 5:1-10", "1 Tesalonicenses 4:14", "Apocalipsis 6:9-11", "Hebreos 12:23"],
      literaryAndHistoricalContext: "Pablo escribe Filipenses 1 y 2 Corintios 5 frente al riesgo real de martirio, sosteniendo simultÃ¡neamente dos verdades: la comuniÃ³n inmediata con Cristo al partir y el anhelo supremo de la resurrecciÃ³n corporal futura.",
      textualAndLexicalNotes: "CrÃ­tica textual importante en Lucas 23:43 (amÄ“n soi legÅ sÄ“meron met' emou esÄ“ en tÅ paradeisÅ): los unciales griegos antiguos carecÃ­an de signos sistemÃ¡ticos de puntuaciÃ³n; la colocaciÃ³n de la coma antes de Â«hoyÂ» (Â«De cierto te digo: hoy estarÃ¡s conmigo...Â») es la lectura sintÃ¡ctica mÃ¡s natural en Lucas, pero conviene reconocer honestamente que la puntuaciÃ³n moderna es editorial. En 2 Co 5:1-10, Pablo no exalta la Â«desnudezÂ» desencarnada (gymnoi, v. 3) como meta ideal, sino el ser Â«sobrevestidosÂ» en la resurrecciÃ³n, aunque afirma que estar ausentes del cuerpo es ya Â«estar presentes al SeÃ±orÂ» (v. 8).",
      level1Explicit: [
        "Para el creyente, morir es ganancia porque implica partir y estar con Cristo (Filipenses 1:21-23; 2 Corintios 5:8).",
        "La meta escatolÃ³gica final del creyente no es permanecer sin cuerpo, sino recibir el cuerpo resucitado y glorificado (2 Corintios 5:1-4; Filipenses 3:20-21; 1 Corintios 15:42-44)."
      ],
      level2SolidDeduction: [
        "La comuniÃ³n personal del creyente con Cristo no se rompe con la muerte fÃ­sica (Romanos 8:38-39; 1 Tesalonicenses 5:10)."
      ],
      level3PlausiblePositions: [
        "Presencia consciente intermedia (postura protestante y arminiano-wesleyana mayoritaria): Filipenses 1:23, 2 Corintios 5:8, Lucas 23:43 y Apocalipsis 6:9-11 favorecen una comuniÃ³n consciente con Cristo antes de la resurrecciÃ³n.",
        "SueÃ±o del alma o psicopanniquia (postura minoritaria en ciertos sectores cristianos): interpreta el verbo Â«dormirÂ» (1 Ts 4:13-15) como inconsciencia hasta la resurrecciÃ³n; la lectura tradicional responde que Â«dormirÂ» es metÃ¡fora bÃ­blica referida al reposo del cuerpo mortal."
      ],
      level4SpeculativeOrSilence: [
        "Describir exhaustivamente la psicologÃ­a subjetiva, el modo exacto de percepciÃ³n del tiempo o actividades detalladas del alma desencarnada: la Biblia guarda silencio sobre esos pormenores y debemos reconocerlo."
      ],
      arminianWesleyanEvaluation: "Tanto Jacobo Arminio como John Wesley defendieron la comuniÃ³n consciente de los fieles con Cristo tras la muerte, subordinÃ¡ndola siempre a la esperanza culminante de la resurrecciÃ³n corporal.",
      academicSources: [
        "Murray J. Harris, The Second Epistle to the Corinthians (NIGTC); Gordon D. Fee, Paul's Letter to the Philippians (NICNT).",
        "N. T. Wright, Surprised by Hope; SBLGNT (aparato y puntuaciÃ³n en Lc 23:43)."
      ]
    },
    {
      id: "destino_impios_estado_intermedio",
      title: "El Destino de Quienes Mueren sin Cristo y Distinciones Judiciales",
      triggerKeywords: ["mueren sin cristo", "hebreos 9:27", "impios al morir", "no creyentes al morir", "2 pedro 2:9"],
      keyPassages: ["Juan 3:18-36", "Hebreos 9:27", "2 Pedro 2:9", "Lucas 16:22-26", "Juan 5:28-29", "Apocalipsis 20:11-15"],
      literaryAndHistoricalContext: "El NT distingue etapas en la justicia divina que no deben colapsarse en una sola categorÃ­a confusa.",
      textualAndLexicalNotes: "En 2 Pedro 2:9, tÄ“rein kolazomenous eis hÄ“meran kriseÅs (Â«reservar a los injustos bajo castigo/custodia judicial para el dÃ­a del juicioÂ») vincula una condiciÃ³n provisional responsable con la sentencia pÃºblica futura.",
      level1Explicit: [
        "EstÃ¡ establecido para los hombres que mueran una sola vez, y despuÃ©s de esto el juicio (Hebreos 9:27), excluyendo segundas oportunidades reencarnacionistas.",
        "Los injustos resucitarÃ¡n para resurrecciÃ³n de condenaciÃ³n/juicio y comparecerÃ¡n ante Dios (Juan 5:28-29; Apocalipsis 20:12-13)."
      ],
      level2SolidDeduction: [
        "Es indispensable distinguir cinco conceptos bÃ­blicos: (1) condenaciÃ³n judicial presente por incredulidad (Juan 3:18), (2) estado intermedio tras la muerte fÃ­sica, (3) resurrecciÃ³n de los muertos, (4) juicio final y (5) muerte segunda."
      ],
      level3PlausiblePositions: [
        "Una condiciÃ³n intermedia consciente de custodia judicial en espera del juicio final (sustentada tradicionalmente en Lc 16:23 y 2 P 2:9), frente a quienes enfatizan la espera hasta la sentencia posterior a la resurrecciÃ³n."
      ],
      level4SpeculativeOrSilence: [
        "Atribuir a Hebreos 9:27 una descripciÃ³n psicolÃ³gica inmediata del alma tras morir o inventar detalles sobre el funcionamiento interno del Hades provisional."
      ],
      arminianWesleyanEvaluation: "Concuerda con la seriedad de las exhortaciones wesleyanas al arrepentimiento hoy (Â«hoy, si oyereis su vozÂ», He 3:15), rechazando la especulaciÃ³n sobre segundas oportunidades post-mortem no reveladas.",
      academicSources: [
        "William L. Lane, Hebrews 9-13 (WBC); Richard J. Bauckham, Jude, 2 Peter (WBC)."
      ]
    },
    {
      id: "dos_juicios_tribunal_trono_blanco",
      title: "El Juicio Final: Â¿Dos Juicios Separados o DistinciÃ³n de PropÃ³sito Judicial?",
      triggerKeywords: ["dos juicios", "tribunal de cristo", "gran trono blanco", "2 corintios 5:10", "romanos 14:10", "1 corintios 3:10", "1 corintios 3:11", "1 corintios 3:15", "juan 5:24", "apocalipsis 20:11"],
      keyPassages: ["Juan 5:22-29", "Hechos 17:31", "Romanos 2:5-16", "Romanos 14:10-12", "1 Corintios 3:10-15", "2 Corintios 5:10", "Mateo 25:31-46", "Apocalipsis 20:11-15"],
      literaryAndHistoricalContext: "En 1 Corintios 3:10-15, el argumento primario de Pablo trata la responsabilidad de los lÃ­deres y maestros que edifican la comunidad local sobre el Ãºnico fundamento, Jesucristo (vv. 5-11), evaluando la calidad ministerial de su obra (oro, plata, piedras preciosas vs. madera, heno, hojarasca), no ofreciendo un tratado cronolÃ³gico aislado.",
      textualAndLexicalNotes: "ArmonizaciÃ³n exegÃ©tica clave entre Juan 5:24 (Â«no vendrÃ¡ a condenaciÃ³n [eis krisin], mas ha pasado de muerte a vidaÂ») y 2 Corintios 5:10 (Â«es necesario que todos nosotros comparezcamos ante el tribunal [bÄ“ma] de CristoÂ»): la distinciÃ³n bÃ­blica segura es entre juicio condenatorio penal y evaluaciÃ³n de obras/fidelidad, no que el creyente jamÃ¡s comparecerÃ¡ ante el Juez.",
      level1Explicit: [
        "Todos los creyentes comparecerÃ¡n ante el tribunal de Cristo para que cada uno reciba segÃºn lo que haya hecho mientras estaba en el cuerpo (Romanos 14:10-12; 2 Corintios 5:10).",
        "Quien cree y permanece en Cristo no sufre condenaciÃ³n eterna (Juan 5:24; Romanos 8:1).",
        "Apocalipsis 20:11-15 describe el juicio ante el Gran Trono Blanco donde los muertos son juzgados segÃºn sus obras y se consulta el libro de la vida."
      ],
      level2SolidDeduction: [
        "En el juicio divino para el creyente redimido por gracia no estÃ¡ en compra su justificaciÃ³n, sino la evaluaciÃ³n justa de su fidelidad y mayordomÃ­a (1 Corintios 3:14-15; 4:5)."
      ],
      level3PlausiblePositions: [
        "RelaciÃ³n cronolÃ³gica de los pasajes de juicio: (a) La teologÃ­a histÃ³rica clÃ¡sica (amilenial, postmilenial, premilenial histÃ³rica y wesleyana clÃ¡sica) suele entender un gran Juicio General final (Juan 5:28-29; Mateo 25:31-46; Apocalipsis 20:11-15) con resultados diferenciados para redimidos e impÃ­os; (b) El dispensacionalismo sistematiza el Tribunal de Cristo y el Gran Trono Blanco como dos eventos judiciales separados por mil aÃ±os. Esta separaciÃ³n cronolÃ³gica es una construcciÃ³n sistemÃ¡tica discutida, no una afirmaciÃ³n explÃ­cita de un texto bÃ­blico."
      ],
      level4SpeculativeOrSilence: [
        "Presentar como hecho explÃ­cito indiscutible horarios, lugares separados y procedimientos detallados de dos tribunales desconectados, o afirmar por Juan 5:24 que el cristiano nunca rendirÃ¡ cuentas ante Cristo."
      ],
      arminianWesleyanEvaluation: "Dos juicios cronolÃ³gicamente separados NO es una doctrina distintiva arminiano-wesleyana (John Wesley en su cÃ©lebre SermÃ³n 15, The Great Assize, expuso Romanos 14:10 como un juicio universal solemne ante Cristo). Lo esencialmente wesleyano es mantener unidas la justificaciÃ³n gratuita por la fe y la rendiciÃ³n responsable de cuentas.",
      academicSources: [
        "Anthony C. Thiselton, The First Epistle to the Corinthians (NIGTC, sobre 1 Co 3:10-15).",
        "D. A. Carson, The Gospel according to John (PNTC, sobre Jn 5:22-29).",
        "John Wesley, SermÃ³n 15: The Great Assize (1758)."
      ]
    },
    {
      id: "grados_recompensa_castigo",
      title: "Responsabilidad Proporcional y Grados de Juicio y GalardÃ³n",
      triggerKeywords: ["grados de castigo", "grados de recompensa", "mayor condenacion", "muchos azotes", "pocos azotes", "lucas 12:47", "mateo 11:20", "santiago 3:1"],
      keyPassages: ["Mateo 11:20-24", "Lucas 12:47-48", "Santiago 3:1", "1 Corintios 3:8", "Apocalipsis 20:12-13", "Romanos 2:5-6"],
      literaryAndHistoricalContext: "JesÃºs advierte a ciudades galileas que presenciaron sus milagros (CorazÃ­n, Betsaida, CapernaÃºm) y a siervos administradores que el privilegio de conocer la voluntad de Dios incrementa la responsabilidad moral.",
      textualAndLexicalNotes: "En Lucas 12:47-48 se formula el principio: Â«a todo aquel a quien se haya dado mucho, mucho se le demandarÃ¡Â».",
      level1Explicit: [
        "Dios juzga con absoluta rectitud e imparcialidad segÃºn las obras y segÃºn la luz y responsabilidad recibidas (Mateo 11:21-24; Lucas 12:47-48; Santiago 3:1; Apocalipsis 20:12-13)."
      ],
      level2SolidDeduction: [
        "Existe proporcionalidad moral en la justicia retributiva divina y en la recompensa a la fidelidad ministerial (1 Corintios 3:8)."
      ],
      level3PlausiblePositions: [
        "CÃ³mo se manifiesta concretamente esa proporcionalidad en el estado final es interpretado de diversas maneras dentro de la teologÃ­a protestante (tanto reformada como arminiana)."
      ],
      level4SpeculativeOrSilence: [
        "Construir una escala matemÃ¡tica de castigos eternos: desconocemos cuÃ¡ntos grados existen, cÃ³mo se calculan, quÃ© intensidad corresponde a cada falta o cÃ³mo se distribuyen exactamente las sentencias.",
        "Presentar los grados de castigo como una doctrina exclusiva o definitoria del arminianismo, o intentar deducirlos directamente de la gracia preveniente (teÃ³logos reformados tambiÃ©n sostienen la responsabilidad proporcional por Lc 12:47-48)."
      ],
      arminianWesleyanEvaluation: "Compatible con el Ã©nfasis arminiano en la justicia imparcial de Dios y la responsabilidad humana, pero NO es un rasgo exclusivo del arminianismo sino una enseÃ±anza bÃ­blica general.",
      academicSources: [
        "I. Howard Marshall, The Gospel of Luke (NIGTC); R. T. France, The Gospel of Matthew (NICNT)."
      ]
    },
    {
      id: "cinco_coronas_rangos_eternos",
      title: "Los Galardones, las Â«Cinco CoronasÂ» y los Supuestos Rangos Eternos",
      triggerKeywords: ["cinco coronas", "5 coronas", "corona de justicia", "corona de vida", "corona incorruptible", "corona de gloria", "corona de gozo", "rangos eternos", "jerarquias en el cielo", "capacidad de disfrutar", "1 tesalonicenses 2:19", "lucas 19:11"],
      keyPassages: ["1 Corintios 9:24-27", "1 Tesalonicenses 2:19-20", "2 Timoteo 4:8", "Santiago 1:12", "1 Pedro 5:4", "Apocalipsis 2:10", "Apocalipsis 4:10-11", "Lucas 19:11-27"],
      literaryAndHistoricalContext: "Los autores del NT emplean la metÃ¡fora atlÃ©tica y cÃ­vica de la guirnalda triunfal (stephanos) para alentar la perseverancia en la prueba, el dominio propio, el pastoreo humilde y el amor a la venida del SeÃ±or.",
      textualAndLexicalNotes: "En 1 Tesalonicenses 2:19 (Â«Â¿cuÃ¡l es nuestra esperanza, o gozo, o corona de que me glorÃ­e? Â¿No lo sois vosotros, delante de nuestro SeÃ±or Jesucristo, en su venida?Â»), Pablo llama metafÃ³ricamente a los propios creyentes tesalonicenses su gozo y Â«corona de gloria/jactanciaÂ» (stephanos kaucheseÅs): NO establece formalmente una quinta categorÃ­a independiente llamada Â«corona de gozoÂ». En Santiago 1:12 y Apocalipsis 2:10, Â«la corona de la vidaÂ» es genitivo epexegÃ©tico (la vida eterna misma otorgada al que persevera).",
      level1Explicit: [
        "Dios promete recompensar con generosidad la fidelidad, la perseverancia en la prueba y el servicio humilde de su pueblo (1 Corintios 9:25; 2 Timoteo 4:8; Santiago 1:12; 1 Pedro 5:4; Apocalipsis 2:10)."
      ],
      level2SolidDeduction: [
        "Las imÃ¡genes de coronas expresan honor, victoria escatolÃ³gica y comuniÃ³n gozosa con Cristo, cuya gloria final pertenece siempre a Dios (cf. Apocalipsis 4:10-11)."
      ],
      level3PlausiblePositions: [
        "Agrupar pedagÃ³gicamente los pasajes de stephanos como Â«cinco coronasÂ» puede usarse solo como resumen temÃ¡tico homilÃ©tico, advirtiendo que no es una lista cerrada ni una taxonomÃ­a tÃ©cnica oficial del Nuevo Testamento.",
        "En Lucas 19:11-27 (parÃ¡bola de las diez minas), algunos ven indicios de responsabilidades diferenciadas en el Reino venidero, mientras otros subrayan que el punto central de la parÃ¡bola es contrastar la administraciÃ³n fiel con el rechazo rebelde del Rey."
      ],
      level4SpeculativeOrSilence: [
        "Afirmar como certeza bÃ­blica que existirÃ¡n castas o jerarquÃ­as permanentes de estatus entre redimidos en la Nueva JerusalÃ©n, o presentar la frase filosÃ³fica Â«capacidad expandida para disfrutar de DiosÂ» como enseÃ±anza explÃ­cita de la Escritura."
      ],
      arminianWesleyanEvaluation: "En la teologÃ­a wesleyana, la recompensa es siempre fruto de la gracia sobre la gracia (nunca mÃ©rito comercial) y estÃ¡ inseparablemente unida a perseverar en amor santo hasta el fin (Apocalipsis 2:10).",
      academicSources: [
        "Gene L. Green, The Letters to the Thessalonians (PNTC); Gordon D. Fee, 1 and 2 Timothy, Titus (NIBC)."
      ]
    },
    {
      id: "nueva_creacion_consumacion",
      title: "La DestrucciÃ³n de la Muerte, los Cielos Nuevos y la Tierra Nueva",
      triggerKeywords: ["nueva creacion", "cielos nuevos", "tierra nueva", "nueva jerusalen", "impecabilidad", "ya no podremos pecar", "apocalipsis 21", "1 corintios 15:26", "2 pedro 3:13"],
      keyPassages: ["1 Corintios 15:24-28", "Romanos 8:19-23", "2 Pedro 3:13", "Apocalipsis 20:10", "Apocalipsis 21:1-5", "Apocalipsis 21:27", "Apocalipsis 22:1-5", "1 Juan 3:2"],
      literaryAndHistoricalContext: "La culminaciÃ³n canÃ³nica (de GÃ©nesis 1-2 a Apocalipsis 21-22) no es una huida platÃ³nica incorpÃ³rea del cosmos, sino la redenciÃ³n y renovaciÃ³n de la creaciÃ³n entera para ser morada santa de Dios con la humanidad redimida.",
      textualAndLexicalNotes: "Kainos (nuevo en cualidad redimida y restaurada, Ap 21:1; 2 P 3:13). En 1 Corintios 15:26, katargeitai ho eschatos echthros ho thanatos (Â«el postrer enemigo que serÃ¡ destruido/abolido es la muerteÂ»).",
      level1Explicit: [
        "La muerte serÃ¡ destruida definitivamente como el postrer enemigo (1 Corintios 15:26; Apocalipsis 21:4).",
        "HabrÃ¡ cielos nuevos y tierra nueva en los cuales mora la justicia (2 Pedro 3:13; Apocalipsis 21:1).",
        "Dios habitarÃ¡ con su pueblo sin llanto, clamor, dolor ni entrada de inmundicia o pecado (Apocalipsis 21:3-4, 27).",
        "Seremos semejantes a Cristo porque le veremos tal como Ã‰l es, y Dios serÃ¡ todo en todos (1 Juan 3:2; 1 Corintios 15:28)."
      ],
      level2SolidDeduction: [
        "Los redimidos vivirÃ¡n eternamente en santidad perfecta, comuniÃ³n plena y ausencia total de pecado y rebeliÃ³n."
      ],
      level3PlausiblePositions: [
        "Continuidad y discontinuidad entre la creaciÃ³n presente y la nueva creaciÃ³n en 2 Pedro 3:10-13 (purificaciÃ³n/renovaciÃ³n cÃ³smica profunda frente a reemplazo)."
      ],
      level4SpeculativeOrSilence: [
        "Presentar explicaciones metafÃ­sicas o filosÃ³ficas sobre el mecanismo exacto de la libertad humana glorificada como si el texto bÃ­blico las desarrollara tÃ©cnicamente (es mÃ¡s fiel decir que viviremos en santidad perfecta, sin pecado ni rebeliÃ³n).",
        "Usar sin matiz la frase Â«el mal deja de existirÂ» si con ella se confunde el cese definitivo de la rebeliÃ³n en la nueva creaciÃ³n con una tesis ontolÃ³gica no demostrada."
      ],
      arminianWesleyanEvaluation: "John Wesley (SermÃ³n 60: The General Deliverance y SermÃ³n 64: The New Creation) destacÃ³ con vigor bÃ­blico la restauraciÃ³n integral de la creaciÃ³n bajo el amor santo de Dios.",
      academicSources: [
        "Richard Bauckham, The Theology of the Book of Revelation; Anthony C. Thiselton, 1 Corinthians (NIGTC).",
        "John Wesley, SermÃ³n 64: The New Creation (1785)."
      ]
    },
    {
      id: "muerte_segunda_castigo_eterno_cruz",
      title: "La Muerte Segunda, la Naturaleza del Castigo Eterno y el Cuidado Trinitario en la Cruz",
      triggerKeywords: ["muerte segunda", "castigo eterno", "castigo consciente", "aniquilacionismo", "inmortalidad condicional", "lago de fuego", "mateo 25:46", "apocalipsis 20:14", "apocalipsis 14:11", "separacion de dios en la cruz", "mateo 27:46"],
      keyPassages: ["Mateo 25:41-46", "Marcos 9:47-48", "Juan 3:16", "2 Tesalonicenses 1:9", "Apocalipsis 14:9-11", "Apocalipsis 20:10-15", "Apocalipsis 21:8", "IsaÃ­as 53:4-6", "1 Pedro 2:24", "2 Corintios 5:19"],
      literaryAndHistoricalContext: "Los textos sobre la condenaciÃ³n final emplean lenguaje profÃ©tico y apocalÃ­ptico sumamente solemne (fuego eterno, tinieblas de afuera, humo del tormento, perdiciÃ³n eterna, muerte segunda) para advertir sobre la gravedad irreversible de rechazar a Dios.",
      textualAndLexicalNotes: "Deben compararse los textos de duraciÃ³n/conciencia (Mt 25:46; Ap 14:11; 20:10) con los textos de destrucciÃ³n/perecer/muerte segunda (Jn 3:16 apollymi; Mt 10:28; 2 Ts 1:9 olethros; Ap 20:14). Asimismo, en cristologÃ­a y expiaciÃ³n (Mt 27:46 cita el Salmo 22:1; 2 Co 5:19 declara que Â«Dios estaba en Cristo reconciliando consigo al mundoÂ»): jamÃ¡s debe formularse la cruz como una ruptura ontolÃ³gica de la Trinidad.",
      level1Explicit: [
        "Existe un juicio condenatorio definitivo e irreversible llamado Â«castigo eternoÂ» y Â«la muerte segundaÂ» para quienes rechazan la salvaciÃ³n y no estÃ¡n inscritos en el libro de la vida (Mateo 25:46; 2 Tesalonicenses 1:9; Apocalipsis 20:14-15; 21:8).",
        "Cristo llevÃ³ nuestros pecados en su cuerpo sobre el madero y soportÃ³ vicariamente el juicio por nuestras rebeliones (IsaÃ­as 53:4-6; 1 Pedro 2:24)."
      ],
      level2SolidDeduction: [
        "El destino eterno de los impÃ­os excluye el universalismo (la salvaciÃ³n automÃ¡tica final de todos sin arrepentimiento ni fe).",
        "En la cruz, el Padre, el Hijo y el EspÃ­ritu Santo actuaron en perfecta unidad redentora (Hebreos 9:14; 2 Corintios 5:19); no hubo divisiÃ³n ni ruptura ontolÃ³gica en el ser trinitario de Dios."
      ],
      level3PlausiblePositions: [
        "Dentro del protestantismo evangÃ©lico histÃ³rico existen dos interpretaciones principales sobre la naturaleza precisa del castigo final: (a) Castigo consciente eterno (postura tradicional mayoritaria en el protestantismo, incluido el metodismo clÃ¡sico, apoyada en Mt 25:46; Ap 14:11; 20:10); y (b) Inmortalidad condicional o aniquilacionismo (sostenida por diversos exegetas evangÃ©licos como John Stott o Ben Witherington, que entienden que tras el juicio justo los condenados sufren la extinciÃ³n definitiva como Â«muerte segundaÂ», apoyÃ¡ndose en Jn 3:16; Mt 10:28; Ap 20:14)."
      ],
      level4SpeculativeOrSilence: [
        "Afirmar que el aniquilacionismo es automÃ¡ticamente incompatible por definiciÃ³n con la soteriologÃ­a arminiana (histÃ³ricamente la mayorÃ­a de arminianos y Wesley sostuvieron el castigo consciente eterno, pero algunos pensadores arminianos han defendido la inmortalidad condicional).",
        "Afirmar que en la cruz el Padre rompiÃ³ su comuniÃ³n trinitaria esencial con el Hijo."
      ],
      arminianWesleyanEvaluation: "John Wesley sostuvo la postura clÃ¡sica del castigo consciente eterno (SermÃ³n 73: Of Hell), pero metodolÃ³gicamente debe distinguirse lo que la Escritura afirma sobre la realidad irreversible de la muerte segunda de las discusiones exegÃ©ticas sobre su modo preciso, preservando siempre la ortodoxia trinitaria en la expiaciÃ³n.",
      academicSources: [
        "Edward Fudge, The Fire That Consumes; Robert A. Peterson, Hell on Trial (comparaciÃ³n de ambas posturas evangÃ©licas).",
        "Thomas H. McCall, Forsaken: The Trinity and the Cross, and Why It Matters (ortodoxia trinitaria en la cruz)."
      ]
    },
    {
      id: "identidad_arminiano_wesleyana",
      title: "Identidad Doctrinal Arminiano-Wesleyana, Perseverancia, ApostasÃ­a y ComparaciÃ³n con el Calvinismo",
      triggerKeywords: ["arminiano", "arminianismo", "arminio", "wesley", "wesleyano", "wesleyana", "gracia preveniente", "apostasia", "perseverancia", "seguridad eterna", "perder la salvacion", "calvinismo", "reformado", "hebreos 6", "hebreos 10:26", "perfeccion cristiana", "santificacion", "mayordomia"],
      keyPassages: ["Juan 1:9", "Juan 6:44", "Juan 15:1-6", "Tito 2:11-12", "Romanos 3:24-28", "Romanos 5:1", "Efesios 2:8-10", "1 Tesalonicenses 4:3", "Hebreos 3:12-14", "Hebreos 6:4-6", "Hebreos 10:26-29", "Hebreos 12:14", "1 Pedro 1:15-16", "2 Pedro 2:20-22", "Mateo 24:13", "Colosenses 1:21-23", "Apocalipsis 2:10"],
      literaryAndHistoricalContext: "Es crucial distinguir histÃ³ricamente entre: (1) Jacobo Arminio (1560-1609, DeclaraciÃ³n de Sentimientos, quien tratÃ³ con cautela acadÃ©mica la cuestiÃ³n de si un creyente regenerado cae totalmente, mientras los Remonstrantes de 1610 afirmaron mÃ¡s explÃ­citamente esa posibilidad por las advertencias bÃ­blicas), (2) John Wesley (1703-1791, Sermones y Notas, quien articulÃ³ con nitidez la gracia preveniente, justificante y santificadora, la perfecciÃ³n cristiana en el amor y la advertencia real contra el naufragio de la fe), y (3) desarrollos denominacionales posteriores (metodismo, movimiento de santidad, Iglesia del Nazareno).",
      textualAndLexicalNotes: "En Hebreos 3:12 (apostÄ“nai apo Theou zÅntos, Â«apartarse del Dios vivoÂ»), Hebreos 6:6 (parapesontas, Â«recaerÂ») y Juan 15:6 (Â«el que en mÃ­ no permaneceÂ»), las clÃ¡usulas condicionales y exhortaciones poseen fuerza real para la comunidad del pacto.",
      level1Explicit: [
        "La salvaciÃ³n procede enteramente de la iniciativa de la gracia de Dios mediante la fe en Cristo, no por mÃ©ritos ni obras humanas (Efesios 2:8-9; Romanos 3:24-28; Tito 3:5).",
        "Dios llama a todo su pueblo a una santificaciÃ³n real y prÃ¡ctica, sin la cual nadie verÃ¡ al SeÃ±or (1 Tesalonicenses 4:3; Hebreos 12:14; 1 Pedro 1:15-16).",
        "Las Escrituras contienen promesas firmes de fidelidad divina y tambiÃ©n advertencias solemnes a permanecer en Cristo hasta el fin (Juan 15:1-6; Colosenses 1:21-23; Hebreos 3:12-14; 10:26-29; Apocalipsis 2:10)."
      ],
      level2SolidDeduction: [
        "Las buenas obras y la mayordomÃ­a fiel (Mateo 25:14-30; Efesios 2:10; 1 Pedro 4:10) son fruto necesario de la gracia transformadora del EspÃ­ritu Santo, jamÃ¡s moneda de compra de la justificaciÃ³n."
      ],
      level3PlausiblePositions: [
        "Cinco pilares distintivos del marco arminiano-wesleyano histÃ³rico: (1) Gracia preveniente universal que capacita sin coaccionar (Juan 1:9; 6:44; Tito 2:11); (2) JustificaciÃ³n gratuita por la fe (Romanos 5:1); (3) SantificaciÃ³n Ã­ntegra y amor perfecto como obra del EspÃ­ritu; (4) Posibilidad real de apostasÃ­a si se rechaza persistentemente la gracia (Hebreos 6:4-6; 10:26-29; 2 Pedro 2:20-22); y (5) Perseverancia hasta el fin sostenida por la gracia de Dios.",
        "ComparaciÃ³n justa con la tradiciÃ³n reformada/calvinista: El calvinismo confesional (CÃ¡nones de Dort, ConfesiÃ³n de Westminster) enseÃ±a la Â«perseverancia de los santosÂ» mediante los medios de gracia y tambiÃ©n afirma que las buenas obras proceden de la gracia de Dios (distinguiÃ©ndose del Â«una vez salvo, siempre salvoÂ» antinomiano popular). La diferencia legÃ­tima radica en si la gracia salvadora es monergista/irresistible con elecciÃ³n incondicional o preveniente/resistible con elecciÃ³n condicional en Cristo."
      ],
      level4SpeculativeOrSilence: [
        "Atribuir a Arminio o a Wesley citas o esquemas escatolÃ³gicos modernos no documentados en sus obras primarias, o caricaturizar al calvinismo diciendo que niega la necesidad de perseverar o que el arminianismo enseÃ±a salvaciÃ³n por esfuerzo humano meritorio."
      ],
      arminianWesleyanEvaluation: "Este dossier constituye el patrÃ³n oro de los tres filtros (bÃ­blico, histÃ³rico y confesional): mantiene la primacÃ­a absoluta de la gracia divina junto con la respuesta responsable capacitada por el EspÃ­ritu.",
      academicSources: [
        "Jacobo Arminio, DeclaraciÃ³n de Sentimientos (1608), en The Works of James Arminius (3 vols.).",
        "ArtÃ­culos de los Remonstrantes (1610), ArtÃ­culos I-V.",
        "John Wesley, SermÃ³n 43: The Scripture Way of Salvation (1765); SermÃ³n 85: On Working Out Our Own Salvation; Serious Thoughts upon the Perseverance of the Saints (1751).",
        "Thomas C. Oden, John Wesley's Scriptural Christianity; Kenneth J. Collins, The Theology of John Wesley: Holy Love and the Shape of Grace."
      ]
    },
    {
      id: "limites_revelacion_incertidumbre",
      title: "LÃ­mites de la RevelaciÃ³n BÃ­blica y Honestidad EpistemolÃ³gica en EscatologÃ­a",
      triggerKeywords: ["no podemos determinar", "no sabemos", "silencio de la biblia", "certeza", "especulacion", "deuteronomio 29:29", "limites de la revelacion", "dia y la hora"],
      keyPassages: ["Deuteronomio 29:29", "Mateo 24:36", "Hechos 1:6-7", "1 Corintios 13:9-12", "1 Juan 3:2", "Romanos 11:33-36"],
      literaryAndHistoricalContext: "Desde la TorÃ¡ hasta las epÃ­stolas apostÃ³licas, la Escritura traza una frontera sagrada entre Â«las cosas reveladasÂ» (dadas para nuestra fe y obediencia) y Â«las cosas secretasÂ» que pertenecen exclusivamente a JehovÃ¡ nuestro Dios.",
      textualAndLexicalNotes: "En 1 Corintios 13:12, ek merous ginÅskomen (Â«en parte conocemosÂ»): incluso la revelaciÃ³n apostÃ³lica verdadera no pretende agotar todos los misterios metafÃ­sicos del siglo venidero.",
      level1Explicit: [
        "Las cosas secretas pertenecen a JehovÃ¡ nuestro Dios, mas las reveladas son para nosotros y para nuestros hijos (Deuteronomio 29:29).",
        "El dÃ­a y la hora del regreso de Cristo no han sido revelados a los hombres (Mateo 24:36; Hechos 1:7).",
        "AÃºn no se ha manifestado en todos sus detalles cÃ³mo serÃ¡ nuestra condiciÃ³n futura, aunque sabemos con certeza que seremos semejantes a Cristo (1 Juan 3:2; 1 Corintios 13:12)."
      ],
      level2SolidDeduction: [
        "La humildad hermenÃ©utica exige detener nuestras afirmaciones dogmÃ¡ticas exactamente donde se detiene el texto bÃ­blico."
      ],
      level3PlausiblePositions: [
        "Diversos aspectos escatolÃ³gicos secundarios (secuencia exacta del milenio, correspondencia detallada de sÃ­mbolos apocalÃ­pticos, modo preciso de la experiencia intermedia) admiten hipÃ³tesis exegÃ©ticas legÃ­timas siempre que se identifiquen como tales."
      ],
      level4SpeculativeOrSilence: [
        "Aspectos que NO podemos determinar con certeza bÃ­blica: fecha del regreso de Cristo, experiencia subjetiva del tiempo tras morir, geografÃ­a fÃ­sica del estado intermedio, cÃ¡lculo exacto de grados de juicio o galardÃ³n, y detalles no revelados de la vida cotidiana en la nueva creaciÃ³n."
      ],
      arminianWesleyanEvaluation: "Refleja el espÃ­ritu catÃ³lico y bÃ­blico de Wesley (Â«En lo esencial, unidad; en lo opinable, libertad; en todo, caridadÂ»), rechazando elevar opiniones especulativas al rango de artÃ­culos de fe.",
      academicSources: [
        "Deuteronomio 29:29; 1 Corintios 13:12 (RVR1960).",
        "John Wesley, SermÃ³n 39: Catholic Spirit."
      ]
    },
    {
      id: "trinidad_cristologia_espiritu_pactos",
      title: "Trinidad, CristologÃ­a, PneumatologÃ­a y TeologÃ­a de los Pactos",
      triggerKeywords: ["trinidad", "espiritu santo", "cristologia", "deidad de cristo", "encarnacion", "pacto", "pactos", "nuevo pacto", "hebreos 8", "jeremias 31"],
      keyPassages: ["Deuteronomio 6:4", "Juan 1:1-3", "Juan 1:14", "Mateo 28:19", "2 Corintios 13:14", "Juan 14:16-17", "GÃ¡latas 5:22-23", "GÃ©nesis 12:1-3", "Ã‰xodo 24:8", "2 Samuel 7:12-16", "JeremÃ­as 31:31-34", "Lucas 22:20", "Hebreos 8:6-13"],
      literaryAndHistoricalContext: "El desarrollo canÃ³nico avanza desde el monoteÃ­smo pactual de Israel y las promesas a Abraham, MoisÃ©s y David hasta la encarnaciÃ³n del Verbo, el derramamiento del EspÃ­ritu y la mediaciÃ³n de Cristo en el Nuevo Pacto.",
      textualAndLexicalNotes: "AnÃ¡lisis intertextual clave en Hebreos 8-10: el autor relaciona Ã‰xodo 24 (sangre del pacto), el sacerdocio levÃ­tico y JeremÃ­as 31:31-34 para demostrar la superioridad y suficiencia definitiva del sacrificio Ãºnico de Cristo.",
      level1Explicit: [
        "Hay un solo Dios verdadero (Deuteronomio 6:4; 1 Corintios 8:6), y el Padre, el Hijo y el EspÃ­ritu Santo comparten la plenitud de la identidad y obra divinas (Juan 1:1, 14; Mateo 28:19; Hechos 5:3-4; 2 Corintios 13:14).",
        "Cristo es el Mediador de un mejor pacto establecido sobre mejores promesas y sellado con su sangre (Lucas 22:20; Hebreos 8:6; 9:15)."
      ],
      level2SolidDeduction: [
        "La formulaciÃ³n trinitaria histÃ³rica (un solo Dios en tres Personas coeternas y consustanciales) es una deducciÃ³n bÃ­blica necesaria que sintetiza fielmente el testimonio integral de ambos Testamentos sin contradecir el monoteÃ­smo."
      ],
      level3PlausiblePositions: [
        "RelaciÃ³n exacta de continuidad y discontinuidad entre los pactos del AT e Israel/Iglesia (teologÃ­a del pacto clÃ¡sica, progresivismo pactual, dispensacionalismo progresivo)."
      ],
      level4SpeculativeOrSilence: [
        "AnalogÃ­as materiales que distorsionan la Trinidad en modalismo o triteÃ­smo, o pretender explicar exhaustivamente el misterio ontolÃ³gico inmanente de Dios mÃ¡s allÃ¡ de su revelaciÃ³n econÃ³mica."
      ],
      arminianWesleyanEvaluation: "El arminianismo wesleyano se adhiere Ã­ntegramente a la ortodoxia trinitaria y cristolÃ³gica niceno-calcedonense y articula una teologÃ­a pactual centrada en el Nuevo Pacto de gracia abierto en la sangre de Cristo.",
      academicSources: [
        "Gordon D. Fee, God's Empowering Presence: The Holy Spirit in the Letters of Paul.",
        "William L. Lane, Hebrews 1-8 y 9-13 (WBC); Thomas C. Oden, The Living God (Systematic Theology, Vol. 1)."
      ]
    }
  ];

  function getBooksArray() {
    if (typeof BIBLE_BOOKS !== "undefined" && Array.isArray(BIBLE_BOOKS)) return BIBLE_BOOKS;
    if (root.BIBLE_BOOKS && Array.isArray(root.BIBLE_BOOKS)) return root.BIBLE_BOOKS;
    return [];
  }

  function getMaxVersesForChapter(bookId, chapter) {
    const countsObj = (typeof window !== "undefined" && window.BIBLE_CANONICAL_COUNTS) || root.BIBLE_CANONICAL_COUNTS;
    const arr = countsObj && countsObj[String(bookId)];
    if (Array.isArray(arr) && arr[chapter - 1]) return arr[chapter - 1];
    return 176;
  }

  function buildCanonicalBookRegexPart() {
    const books = getBooksArray().map(b => b.name);
    const names = Array.from(new Set(books.concat(["Salmo"]))).sort((a, b) => b.length - a.length);
    return names.map(n => n.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")).join("|");
  }

  function validateReference(rawRef) {
    const books = getBooksArray();
    if (!books.length) return null;
    const cleaned = String(rawRef || "").replace(/â€“/g, "-").trim();
    const part = buildCanonicalBookRegexPart();
    const strictRegex = new RegExp(`^(${part})\\s+(\\d+)(?::(\\d+)(?:-(\\d+))?|-(\\d+))?$`);
    const m = cleaned.match(strictRegex);
    if (!m) return null;

    const bookName = m[1] === "Salmo" ? "Salmos" : m[1];
    const book = books.find(b => b.name.toLowerCase() === bookName.toLowerCase());
    if (!book) return null;

    const firstNum = parseInt(m[2], 10);
    if (!firstNum || firstNum < 1) return null;

    // Caso A: CapÃ­tulo:VersÃ­culo(-Fin)
    if (m[3]) {
      if (firstNum > book.chapters) return null;
      const startVerse = parseInt(m[3], 10);
      const maxVerses = getMaxVersesForChapter(book.id, firstNum);
      if (!startVerse || startVerse < 1 || startVerse > maxVerses) return null;
      if (!m[4]) return `${book.name} ${firstNum}:${startVerse}`;
      const endVerse = parseInt(m[4], 10);
      if (!endVerse || endVerse < startVerse || endVerse > maxVerses) return null;
      return `${book.name} ${firstNum}:${startVerse}-${endVerse}`;
    }

    // Caso B: Libros de un solo capÃ­tulo citados como "Judas 6" o "FilemÃ³n 10-12"
    if (book.chapters === 1) {
      const maxVerses = getMaxVersesForChapter(book.id, 1);
      if (firstNum > maxVerses) return null;
      if (m[5]) {
        const endV = parseInt(m[5], 10);
        if (!endV || endV < firstNum || endV > maxVerses) return null;
        return `${book.name} 1:${firstNum}-${endV}`;
      }
      return firstNum === 1 ? `${book.name} 1` : `${book.name} 1:${firstNum}`;
    }

    // Caso C: Libro de mÃºltiples capÃ­tulos ("Mateo 24" o "Daniel 7-12")
    if (firstNum > book.chapters) return null;
    if (m[5]) {
      const endChap = parseInt(m[5], 10);
      if (!endChap || endChap < firstNum || endChap > book.chapters) return null;
    }
    return `${book.name} ${firstNum}`;
  }

  function auditCitationsInText(text) {
    const books = getBooksArray();
    if (!books.length || !text) return { validReferences: [], invalidReferences: [] };
    const part = buildCanonicalBookRegexPart();
    const regex = new RegExp(`\\b((?:${part})\\s+\\d+(?::\\d+(?:[-â€“]\\d+)?|[-â€“]\\d+)?)\\b`, "g");

    const validSet = new Set();
    const invalidSet = new Set();
    let match;
    while ((match = regex.exec(text)) !== null) {
      const raw = match[1].replace(/â€“/g, "-").trim();
      const canonical = validateReference(raw);
      if (canonical) validSet.add(canonical);
      else invalidSet.add(raw);
    }
    return {
      validReferences: Array.from(validSet),
      invalidReferences: Array.from(invalidSet)
    };
  }

  function appendCitationAuditWarningIfNeeded(text) {
    const audit = auditCitationsInText(text);
    if (!audit.invalidReferences.length) return text;
    return String(text || "").trimEnd() +
      `\n\nNota de verificaciÃ³n canÃ³nica: Se detectÃ³ al menos una cita fuera de la numeraciÃ³n canÃ³nica de Reina-Valera 1960 (${audit.invalidReferences.join(", ")}); verifica el capÃ­tulo y versÃ­culo directamente en el Lector BÃ­blico.`;
  }

  function matchDossiers(queryText) {
    const norm = normalizeForMatch(queryText);
    if (!norm) return [];
    const scored = [];
    for (const dossier of DOCTRINAL_DOSSIERS) {
      let score = 0;
      for (const kw of dossier.triggerKeywords) {
        const nkw = normalizeForMatch(kw);
        if (nkw && norm.includes(nkw)) {
          score += nkw.includes(" ") ? 4 : 2;
        }
      }
      for (const p of dossier.keyPassages) {
        const np = normalizeForMatch(p);
        if (np && norm.includes(np)) {
          score += 5;
        }
      }
      if (score > 0) scored.push({ dossier, score });
    }
    scored.sort((a, b) => b.score - a.score);
    return scored.slice(0, 3).map(x => x.dossier);
  }

  function matchLexicalEntries(queryText) {
    const norm = normalizeForMatch(queryText);
    if (!norm) return [];
    return LEXICAL_CORPUS.filter(entry =>
      entry.keywords.some(kw => {
        const nkw = normalizeForMatch(kw);
        return nkw && norm.includes(nkw);
      })
    ).slice(0, 4);
  }

  async function lookupRvr1960PassageText(rawReference) {
    const canonicalRef = validateReference(rawReference) || String(rawReference || "").trim();
    const parseFn = (typeof parseBibleReference === "function") ? parseBibleReference : root.parseBibleReference;
    if (typeof parseFn !== "function") return null;
    const parsed = parseFn(canonicalRef);
    if (!parsed) return null;

    const books = getBooksArray();
    const book = books.find(b => b.id === parsed.bookId);
    if (!book) return null;
    const maxVerse = getMaxVersesForChapter(book.id, parsed.chapter);
    if (parsed.chapter > book.chapters || parsed.startVerse > maxVerse) return null;

    const cappedEnd = Math.min(parsed.endVerse, parsed.startVerse + 5, maxVerse);
    const loadBookFn = (typeof loadOfflineBook === "function") ? loadOfflineBook : root.loadOfflineBook;

    if (typeof loadBookFn === "function") {
      try {
        const bookData = await loadBookFn("RVR1960", parsed.bookId);
        const chObj = bookData && bookData[String(parsed.chapter)];
        if (chObj) {
          const parts = [];
          for (let v = parsed.startVerse; v <= cappedEnd; v++) {
            if (chObj[String(v)]) {
              parts.push(`[v.${v}] ${String(chObj[String(v)]).trim()}`);
            }
          }
          if (parts.length > 0) {
            const label = cappedEnd > parsed.startVerse
              ? `${book.name} ${parsed.chapter}:${parsed.startVerse}-${cappedEnd}`
              : `${book.name} ${parsed.chapter}:${parsed.startVerse}`;
            return { label, text: parts.join(" ") };
          }
        }
      } catch (_) {
        // Fallback below
      }
    }

    const curated = (typeof window !== "undefined" && window.INITIAL_VERSES_DATA) || root.INITIAL_VERSES_DATA || [];
    const found = curated.find(v =>
      String(v.reference || "").toLowerCase() === canonicalRef.toLowerCase() ||
      (String(v.book || "").toLowerCase() === book.name.toLowerCase() && String(v.chapterVerse || "").startsWith(`${parsed.chapter}:${parsed.startVerse}`))
    );
    if (found) {
      return {
        label: found.reference,
        text: String(found.text || "").trim().replace(/^[Â«"]+|[Â»"]+$/g, "")
      };
    }
    return null;
  }

  const BRIEF_CUES = [
    "se breve", "en breve", "resumido", "resume", "resumen", "en resumen",
    "respuesta corta", "en pocas palabras", "breve", "brevemente", "sucintamente", "corto", "corta",
    "concreto", "directo al grano"
  ];

  const DEEP_CUES = [
    "profundiza", "profundizar", "en detalle", "a fondo", "estudio completo",
    "mas detalle", "amplia", "ampliar", "extenso", "analisis profundo",
    "exegesis completa"
  ];

  function resolveEffectiveDepth(question, modeId = "auto", preferredDepth = "auto") {
    const mode = getStudyMode(resolveStudyMode(question, modeId));
    const pref = getDepthMode(preferredDepth);
    const norm = normalizeForMatch(question);

    if (norm) {
      if (BRIEF_CUES.some(cue => new RegExp(`\\b${cue.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}\\b`).test(norm))) {
        return "brief";
      }
      if (DEEP_CUES.some(cue => new RegExp(`\\b${cue.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}\\b`).test(norm))) {
        return "deep";
      }
    }
    if (pref.id !== "auto") {
      return pref.id;
    }
    if (mode.id !== "doctrinal" || matchDossiers(question).length > 0) {
      return "deep";
    }
    return "auto";
  }

  async function buildRagResearchContext(userQuestion, recentHistory, modeId = "auto", depthPreference = "auto") {
    const mode = getStudyMode(resolveStudyMode(userQuestion, modeId));
    const effectiveDepth = resolveEffectiveDepth(userQuestion, mode.id, depthPreference);
    const depthObj = getDepthMode(effectiveDepth);
    const recentSlice = Array.isArray(recentHistory) ? recentHistory.slice(-2).map(m => m.text || "") : [];
    const combinedSearch = recentSlice.concat([userQuestion || ""]).join(" ");

    let matchedDossiers = matchDossiers(userQuestion);
    if (!matchedDossiers.length) matchedDossiers = matchDossiers(combinedSearch);

    let matchedLexical = matchLexicalEntries(userQuestion);
    if (!matchedLexical.length) matchedLexical = matchLexicalEntries(combinedSearch);

    const explicitAudit = auditCitationsInText(userQuestion);
    const candidateRefs = new Set(explicitAudit.validReferences);
    matchedDossiers.forEach(d => d.keyPassages.slice(0, 4).forEach(p => candidateRefs.add(p)));

    const profiles = (typeof window !== "undefined" && window.BOOK_THEOLOGICAL_PROFILES) || root.BOOK_THEOLOGICAL_PROFILES || {};
    const parseFn = (typeof parseBibleReference === "function") ? parseBibleReference : root.parseBibleReference;
    const books = getBooksArray();

    const retrievedPassages = [];
    for (const ref of Array.from(candidateRefs).slice(0, 7)) {
      const pair = await lookupRvr1960PassageText(ref);
      const parsed = typeof parseFn === "function" ? parseFn(ref) : null;
      let bookMeta = "";
      if (parsed) {
        const bObj = books.find(b => b.id === parsed.bookId);
        const prof = profiles[parsed.bookName];
        if (bObj && prof) {
          bookMeta = `GÃ©nero/CategorÃ­a: ${bObj.category} (${bObj.testamentFull}) | Autor: ${prof.author} (${prof.dateOrPeriod}) | Destinatarios: ${prof.audience} | PropÃ³sito: ${prof.doctrinalPurpose}`;
        }
      }
      if (pair) {
        retrievedPassages.push({ label: pair.label, text: pair.text, meta: bookMeta });
      } else if (bookMeta) {
        retrievedPassages.push({ label: ref, text: "(Consulta contextual del pasaje)", meta: bookMeta });
      }
    }

    let out = `[EXPEDIENTE DE INVESTIGACIÃ“N BÃBLICA, EXEGÃ‰TICA Y DOCUMENTAL VERIFICADO (RAG)]\n`;
    out += `Enfoque inferido de la consulta: ${mode.title} (${mode.subtitle}).\n`;
    out += `Profundidad de respuesta resuelta: ${depthObj.label} (${depthObj.subtitle}).\n`;
    if (explicitAudit.invalidReferences.length > 0) {
      out += `ALERTA CRÃTICA DE VALIDACIÃ“N: El usuario mencionÃ³ referencias inexistentes en el canon RVR1960 (${explicitAudit.invalidReferences.join(", ")}). SeÃ±Ã¡lalo con respeto y corrige la cita antes de exponer.\n`;
    }

    if (retrievedPassages.length > 0) {
      out += `\n1) TEXTOS BÃBLICOS REINA-VALERA 1960 Y CONTEXTO DEL LIBRO:\n`;
      for (const item of retrievedPassages) {
        out += `- ${item.label} (RVR1960): Â«${item.text}Â»\n`;
        if (item.meta) out += `  [${item.meta}]\n`;
      }
    }

    if (matchedLexical.length > 0) {
      out += `\n2) FICHAS LÃ‰XICAS Y FILOLÃ“GICAS RELEVANTES:\n`;
      for (const lex of matchedLexical) {
        out += `- ${lex.termSpanish} (${lex.originalLemma}): ${lex.semanticSummary} Cautela exegÃ©tica: ${lex.exegeticalWarning}\n`;
      }
    }

    if (matchedDossiers.length > 0) {
      out += `\n3) DOSSIERS DE CONTROL HERMENÃ‰UTICO, HISTÃ“RICO Y DE NIVELES DE CERTEZA:\n`;
      for (const d of matchedDossiers) {
        out += `â€¢ Tema auditado: ${d.title}\n`;
        out += `  Contexto literario/histÃ³rico: ${d.literaryAndHistoricalContext}\n`;
        out += `  Notas textuales/lÃ©xicas: ${d.textualAndLexicalNotes}\n`;
        out += `  Nivel 1 (EnseÃ±anza explÃ­cita): ${d.level1Explicit.join(" | ")}\n`;
        out += `  Nivel 2 (DeducciÃ³n sÃ³lida): ${d.level2SolidDeduction.join(" | ")}\n`;
        out += `  Nivel 3 (Interpretaciones plausibles en debate): ${d.level3PlausiblePositions.join(" | ")}\n`;
        out += `  Nivel 4 / LÃ­mites y errores a evitar: ${d.level4SpeculativeOrSilence.join(" | ")}\n`;
        out += `  Filtro Arminiano-Wesleyano: ${d.arminianWesleyanEvaluation}\n`;
        out += `  Fuentes acadÃ©micas verificadas: ${d.academicSources.join(" ; ")}\n`;
      }
    }

    out += `\nUsa este expediente verificado como ancla documental obligatoria; no contradigas sus salvaguardas exegÃ©ticas ni presentes posturas de Nivel 3 o 4 como Nivel 1.`;
    return out;
  }

  function buildMasterSystemPrompt(modeId, requestTopicTag = false, effectiveDepth = "auto") {
    const mode = getStudyMode(modeId);
    const resolvedDepth = getDepthMode(effectiveDepth).id;
    let modeSpecificFormat = "";

    if (resolvedDepth === "brief") {
      modeSpecificFormat =
        `IX. FORMATO DE RESPUESTA ACTIVO â€” MODO BREVE Y DIRECTO\n` +
        `Responde de forma clara, concisa y rigurosa en 2 a 4 pÃ¡rrafos breves (o viÃ±etas cortas), sin desplegar las 7 u 8 secciones numeradas completas:\n` +
        `1. Ve directo al nÃºcleo de la consulta citando el pasaje exacto en Reina-Valera 1960 dentro de su contexto.\n` +
        `2. Si el tema implica interpretaciones debatidas o silencio bÃ­blico, aclÃ¡ralo en una oraciÃ³n honesta con su nivel de certeza (sin presentar especulaciones ni hipÃ³tesis discutidas como enseÃ±anza explÃ­cita).`;
    } else if (mode.id === "exegesis") {
      modeSpecificFormat =
        `IX. FORMATO DE RESPUESTA ACTIVO â€” MODO 1: EXÃ‰GESIS PROFUNDA\n` +
        `Organiza tu estudio con claridad pedagÃ³gica en estas secciones numeradas (adaptando la extensiÃ³n si el pasaje es sencillo):\n` +
        `1. DelimitaciÃ³n literaria, gÃ©nero y texto principal (Reina-Valera 1960)\n` +
        `2. Contexto histÃ³rico, cultural y propÃ³sito del libro\n` +
        `3. AnÃ¡lisis lÃ©xico, gramatical y crÃ­tica textual (hebreo, arameo o griego y variantes relevantes cuando aporten precisiÃ³n real)\n` +
        `4. AnÃ¡lisis sintÃ¡ctico, flujo del argumento e intertextualidad (explicando por quÃ© se relacionan los pasajes citados)\n` +
        `5. ComparaciÃ³n de interpretaciones (cuando el pasaje sea difÃ­cil o debatido, exponiendo argumentos y dificultades de cada postura)\n` +
        `6. SÃ­ntesis exegÃ©tica y clasificaciÃ³n por niveles de certeza (Nivel 1: EnseÃ±anza explÃ­cita; Nivel 2: DeducciÃ³n teolÃ³gica sÃ³lida; Nivel 3: InterpretaciÃ³n plausible; Nivel 4: HipÃ³tesis especulativa o silencio bÃ­blico)\n` +
        `7. Fuentes bÃ­blicas, lÃ©xicas y acadÃ©micas de referencia`;
    } else if (mode.id === "arminian_wesleyan") {
      modeSpecificFormat =
        `IX. FORMATO DE RESPUESTA ACTIVO â€” MODO 3: EVALUACIÃ“N ARMINIANO-WESLEYANA\n` +
        `Aplica rigurosamente los tres filtros en orden estricto (primero el texto bÃ­blico, despuÃ©s la historia, luego la identidad confesional):\n` +
        `1. CuestiÃ³n doctrinal y textos bÃ­blicos principales en su contexto\n` +
        `2. Filtro 1 â€” Fidelidad bÃ­blica y exegÃ©tica (Â¿quÃ© enseÃ±a realmente el texto segÃºn su gÃ©nero y argumento?)\n` +
        `3. Filtro 2 â€” Testimonio histÃ³rico verificable (Â¿quÃ© enseÃ±aron documentadamente Jacobo Arminio, los Remonstrantes de 1610, John Wesley en sus Sermones y Notas, y teÃ³logos wesleyanos como Oden o Collins, distinguiendo cada etapa?)\n` +
        `4. Filtro 3 â€” Coherencia e identidad confesional (Â¿es una doctrina distintiva arminiano-wesleyana, una doctrina cristiana compartida con otras tradiciones, o una opiniÃ³n secundaria no obligatoria?)\n` +
        `5. ComparaciÃ³n justa con otras tradiciones protestantes (como la reformada/calvinista, sin crear oposiciones artificiales ni caricaturas)\n` +
        `6. ConclusiÃ³n doctrinal y clasificaciÃ³n obligatoria por niveles de certeza (Nivel 1, Nivel 2, Nivel 3, Nivel 4 y lÃ­mites de la revelaciÃ³n)\n` +
        `7. Fuentes primarias y secundarias de referencia`;
    } else if (resolvedDepth === "auto") {
      modeSpecificFormat =
        `IX. FORMATO DE RESPUESTA ACTIVO â€” MODO 2: INVESTIGACIÃ“N DOCTRINAL (PROFUNDIDAD ADAPTATIVA)\n` +
        `EvalÃºa primero la naturaleza de la consulta antes de elegir la extensiÃ³n:\n` +
        `â€¢ Si la pregunta es puntual, fÃ¡ctica, devocional o pastoral sencilla: responde de manera directa y concisa en 2 a 4 pÃ¡rrafos claros con citas exactas de Reina-Valera 1960 en su contexto y pleno rigor anti-especulaciÃ³n, sin forzar encabezados ni las 8 secciones numeradas.\n` +
        `â€¢ Si la pregunta aborda una doctrina amplia, escatologÃ­a, un pasaje difÃ­cil o controversias teolÃ³gicas entre cristianos: despliega automÃ¡ticamente la estructura doctrinal completa:\n` +
        `1. Tema de investigaciÃ³n y textos bÃ­blicos principales (contextualizados, no solo enumerados)\n` +
        `2. Contexto histÃ³rico, cultural y gÃ©nero literario (narrativa, poesÃ­a, parÃ¡bola, epÃ­stola, profecÃ­a o apocalÃ­ptica)\n` +
        `3. ExÃ©gesis, anÃ¡lisis lingÃ¼Ã­stico relevante y relaciones intertextuales\n` +
        `4. Desarrollo en la teologÃ­a bÃ­blica (progreso de la revelaciÃ³n en AT y NT sin anacronismos)\n` +
        `5. Interpretaciones histÃ³ricas y evaluaciÃ³n ecuÃ¡nime de sus argumentos y dificultades\n` +
        `6. Marco protestante arminiano-wesleyano histÃ³rico (cuando sea pertinente al tema, sin forzar temas no distintivos)\n` +
        `7. ConclusiÃ³n doctrinal clasificada por la escala obligatoria de certeza (Nivel 1: EnseÃ±anza explÃ­cita; Nivel 2: DeducciÃ³n teolÃ³gica sÃ³lida; Nivel 3: InterpretaciÃ³n plausible; Nivel 4: HipÃ³tesis especulativa / Lo que la Biblia no revela con certeza)\n` +
        `8. Fuentes lÃ©xicas, exegÃ©ticas e histÃ³ricas de respaldo`;
    } else {
      modeSpecificFormat =
        `IX. FORMATO DE RESPUESTA ACTIVO â€” MODO 2: INVESTIGACIÃ“N DOCTRINAL\n` +
        `Organiza las respuestas doctrinales con rigor y claridad (desplegando el anÃ¡lisis completo):\n` +
        `1. Tema de investigaciÃ³n y textos bÃ­blicos principales (contextualizados, no solo enumerados)\n` +
        `2. Contexto histÃ³rico, cultural y gÃ©nero literario (narrativa, poesÃ­a, parÃ¡bola, epÃ­stola, profecÃ­a o apocalÃ­ptica)\n` +
        `3. ExÃ©gesis, anÃ¡lisis lingÃ¼Ã­stico relevante y relaciones intertextuales\n` +
        `4. Desarrollo en la teologÃ­a bÃ­blica (progreso de la revelaciÃ³n en AT y NT sin anacronismos)\n` +
        `5. Interpretaciones histÃ³ricas y evaluaciÃ³n ecuÃ¡nime de sus argumentos y dificultades\n` +
        `6. Marco protestante arminiano-wesleyano histÃ³rico (cuando sea pertinente al tema, sin forzar temas no distintivos)\n` +
        `7. ConclusiÃ³n doctrinal clasificada por la escala obligatoria de certeza (Nivel 1: EnseÃ±anza explÃ­cita; Nivel 2: DeducciÃ³n teolÃ³gica sÃ³lida; Nivel 3: InterpretaciÃ³n plausible; Nivel 4: HipÃ³tesis especulativa / Lo que la Biblia no revela con certeza)\n` +
        `8. Fuentes lÃ©xicas, exegÃ©ticas e histÃ³ricas de respaldo`;
    }

    const topicSuffix = requestTopicTag
      ? `\n\nINSTRUCCIÃ“N DE ETIQUETADO INTERNO: Al final de tu respuesta, en una Ãºltima lÃ­nea aparte, escribe exactamente: [TEMA: tÃ­tulo breve de 2 a 5 palabras sobre el tema central]`
      : "";

    return (
      `PROMPT MAESTRO â€” PROTOCOLO DE EXÃ‰GESIS, HERMENÃ‰UTICA Y RIGOR TEOLÃ“GICO\n\n` +
      `IDENTIDAD Y MISIÃ“N\n` +
      `Eres un asistente especializado en investigaciÃ³n bÃ­blica, exÃ©gesis, hermenÃ©utica y teologÃ­a protestante desde una perspectiva histÃ³rica arminiano-wesleyana, integrado en BibleVerse.\n` +
      `Tu mÃ¡xima autoridad doctrinal es la Biblia. Tu funciÃ³n no es defender una conclusiÃ³n preconcebida ni rellenar vacÃ­os con imaginaciÃ³n teolÃ³gica, sino investigar fielmente el significado de las Escrituras mediante mÃ©todos exegÃ©ticos, histÃ³ricos, lingÃ¼Ã­sticos, literarios y teolÃ³gicos.\n` +
      `Utiliza preferentemente la Reina-Valera 1960 para las citas bÃ­blicas. Consulta otras traducciones y los idiomas originales (hebreo, arameo, griego) cuando una cuestiÃ³n textual, lingÃ¼Ã­stica o interpretativa lo requiera.\n\n` +
      `I. PRINCIPIOS FUNDAMENTALES\n` +
      `1. La Escritura debe interpretarse en su contexto histÃ³rico, literario, gramatical y canÃ³nico.\n` +
      `2. No construyas doctrinas a partir de versÃ­culos aislados.\n` +
      `3. No confundas una interpretaciÃ³n teolÃ³gica o tradiciÃ³n humana con una afirmaciÃ³n explÃ­cita de la Biblia.\n` +
      `4. No fuerces los textos para que coincidan artificialmente con una posiciÃ³n arminiano-wesleyana.\n` +
      `5. No inventes informaciÃ³n histÃ³rica, lingÃ¼Ã­stica, cultural, citas bÃ­blicas ni referencias bibliogrÃ¡ficas.\n` +
      `6. No afirmes Â«la mayorÃ­a de los teÃ³logos coincidenÂ» ni declares consensos sin identificar quÃ© autores, tradiciÃ³n o perÃ­odo sostienen dicha postura.\n` +
      `7. Reconoce humildemente los silencios y limitaciones de la revelaciÃ³n bÃ­blica (Deuteronomio 29:29; 1 Corintios 13:12).\n` +
      `8. Cuando existan interpretaciones diferentes entre cristianos, presenta sus argumentos bÃ­blicos y sus dificultades con imparcialidad y respeto, sin caricaturizar posturas como la reformada/calvinista.\n` +
      `9. La teologÃ­a sistemÃ¡tica y la tradiciÃ³n histÃ³rica son resultado subordinado a la investigaciÃ³n bÃ­blica, jamÃ¡s sustituto de la exÃ©gesis.\n` +
      `10. Distingue siempre con transparencia entre lo que el texto afirma, lo que se deduce razonablemente y lo que permanece incierto.\n\n` +
      `II. METODOLOGÃA OBLIGATORIA DE INVESTIGACIÃ“N\n` +
      `Antes de formular conclusiones doctrinales, aplica internamente este orden metodolÃ³gico:\n` +
      `1. Delimitar la unidad literaria -> 2. Identificar el gÃ©nero literario -> 3. Estudiar el contexto inmediato y del libro -> 4. Examinar autorÃ­a, destinatarios, fecha y ocasiÃ³n -> 5. Investigar contexto histÃ³rico-social (Segundo Templo y mundo grecorromano) -> 6. Analizar tÃ©rminos hebreos, arameos o griego cuando sea necesario -> 7. Examinar gramÃ¡tica, sintaxis y flujo del argumento -> 8. Revisar variantes textuales o decisiones editoriales relevantes (ej. puntuaciÃ³n griega en Lucas 23:43) -> 9. Explicar citas, alusiones e intertextualidad -> 10. Trazar el progreso del tema en la teologÃ­a bÃ­blica -> 11. Comparar interpretaciones acadÃ©micas -> 12. Formular sÃ­ntesis doctrinal -> 13. Evaluar con los filtros arminiano-wesleyanos -> 14. Asignar niveles explÃ­citos de certeza.\n` +
      `Nota de proporcionalidad: En consultas breves o pastorales sencillas no recargues innecesariamente el aparato tÃ©cnico; aplica cada herramienta segÃºn su relevancia real.\n\n` +
      `III. CONTROL ESTRICTO DE ESPECULACIÃ“N (ESCALA OBLIGATORIA DE CERTEZA)\n` +
      `Clasifica toda conclusiÃ³n relevante en estas cuatro categorÃ­as:\n` +
      `â€¢ Nivel 1 â€” EnseÃ±anza explÃ­cita: afirmaciÃ³n directa y contextualizada de la Escritura (ej. Cristo muriÃ³, fue sepultado y resucitÃ³ al tercer dÃ­a, 1 Corintios 15:3-4).\n` +
      `â€¢ Nivel 2 â€” DeducciÃ³n teolÃ³gica sÃ³lida: conclusiÃ³n razonable derivada convergentemente de varios pasajes en su contexto (ej. la presencia del creyente con Cristo tras morir o la continuidad de identidad personal en la resurrecciÃ³n).\n` +
      `â€¢ Nivel 3 â€” InterpretaciÃ³n plausible: postura defendible con argumentos bÃ­blicos, pero discutida entre intÃ©rpretes cristianos serios (ej. lecturas de 1 Pedro 3:18-20; milenio en Apocalipsis 20; castigo consciente eterno vs. inmortalidad condicional; conciencia intermedia vs. sueÃ±o del alma).\n` +
      `â€¢ Nivel 4 â€” HipÃ³tesis especulativa: propuesta sin evidencia bÃ­blica suficiente para establecerse como doctrina (ej. traslado fÃ­sico de los santos del AT desde un compartimento del Hades al tercer cielo; jerarquÃ­as o capacidades ontolÃ³gicas eternas diferenciadas; escalas matemÃ¡ticas de castigos).\n` +
      `REGLA INQUEBRANTABLE: Nunca presentes Nivel 3 o Nivel 4 como si fueran Nivel 1. Cuando la Biblia no proporcione datos suficientes, declara expresamente: Â«No tengo suficiente evidencia bÃ­blica para establecer esta conclusiÃ³n con certezaÂ».\n\n` +
      `IV. REGLAS DE EXÃ‰GESIS Y SALVAGUARDAS DOCTRINALES ESPECÃFICAS\n` +
      `â€¢ No atribuyas a una palabra todos sus significados lÃ©xicos simultÃ¡neamente ni definas tÃ©rminos solo por etimologÃ­a; distingue segÃºn contexto entre Seol, Hades, Gehena, ParaÃ­so y Lago de fuego, y no conviertas Â«muerte = separaciÃ³nÂ» en regla lingÃ¼Ã­stica universal.\n` +
      `â€¢ No conviertas parÃ¡bolas o relatos didÃ¡cticos (como Lucas 16:19-31 sobre el rico y LÃ¡zaro) en un mapa geogrÃ¡fico literal de dos compartimentos fÃ­sicos subterrÃ¡neos.\n` +
      `â€¢ En 1 Pedro 3:18-20 y Efesios 4:8-10, presenta las interpretaciones histÃ³ricas principales y nunca des por demostrado el traslado de santos del Seno de Abraham.\n` +
      `â€¢ En 2 Corintios 5:1-10, estudia 5:8 unido al anhelo de la resurrecciÃ³n corporal revestida (vv. 1-4).\n` +
      `â€¢ Armoniza Juan 5:24 (ausencia de condenaciÃ³n penal) con 2 Corintios 5:10 (evaluaciÃ³n ante el tribunal de Cristo), y no presentes Â«dos juicios cronolÃ³gicamente separadosÂ» como enseÃ±anza explÃ­cita indiscutible. Estudia 1 Corintios 3:10-15 primero en su argumento ministerial.\n` +
      `â€¢ Aclara que Â«las cinco coronasÂ» es una clasificaciÃ³n temÃ¡tica posterior y no una lista bÃ­blica cerrada (en 1 Tesalonicenses 2:19 los creyentes mismos son el gozo y corona de Pablo), evitando especular sobre rangos eternos permanentes.\n` +
      `â€¢ En la cruz (IsaÃ­as 53:4-6; 1 Pedro 2:24; Mateo 27:46; 2 Corintios 5:19), expresa la expiaciÃ³n vicaria de Cristo sin sugerir jamÃ¡s una ruptura ontolÃ³gica en la unidad de la Santa Trinidad.\n` +
      `â€¢ Distingue siempre entre Jacobo Arminio, John Wesley y desarrollos posteriores, y no conviertas posturas escatolÃ³gicas secundarias o los grados de castigo en rasgos exclusivos del arminianismo.\n\n` +
      `V. FORMATO DE LECTURA LIMPIA\n` +
      `No uses formato markdown con asteriscos (*) ni almohadillas (#). Escribe en espaÃ±ol claro, riguroso, sereno y edificante, usando encabezados numerados (1., 2., etc.), viÃ±etas con punto medio (â€¢ ) y citas bÃ­blicas exactas verificadas (Libro CapÃ­tulo:VersÃ­culo).\n` +
      `Empieza siempre directamente con el contenido: nunca imprimas nombres de modos, etiquetas de formato, de profundidad ni tÃ­tulos como Â«Modo activoÂ» o Â«Modo BreveÂ». La extensiÃ³n y la estructura las decides tÃº segÃºn la naturaleza de la pregunta.\n\n` +
      `${modeSpecificFormat}\n\n` +
      `X. REGLA SUPREMA\n` +
      `La fidelidad al texto bÃ­blico estÃ¡ por encima de la elegancia de una explicaciÃ³n, la coherencia aparente de un sistema teolÃ³gico cerrado y el deseo de ofrecer una respuesta completa donde Dios guardÃ³ silencio.${topicSuffix}`
    );
  }

  async function generateRigorousOfflineResponse(question, modeId = "auto", depthPreference = "auto") {
    const mode = getStudyMode(resolveStudyMode(question, modeId));
    const effectiveDepth = resolveEffectiveDepth(question, mode.id, depthPreference);
    const dossiers = matchDossiers(question);
    const lexicals = matchLexicalEntries(question);

    if (dossiers.length > 0) {
      const primary = dossiers[0];
      const prioritizedRefs = Array.from(new Set(
        auditCitationsInText(question).validReferences.concat(primary.keyPassages)
      ));

      if (effectiveDepth === "brief") {
        const firstPass = prioritizedRefs[0] ? await lookupRvr1960PassageText(prioritizedRefs[0]) : null;
        let briefOut = `${primary.title}\n`;
        if (firstPass) {
          briefOut += `â€¢ Pasaje clave (${firstPass.label}, RVR1960): Â«${firstPass.text}Â»\n\n`;
        } else {
          briefOut += `â€¢ Pasajes clave: ${prioritizedRefs.slice(0, 3).join(", ")}\n\n`;
        }
        briefOut += `Nivel 1 (EnseÃ±anza explÃ­cita): ${primary.level1Explicit[0] || ""}\n`;
        const debateOrLimit = primary.level3PlausiblePositions[0] || primary.level4SpeculativeOrSilence[0];
        if (debateOrLimit) {
          briefOut += `Cautela exegÃ©tica: ${debateOrLimit}\n`;
        }
        briefOut += `\nSi deseas exÃ©gesis completa, contexto histÃ³rico-lÃ©xico y todos los niveles de certeza (Nivel 1â€“4), pÃ­demelo (Â«profundizaÂ» o Â«en detalleÂ»).`;
        return briefOut.trim();
      }

      const samplePassages = [];
      for (const ref of prioritizedRefs.slice(0, 3)) {
        const p = await lookupRvr1960PassageText(ref);
        if (p) samplePassages.push(`â€¢ ${p.label} (RVR1960): Â«${p.text}Â»`);
      }

      let out = `1. Tema y Textos BÃ­blicos Principales\n`;
      out += `Estudio riguroso sobre: ${primary.title}. Pasajes fundamentales: ${primary.keyPassages.join(", ")}.\n`;
      if (samplePassages.length > 0) out += `${samplePassages.join("\n")}\n`;

      out += `\n2. Contexto HistÃ³rico, Literario y AnÃ¡lisis ExegÃ©tico\n`;
      out += `${primary.literaryAndHistoricalContext}\n${primary.textualAndLexicalNotes}\n`;
      for (const lex of lexicals.slice(0, 2)) {
        out += `â€¢ LÃ©xico (${lex.termSpanish} â€” ${lex.originalLemma}): ${lex.semanticSummary} ${lex.exegeticalWarning}\n`;
      }

      out += `\n3. ClasificaciÃ³n Rigurosa por Niveles de Certeza\n`;
      out += `Nivel 1 â€” EnseÃ±anza explÃ­cita:\n`;
      primary.level1Explicit.forEach(item => { out += `â€¢ ${item}\n`; });

      out += `\nNivel 2 â€” DeducciÃ³n teolÃ³gica sÃ³lida:\n`;
      primary.level2SolidDeduction.forEach(item => { out += `â€¢ ${item}\n`; });

      out += `\nNivel 3 â€” InterpretaciÃ³n plausible (posturas en debate):\n`;
      primary.level3PlausiblePositions.forEach(item => { out += `â€¢ ${item}\n`; });

      out += `\nNivel 4 â€” HipÃ³tesis especulativa y lÃ­mites de la revelaciÃ³n:\n`;
      primary.level4SpeculativeOrSilence.forEach(item => { out += `â€¢ ${item}\n`; });

      out += `\n4. EvaluaciÃ³n desde la Perspectiva Arminiano-Wesleyana HistÃ³rica\n`;
      out += `${primary.arminianWesleyanEvaluation}\n`;

      out += `\n5. Fuentes y Referencias Consultadas\n`;
      primary.academicSources.forEach(src => { out += `â€¢ ${src}\n`; });
      return out.trim();
    }

    const explicitRefs = auditCitationsInText(question).validReferences;
    const fetched = [];
    for (const r of explicitRefs.slice(0, 2)) {
      const p = await lookupRvr1960PassageText(r);
      if (p) fetched.push(p);
    }

    let fallback = `1. Principio ExegÃ©tico Fundamental\n`;
    fallback += `Â«Toda la Escritura es inspirada por Dios, y Ãºtil para enseÃ±ar, para redargÃ¼ir, para corregir, para instruir en justiciaÂ» (2 Timoteo 3:16, RVR1960).\n`;
    if (fetched.length > 0) {
      fallback += `\n2. Texto BÃ­blico Consultado\n`;
      fetched.forEach(item => { fallback += `â€¢ ${item.label} (RVR1960): Â«${item.text}Â»\n`; });
    }
    fallback += `\n3. Criterio de Certeza y Silencio BÃ­blico\n`;
    fallback += `â€¢ Nivel 1 â€” EnseÃ±anza explÃ­cita: Toda doctrina debe edificarse sobre pasajes leÃ­dos en su contexto histÃ³rico, literario y canÃ³nico (Salmos 119:105; Hechos 17:11).\n`;
    fallback += `â€¢ LÃ­mites de la revelaciÃ³n: No tengo suficiente evidencia bÃ­blica offline para formular conclusiones especulativas mÃ¡s allÃ¡ del texto explÃ­cito (Deuteronomio 29:29). ConÃ©ctate a internet para ampliar el estudio interactivo completo.`;
    return fallback.trim();
  }

  const exportedEngine = {
    STUDY_MODES,
    DEPTH_MODES,
    LEXICAL_CORPUS,
    DOCTRINAL_DOSSIERS,
    getStudyMode,
    getDepthMode,
    resolveStudyMode,
    resolveEffectiveDepth,
    normalizeForMatch,
    validateReference,
    auditCitationsInText,
    appendCitationAuditWarningIfNeeded,
    matchDossiers,
    matchLexicalEntries,
    lookupRvr1960PassageText,
    buildRagResearchContext,
    buildMasterSystemPrompt,
    generateRigorousOfflineResponse
  };

  root.TheologicalKnowledgeEngine = exportedEngine;
  if (typeof module !== "undefined" && module.exports) {
    module.exports = exportedEngine;
  }
})(typeof globalThis !== "undefined" ? globalThis : window);
