package com.tadabbur.quran.ui.screens

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.MushafPageInfo
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TabletPageMode
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.AyahMultiBookComparisonContent
import com.tadabbur.quran.ui.components.FontZoomIndicatorPill
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.components.MushafPageFrameOverlay
import com.tadabbur.quran.ui.components.MushafThemeSwatchPicker
import com.tadabbur.quran.ui.components.SurahOrnamentalBanner
import com.tadabbur.quran.ui.components.pinchToZoomFont
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.ReaderPalette
import com.tadabbur.quran.ui.theme.TadabburColors
import com.tadabbur.quran.ui.theme.toPalette
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tadabbur.quran.data.SurahPropertiesAnalyzer
import com.tadabbur.quran.ui.components.PageRelevantLecturesSheet
import com.tadabbur.quran.ui.components.SurahPropertiesSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafPageScreen(
    initialPage: Int,
    highlightSurah: Int?,
    highlightAyah: Int?,
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    onBack: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onSwitchToPassageMode: () -> Unit,
    onSetTabletPageMode: (TabletPageMode) -> Unit,
    onSelectBook: (String) -> Unit,
    onLoadBookOnDemand: (String, Int, Int) -> Unit,
    onDownloadBookOffline: (String) -> Unit,
    onSetActiveMuayashahSurah: (Int) -> Unit,
    onToggleSurahMilestone: (Int, String) -> Unit,
    onSaveSurahMuayashahNotes: (Int, String, String) -> Unit,
    onIncrementSurahQiyam: (Int) -> Unit,
    onInspectAyah: (Int, Int) -> Unit,
    onClearInspectAyah: () -> Unit,
    onMarkStoppedAyah: (Int, Int) -> Unit,
    onPlayAyah: (Int, Int) -> Unit,
    onToggleBookmark: (Int, Int) -> Unit,
    onSaveJournal: (surah: Int, ayah: Int, title: String, body: String, action: String, bookId: String) -> Unit,
    onSetTheme: (ReadingTheme) -> Unit,
    onSetShowPageFrame: (Boolean) -> Unit,
    onAdjustFont: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onAdjustTadabburFont: (Float) -> Unit,
    onSetTadabburFontSize: (Float) -> Unit
) {
    val palette = uiState.settings.readingTheme.toPalette()
    val scope = rememberCoroutineScope()
    val totalPages = content.pages.size.coerceAtLeast(1)
    val configuration = LocalConfiguration.current
    val view = LocalView.current

    // Distraction-free immersive chrome: hidden by default, tap anywhere to reveal, auto-hides after 4.5s!
    var barsVisible by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var showInitialHint by remember { mutableStateOf(true) }

    var showJumpDialog by remember { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showPageLecturesSheet by remember { mutableStateOf(false) }
    var showSurahPropertiesSheet by remember { mutableStateOf(false) }
    var journalTarget by remember { mutableStateOf<Pair<Surah, Ayah>?>(null) }

    var liveFontSizeSp by remember(uiState.settings.quranFontSizeSp) {
        mutableFloatStateOf(uiState.settings.quranFontSizeSp)
    }
    var isPinchingQuran by remember { mutableStateOf(false) }
    var liveTadabburFontSp by remember(uiState.settings.tadabburFontSizeSp) {
        mutableFloatStateOf(uiState.settings.tadabburFontSizeSp)
    }
    var isPinchingTadabbur by remember { mutableStateOf(false) }

    // Hide brief onboarding hint pill after 3.2 seconds
    LaunchedEffect(Unit) {
        delay(3200)
        showInitialHint = false
    }

    // Immersive fullscreen system bars synced with barsVisible
    DisposableEffect(barsVisible) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (barsVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    // Always restore Android system bars when leaving Mushaf mode
    DisposableEffect(Unit) {
        onDispose {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowInsetsControllerCompat(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto-hide overlay bars after 4.5 seconds of inactivity (when no sheet/dialog is open)
    LaunchedEffect(barsVisible, interactionTick, showJumpDialog, showDisplaySheet, showPageLecturesSheet, showSurahPropertiesSheet, uiState.comparedAyahRef) {
        if (barsVisible && !showJumpDialog && !showDisplaySheet && !showPageLecturesSheet && !showSurahPropertiesSheet && uiState.comparedAyahRef == null) {
            delay(4500)
            barsVisible = false
        }
    }

    fun toggleBars() {
        showInitialHint = false
        barsVisible = !barsVisible
        if (barsVisible) interactionTick++
    }

    fun keepBarsAlive() {
        interactionTick++
    }

    // On Tablets & Unfolded Foldables in LANDSCAPE (width > height, e.g. open book posture),
    // show Dual 2-Page Spread (or Page + Tadabbur Split).
    // In PORTRAIT (height >= width), ALWAYS render a single clean full Mushaf page!
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            configuration.screenWidthDp > configuration.screenHeightDp
        val isWideScreen = isLandscape && maxWidth >= 500.dp && configuration.screenHeightDp >= 380
        val effectiveTabletMode = uiState.settings.tabletPageMode
        val isDualSpread = isWideScreen && effectiveTabletMode == TabletPageMode.DUAL_MUSHAF_PAGES
        val isSplitTadabbur = isWideScreen && effectiveTabletMode == TabletPageMode.PAGE_AND_TADABBUR

        val singlePagerState = rememberPagerState(
            initialPage = (initialPage - 1).coerceIn(0, totalPages - 1),
            pageCount = { totalPages }
        )
        val spreadCount = (totalPages + 1) / 2
        val spreadPagerState = rememberPagerState(
            initialPage = ((initialPage - 1) / 2).coerceIn(0, spreadCount - 1),
            pageCount = { spreadCount }
        )

        var lastKnownPage by remember { mutableIntStateOf(initialPage.coerceIn(1, totalPages)) }

        // Keep exact page position when rotating between Portrait (1 page) and Landscape (2 pages)
        LaunchedEffect(isDualSpread) {
            if (isDualSpread) {
                spreadPagerState.scrollToPage(((lastKnownPage - 1) / 2).coerceIn(0, spreadCount - 1))
            } else {
                singlePagerState.scrollToPage((lastKnownPage - 1).coerceIn(0, totalPages - 1))
            }
        }

        // Automatically hide overlay chrome when the user starts swiping pages
        LaunchedEffect(singlePagerState.isScrollInProgress, spreadPagerState.isScrollInProgress) {
            if ((singlePagerState.isScrollInProgress || spreadPagerState.isScrollInProgress) && barsVisible) {
                barsVisible = false
            }
        }

        val currentPageNumber = if (isDualSpread) {
            (spreadPagerState.currentPage * 2 + 1).coerceIn(1, totalPages)
        } else {
            (singlePagerState.currentPage + 1).coerceIn(1, totalPages)
        }

        val activePageInfo = content.pageByNumber(currentPageNumber)
        val secondSpreadPageInfo = if (isDualSpread && currentPageNumber < totalPages) {
            content.pageByNumber(currentPageNumber + 1)
        } else null

        // ONLY lectures relevant to the exact ayahs & surah(s) currently on screen!
        val pageRelevantLectures = remember(activePageInfo, secondSpreadPageInfo, content) {
            content.relevantLecturesForPage(activePageInfo, secondSpreadPageInfo)
        }

        LaunchedEffect(currentPageNumber) {
            lastKnownPage = currentPageNumber
            onPageChanged(currentPageNumber)
        }

        // In Split-Pane Tablet/Foldable mode, automatically keep the left Tadabbur pane populated
        LaunchedEffect(isSplitTadabbur, currentPageNumber) {
            if (isSplitTadabbur && uiState.comparedAyahRef == null && activePageInfo != null) {
                val seg = activePageInfo.segments.firstOrNull()
                val firstAyah = seg?.ayahs?.firstOrNull()
                if (seg != null && firstAyah != null) {
                    onInspectAyah(seg.surah.number, firstAyah.numberInSurah)
                }
            }
        }

        fun navigateToPage(targetPage: Int, animate: Boolean = true) {
            val clamped = targetPage.coerceIn(1, totalPages)
            scope.launch {
                if (isDualSpread) {
                    val idx = ((clamped - 1) / 2).coerceIn(0, spreadCount - 1)
                    if (animate) spreadPagerState.animateScrollToPage(idx) else spreadPagerState.scrollToPage(idx)
                } else {
                    val idx = (clamped - 1).coerceIn(0, totalPages - 1)
                    if (animate) singlePagerState.animateScrollToPage(idx) else singlePagerState.scrollToPage(idx)
                }
            }
        }

        val quranPinchMod = Modifier.pinchToZoomFont(
            currentFontSizeSp = liveFontSizeSp,
            minSp = 16f,
            maxSp = 44f,
            onPreviewFontSize = { liveFontSizeSp = it },
            onCommitFontSize = {
                liveFontSizeSp = it
                onSetFontSize(it)
            },
            onPinchActiveChanged = { isPinchingQuran = it }
        )

        // ─── FULLSCREEN DISTRACTION-FREE MUSHAF BODY (100% of screen, ZERO layout jump!) ───
        Box(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
        ) {
            when {
                isDualSpread -> {
                    // Open 2-Page Book Spread for Landscape Tablets & Unfolded Foldables
                    Box(modifier = Modifier.fillMaxSize().then(quranPinchMod)) {
                        HorizontalPager(
                            state = spreadPagerState,
                            beyondViewportPageCount = 1,
                            userScrollEnabled = !isPinchingQuran,
                            modifier = Modifier.fillMaxSize()
                        ) { spreadIdx ->
                            val rightPageNum = spreadIdx * 2 + 1
                            val leftPageNum = spreadIdx * 2 + 2
                            val rightInfo = content.pageByNumber(rightPageNum)
                            val leftInfo = content.pageByNumber(leftPageNum)

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                // Right Page (odd page in RTL)
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    if (rightInfo != null) {
                                        MushafSinglePageCanvas(
                                            pageInfo = rightInfo,
                                            bismillah = content.quran.bismillah,
                                            palette = palette,
                                            showPageFrame = uiState.settings.showMushafPageFrame,
                                            fontSizeSp = liveFontSizeSp,
                                            stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                            stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                            playingSurah = audioState.currentSurahNumber,
                                            playingAyah = audioState.currentAyahNumber,
                                            selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                            selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                            tapSelectsAyah = false,
                                            onToggleBars = ::toggleBars,
                                            onInspectAyah = { s, a -> onInspectAyah(s, a) }
                                        )
                                    }
                                }

                                // Subtle Book Spine Shadow in Center
                                Box(
                                    modifier = Modifier
                                        .width(10.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.08f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Left Page (even page in RTL)
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    if (leftInfo != null) {
                                        MushafSinglePageCanvas(
                                            pageInfo = leftInfo,
                                            bismillah = content.quran.bismillah,
                                            palette = palette,
                                            showPageFrame = uiState.settings.showMushafPageFrame,
                                            fontSizeSp = liveFontSizeSp,
                                            stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                            stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                            playingSurah = audioState.currentSurahNumber,
                                            playingAyah = audioState.currentAyahNumber,
                                            selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                            selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                            tapSelectsAyah = false,
                                            onToggleBars = ::toggleBars,
                                            onInspectAyah = { s, a -> onInspectAyah(s, a) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                isSplitTadabbur -> {
                    // Landscape Split-Pane Mode: Right = Mushaf Page, Left = Live 4-Stage Methodological Tadabbur
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(0.54f).fillMaxHeight().then(quranPinchMod)) {
                            HorizontalPager(
                                state = singlePagerState,
                                beyondViewportPageCount = 1,
                                userScrollEnabled = !isPinchingQuran,
                                modifier = Modifier.fillMaxSize()
                            ) { idx ->
                                val pageInfo = content.pageByNumber(idx + 1)
                                if (pageInfo != null) {
                                    MushafSinglePageCanvas(
                                        pageInfo = pageInfo,
                                        bismillah = content.quran.bismillah,
                                        palette = palette,
                                        showPageFrame = uiState.settings.showMushafPageFrame,
                                        fontSizeSp = liveFontSizeSp,
                                        stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                        stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                        playingSurah = audioState.currentSurahNumber,
                                        playingAyah = audioState.currentAyahNumber,
                                        selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                        selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                        tapSelectsAyah = true,
                                        onToggleBars = ::toggleBars,
                                        onInspectAyah = { s, a -> onInspectAyah(s, a) }
                                    )
                                }
                            }
                        }

                        // Live Side Tadabbur Pane (independent Tadabbur pinch zoom!)
                        Surface(
                            modifier = Modifier.weight(0.46f).fillMaxHeight(),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            val ref = uiState.comparedAyahRef
                            val refSurah = ref?.let { content.quran.surahs.getOrNull(it.surah - 1) }
                            val refAyah = ref?.let { refSurah?.ayahs?.getOrNull(it.ayah - 1) }
                            if (refSurah != null && refAyah != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp)
                                ) {
                                    AyahMultiBookComparisonContent(
                                        surah = refSurah,
                                        ayah = refAyah,
                                        books = content.manifest.books,
                                        selectedBookId = uiState.settings.selectedBookId,
                                        comparedBooksMap = uiState.comparedBooksMap,
                                        isComparing = uiState.isComparingBooks,
                                        isStoppedHere = uiState.settings.stoppedAyah?.surahNumber == refSurah.number &&
                                            uiState.settings.stoppedAyah?.ayahNumber == refAyah.numberInSurah,
                                        isBookmarked = uiState.bookmarks.any {
                                            it.surahNumber == refSurah.number && it.ayahNumber == refAyah.numberInSurah
                                        },
                                        ayahNotes = uiState.journal.filter {
                                            it.surahNumber == refSurah.number && it.ayahNumber == refAyah.numberInSurah
                                        },
                                        isDark = palette.isDark,
                                        tadabburFontSizeSp = liveTadabburFontSp,
                                        bundledContent = content,
                                        downloadedBookIds = uiState.downloadedBookIds,
                                        downloadingBookId = uiState.downloadingBookId,
                                        bookDownloadProgress = uiState.bookDownloadProgress,
                                        loadingOnDemandBookId = uiState.loadingOnDemandBookId,
                                        onLoadBookOnDemand = { bid -> onLoadBookOnDemand(bid, refSurah.number, refAyah.numberInSurah) },
                                        onDownloadBookOffline = onDownloadBookOffline,
                                        onPreviewTadabburFont = { liveTadabburFontSp = it },
                                        onCommitTadabburFont = {
                                            liveTadabburFontSp = it
                                            onSetTadabburFontSize(it)
                                        },
                                        onTadabburPinchActive = { isPinchingTadabbur = it },
                                        onSelectBook = onSelectBook,
                                        onMarkStoppedHere = { onMarkStoppedAyah(refSurah.number, refAyah.numberInSurah) },
                                        onPlayAyah = { onPlayAyah(refSurah.number, refAyah.numberInSurah) },
                                        onToggleBookmark = { onToggleBookmark(refSurah.number, refAyah.numberInSurah) },
                                        onAddJournal = { journalTarget = refSurah to refAyah }
                                    )
                                }
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "اضغط على أي آية في الصفحة لعرض مدارستها المنهجية (الإجمالي ← الأثر ← اللغة والبلاغة ← المعايشة)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Clean Full-Bleed Single-Page RTL Pager (Phones & Portrait Tablets/Foldables — 604 Pages)
                    Box(modifier = Modifier.fillMaxSize().then(quranPinchMod)) {
                        HorizontalPager(
                            state = singlePagerState,
                            beyondViewportPageCount = 1,
                            userScrollEnabled = !isPinchingQuran,
                            modifier = Modifier.fillMaxSize()
                        ) { idx ->
                            val pageInfo = content.pageByNumber(idx + 1)
                            if (pageInfo != null) {
                                MushafSinglePageCanvas(
                                    pageInfo = pageInfo,
                                    bismillah = content.quran.bismillah,
                                    palette = palette,
                                    showPageFrame = uiState.settings.showMushafPageFrame,
                                    fontSizeSp = liveFontSizeSp,
                                    stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                    stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                    playingSurah = audioState.currentSurahNumber,
                                    playingAyah = audioState.currentAyahNumber,
                                    selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                    selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                    tapSelectsAyah = false,
                                    onToggleBars = ::toggleBars,
                                    onInspectAyah = { s, a -> onInspectAyah(s, a) }
                                )
                            }
                        }
                    }
                }
            }

            // Live Pinch Zoom Indicator Pill
            FontZoomIndicatorPill(
                visible = isPinchingQuran || isPinchingTadabbur,
                fontSizeSp = if (isPinchingTadabbur) liveTadabburFontSp else liveFontSizeSp,
                label = if (isPinchingTadabbur) "خط التدبر" else "خط المصحف",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 18.dp)
            )

            // Brief non-blocking onboarding hint on open (fades away after 3.2s)
            AnimatedVisibility(
                visible = showInitialHint && !barsVisible && !isPinchingQuran,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 44.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.chromeBg.copy(alpha = 0.90f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "اسحب لليمين للصفحة التالية • اضغط للشريط • مطوّلاً على آية للتدبر",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // ─── FLOATING AUTO-HIDE TOP OVERLAY BAR (Slides over content with ZERO jump!) ───
        AnimatedVisibility(
            visible = barsVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.chromeBg.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "رجوع",
                                tint = Color.White
                            )
                        }
                        Column(
                            modifier = Modifier.clickable {
                                keepBarsAlive()
                                showJumpDialog = true
                            }
                        ) {
                            val pageLabel = if (isDualSpread && currentPageNumber < totalPages) {
                                "صفحتا ${ArabicNormalizer.toArabicDigits(currentPageNumber)} – ${ArabicNormalizer.toArabicDigits(currentPageNumber + 1)}"
                            } else {
                                "صفحة ${ArabicNormalizer.toArabicDigits(currentPageNumber)} / ${ArabicNormalizer.toArabicDigits(totalPages)}"
                            }
                            Text(
                                text = "سورة ${activePageInfo?.primarySurahName ?: ""}  •  الجزء ${ArabicNormalizer.toArabicDigits(activePageInfo?.juzNumber ?: 1)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "$pageLabel  ▾ (اضغط للانتقال)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Surah Properties & Muayashah Sheet («خواص السورة وواقع النزول»)
                        IconButton(
                            onClick = {
                                keepBarsAlive()
                                showSurahPropertiesSheet = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "خواص السورة ومعايشتها",
                                tint = Color(0xFFF6E2A5)
                            )
                        }

                        // Quick "Stop Here" for first ayah on page
                        IconButton(
                            onClick = {
                                keepBarsAlive()
                                val seg = activePageInfo?.segments?.firstOrNull()
                                val ayah = seg?.ayahs?.firstOrNull()
                                if (seg != null && ayah != null) {
                                    onMarkStoppedAyah(seg.surah.number, ayah.numberInSurah)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "حفظ موضع التوقف لهذه الصفحة",
                                tint = Color(0xFFF6E2A5)
                            )
                        }

                        // Switch Tablet/Foldable Landscape Layout (Dual Page vs Page+Tadabbur Split)
                        if (isWideScreen) {
                            FilledTonalIconButton(
                                onClick = {
                                    keepBarsAlive()
                                    val next = if (effectiveTabletMode == TabletPageMode.DUAL_MUSHAF_PAGES) {
                                        TabletPageMode.PAGE_AND_TADABBUR
                                    } else {
                                        TabletPageMode.DUAL_MUSHAF_PAGES
                                    }
                                    onSetTabletPageMode(next)
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (isDualSpread) Icons.Rounded.VerticalSplit else Icons.Rounded.AutoStories,
                                    contentDescription = effectiveTabletMode.labelAr
                                )
                            }
                        }

                        // Switch to Passage Tadabbur Mode
                        TextButton(
                            onClick = onSwitchToPassageMode,
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text(
                                text = "المقاطع",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }

                        IconButton(onClick = {
                            keepBarsAlive()
                            showDisplaySheet = true
                        }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "إعدادات العرض", tint = Color.White)
                        }
                    }
                }
            }
        }

        // ─── FLOATING AUTO-HIDE BOTTOM SCRUBBER & QUICK ACTIONS BAR ───
        AnimatedVisibility(
            visible = barsVisible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = palette.chromeBg.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Quick Page Slider (1..604)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "١",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        Slider(
                            value = currentPageNumber.toFloat(),
                            onValueChange = { value ->
                                keepBarsAlive()
                                navigateToPage(value.toInt(), animate = false)
                            },
                            valueRange = 1f..totalPages.toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = TadabburColors.GoldPrimary,
                                activeTrackColor = TadabburColors.GoldPrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                        Text(
                            text = ArabicNormalizer.toArabicDigits(totalPages),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }

                    // Page Turn Controls + Quick Page Tadabbur + Page-Scoped Lectures
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                keepBarsAlive()
                                navigateToPage(currentPageNumber - if (isDualSpread) 2 else 1)
                            },
                            enabled = currentPageNumber > 1,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("السابقة", style = MaterialTheme.typography.labelSmall)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(
                                onClick = {
                                    keepBarsAlive()
                                    val seg = activePageInfo?.segments?.firstOrNull()
                                    val ayah = seg?.ayahs?.firstOrNull()
                                    if (seg != null && ayah != null) {
                                        onInspectAyah(seg.surah.number, ayah.numberInSurah)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = TadabburColors.GoldPrimary.copy(alpha = 0.22f),
                                    contentColor = TadabburColors.GoldPrimary
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تدبر الصفحة", style = MaterialTheme.typography.labelSmall)
                            }

                            FilledTonalButton(
                                onClick = {
                                    keepBarsAlive()
                                    showPageLecturesSheet = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.OndemandVideo, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFFFF8A80))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (pageRelevantLectures.total > 0) "محاضراتها (${ArabicNormalizer.toArabicDigits(pageRelevantLectures.total)})" else "محاضراتها",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                keepBarsAlive()
                                navigateToPage(currentPageNumber + if (isDualSpread) 2 else 1)
                            },
                            enabled = currentPageNumber < totalPages,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("التالية", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Page-Scoped Relevant YouTube Lectures Sheet (ONLY lectures matching this exact page!)
        if (showPageLecturesSheet) {
            val pageHeader = buildString {
                append("صفحة ${ArabicNormalizer.toArabicDigits(currentPageNumber)}")
                if (activePageInfo != null) {
                    append(" • سورة ${activePageInfo.primarySurahName}")
                }
                if (pageRelevantLectures.ayahSpecific.isNotEmpty()) {
                    append(" • ${ArabicNormalizer.toArabicDigits(pageRelevantLectures.ayahSpecific.size)} مقطع خاص بهذه الآيات")
                }
            }
            PageRelevantLecturesSheet(
                headerLabel = pageHeader,
                relevant = pageRelevantLectures,
                scholars = content.scholars,
                onDismiss = { showPageLecturesSheet = false }
            )
        }

        // Surah Properties & Muayashah Sheet («خواص السورة وواقع النزول ومشروع المعايشة»)
        if (showSurahPropertiesSheet && activePageInfo != null) {
            val currentSurah = content.quran.surahs.getOrNull(activePageInfo.primarySurahNumber - 1)
            if (currentSurah != null) {
                val report = remember(currentSurah.number) {
                    SurahPropertiesAnalyzer.analyze(currentSurah, content.quran)
                }
                SurahPropertiesSheet(
                    report = report,
                    progress = uiState.surahProgress(currentSurah.number),
                    isActiveMuayashahSurah = uiState.settings.activeMuayashahSurahNumber == currentSurah.number,
                    onSetActiveMuayashah = { onSetActiveMuayashahSurah(currentSurah.number) },
                    onToggleMilestone = { mId -> onToggleSurahMilestone(currentSurah.number, mId) },
                    onSaveNotes = { issue, concern -> onSaveSurahMuayashahNotes(currentSurah.number, issue, concern) },
                    onIncrementQiyam = { onIncrementSurahQiyam(currentSurah.number) },
                    onJumpToAyah = { ayahNum ->
                        val targetP = currentSurah.ayahs.firstOrNull { it.numberInSurah == ayahNum }?.page ?: currentPageNumber
                        navigateToPage(targetP, animate = true)
                        onInspectAyah(currentSurah.number, ayahNum)
                    },
                    onDismiss = { showSurahPropertiesSheet = false }
                )
            }
        }

        // Bottom Sheet for Ayah Inspection (opened via Long-Press on any Ayah or "تدبر الصفحة" button)
        val inspectedRef = uiState.comparedAyahRef
        if (!isSplitTadabbur && inspectedRef != null) {
            val s = content.quran.surahs.getOrNull(inspectedRef.surah - 1)
            val a = s?.ayahs?.getOrNull(inspectedRef.ayah - 1)
            if (s != null && a != null) {
                ModalBottomSheet(onDismissRequest = onClearInspectAyah) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            AyahMultiBookComparisonContent(
                                surah = s,
                                ayah = a,
                                books = content.manifest.books,
                                selectedBookId = uiState.settings.selectedBookId,
                                comparedBooksMap = uiState.comparedBooksMap,
                                isComparing = uiState.isComparingBooks,
                                isStoppedHere = uiState.settings.stoppedAyah?.surahNumber == s.number &&
                                    uiState.settings.stoppedAyah?.ayahNumber == a.numberInSurah,
                                isBookmarked = uiState.bookmarks.any {
                                    it.surahNumber == s.number && it.ayahNumber == a.numberInSurah
                                },
                                ayahNotes = uiState.journal.filter {
                                    it.surahNumber == s.number && it.ayahNumber == a.numberInSurah
                                },
                                isDark = palette.isDark,
                                tadabburFontSizeSp = liveTadabburFontSp,
                                bundledContent = content,
                                downloadedBookIds = uiState.downloadedBookIds,
                                downloadingBookId = uiState.downloadingBookId,
                                bookDownloadProgress = uiState.bookDownloadProgress,
                                loadingOnDemandBookId = uiState.loadingOnDemandBookId,
                                onLoadBookOnDemand = { bid -> onLoadBookOnDemand(bid, s.number, a.numberInSurah) },
                                onDownloadBookOffline = onDownloadBookOffline,
                                onPreviewTadabburFont = { liveTadabburFontSp = it },
                                onCommitTadabburFont = {
                                    liveTadabburFontSp = it
                                    onSetTadabburFontSize(it)
                                },
                                onTadabburPinchActive = { isPinchingTadabbur = it },
                                onSelectBook = onSelectBook,
                                onMarkStoppedHere = { onMarkStoppedAyah(s.number, a.numberInSurah) },
                                onPlayAyah = { onPlayAyah(s.number, a.numberInSurah) },
                                onToggleBookmark = { onToggleBookmark(s.number, a.numberInSurah) },
                                onAddJournal = {
                                    onClearInspectAyah()
                                    journalTarget = s to a
                                }
                            )
                            Spacer(Modifier.height(24.dp))
                        }

                        FontZoomIndicatorPill(
                            visible = isPinchingTadabbur,
                            fontSizeSp = liveTadabburFontSp,
                            label = "خط التدبر",
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Jump to Page Dialog
        if (showJumpDialog) {
            var pageInput by remember { mutableStateOf(currentPageNumber.toString()) }
            AlertDialog(
                onDismissRequest = { showJumpDialog = false },
                title = { Text("الانتقال السريع إلى صفحة (١ – ٦٠٤)") },
                text = {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { pageInput = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("رقم الصفحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = pageInput.toIntOrNull()?.coerceIn(1, totalPages)
                            if (target != null) navigateToPage(target, animate = false)
                            showJumpDialog = false
                        }
                    ) { Text("انتقال") }
                },
                dismissButton = {
                    TextButton(onClick = { showJumpDialog = false }) { Text("إلغاء") }
                }
            )
        }

        // Display Settings Sheet
        if (showDisplaySheet) {
            ModalBottomSheet(onDismissRequest = { showDisplaySheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("إعدادات عرض صفحة المصحف", style = MaterialTheme.typography.titleLarge)
                    Text("ألوان ومظهر المصحف:", style = MaterialTheme.typography.labelLarge)
                    MushafThemeSwatchPicker(
                        selectedTheme = uiState.settings.readingTheme,
                        onSelectTheme = onSetTheme
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إطار الصفحة الزخرفي", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "إطار مصحفي رقيق حول هوامش الصفحة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.showMushafPageFrame,
                            onCheckedChange = onSetShowPageFrame
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حجم خط المصحف (${ArabicNormalizer.toArabicDigits(uiState.settings.quranFontSizeSp.toInt())})")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(onClick = { onAdjustFont(-2f) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير خط المصحف")
                            }
                            FilledTonalIconButton(onClick = { onAdjustFont(2f) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير خط المصحف")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حجم خط التدبر (${ArabicNormalizer.toArabicDigits(uiState.settings.tadabburFontSizeSp.toInt())})")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(onClick = { onAdjustTadabburFont(-2f) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير خط التدبر")
                            }
                            FilledTonalIconButton(onClick = { onAdjustTadabburFont(2f) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير خط التدبر")
                            }
                        }
                    }
                    if (isWideScreen) {
                        Text("نمط الأجهزة اللوحية والقابلة للطي:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TabletPageMode.entries.forEach { m ->
                                FilterChip(
                                    selected = effectiveTabletMode == m,
                                    onClick = { onSetTabletPageMode(m) },
                                    label = { Text(m.labelAr) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        journalTarget?.let { (s, a) ->
            JournalEditorDialog(
                initialSurahNumber = s.number,
                initialAyahNumber = a.numberInSurah,
                surahName = s.shortName,
                books = content.manifest.books,
                defaultBookId = uiState.settings.selectedBookId,
                onDismiss = { journalTarget = null },
                onSave = { title, body, action, bookId ->
                    onSaveJournal(s.number, a.numberInSurah, title, body, action, bookId)
                    journalTarget = null
                }
            )
        }
    }
}

@Composable
private fun MushafSinglePageCanvas(
    pageInfo: MushafPageInfo,
    bismillah: String,
    palette: ReaderPalette,
    showPageFrame: Boolean,
    fontSizeSp: Float,
    stoppedSurah: Int?,
    stoppedAyah: Int?,
    playingSurah: Int?,
    playingAyah: Int?,
    selectedSurah: Int?,
    selectedAyah: Int?,
    tapSelectsAyah: Boolean,
    onToggleBars: () -> Unit,
    onInspectAyah: (Int, Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val tapInteraction = remember { MutableInteractionSource() }

    // Serene printed-Mushaf page with crisp paper, quiet corner metadata, vector illuminated Surah cartouche,
    // and optional delicate margin frame. Never competes with HorizontalPager horizontal swipe!
    MushafPageFrameOverlay(
        showFrame = showPageFrame,
        palette = palette,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = tapInteraction, indication = null) { onToggleBars() }
                .padding(
                    horizontal = if (showPageFrame) 20.dp else 18.dp,
                    vertical = if (showPageFrame) 14.dp else 12.dp
                )
        ) {
            // Ultra-minimalist printed Madani corner header (Surah name & Juz in quiet muted ink)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة ${pageInfo.primarySurahName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.metaInk
                )
                Text(
                    text = "الجزء ${ArabicNormalizer.toArabicDigits(pageInfo.juzNumber)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.metaInk
                )
            }

            Spacer(Modifier.height(6.dp))

            // Scrollable Verses: Single tap toggles overlay bars; Long press on any Ayah opens Integrated Tadabbur!
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pageInfo.segments.forEach { seg ->
                    if (seg.startsHere) {
                        SurahOrnamentalBanner(
                            surah = seg.surah,
                            bismillah = bismillah,
                            compact = true,
                            palette = palette
                        )
                    }

                    val annotated = remember(
                        seg,
                        stoppedSurah,
                        stoppedAyah,
                        playingSurah,
                        playingAyah,
                        selectedSurah,
                        selectedAyah,
                        palette
                    ) {
                        buildAnnotatedString {
                            seg.ayahs.forEach { ayah ->
                                val tag = "${seg.surah.number}:${ayah.numberInSurah}"
                                val isStop = stoppedSurah == seg.surah.number && stoppedAyah == ayah.numberInSurah
                                val isPlaying = playingSurah == seg.surah.number && playingAyah == ayah.numberInSurah
                                val isSelected = selectedSurah == seg.surah.number && selectedAyah == ayah.numberInSurah
                                val bg = when {
                                    isPlaying -> palette.highlightAyahBg
                                    isStop -> palette.stoppedAyahBg
                                    isSelected -> palette.highlightAyahBg.copy(alpha = 0.55f)
                                    else -> Color.Transparent
                                }
                                pushStringAnnotation(tag = "AYAH", annotation = tag)
                                withStyle(
                                    SpanStyle(
                                        color = if (isPlaying) palette.accent else palette.ink,
                                        background = bg
                                    )
                                ) {
                                    append(ayah.textUthmani)
                                }
                                withStyle(
                                    SpanStyle(
                                        color = if (isStop) TadabburColors.GoldDark else palette.ayahRosette,
                                        background = bg
                                    )
                                ) {
                                    if (isStop) append(" ⚑")
                                    append(ArabicNormalizer.ayahEndOrnament(ayah.numberInSurah))
                                }
                                pop()
                            }
                        }
                    }

                    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                    fun findAyahAt(offset: androidx.compose.ui.geometry.Offset): Pair<Int, Int>? {
                        val res = layoutResult ?: return null
                        val charIndex = res.getOffsetForPosition(offset)
                        val ann = annotated.getStringAnnotations(tag = "AYAH", start = charIndex, end = charIndex)
                            .firstOrNull() ?: return null
                        val parts = ann.item.split(":")
                        val s = parts.getOrNull(0)?.toIntOrNull()
                        val a = parts.getOrNull(1)?.toIntOrNull()
                        return if (s != null && a != null) s to a else null
                    }

                    BasicText(
                        text = annotated,
                        style = TextStyle(
                            fontFamily = QuranFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.94f).sp,
                            textAlign = TextAlign.Justify,
                            color = palette.ink
                        ),
                        onTextLayout = { layoutResult = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(annotated, tapSelectsAyah) {
                                detectTapGestures(
                                    onTap = { pos ->
                                        if (tapSelectsAyah) {
                                            val hit = findAyahAt(pos)
                                            if (hit != null) onInspectAyah(hit.first, hit.second) else onToggleBars()
                                        } else {
                                            onToggleBars()
                                        }
                                    },
                                    onLongPress = { pos ->
                                        val hit = findAyahAt(pos)
                                        if (hit != null) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onInspectAyah(hit.first, hit.second)
                                        }
                                    }
                                )
                            }
                    )
                }
            }

            // Quiet centered bottom page number (printed Madinah Mushaf style)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ArabicNormalizer.toArabicDigits(pageInfo.pageNumber),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.metaInk
                )
            }
        }
    }
}
