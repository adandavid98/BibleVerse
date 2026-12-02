package com.example.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.example.data.preferences.ReaderFontFamily
import com.example.data.preferences.ReaderThemeMode
import com.example.domain.model.ReaderVerseUiModel
import com.example.service.AudioVerseItem
import com.example.service.BibleAudioController
import com.example.service.BibleAudioState
import com.example.ui.reader.components.BibleAudioBottomBar
import com.example.ui.reader.components.BibleVersionSelectorDialog
import com.example.ui.reader.components.BookChapterSelectorSheet
import com.example.ui.reader.components.ReaderSettingsBottomSheet
import com.example.ui.reader.components.ShareTemplateDialog
import com.example.ui.reader.components.VerseActionBar
import com.example.ui.reader.components.VerseVersionComparatorBottomSheet
import com.example.ui.reader.components.CrossReferencesBottomSheet
import com.example.ui.reader.export.CardBitmapRenderer
import com.example.ui.reader.viewmodel.BibleReaderViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleReaderScreen(
    viewModel: BibleReaderViewModel,
    onBack: (() -> Unit)? = null,
    onCompleteCustomPlanDay: ((planId: String, dayNumber: Int) -> Unit)? = null,
    onExitPlan: (() -> Unit)? = null,
    onDeepenInChatbot: ((citation: String, verseText: String, explanation: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val readingPlanPreferences = remember { com.example.data.preferences.ReadingPlanPreferences(context) }
    var showPlanSegmentsSheet by remember { mutableStateOf(false) }

    // Clear active verse selection first if user presses back in Reader, or exit reading plan mode
    BackHandler(enabled = uiState.selectedVerseNumbers.isNotEmpty() || uiState.activePlanSession != null) {
        if (uiState.selectedVerseNumbers.isNotEmpty()) {
            viewModel.clearSelection()
        } else if (uiState.activePlanSession != null) {
            viewModel.exitPlanMode()
            onExitPlan?.invoke()
        }
    }
    val audioState by BibleAudioController.audioState.collectAsState()
    val listState = rememberLazyListState()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var showVersionSelectorModal by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 72.dp.toPx() } }
    var horizontalDragOffset by remember { mutableFloatStateOf(0f) }

    // Automatically persist granular daily segment progress in real time as user navigates chapters
    val activeSession = uiState.activePlanSession
    LaunchedEffect(activeSession?.planKey, activeSession?.dayNumber, activeSession?.currentSegmentIndex) {
        if (activeSession != null) {
            readingPlanPreferences.setLastReadSegment(
                activeSession.planKey,
                activeSession.dayNumber,
                activeSession.currentSegmentIndex
            )
        }
    }

    // Ensure active chapter is loaded if screen appears empty
    LaunchedEffect(uiState.currentBook, uiState.currentChapter, uiState.verses.size) {
        if (uiState.verses.isEmpty() && !uiState.isLoading && uiState.currentBook != null) {
            viewModel.reloadCurrentChapter()
        }
    }

    // Clear transient highlights only when the user manually drags/scrolls the list
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isUserDragging) {
        if (isUserDragging && uiState.transientHighlightedVerses.isNotEmpty()) {
            viewModel.clearTransientHighlights()
        }
    }

    // Auto-clear transient highlights after 8 seconds if not dismissed earlier by user touch
    LaunchedEffect(uiState.transientHighlightedVerses) {
        if (uiState.transientHighlightedVerses.isNotEmpty()) {
            kotlinx.coroutines.delay(8000L)
            viewModel.clearTransientHighlights()
        }
    }

    // Scroll to specific target verse only once the matching book/chapter is loaded AND laid out in LazyColumn
    val loadedFirstVerse = uiState.verses.firstOrNull()
    LaunchedEffect(
        uiState.targetScrollVerse,
        uiState.currentBook?.id,
        uiState.currentChapter,
        loadedFirstVerse?.bookId,
        loadedFirstVerse?.chapter,
        uiState.verses.size
    ) {
        val target = uiState.targetScrollVerse
        val currentBookId = uiState.currentBook?.id
        if (target != null && currentBookId != null && uiState.verses.isNotEmpty()) {
            val index = uiState.verses.indexOfFirst {
                it.bookId == currentBookId &&
                    it.chapter == uiState.currentChapter &&
                    it.verseNumber == target
            }
            if (index >= 0) {
                snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > index }
                listState.scrollToItem(index)
                viewModel.clearTargetScrollVerse()
            }
        }
    }


    // Trigger continuous scroll load when user approaches the end of loaded chapters
    LaunchedEffect(listState, uiState.preferences.continuousScrollEnabled, uiState.verses.size) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }.distinctUntilChanged().collect { shouldLoadMore ->
            if (shouldLoadMore && uiState.preferences.continuousScrollEnabled && !uiState.isLoadingMore && !uiState.isLoading && uiState.activePlanSession == null) {
                viewModel.loadNextChapterContinuous()
            }
        }
    }

    // Dynamically update current visible book & chapter in top bar and selector as user scrolls
    LaunchedEffect(listState, uiState.preferences.continuousScrollEnabled, uiState.isLoading) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index
        }.distinctUntilChanged().collect { firstIndex ->
            if (!uiState.isLoading && firstIndex != null && uiState.preferences.continuousScrollEnabled && uiState.activePlanSession == null && firstIndex in uiState.verses.indices) {
                val visibleVerse = uiState.verses[firstIndex]
                viewModel.updateVisibleBookAndChapter(visibleVerse.bookId, visibleVerse.chapter)
            }
        }
    }

    // Colors matching theme
    val (themeBg, themeText, themeSecondary, themeAccent) = when (uiState.preferences.themeMode) {
        ReaderThemeMode.LIGHT -> Quad(
            Color(0xFFFFFFFF),
            Color(0xFF1F2937),
            Color(0xFF6B7280),
            Color(0xFF2563EB)
        )
        ReaderThemeMode.SEPIA -> Quad(
            Color(0xFFFBF0D9),
            Color(0xFF382813),
            Color(0xFF8D6E48),
            Color(0xFF9A3412)
        )
        ReaderThemeMode.DARK -> Quad(
            Color(0xFF121417),
            Color(0xFFF1F5F9),
            Color(0xFF94A3B8),
            Color(0xFF38BDF8)
        )
        ReaderThemeMode.NIGHT -> Quad(
            Color(0xFF090D16),
            Color(0xFFE2E8F0),
            Color(0xFF64748B),
            Color(0xFF818CF8)
        )
    }

    val isDarkTheme = uiState.preferences.themeMode == ReaderThemeMode.DARK || uiState.preferences.themeMode == ReaderThemeMode.NIGHT

    val selectedFontFamily = when (uiState.preferences.fontFamily) {
        ReaderFontFamily.SERIF -> FontFamily.Serif
        ReaderFontFamily.SANS_SERIF -> FontFamily.SansSerif
        ReaderFontFamily.CONDENSED -> FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL))
        ReaderFontFamily.CASUAL -> FontFamily(android.graphics.Typeface.create("casual", android.graphics.Typeface.NORMAL))
        ReaderFontFamily.CURSIVE -> FontFamily.Cursive
        ReaderFontFamily.MONOSPACE -> FontFamily.Monospace
    }

    val fontSize = uiState.preferences.fontSizeSp.sp
    val lineHeight = (uiState.preferences.fontSizeSp * uiState.preferences.lineSpacingMultiplier).sp

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val planSession = uiState.activePlanSession
                    if (planSession != null) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showPlanSegmentsSheet = true },
                            color = themeAccent.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${planSession.planTitle} • Día ${planSession.dayNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = themeSecondary,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${planSession.currentSegment?.bookName ?: "Capítulo"} ${planSession.currentSegment?.chapter ?: ""} (${planSession.currentSegmentIndex + 1}/${planSession.totalSegments})",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = themeText
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = "Ver capítulos del día",
                                            tint = themeText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { viewModel.openBookChapterSelector() },
                            color = themeAccent.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${uiState.currentBook?.name ?: "Biblia"} ${uiState.currentChapter}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = themeText
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = themeText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (uiState.activePlanSession != null) {
                        IconButton(onClick = {
                            viewModel.exitPlanMode()
                            onExitPlan?.invoke()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Salir del plan", tint = themeText)
                        }
                    } else if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = themeText)
                        }
                    }
                },
                actions = {
                    // Audio / Listen to Chapter Button (YouVersion Style)
                    val isAudioCurrent = audioState.isActive &&
                            audioState.currentBookId == (uiState.currentBook?.id ?: 0) &&
                            audioState.currentChapter == uiState.currentChapter
                    val isAudioSupported = com.example.service.OfficialAudioResolver.isAudioAvailable(
                        version = uiState.preferences.bibleVersion,
                        bookOrder = uiState.currentBook?.id
                    )

                    if (isAudioSupported || isAudioCurrent) {
                        IconButton(
                            onClick = {
                                val currentBook = uiState.currentBook
                                val verses = uiState.verses
                                if (currentBook != null && verses.isNotEmpty()) {
                                    if (isAudioCurrent) {
                                        BibleAudioController.togglePlayPause(context)
                                    } else {
                                        val audioVerses = verses.map {
                                            AudioVerseItem(
                                                bookId = it.bookId,
                                                bookName = currentBook.name,
                                                chapter = it.chapter,
                                                verseNumber = it.verseNumber,
                                                text = it.text
                                            )
                                        }
                                        BibleAudioController.startChapter(
                                            context = context,
                                            bookId = currentBook.id,
                                            bookName = currentBook.name,
                                            chapter = uiState.currentChapter,
                                            version = uiState.preferences.bibleVersion,
                                            verses = audioVerses,
                                            startVerseNumber = 1
                                        )
                                    }
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isAudioCurrent && audioState.isPlaying)
                                            Modifier.background(themeAccent.copy(alpha = 0.18f))
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isAudioCurrent && audioState.isPlaying) Icons.Default.VolumeUp else Icons.Default.Headphones,
                                    contentDescription = "Escuchar capítulo",
                                    tint = if (isAudioCurrent) themeAccent else themeText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(2.dp))
                    }

                    // Direct Bible Version Selector Modal Pill in top-right
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showVersionSelectorModal = true }
                            .border(1.dp, themeSecondary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                        color = themeAccent.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.preferences.bibleVersion,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = themeText
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = "Cambiar versión de la Biblia",
                                tint = themeText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Reader Settings Button
                    IconButton(onClick = { viewModel.openSettingsSheet() }) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Ajustes de lectura", tint = themeText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = themeBg,
                    titleContentColor = themeText,
                    actionIconContentColor = themeText
                )
            )
        },
        containerColor = themeBg
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.verses.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = themeAccent)
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Cargando lectura...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeSecondary
                            )
                            Button(
                                onClick = { viewModel.reloadCurrentChapter() },
                                colors = ButtonDefaults.buttonColors(containerColor = themeAccent)
                            ) {
                                Text("Recargar capítulo")
                            }
                        }
                    }
                }
            } else {
                val nestedScrollConnection = remember(uiState.selectedVerseNumbers.isEmpty()) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (uiState.selectedVerseNumbers.isNotEmpty()) {
                                return Offset.Zero
                            }
                            val delta = available.y
                            if (delta < -14f) {
                                // Scrolling down (reading forward into the chapter) -> Hide bottom bars for full screen
                                viewModel.setReaderBarsVisible(false)
                            } else if (delta > 14f) {
                                // Swipe down (scrolling up to previous text) -> Show bottom bars
                                viewModel.setReaderBarsVisible(true)
                            }
                            return Offset.Zero
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection)
                        .pointerInput(uiState.currentBook?.id, uiState.currentChapter, uiState.selectedVerseNumbers.isEmpty()) {
                            if (uiState.selectedVerseNumbers.isEmpty()) {
                                detectHorizontalDragGestures(
                                    onDragStart = { horizontalDragOffset = 0f },
                                    onDragEnd = {
                                        if (horizontalDragOffset < -swipeThresholdPx) {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            uiState.activePlanSession?.let { s ->
                                                readingPlanPreferences.setDayReadSegment(s.planKey, s.dayNumber, s.currentSegmentIndex)
                                            }
                                            viewModel.nextChapter()
                                        } else if (horizontalDragOffset > swipeThresholdPx) {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            viewModel.previousChapter()
                                        }
                                        horizontalDragOffset = 0f
                                    },
                                    onDragCancel = { horizontalDragOffset = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        horizontalDragOffset += dragAmount
                                    }
                                )
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = uiState.verses,
                        key = { _, v -> "${v.bookId}_${v.chapter}_${v.verseNumber}" }
                    ) { index, verse ->
                        val prevVerse = if (index > 0) uiState.verses[index - 1] else null
                        val nextVerse = if (index < uiState.verses.size - 1) uiState.verses[index + 1] else null
                        val isNewChapter = prevVerse != null && (prevVerse.chapter != verse.chapter || prevVerse.bookId != verse.bookId)
                        val isLastVerseOfChapter = nextVerse == null || nextVerse.chapter != verse.chapter || nextVerse.bookId != verse.bookId

                        val hasHighlight = !verse.highlightColorHex.isNullOrBlank()
                        val isPrevSameHighlight = hasHighlight && prevVerse != null &&
                                !prevVerse.highlightColorHex.isNullOrBlank() &&
                                prevVerse.highlightColorHex.equals(verse.highlightColorHex, ignoreCase = true) &&
                                verse.sectionHeading.isNullOrBlank() &&
                                !isNewChapter

                        val isNextSameHighlight = hasHighlight && nextVerse != null &&
                                !nextVerse.highlightColorHex.isNullOrBlank() &&
                                nextVerse.highlightColorHex.equals(verse.highlightColorHex, ignoreCase = true) &&
                                nextVerse.sectionHeading.isNullOrBlank() &&
                                nextVerse.chapter == verse.chapter &&
                                nextVerse.bookId == verse.bookId

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (index == 0) {
                                val topParallelRefs = remember(verse.bookId, verse.chapter) {
                                    com.example.data.bible.BibleCrossReferencesCatalog.getChapterParallelReferences(verse.bookId, verse.chapter)
                                }
                                if (topParallelRefs.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = {
                                                viewModel.openChapterParallelReferences(
                                                    "${verse.bookName} ${verse.chapter} - Pasajes paralelos",
                                                    topParallelRefs
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "⊕",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF2563EB)
                                                )
                                                Text(
                                                    text = "Pasajes paralelos del capítulo",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = themeSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isNewChapter) {
                                ChapterBreakHeader(
                                    bookId = verse.bookId,
                                    bookName = verse.bookName,
                                    chapter = verse.chapter,
                                    fontFamily = selectedFontFamily,
                                    themeText = themeText,
                                    themeSecondary = themeSecondary,
                                    isDarkTheme = isDarkTheme,
                                    onOpenChapterReferences = { title, refs ->
                                        viewModel.openChapterParallelReferences(title, refs)
                                    }
                                )
                            }

                            // Section Heading (Perícopa) in bold italic if present and enabled
                            if (uiState.preferences.showSectionHeadings && !verse.sectionHeading.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = verse.sectionHeading,
                                    fontFamily = selectedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = (fontSize.value * 1.08f).sp,
                                    color = themeText,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            // Compact verse text with superscript number & red letters
                            CompactVerseRow(
                                verse = verse,
                                fontFamily = selectedFontFamily,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                textColor = themeText,
                                secondaryColor = themeSecondary,
                                isDarkTheme = isDarkTheme,
                                redLettersEnabled = uiState.preferences.redLettersEnabled,
                                isTransientHighlighted = verse.bookId == uiState.currentBook?.id &&
                                        verse.chapter == uiState.currentChapter &&
                                        verse.verseNumber in uiState.transientHighlightedVerses,
                                isPrevSameHighlight = isPrevSameHighlight,
                                isNextSameHighlight = isNextSameHighlight,
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    viewModel.clearTransientHighlights()
                                    viewModel.toggleVerseSelection(verse.verseNumber)
                                }
                            )

                            if (isLastVerseOfChapter) {
                                ChapterWatermarkFooter(
                                    themeSecondary = themeSecondary,
                                    fontFamily = selectedFontFamily
                                )
                            }
                        }
                    }

                    if (uiState.activePlanSession != null) {
                        val session = uiState.activePlanSession!!
                        val isLastSegment = session.currentSegmentIndex >= session.totalSegments - 1
                        val isCurrentSegmentRead = session.currentSegmentIndex in session.readSegmentIndices
                        val willAllBeRead = (session.readSegmentIndices + session.currentSegmentIndex).size >= session.totalSegments

                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (willAllBeRead && isLastSegment) {
                                        Color(0xFF16A34A).copy(alpha = 0.12f)
                                    } else {
                                        themeAccent.copy(alpha = 0.08f)
                                    }
                                ),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (willAllBeRead && isLastSegment) Color(0xFF16A34A) else themeAccent.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = session.planTitle.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = themeSecondary
                                            )
                                            Text(
                                                text = "Día ${session.dayNumber} • Capítulo ${session.currentSegmentIndex + 1} de ${session.totalSegments}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = themeText
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (willAllBeRead && isLastSegment) Color(0xFF16A34A).copy(alpha = 0.2f) else themeAccent.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "${session.currentSegmentIndex + 1}/${session.totalSegments}",
                                                fontWeight = FontWeight.Black,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (willAllBeRead && isLastSegment) Color(0xFF16A34A) else themeAccent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (!isLastSegment) {
                                        val nextSegment = session.segments.getOrNull(session.currentSegmentIndex + 1)
                                        Button(
                                            onClick = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                readingPlanPreferences.setDayReadSegment(session.planKey, session.dayNumber, session.currentSegmentIndex)
                                                viewModel.markCurrentSegmentRead { _, _ ->
                                                    viewModel.nextPlanSegment()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = themeAccent)
                                        ) {
                                            Text(
                                                text = "Completar y continuar a ${nextSegment?.bookName ?: "Capítulo"} ${nextSegment?.chapter ?: ""}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = themeBg
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp), tint = themeBg)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                readingPlanPreferences.setDayReadSegment(session.planKey, session.dayNumber, session.currentSegmentIndex)
                                                viewModel.markCurrentSegmentRead()

                                                if (session.isCustomPlan) {
                                                    readingPlanPreferences.setDayCompleted(session.dayNumber, true)
                                                    onCompleteCustomPlanDay?.invoke(session.planId, session.dayNumber)
                                                } else {
                                                    val planType = runCatching { com.example.data.bible.ReadingPlanType.valueOf(session.planId) }.getOrNull()
                                                        ?: com.example.data.bible.ReadingPlanType.TRADITIONAL
                                                    readingPlanPreferences.setDayCompleted(session.dayNumber, true, planType)
                                                }

                                                val isAllCompleted = if (!session.isCustomPlan) {
                                                    val planType = runCatching { com.example.data.bible.ReadingPlanType.valueOf(session.planId) }.getOrNull()
                                                    if (planType != null) {
                                                        val compDays = readingPlanPreferences.progressFlow.value.plans[planType]?.completedDays ?: emptySet()
                                                        (compDays + session.dayNumber).size >= planType.totalDays
                                                    } else false
                                                } else false

                                                val message = if (isAllCompleted) {
                                                    "¡GLORIA A DIOS! 🏆 Has completado al 100% el plan ${session.planTitle} 🎉"
                                                } else {
                                                    "¡Felicitaciones! Has completado las lecturas del Día ${session.dayNumber} 🎉"
                                                }

                                                Toast.makeText(
                                                    context,
                                                    message,
                                                    Toast.LENGTH_LONG
                                                ).show()

                                                viewModel.exitPlanMode()
                                                onExitPlan?.invoke()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "¡Completar Día ${session.dayNumber}! ✔",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = themeAccent,
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }

                    // Bottom spacer dynamically calculated so verses never get obscured
                    item {
                        val bottomControlsHeight = remember(audioState.isActive, uiState.selectedVerseNumbers.size, uiState.isReaderBarsVisible) {
                            var h = 32.dp
                            if (audioState.isActive) h += 86.dp
                            if (uiState.selectedVerseNumbers.isNotEmpty()) {
                                h += 160.dp
                            } else {
                                h += if (uiState.isReaderBarsVisible) 140.dp else 72.dp
                            }
                            h
                        }
                        Spacer(modifier = Modifier.height(bottomControlsHeight))
                    }
                }
            }

            // Coordinated Bottom Controls (Audio Player + VerseActionBar / Navigation)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                // 1. Bottom audio player bar when active (always cleanly above actions)
                if (audioState.isActive) {
                    BibleAudioBottomBar(
                        audioState = audioState,
                        themeBg = themeBg,
                        themeText = themeText,
                        themeSecondary = themeSecondary,
                        themeAccent = themeAccent,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                // 2. Either VerseActionBar (when verses are selected) OR Chapter Navigation buttons
                if (uiState.selectedVerseNumbers.isNotEmpty()) {
                    VerseActionBar(
                        selectedCount = uiState.selectedVerseNumbers.size,
                        onCopy = {
                            val formatted = viewModel.getFormattedQuotation()
                            copyToClipboard(context, formatted)
                            Toast.makeText(context, "Versículo copiado", Toast.LENGTH_SHORT).show()
                            viewModel.clearSelection()
                        },
                        onHighlight = { hex ->
                            viewModel.applyHighlightToSelection(hex)
                        },
                        onRemoveHighlight = {
                            viewModel.removeHighlightFromSelection()
                        },
                        onSaveToVerses = {
                            viewModel.saveSelectedVersesToMainModule()
                            Toast.makeText(context, "Versículo guardado en Favoritos", Toast.LENGTH_SHORT).show()
                        },
                        onShareText = {
                            val formatted = viewModel.getFormattedQuotation()
                            sharePlainText(context, formatted)
                        },
                        onShareCard = {
                            viewModel.openShareDialog()
                        },
                        onCompareVersions = {
                            viewModel.openCompareModal()
                        },
                        onCrossReferences = {
                            val firstSelected = viewModel.getSelectedVerses().firstOrNull()
                            if (firstSelected != null) {
                                viewModel.openCrossReferences(firstSelected)
                            }
                        },
                        onExplain = {
                            viewModel.explainSelectedVerses()
                        },
                        onClearSelection = {
                            viewModel.clearSelection()
                        }
                    )
                } else {
                    val bottomRowPadding by androidx.compose.animation.core.animateDpAsState(
                        targetValue = if (uiState.isReaderBarsVisible) 88.dp else 12.dp,
                        label = "chapter_nav_bottom_padding"
                    )
                    val session = uiState.activePlanSession
                    val canGoPrevious = if (session != null) session.currentSegmentIndex > 0 else true
                    val canGoNext = if (session != null) session.currentSegmentIndex < session.totalSegments - 1 else true

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomRowPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left extreme: Previous chapter button (pointing left)
                        Surface(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .shadow(6.dp, CircleShape)
                                .clickable(enabled = canGoPrevious) {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    viewModel.previousChapter()
                                },
                            shape = CircleShape,
                            color = themeBg,
                            border = BorderStroke(1.dp, themeSecondary.copy(alpha = if (canGoPrevious) 0.3f else 0.12f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ArrowBack,
                                    contentDescription = "Capítulo anterior",
                                    tint = if (canGoPrevious) themeText else themeSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Center: Current Book & Chapter pill (Click opens selector modal or day segments)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .shadow(8.dp, RoundedCornerShape(24.dp))
                                .clickable {
                                    if (session != null) {
                                        showPlanSegmentsSheet = true
                                    } else {
                                        viewModel.openBookChapterSelector()
                                    }
                                },
                            shape = RoundedCornerShape(24.dp),
                            color = themeBg,
                            border = BorderStroke(1.dp, themeSecondary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(themeAccent.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = themeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (session != null) {
                                        "${(session.currentSegment?.bookName ?: "LIBRO").uppercase()} ${session.currentSegment?.chapter} (${session.currentSegmentIndex + 1}/${session.totalSegments})"
                                    } else {
                                        "${(uiState.currentBook?.name ?: "LIBRO").uppercase()} ${uiState.currentChapter}"
                                    },
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp,
                                    fontSize = 13.sp,
                                    color = themeText
                                )
                            }
                        }

                        // Right extreme: Next chapter button (pointing right)
                        Surface(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .shadow(6.dp, CircleShape)
                                .clickable(enabled = canGoNext) {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    session?.let { s ->
                                        readingPlanPreferences.setDayReadSegment(s.planKey, s.dayNumber, s.currentSegmentIndex)
                                    }
                                    viewModel.nextChapter()
                                },
                            shape = CircleShape,
                            color = themeBg,
                            border = BorderStroke(1.dp, themeSecondary.copy(alpha = if (canGoNext) 0.3f else 0.12f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ArrowForward,
                                    contentDescription = "Capítulo siguiente",
                                    tint = if (canGoNext) themeText else themeSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet: 3-step Book -> Chapter -> Verse Selector with Todo / AT / NT tabs
    if (uiState.isBookChapterSelectorOpen) {
        BookChapterSelectorSheet(
            books = uiState.books,
            currentBook = uiState.currentBook,
            currentChapter = uiState.currentChapter,
            currentVerse = uiState.targetScrollVerse ?: 1,
            onSelectBookChapterVerse = { book, chapter, verse ->
                viewModel.selectBookChapterVerse(book, chapter, verse)
            },
            onDismiss = { viewModel.closeBookChapterSelector() }
        )
    }

    // Bottom Sheet: Reader Settings (with Red letters & continuous scroll)
    if (uiState.isSettingsSheetOpen) {
        ReaderSettingsBottomSheet(
            preferences = uiState.preferences,
            onFontFamilyChange = { viewModel.updateFontFamily(it) },
            onFontSizeChange = { viewModel.updateFontSize(it) },
            onLineSpacingChange = { viewModel.updateLineSpacing(it) },
            onThemeModeChange = { viewModel.updateThemeMode(it) },
            onVersionChange = { viewModel.updateBibleVersion(it) },
            onRedLettersChange = { viewModel.updateRedLettersEnabled(it) },
            onContinuousScrollChange = { viewModel.updateContinuousScrollEnabled(it) },
            onShowSectionHeadingsChange = { viewModel.updateShowSectionHeadings(it) },
            onDismiss = { viewModel.closeSettingsSheet() }
        )
    }

    // Dialog: Share Image Template
    if (uiState.isShareDialogOpen) {
        ShareTemplateDialog(
            verseText = viewModel.getSelectedRawText(),
            citationText = viewModel.getCitationOnly(),
            onCopyCitation = {
                val formatted = viewModel.getFormattedQuotation()
                copyToClipboard(context, formatted)
                Toast.makeText(context, "Cita copiada al portapapeles", Toast.LENGTH_SHORT).show()
                viewModel.clearSelection()
            },
            onDismiss = { viewModel.closeShareDialog() }
        )
    }

    // Bottom Sheet: Compare Versions
    if (uiState.isCompareModalOpen) {
        VerseVersionComparatorBottomSheet(
            citation = viewModel.getCitationOnly(),
            bookId = uiState.currentBook?.id ?: 1,
            chapter = uiState.currentChapter,
            verseNumbers = uiState.selectedVerseNumbers.toList(),
            readerDao = viewModel.readerDao,
            onDismiss = { viewModel.closeCompareModal() }
        )
    }

    // Bottom Sheet: Cross References
    if (uiState.isCrossReferencesOpen && (uiState.selectedCrossReferenceVerse != null || uiState.chapterParallelReferences != null)) {
        val selected = uiState.selectedCrossReferenceVerse
        val citation = when {
            selected != null -> "${selected.bookName} ${selected.chapter}:${selected.verseNumber}"
            !uiState.chapterParallelTitle.isNullOrBlank() -> uiState.chapterParallelTitle!!
            else -> "Pasajes paralelos"
        }
        val bId = selected?.bookId ?: uiState.currentBook?.id ?: 1
        val chap = selected?.chapter ?: uiState.currentChapter
        val vNum = selected?.verseNumber ?: 1

        CrossReferencesBottomSheet(
            sourceCitation = citation,
            bookId = bId,
            chapter = chap,
            verse = vNum,
            customReferences = uiState.chapterParallelReferences,
            onNavigateToVerse = { targetBId, targetChap, startV, endV ->
                viewModel.navigateToVerse(targetBId, targetChap, startV, endV)
            },
            onDismiss = { viewModel.closeCrossReferences() }
        )
    }

    // Bottom Sheet: Explain Verses
    if (uiState.isExplainModalOpen) {
        com.example.ui.reader.components.ExplainVerseBottomSheet(
            citation = uiState.explainCitation,
            content = uiState.explainContent,
            source = uiState.explainSource,
            isLoading = uiState.isExplaining,
            onDismiss = { viewModel.closeExplainModal() },
            onDeepenInChat = if (onDeepenInChatbot != null) {
                {
                    val citation = uiState.explainCitation
                    val explanation = uiState.explainContent
                    val verseText = viewModel.getSelectedRawText()
                    viewModel.closeExplainModal()
                    onDeepenInChatbot(citation, verseText, explanation)
                }
            } else null
        )
    }
    val offlineStates by com.example.data.bible.OfflineBibleDownloadManager.downloadStates.collectAsState()

    // Dialog: Direct Bible Version Selector Modal
    if (showVersionSelectorModal) {
        BibleVersionSelectorDialog(
            currentVersion = uiState.preferences.bibleVersion,
            onSelectVersion = { version ->
                viewModel.updateBibleVersion(version)
            },
            downloadStates = offlineStates,
            onDownloadVersion = { version ->
                viewModel.downloadBibleVersion(version)
            },
            onDismiss = { showVersionSelectorModal = false }
        )
    }

    // Modal Sheet: Plan Segments Selector
    if (showPlanSegmentsSheet && uiState.activePlanSession != null) {
        val session = uiState.activePlanSession!!
        ModalBottomSheet(
            onDismissRequest = { showPlanSegmentsSheet = false },
            containerColor = themeBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = session.planTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = themeSecondary
                        )
                        Text(
                            text = session.dayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = themeText
                        )
                    }
                    IconButton(onClick = { showPlanSegmentsSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = themeText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${session.readSegmentIndices.size} de ${session.totalSegments} capítulos leídos",
                    style = MaterialTheme.typography.bodySmall,
                    color = themeSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                session.segments.forEachIndexed { idx, seg ->
                    val isRead = idx in session.readSegmentIndices
                    val isCurrent = idx == session.currentSegmentIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                showPlanSegmentsSheet = false
                                readingPlanPreferences.setDayReadSegment(session.planKey, session.dayNumber, session.currentSegmentIndex)
                                viewModel.goToPlanSegment(idx, markCurrentRead = true)
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrent) themeAccent.copy(alpha = 0.15f) else themeBg
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) themeAccent else themeSecondary.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isRead) Color(0xFF16A34A).copy(alpha = 0.15f) else themeSecondary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isRead) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text("${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = themeSecondary)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = "${seg.bookName} ${seg.chapter}",
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = themeText
                                    )
                                    seg.formattedVerseBadge?.let { verseBadge ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isCurrent) themeAccent.copy(alpha = 0.14f) else themeSecondary.copy(alpha = 0.14f),
                                            border = if (isCurrent) BorderStroke(1.dp, themeAccent.copy(alpha = 0.30f)) else null
                                        ) {
                                            Text(
                                                text = verseBadge,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) themeAccent else themeSecondary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (isCurrent) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Leyendo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = themeAccent)
                            } else if (isRead) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Leído", fontSize = 12.sp, color = Color(0xFF16A34A))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun CompactVerseRow(
    verse: ReaderVerseUiModel,
    fontFamily: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    textColor: Color,
    secondaryColor: Color,
    isDarkTheme: Boolean,
    redLettersEnabled: Boolean,
    isTransientHighlighted: Boolean = false,
    isPrevSameHighlight: Boolean = false,
    isNextSameHighlight: Boolean = false,
    onClick: () -> Unit
) {
    val highlightColor = remember(verse.highlightColorHex, isDarkTheme) {
        if (!verse.highlightColorHex.isNullOrBlank()) {
            try {
                // Integrated highlight tint with 35% transparency
                Color(android.graphics.Color.parseColor(verse.highlightColorHex))
                    .copy(alpha = 0.35f)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    // Selection dashed frame matching Web PWA (.verse-row.selected)
    val selectionFrameColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)

    // Seamless, connected shape for consecutive highlighted verses like YouVersion
    val highlightShape = when {
        verse.isSelected -> RoundedCornerShape(8.dp)
        isTransientHighlighted -> RoundedCornerShape(6.dp)
        isPrevSameHighlight && isNextSameHighlight -> RoundedCornerShape(0.dp)
        isPrevSameHighlight -> RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        isNextSameHighlight -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
        else -> RoundedCornerShape(4.dp)
    }

    val rowBg = when {
        verse.isSelected -> highlightColor ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        isTransientHighlighted -> if (isDarkTheme) Color(0xFF9E9E9E).copy(alpha = 0.20f) else Color(0xFF757575).copy(alpha = 0.14f)
        highlightColor != null -> highlightColor
        else -> Color.Transparent
    }

    // Words of Jesus red color (Light mode: #DC2626, Dark mode: #F87171)
    val jesusRedColor = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(highlightShape)
            .background(rowBg)
            .drawWithContent {
                drawContent()
                if (verse.isSelected) {
                    val strokePx = 1.8.dp.toPx()
                    val inset = strokePx / 2f
                    val radiusPx = 8.dp.toPx()
                    drawRoundRect(
                        color = selectionFrameColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(
                            width = strokePx,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                                0f
                            )
                        )
                    )
                }
            }
            .clickable { onClick() }
            .padding(
                horizontal = 6.dp,
                vertical = if (isTransientHighlighted) 4.dp else if (isPrevSameHighlight || isNextSameHighlight) 2.dp else 3.dp
            )
    ) {
        val annotatedText = buildAnnotatedString {
            // Elegant superscript verse number
            withStyle(
                style = SpanStyle(
                    color = secondaryColor.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize.value * 0.7f).sp,
                    baselineShift = BaselineShift.Superscript
                )
            ) {
                append("${verse.verseNumber} ")
            }

            // Append verse content with accurate red letters
            appendVerseContent(
                builder = this,
                text = verse.text,
                isRedLetter = verse.isRedLetter,
                redLettersEnabled = redLettersEnabled,
                textColor = textColor,
                jesusRedColor = jesusRedColor,
                fontFamily = fontFamily,
                fontSize = fontSize
            )
        }

        Text(
            text = annotatedText,
            lineHeight = lineHeight,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ChapterBreakHeader(
    bookId: Int = 1,
    bookName: String,
    chapter: Int,
    fontFamily: FontFamily,
    themeText: Color,
    themeSecondary: Color,
    isDarkTheme: Boolean = false,
    onOpenChapterReferences: ((String, List<com.example.data.bible.CrossReferenceItem>) -> Unit)? = null
) {
    val parallelRefs = remember(bookId, chapter) {
        com.example.data.bible.BibleCrossReferencesCatalog.getChapterParallelReferences(bookId, chapter)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Divider(
            color = themeSecondary.copy(alpha = 0.25f),
            thickness = 1.dp,
            modifier = Modifier.fillMaxWidth(0.9f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$bookName $chapter",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = themeText
            )
            if (parallelRefs.isNotEmpty() && onOpenChapterReferences != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    onClick = { onOpenChapterReferences("$bookName $chapter - Pasajes paralelos", parallelRefs) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "⊕",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF2563EB)
                        )
                        Text(
                            text = "Paralelos",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeSecondary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Divider(
            color = themeSecondary.copy(alpha = 0.25f),
            thickness = 1.dp,
            modifier = Modifier.fillMaxWidth(0.9f)
        )
    }
}

@Composable
private fun ChapterWatermarkFooter(
    themeSecondary: Color,
    fontFamily: FontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Divider(
            color = themeSecondary.copy(alpha = 0.22f),
            thickness = 0.5.dp,
            modifier = Modifier.width(56.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = CardBitmapRenderer.WATERMARK_TEXT,
            fontFamily = fontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
            textAlign = TextAlign.Center,
            color = themeSecondary.copy(alpha = 0.70f)
        )
    }
}

private fun appendVerseContent(
    builder: androidx.compose.ui.text.AnnotatedString.Builder,
    text: String,
    isRedLetter: Boolean,
    redLettersEnabled: Boolean,
    textColor: Color,
    jesusRedColor: Color,
    fontFamily: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    val cleanText = com.example.data.bible.OfflineBibleManager.cleanVerseText(text)
    if (!isRedLetter || !redLettersEnabled) {
        builder.withStyle(SpanStyle(color = textColor, fontSize = fontSize, fontFamily = fontFamily)) {
            append(cleanText)
        }
        return
    }

    // Check for quote marks: «...» or "..."
    val hasGuillemets = cleanText.contains("«") && cleanText.contains("»")
    if (hasGuillemets) {
        val qStart = cleanText.indexOf("«")
        val qEnd = cleanText.indexOf("»", qStart)
        if (qStart >= 0 && qEnd > qStart) {
            val before = cleanText.substring(0, qStart)
            val spoken = cleanText.substring(qStart, qEnd + 1)
            val after = cleanText.substring(qEnd + 1)

            if (before.isNotEmpty()) {
                builder.withStyle(SpanStyle(color = textColor, fontSize = fontSize, fontFamily = fontFamily)) {
                    append(before)
                }
            }
            builder.withStyle(SpanStyle(color = jesusRedColor, fontSize = fontSize, fontFamily = fontFamily)) {
                append(spoken)
            }
            if (after.isNotEmpty()) {
                builder.withStyle(SpanStyle(color = textColor, fontSize = fontSize, fontFamily = fontFamily)) {
                    append(after)
                }
            }
            return
        }
    }

    // Check for colon dialogue indicator (e.g. "diciendo: ", "les dijo: ", "respondió: ", etc.)
    val colonIdx = cleanText.indexOf(":")
    if (colonIdx in 3..(cleanText.length - 4)) {
        val prefix = cleanText.substring(0, colonIdx + 1)
        val spoken = cleanText.substring(colonIdx + 1)

        val prefixLower = prefix.lowercase()
        val isSpeechIntro = prefixLower.contains("dijo") ||
                prefixLower.contains("diciendo") ||
                prefixLower.contains("respondió") ||
                prefixLower.contains("habló") ||
                prefixLower.contains("preguntó") ||
                prefixLower.contains("clamó")

        if (isSpeechIntro) {
            builder.withStyle(SpanStyle(color = textColor, fontSize = fontSize, fontFamily = fontFamily)) {
                append(prefix)
            }
            builder.withStyle(SpanStyle(color = jesusRedColor, fontSize = fontSize, fontFamily = fontFamily)) {
                append(spoken)
            }
            return
        }
    }

    // Otherwise, the entire verse is Jesus speaking
    builder.withStyle(SpanStyle(color = jesusRedColor, fontSize = fontSize, fontFamily = fontFamily)) {
        append(cleanText)
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Versículo Bíblico", text)
    clipboard.setPrimaryClip(clip)
}

private fun sharePlainText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir versículo"))
}
