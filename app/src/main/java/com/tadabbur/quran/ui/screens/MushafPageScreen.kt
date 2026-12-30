package com.tadabbur.quran.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.MushafPageInfo
import com.tadabbur.quran.model.ReaderMode
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TabletPageMode
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.AyahMultiBookComparisonContent
import com.tadabbur.quran.ui.components.FontZoomIndicatorPill
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.components.SurahOrnamentalBanner
import com.tadabbur.quran.ui.components.pinchToZoomFont
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.ReaderPalette
import com.tadabbur.quran.ui.theme.TadabburColors
import com.tadabbur.quran.ui.theme.toPalette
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
    onInspectAyah: (Int, Int) -> Unit,
    onClearInspectAyah: () -> Unit,
    onMarkStoppedAyah: (Int, Int) -> Unit,
    onPlayAyah: (Int, Int) -> Unit,
    onToggleBookmark: (Int, Int) -> Unit,
    onSaveJournal: (surah: Int, ayah: Int, title: String, body: String, action: String, bookId: String) -> Unit,
    onSetTheme: (ReadingTheme) -> Unit,
    onAdjustFont: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onAdjustTadabburFont: (Float) -> Unit,
    onSetTadabburFontSize: (Float) -> Unit
) {
    val palette = uiState.settings.readingTheme.toPalette()
    val scope = rememberCoroutineScope()
    val totalPages = content.pages.size.coerceAtLeast(1)
    val configuration = LocalConfiguration.current

    var showJumpDialog by remember { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var journalTarget by remember { mutableStateOf<Pair<Surah, Ayah>?>(null) }
    var liveFontSizeSp by remember(uiState.settings.quranFontSizeSp) {
        mutableFloatStateOf(uiState.settings.quranFontSizeSp)
    }
    var isPinchingQuran by remember { mutableStateOf(false) }
    var liveTadabburFontSp by remember(uiState.settings.tadabburFontSizeSp) {
        mutableFloatStateOf(uiState.settings.tadabburFontSizeSp)
    }
    var isPinchingTadabbur by remember { mutableStateOf(false) }

    // On Tablets & Unfolded Foldables in LANDSCAPE (width > height, e.g. open book posture),
    // show Dual 2-Page Spread (or Page + Tadabbur Split).
    // In PORTRAIT (height >= width), ALWAYS render a single full Mushaf page!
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

        val currentPageNumber = if (isDualSpread) {
            (spreadPagerState.currentPage * 2 + 1).coerceIn(1, totalPages)
        } else {
            (singlePagerState.currentPage + 1).coerceIn(1, totalPages)
        }

        val activePageInfo = content.pageByNumber(currentPageNumber)

        LaunchedEffect(currentPageNumber) {
            lastKnownPage = currentPageNumber
            onPageChanged(currentPageNumber)
        }

        // In Split-Pane Tablet/Foldable mode, automatically keep the left Tadabbur pane populated
        // with either the tapped Ayah or the first Ayah of the current Mushaf page.
        LaunchedEffect(isSplitTadabbur, currentPageNumber) {
            if (isSplitTadabbur && uiState.comparedAyahRef == null && activePageInfo != null) {
                val seg = activePageInfo.segments.firstOrNull()
                val firstAyah = seg?.ayahs?.firstOrNull()
                if (seg != null && firstAyah != null) {
                    onInspectAyah(seg.surah.number, firstAyah.numberInSurah)
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Mushaf Bar
            Surface(
                color = if (palette.isDark) TadabburColors.NightSurface else TadabburColors.EmeraldDark,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "رجوع",
                                tint = Color.White
                            )
                        }
                        Column(
                            modifier = Modifier.clickable { showJumpDialog = true }
                        ) {
                            val pageLabel = if (isDualSpread && currentPageNumber < totalPages) {
                                "صفحتا ${ArabicNormalizer.toArabicDigits(currentPageNumber)} – ${ArabicNormalizer.toArabicDigits(currentPageNumber + 1)}"
                            } else {
                                "صفحة ${ArabicNormalizer.toArabicDigits(currentPageNumber)} / ${ArabicNormalizer.toArabicDigits(totalPages)}"
                            }
                            Text(
                                text = "سورة ${activePageInfo?.primarySurahName ?: ""}  •  الجزء ${ArabicNormalizer.toArabicDigits(activePageInfo?.juzNumber ?: 1)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "$pageLabel  ▾ (اضغط للانتقال)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TadabburColors.GoldPrimary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Quick "Stop Here" for first ayah on page
                        IconButton(
                            onClick = {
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
                                tint = TadabburColors.GoldPrimary
                            )
                        }

                        // Switch Tablet/Foldable Layout (Dual Page vs Page+Tadabbur Split)
                        if (isWideScreen) {
                            FilledTonalIconButton(
                                onClick = {
                                    val next = if (effectiveTabletMode == TabletPageMode.DUAL_MUSHAF_PAGES) {
                                        TabletPageMode.PAGE_AND_TADABBUR
                                    } else {
                                        TabletPageMode.DUAL_MUSHAF_PAGES
                                    }
                                    onSetTabletPageMode(next)
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = TadabburColors.GoldPrimary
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
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "المقاطع",
                                style = MaterialTheme.typography.labelLarge,
                                color = TadabburColors.GoldPrimary
                            )
                        }

                        IconButton(onClick = { showDisplaySheet = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "إعدادات العرض", tint = Color.White)
                        }
                    }
                }
            }

            // Main Adaptive Body with Independent Mushaf vs Tadabbur Pinch-to-Zoom!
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isDualSpread -> {
                        // Authentic Open 2-Page Spread for Tablets & Unfolded Foldables (Landscape only!)
                        HorizontalPager(
                            state = spreadPagerState,
                            modifier = Modifier.fillMaxSize().then(quranPinchMod)
                        ) { spreadIdx ->
                            val rightPageNum = spreadIdx * 2 + 1
                            val leftPageNum = spreadIdx * 2 + 2
                            val rightInfo = content.pageByNumber(rightPageNum)
                            val leftInfo = content.pageByNumber(leftPageNum)

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                // Right Page (odd page in RTL)
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    if (rightInfo != null) {
                                        MushafSinglePageCanvas(
                                            pageInfo = rightInfo,
                                            bismillah = content.quran.bismillah,
                                            palette = palette,
                                            fontSizeSp = liveFontSizeSp,
                                            stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                            stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                            playingSurah = audioState.currentSurahNumber,
                                            playingAyah = audioState.currentAyahNumber,
                                            selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                            selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                            onTapAyah = { s, a -> onInspectAyah(s, a) }
                                        )
                                    }
                                }

                                // Book Spine Shadow in Center
                                Box(
                                    modifier = Modifier
                                        .width(12.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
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
                                            fontSizeSp = liveFontSizeSp,
                                            stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                            stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                            playingSurah = audioState.currentSurahNumber,
                                            playingAyah = audioState.currentAyahNumber,
                                            selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                            selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                            onTapAyah = { s, a -> onInspectAyah(s, a) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    isSplitTadabbur -> {
                        // Split-Pane Tablet / Foldable Mode (Landscape): Right = Mushaf Page, Left = Live 8-Book Tadabbur!
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalPager(
                                state = singlePagerState,
                                modifier = Modifier.weight(0.54f).fillMaxHeight().then(quranPinchMod)
                            ) { idx ->
                                val pageInfo = content.pageByNumber(idx + 1)
                                if (pageInfo != null) {
                                    MushafSinglePageCanvas(
                                        pageInfo = pageInfo,
                                        bismillah = content.quran.bismillah,
                                        palette = palette,
                                        fontSizeSp = liveFontSizeSp,
                                        stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                        stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                        playingSurah = audioState.currentSurahNumber,
                                        playingAyah = audioState.currentAyahNumber,
                                        selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                        selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                        onTapAyah = { s, a -> onInspectAyah(s, a) }
                                    )
                                }
                            }

                            // Live Side Tadabbur Pane (independent Tadabbur pinch zoom!)
                            Surface(
                                modifier = Modifier.weight(0.46f).fillMaxHeight(),
                                shape = RoundedCornerShape(20.dp),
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
                                            .padding(16.dp)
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
                                            text = "اضغط على أي آية في الصفحة لعرض التدبر الموثّق من الكتب الثمانية هنا",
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
                        // Single-Page RTL Pager (Phones & Portrait Tablets/Foldables — 604 Pages)
                        HorizontalPager(
                            state = singlePagerState,
                            modifier = Modifier.fillMaxSize().then(quranPinchMod)
                        ) { idx ->
                            val pageInfo = content.pageByNumber(idx + 1)
                            if (pageInfo != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    MushafSinglePageCanvas(
                                        pageInfo = pageInfo,
                                        bismillah = content.quran.bismillah,
                                        palette = palette,
                                        fontSizeSp = liveFontSizeSp,
                                        stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                        stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                        playingSurah = audioState.currentSurahNumber,
                                        playingAyah = audioState.currentAyahNumber,
                                        selectedSurah = uiState.comparedAyahRef?.surah ?: highlightSurah,
                                        selectedAyah = uiState.comparedAyahRef?.ayah ?: highlightAyah,
                                        onTapAyah = { s, a -> onInspectAyah(s, a) }
                                    )
                                }
                            }
                        }
                    }
                }

                FontZoomIndicatorPill(
                    visible = isPinchingQuran || isPinchingTadabbur,
                    fontSizeSp = if (isPinchingTadabbur) liveTadabburFontSp else liveFontSizeSp,
                    label = if (isPinchingTadabbur) "خط التدبر" else "خط المصحف",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                )
            }

            // Compact Bottom Page Scrubber Hint
            Surface(
                color = palette.surface,
                border = BorderStroke(0.5.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اسحب لتقليب الصفحات • قرّب بإصبعين للخط • اضغط آية للتدبر ⚑",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                    Text(
                        text = "ص ${ArabicNormalizer.toArabicDigits(currentPageNumber)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.gold
                    )
                }
            }
        }

        // Bottom Sheet for Ayah Inspection (used on Phone & Dual-Spread modes; Split mode renders inline!)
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
                            if (target != null) {
                                scope.launch {
                                    if (isDualSpread) {
                                        spreadPagerState.scrollToPage((target - 1) / 2)
                                    } else {
                                        singlePagerState.scrollToPage(target - 1)
                                    }
                                }
                            }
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("إعدادات عرض صفحة المصحف", style = MaterialTheme.typography.titleLarge)
                    Text("مظهر الصفحة:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingTheme.entries.forEach { t ->
                            FilterChip(
                                selected = uiState.settings.readingTheme == t,
                                onClick = { onSetTheme(t) },
                                label = { Text(t.labelAr) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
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

@Suppress("DEPRECATION")
@Composable
private fun MushafSinglePageCanvas(
    pageInfo: MushafPageInfo,
    bismillah: String,
    palette: ReaderPalette,
    fontSizeSp: Float,
    stoppedSurah: Int?,
    stoppedAyah: Int?,
    playingSurah: Int?,
    playingAyah: Int?,
    selectedSurah: Int?,
    selectedAyah: Int?,
    onTapAyah: (Int, Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.5.dp, palette.gold.copy(alpha = 0.55f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .border(0.8.dp, palette.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Page Header (Madinah Mushaf style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة ${pageInfo.primarySurahName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.gold
                )
                Text(
                    text = "الجزء ${ArabicNormalizer.toArabicDigits(pageInfo.juzNumber)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.gold
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = palette.gold.copy(alpha = 0.35f)
            )

            // Scrollable Page Verses with Clickable Ayah Spans
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pageInfo.segments.forEach { seg ->
                    if (seg.startsHere) {
                        SurahOrnamentalBanner(
                            surah = seg.surah,
                            bismillah = bismillah,
                            compact = true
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
                                    isSelected -> palette.highlightAyahBg.copy(alpha = 0.65f)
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
                                        color = if (isStop) TadabburColors.GoldDark else palette.gold,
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

                    ClickableText(
                        text = annotated,
                        style = TextStyle(
                            fontFamily = QuranFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.92f).sp,
                            textAlign = TextAlign.Justify,
                            color = palette.ink
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { offset ->
                            annotated.getStringAnnotations(tag = "AYAH", start = offset, end = offset)
                                .firstOrNull()?.let { ann ->
                                    val parts = ann.item.split(":")
                                    val s = parts.getOrNull(0)?.toIntOrNull()
                                    val a = parts.getOrNull(1)?.toIntOrNull()
                                    if (s != null && a != null) onTapAyah(s, a)
                                }
                        }
                    )
                }
            }

            // Bottom Ornamental Page Number
            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                color = palette.gold.copy(alpha = 0.3f)
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surfaceVariant,
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "﴿ ${ArabicNormalizer.toArabicDigits(pageInfo.pageNumber)} ﴾",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.gold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
