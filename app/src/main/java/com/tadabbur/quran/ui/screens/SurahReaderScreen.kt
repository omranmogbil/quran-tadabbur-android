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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.data.SurahPropertiesAnalyzer
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.DisplayPassageBlock
import com.tadabbur.quran.model.ReaderMode
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.AyahMultiBookComparisonContent
import com.tadabbur.quran.ui.components.BookSelectorStrip
import com.tadabbur.quran.ui.components.FontZoomIndicatorPill
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.components.MushafThemeSwatchPicker
import com.tadabbur.quran.ui.components.PageRelevantLecturesCompactRow
import com.tadabbur.quran.ui.components.PageRelevantLecturesSheet
import com.tadabbur.quran.ui.components.SurahOrnamentalBanner
import com.tadabbur.quran.ui.components.SurahPropertiesSheet
import com.tadabbur.quran.ui.components.pinchToZoomFont
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors
import com.tadabbur.quran.ui.theme.toPalette
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    targetAyah: Int,
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    passageBlocks: List<DisplayPassageBlock>,
    onBack: () -> Unit,
    onNavigateSurah: (Int, Int) -> Unit,
    onOpenMushafPage: (Int, Int, Int) -> Unit,
    onSetReaderMode: (ReaderMode) -> Unit,
    onSelectBook: (String) -> Unit,
    onEnsureActiveBookForSurah: (Int) -> Unit,
    onLoadBookOnDemand: (String, Int, Int) -> Unit,
    onDownloadBookOffline: (String) -> Unit,
    onSetActiveMuayashahSurah: (Int) -> Unit,
    onToggleSurahMilestone: (Int, String) -> Unit,
    onSaveSurahMuayashahNotes: (Int, String, String) -> Unit,
    onIncrementSurahQiyam: (Int) -> Unit,
    onInspectAyah: (Int, Int) -> Unit,
    onClearInspectAyah: () -> Unit,
    onMarkStoppedAyah: (Int, Int) -> Unit,
    onOpenLecture: (String) -> Unit,
    onPlayAyah: (Int, Int) -> Unit,
    onDownloadSurahAudio: (Int) -> Unit,
    onSelectReciter: (String) -> Unit,
    onToggleBookmark: (Int, Int) -> Unit,
    onSaveJournal: (surah: Int, ayah: Int, title: String, body: String, action: String, bookId: String) -> Unit,
    onSetTheme: (ReadingTheme) -> Unit,
    onAdjustFont: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onAdjustTadabburFont: (Float) -> Unit,
    onSetTadabburFontSize: (Float) -> Unit,
    onVisibleAyahChanged: (Int, Int) -> Unit
) {
    val surah = content.quran.surahs.getOrNull(surahNumber - 1) ?: return
    val palette = uiState.settings.readingTheme.toPalette()
    val listState = rememberLazyListState()
    val configuration = LocalConfiguration.current
    val view = LocalView.current
    val activeBook = uiState.activeBookMeta
    val activeBookAccent = activeBook?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary

    // Distraction-free auto-hide floating top bar (NO permanent green banner!)
    var barsVisible by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPageLecturesSheet by remember { mutableStateOf(false) }
    var showSurahPropertiesSheet by remember { mutableStateOf(false) }
    var journalTargetAyah by remember { mutableStateOf<Ayah?>(null) }
    var visibleAyahNumber by remember(surahNumber, targetAyah) { mutableIntStateOf(targetAyah.coerceAtLeast(1)) }
    var liveFontSizeSp by remember(uiState.settings.quranFontSizeSp) {
        mutableFloatStateOf(uiState.settings.quranFontSizeSp)
    }
    var isPinchingQuran by remember { mutableStateOf(false) }
    var liveTadabburFontSp by remember(uiState.settings.tadabburFontSizeSp) {
        mutableFloatStateOf(uiState.settings.tadabburFontSizeSp)
    }
    var isPinchingTadabbur by remember { mutableStateOf(false) }

    LaunchedEffect(surahNumber, uiState.settings.selectedBookId) {
        onEnsureActiveBookForSurah(surahNumber)
    }

    // Immersive system bars synced with barsVisible
    DisposableEffect(barsVisible) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (barsVisible) controller.show(WindowInsetsCompat.Type.systemBars())
            else controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { }
    }
    DisposableEffect(Unit) {
        onDispose {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowInsetsControllerCompat(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto-hide top bar after 4.5s or when user starts scrolling
    LaunchedEffect(barsVisible, interactionTick, showSettingsSheet, showPageLecturesSheet, showSurahPropertiesSheet, uiState.comparedAyahRef) {
        if (barsVisible && !showSettingsSheet && !showPageLecturesSheet && !showSurahPropertiesSheet && uiState.comparedAyahRef == null) {
            delay(4500)
            barsVisible = false
        }
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && barsVisible) {
            barsVisible = false
        }
    }

    val currentVisiblePageNum = remember(surah, visibleAyahNumber) {
        surah.ayahs.firstOrNull { it.numberInSurah == visibleAyahNumber }?.page ?: surah.startPage
    }
    val currentVisiblePageInfo = remember(currentVisiblePageNum, content) {
        content.pageByNumber(currentVisiblePageNum)
    }
    // ONLY lectures strictly relevant to the current reading page / ayahs!
    val relevantLectures = remember(currentVisiblePageInfo, content) {
        content.relevantLecturesForPage(currentVisiblePageInfo)
    }

    val cacheKey = "${uiState.settings.selectedReciterId}_${surah.number}"
    val isSurahCached = audioState.downloadedSurahKeys.contains(cacheKey)
    val isDownloadingThis = audioState.downloadingSurahKey == cacheKey
    val isAyahByAyahMode = uiState.settings.readerMode == ReaderMode.AYAH_BY_AYAH

    // Scroll to the target ayah or its containing passage block
    LaunchedEffect(surahNumber, targetAyah, isAyahByAyahMode, passageBlocks.size) {
        if (targetAyah > 1) {
            if (isAyahByAyahMode) {
                val idx = (2 + targetAyah - 1).coerceAtMost(surah.ayahs.size + 2)
                listState.scrollToItem(idx)
            } else {
                val blockIdx = passageBlocks.indexOfFirst { targetAyah in it.startAyah..it.endAyah }
                if (blockIdx >= 0) {
                    listState.scrollToItem(blockIdx + 2)
                }
            }
        }
    }

    // Automatically remember the visible Ayah as the user scrolls so restart resumes right here!
    LaunchedEffect(listState, surahNumber, isAyahByAyahMode, passageBlocks) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { idx ->
            val contentIdx = idx - 2
            if (contentIdx >= 0) {
                val visibleAyah = if (isAyahByAyahMode) {
                    surah.ayahs.getOrNull(contentIdx)?.numberInSurah
                } else {
                    passageBlocks.getOrNull(contentIdx)?.startAyah
                }
                if (visibleAyah != null) {
                    visibleAyahNumber = visibleAyah
                    onVisibleAyahChanged(surahNumber, visibleAyah)
                }
            }
        }
    }

    // Clean RTL horizontal swipe to turn to next/previous Surah ONLY when the gesture did not
    // start inside a horizontal child strip (e.g., videos LazyRow) and was not consumed by any child!
    var touchInHorizontalStrip by remember { mutableStateOf(false) }
    val latestBarsVisible by rememberUpdatedState(barsVisible)
    val surahSwipeMod = Modifier.pointerInput(surahNumber) {
        val thresholdPx = 100.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val startPos = down.position
            var maxPointers = 1
            var lastPos = startPos
            var blockedByChild = touchInHorizontalStrip
            do {
                val ev = awaitPointerEvent(pass = PointerEventPass.Final)
                if (touchInHorizontalStrip) blockedByChild = true
                if (ev.changes.any { it.isConsumed && it.positionChanged() }) {
                    blockedByChild = true
                }
                val pressed = ev.changes.count { it.pressed }
                if (pressed > maxPointers) maxPointers = pressed
                ev.changes.firstOrNull { it.id == down.id }?.let { lastPos = it.position }
            } while (ev.changes.any { it.pressed })

            if (maxPointers == 1 && !blockedByChild && !latestBarsVisible) {
                val dx = lastPos.x - startPos.x
                val dy = lastPos.y - startPos.y
                if (abs(dx) > thresholdPx && abs(dx) > abs(dy) * 1.8f) {
                    // RTL Arabic book convention: swipe left-to-right (dx > 0) = Next Surah; right-to-left (dx < 0) = Previous Surah
                    if (dx > 0 && surahNumber < 114) {
                        onNavigateSurah(surahNumber + 1, 1)
                    } else if (dx < 0 && surahNumber > 1) {
                        onNavigateSurah(surahNumber - 1, 1)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            configuration.screenWidthDp > configuration.screenHeightDp
        val isWideScreen = isLandscape && maxWidth >= 540.dp && configuration.screenHeightDp >= 380

        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
        ) {
            // Subtle, ultra-minimalist quiet header strip (tap to reveal the full floating toolbar!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        barsVisible = !barsVisible
                        if (barsVisible) interactionTick++
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة ${surah.shortName} • ص ${ArabicNormalizer.toArabicDigits(currentVisiblePageNum)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.metaInk
                )
                Text(
                    text = "${activeBook?.shortTitle ?: ""} ▾ (اضغط للشريط)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.metaInk
                )
            }
            HorizontalDivider(thickness = 0.6.dp, color = palette.border)

            // Main Body (Responsive Two-Pane on Landscape Tablets/Foldables)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(if (isWideScreen && uiState.comparedAyahRef != null) 0.56f else 1f)
                        .then(surahSwipeMod),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "banner") {
                        SurahOrnamentalBanner(
                            surah = surah,
                            bismillah = content.quran.bismillah,
                            compact = true,
                            palette = palette
                        )
                    }

                    // Mode Toggle, Surah Properties & Page-Scoped Lectures Strip
                    item(key = "mode_strip") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeBook != null) {
                                    Text(
                                        text = "${activeBook.stageEnum.shortTabAr}: ${activeBook.shortTitle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = activeBookAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showSurahPropertiesSheet = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("خواص السورة", style = MaterialTheme.typography.labelSmall, color = TadabburColors.GoldDark)
                                    }
                                    TextButton(
                                        onClick = {
                                            onSetReaderMode(
                                                if (isAyahByAyahMode) ReaderMode.PASSAGE_TADABBUR else ReaderMode.AYAH_BY_AYAH
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = if (isAyahByAyahMode) "بالمقاطع" else "آية بآية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            PageRelevantLecturesCompactRow(
                                relevant = relevantLectures,
                                scholars = content.scholars,
                                onShowAll = { showPageLecturesSheet = true },
                                onHorizontalTouchActive = { touchInHorizontalStrip = it }
                            )
                        }
                    }

                    if (!isAyahByAyahMode) {
                        // DEFAULT MODE: PASSAGE-BY-PASSAGE AUTHENTIC TADABBUR NARRATIVE!
                        itemsIndexed(
                            passageBlocks,
                            key = { idx, b -> "block_${surah.number}_${b.startAyah}_${b.endAyah}_$idx" }
                        ) { _, block ->
                            PassageTadabburBlockCard(
                                surah = surah,
                                block = block,
                                activeBookTitle = activeBook?.title ?: "",
                                activeBookAuthor = activeBook?.author ?: "",
                                activeBookAccent = activeBookAccent,
                                palette = palette,
                                fontSizeSp = liveFontSizeSp,
                                tadabburFontSizeSp = liveTadabburFontSp,
                                stoppedSurah = uiState.settings.stoppedAyah?.surahNumber,
                                stoppedAyah = uiState.settings.stoppedAyah?.ayahNumber,
                                playingSurah = audioState.currentSurahNumber,
                                playingAyah = audioState.currentAyahNumber,
                                onPreviewQuranFont = { liveFontSizeSp = it },
                                onCommitQuranFont = {
                                    liveFontSizeSp = it
                                    onSetFontSize(it)
                                },
                                onQuranPinchActive = { isPinchingQuran = it },
                                onPreviewTadabburFont = { liveTadabburFontSp = it },
                                onCommitTadabburFont = {
                                    liveTadabburFontSp = it
                                    onSetTadabburFontSize(it)
                                },
                                onTadabburPinchActive = { isPinchingTadabbur = it },
                                onTapAyah = { ayahNum -> onInspectAyah(surah.number, ayahNum) },
                                onPlayPassage = { onPlayAyah(surah.number, block.startAyah) },
                                onMarkStopEnd = { onMarkStoppedAyah(surah.number, block.endAyah) }
                            )
                        }
                    } else {
                        // SINGLE AYAH-BY-AYAH MODE
                        items(surah.ayahs, key = { it.globalNumber }) { ayah ->
                            val isPlaying = audioState.currentSurahNumber == surah.number &&
                                audioState.currentAyahNumber == ayah.numberInSurah
                            val isStop = uiState.settings.stoppedAyah?.surahNumber == surah.number &&
                                uiState.settings.stoppedAyah?.ayahNumber == ayah.numberInSurah
                            val isBookmarked = uiState.bookmarks.any {
                                it.surahNumber == surah.number && it.ayahNumber == ayah.numberInSurah
                            }
                            val passage = uiState.activeBookData?.passageForAyah(surah.number, ayah.numberInSurah)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectAyah(surah.number, ayah.numberInSurah) },
                                shape = RoundedCornerShape(18.dp),
                                color = when {
                                    isPlaying -> palette.highlightAyahBg
                                    isStop -> palette.stoppedAyahBg
                                    else -> palette.surface
                                },
                                border = BorderStroke(
                                    width = if (isPlaying || isStop) 1.5.dp else 1.dp,
                                    color = if (isStop) palette.gold else palette.border
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "﴿${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}﴾ • ص ${ArabicNormalizer.toArabicDigits(ayah.page)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.gold
                                            )
                                            if (isStop) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = TadabburColors.GoldPrimary.copy(alpha = 0.25f)
                                                ) {
                                                    Text(
                                                        text = "⚑ موضع توقفك",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.gold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { onMarkStoppedAyah(surah.number, ayah.numberInSurah) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isStop) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                                                    contentDescription = "حفظ موضع التوقف",
                                                    tint = if (isStop) palette.gold else palette.mutedInk,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onPlayAyah(surah.number, ayah.numberInSurah) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying && audioState.isPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                                                    contentDescription = "استماع",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onToggleBookmark(surah.number, ayah.numberInSurah) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                    contentDescription = "علامة",
                                                    tint = if (isBookmarked) palette.gold else palette.mutedInk,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = ayah.textUthmani,
                                        fontFamily = QuranFontFamily,
                                        fontSize = liveFontSizeSp.sp,
                                        lineHeight = (liveFontSizeSp * 1.9f).sp,
                                        color = palette.ink,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pinchToZoomFont(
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
                                    )

                                    if (passage != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = TadabburColors.softTint(activeBookAccent, palette.isDark),
                                            modifier = Modifier.pinchToZoomFont(
                                                currentFontSizeSp = liveTadabburFontSp,
                                                minSp = 12f,
                                                maxSp = 32f,
                                                onPreviewFontSize = { liveTadabburFontSp = it },
                                                onCommitFontSize = {
                                                    liveTadabburFontSp = it
                                                    onSetTadabburFontSize(it)
                                                },
                                                onPinchActiveChanged = { isPinchingTadabbur = it }
                                            )
                                        ) {
                                            Text(
                                                text = passage.text.take(420) + if (passage.text.length > 420) "… (اضغط للقراءة الكاملة ومقارنة الكتب الثمانية)" else "",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = liveTadabburFontSp.sp,
                                                    lineHeight = (liveTadabburFontSp * 1.75f).sp
                                                ),
                                                color = palette.ink,
                                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Next / Previous Surah
                    item(key = "footer") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (surah.number > 1) {
                                OutlinedButton(onClick = { onNavigateSurah(surah.number - 1, 1) }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("السورة السابقة")
                                }
                            } else Spacer(Modifier.width(1.dp))
                            if (surah.number < 114) {
                                Button(onClick = { onNavigateSurah(surah.number + 1, 1) }) {
                                    Text("السورة التالية")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                // Wide-Screen Live Side Comparator Pane (Tablets & Unfolded Foldables)
                val inspectedRef = uiState.comparedAyahRef
                if (isWideScreen && inspectedRef != null) {
                    val refSurah = content.quran.surahs.getOrNull(inspectedRef.surah - 1)
                    val refAyah = refSurah?.ayahs?.getOrNull(inspectedRef.ayah - 1)
                    if (refSurah != null && refAyah != null) {
                        Surface(
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .padding(top = 12.dp, bottom = 12.dp, end = 12.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = onClearInspectAyah, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق اللوحة")
                                    }
                                }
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
                                    onAddJournal = { journalTargetAyah = refAyah }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ─── FLOATING AUTO-HIDE TOP OVERLAY BAR (Slides over content, hidden by default!) ───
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
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "رجوع",
                                    tint = Color.White
                                )
                            }
                            Column {
                                Text(
                                    text = "سورة ${surah.shortName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${surah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية • ص ${ArabicNormalizer.toArabicDigits(currentVisiblePageNum)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    onOpenMushafPage(currentVisiblePageNum, surah.number, visibleAyahNumber)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text("بالمصحف", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                            IconButton(onClick = {
                                interactionTick++
                                showSurahPropertiesSheet = true
                            }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "خواص السورة", tint = Color(0xFFF6E2A5))
                            }
                            IconButton(onClick = {
                                interactionTick++
                                showPageLecturesSheet = true
                            }) {
                                Icon(Icons.Rounded.OndemandVideo, contentDescription = "محاضرات هذه الصفحة", tint = Color(0xFFFFB4AB))
                            }
                            IconButton(onClick = {
                                interactionTick++
                                onPlayAyah(surah.number, visibleAyahNumber)
                            }) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "تشغيل", tint = Color(0xFFF6E2A5))
                            }
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    if (!isSurahCached && !isDownloadingThis) onDownloadSurahAudio(surah.number)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSurahCached) Icons.Rounded.OfflinePin else Icons.Rounded.DownloadForOffline,
                                    contentDescription = "تحميل السورة أوفلاين",
                                    tint = if (isSurahCached) Color(0xFFB7F0C4) else Color.White
                                )
                            }
                            IconButton(onClick = {
                                interactionTick++
                                showSettingsSheet = true
                            }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "إعدادات القراءة", tint = Color.White)
                            }
                        }
                    }

                    // Offline & Expandable Books Strip inside auto-hide overlay
                    Surface(
                        color = if (palette.isDark) TadabburColors.NightSurfaceAlt else Color.Black.copy(alpha = 0.14f)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            BookSelectorStrip(
                                books = content.manifest.books.filter { uiState.isBookOffline(it) },
                                selectedBookId = uiState.settings.selectedBookId,
                                onSelectBook = {
                                    interactionTick++
                                    onSelectBook(it)
                                }
                            )
                        }
                    }

                    if (isDownloadingThis) {
                        LinearProgressIndicator(
                            progress = { audioState.downloadProgress },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = TadabburColors.GoldPrimary,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    } else if (uiState.isLoadingBook) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                            color = TadabburColors.GoldPrimary
                        )
                    }
                }
            }
        }

        // Page-Scoped Lectures Sheet
        if (showPageLecturesSheet) {
            PageRelevantLecturesSheet(
                headerLabel = "سورة ${surah.shortName} • صفحة ${ArabicNormalizer.toArabicDigits(currentVisiblePageNum)}",
                relevant = relevantLectures,
                scholars = content.scholars,
                onDismiss = { showPageLecturesSheet = false }
            )
        }

        // Surah Properties & Muayashah Sheet
        if (showSurahPropertiesSheet) {
            val report = remember(surah.number) {
                SurahPropertiesAnalyzer.analyze(surah, content.quran)
            }
            SurahPropertiesSheet(
                report = report,
                progress = uiState.surahProgress(surah.number),
                isActiveMuayashahSurah = uiState.settings.activeMuayashahSurahNumber == surah.number,
                onSetActiveMuayashah = { onSetActiveMuayashahSurah(surah.number) },
                onToggleMilestone = { mId -> onToggleSurahMilestone(surah.number, mId) },
                onSaveNotes = { issue, concern -> onSaveSurahMuayashahNotes(surah.number, issue, concern) },
                onIncrementQiyam = { onIncrementSurahQiyam(surah.number) },
                onJumpToAyah = { ayahNum -> onInspectAyah(surah.number, ayahNum) },
                onDismiss = { showSurahPropertiesSheet = false }
            )
        }

        FontZoomIndicatorPill(
            visible = isPinchingQuran || isPinchingTadabbur,
            fontSizeSp = if (isPinchingTadabbur) liveTadabburFontSp else liveFontSizeSp,
            label = if (isPinchingTadabbur) "خط التدبر" else "خط المصحف",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
        )

        // Phone / Portrait Bottom Sheet for Ayah Multi-Book Comparison
        val inspectedRef = uiState.comparedAyahRef
        if (!isWideScreen && inspectedRef != null) {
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
                                    journalTargetAyah = a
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

        // Reader Settings & Reciter Sheet
        if (showSettingsSheet) {
            ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("إعدادات المصحف والتلاوة", style = MaterialTheme.typography.titleLarge)
                    Text("ألوان ومظهر القراءة:", style = MaterialTheme.typography.labelLarge)
                    MushafThemeSwatchPicker(
                        selectedTheme = uiState.settings.readingTheme,
                        onSelectTheme = onSetTheme
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حجم خط المصحف (${ArabicNormalizer.toArabicDigits(uiState.settings.quranFontSizeSp.toInt())})",
                            style = MaterialTheme.typography.labelLarge
                        )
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
                        Text(
                            text = "حجم خط التدبر (${ArabicNormalizer.toArabicDigits(uiState.settings.tadabburFontSizeSp.toInt())})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(onClick = { onAdjustTadabburFont(-2f) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير خط التدبر")
                            }
                            FilledTonalIconButton(onClick = { onAdjustTadabburFont(2f) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير خط التدبر")
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("اختيار القارئ:", style = MaterialTheme.typography.labelLarge)
                    BuiltInReciters.all.forEach { reciter ->
                        val selected = uiState.settings.selectedReciterId == reciter.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectReciter(reciter.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(reciter.nameAr, style = MaterialTheme.typography.titleSmall)
                                    Text(reciter.styleAr, style = MaterialTheme.typography.labelSmall)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        journalTargetAyah?.let { ayah ->
            JournalEditorDialog(
                initialSurahNumber = surah.number,
                initialAyahNumber = ayah.numberInSurah,
                surahName = surah.shortName,
                books = content.manifest.books,
                defaultBookId = uiState.settings.selectedBookId,
                onDismiss = { journalTargetAyah = null },
                onSave = { title, body, action, bookId ->
                    onSaveJournal(surah.number, ayah.numberInSurah, title, body, action, bookId)
                    journalTargetAyah = null
                }
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun PassageTadabburBlockCard(
    surah: Surah,
    block: DisplayPassageBlock,
    activeBookTitle: String,
    activeBookAuthor: String,
    activeBookAccent: Color,
    palette: com.tadabbur.quran.ui.theme.ReaderPalette,
    fontSizeSp: Float,
    tadabburFontSizeSp: Float,
    stoppedSurah: Int?,
    stoppedAyah: Int?,
    playingSurah: Int?,
    playingAyah: Int?,
    onPreviewQuranFont: (Float) -> Unit,
    onCommitQuranFont: (Float) -> Unit,
    onQuranPinchActive: (Boolean) -> Unit,
    onPreviewTadabburFont: (Float) -> Unit,
    onCommitTadabburFont: (Float) -> Unit,
    onTadabburPinchActive: (Boolean) -> Unit,
    onTapAyah: (Int) -> Unit,
    onPlayPassage: () -> Unit,
    onMarkStopEnd: () -> Unit
) {
    var expanded by remember(block.startAyah, activeBookTitle) { mutableStateOf(false) }
    val rawCommentary = block.commentaryText
    val isLongCommentary = (rawCommentary?.length ?: 0) > 650

    val rangeTitle = if (block.startAyah == block.endAyah) {
        "الآية ${ArabicNormalizer.toArabicDigits(block.startAyah)}"
    } else {
        "المقطع: الآيات ${ArabicNormalizer.toArabicDigits(block.startAyah)} – ${ArabicNormalizer.toArabicDigits(block.endAyah)}"
    }
    val pageNum = block.ayahs.firstOrNull()?.page ?: surah.startPage
    val containsStop = stoppedSurah == surah.number && stoppedAyah != null && stoppedAyah in block.startAyah..block.endAyah

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(
            width = if (containsStop) 1.5.dp else 1.dp,
            color = if (containsStop) palette.gold else palette.border
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Passage Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceVariant
                    ) {
                        Text(
                            text = "$rangeTitle • ص ${ArabicNormalizer.toArabicDigits(pageNum)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.gold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (containsStop) {
                        Text("⚑ توقفك", style = MaterialTheme.typography.labelSmall, color = palette.gold)
                    }
                }
                Row {
                    IconButton(onClick = onMarkStopEnd, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (containsStop) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                            contentDescription = "حفظ موضع التوقف لنهاية المقطع",
                            tint = if (containsStop) palette.gold else palette.mutedInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onPlayPassage, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "تشغيل المقطع",
                            tint = palette.accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Clickable Uthmani Passage Text (2-finger pinch here zooms ONLY Quran font!)
            val ornamentSp = (fontSizeSp * 0.78f).sp
            val annotated = remember(block, stoppedSurah, stoppedAyah, playingSurah, playingAyah, palette, ornamentSp) {
                buildAnnotatedString {
                    block.ayahs.forEach { ayah ->
                        val isPlaying = playingSurah == surah.number && playingAyah == ayah.numberInSurah
                        val isStop = stoppedSurah == surah.number && stoppedAyah == ayah.numberInSurah
                        val bg = when {
                            isPlaying -> palette.highlightAyahBg
                            isStop -> palette.stoppedAyahBg
                            else -> Color.Transparent
                        }
                        pushStringAnnotation("AYAH", ayah.numberInSurah.toString())
                        withStyle(SpanStyle(color = if (isPlaying) palette.accent else palette.ink, background = bg)) {
                            append(ayah.textUthmani)
                        }
                        withStyle(
                            SpanStyle(
                                color = if (isStop) TadabburColors.GoldDark else palette.ayahRosette,
                                background = bg,
                                fontSize = ornamentSp
                            )
                        ) {
                            if (isStop) append("\u00A0⚑")
                            append(ArabicNormalizer.ayahEndOrnamentTight(ayah.numberInSurah))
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
                    lineBreak = LineBreak.Paragraph,
                    hyphens = Hyphens.None,
                    color = palette.ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .pinchToZoomFont(
                        currentFontSizeSp = fontSizeSp,
                        minSp = 16f,
                        maxSp = 44f,
                        onPreviewFontSize = onPreviewQuranFont,
                        onCommitFontSize = onCommitQuranFont,
                        onPinchActiveChanged = onQuranPinchActive
                    ),
                onClick = { offset ->
                    annotated.getStringAnnotations("AYAH", offset, offset)
                        .firstOrNull()?.item?.toIntOrNull()?.let { ayahNum ->
                            onTapAyah(ayahNum)
                        }
                }
            )

            // Authentic Verbatim Tadabbur Narrative Box (2-finger pinch here zooms ONLY Tadabbur font!)
            Surface(
                modifier = Modifier.pinchToZoomFont(
                    currentFontSizeSp = tadabburFontSizeSp,
                    minSp = 12f,
                    maxSp = 32f,
                    onPreviewFontSize = onPreviewTadabburFont,
                    onCommitFontSize = onCommitTadabburFont,
                    onPinchActiveChanged = onTadabburPinchActive
                ),
                shape = RoundedCornerShape(14.dp),
                color = TadabburColors.softTint(activeBookAccent, palette.isDark),
                border = BorderStroke(0.8.dp, activeBookAccent.copy(alpha = 0.24f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeBookTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = activeBookAccent
                            )
                            Text(
                                text = activeBookAuthor,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = { onTapAyah(block.startAyah) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("تدبر متكامل", style = MaterialTheme.typography.labelSmall, color = activeBookAccent)
                        }
                    }

                    if (!rawCommentary.isNullOrBlank()) {
                        val displayText = if (expanded || !isLongCommentary) {
                            rawCommentary
                        } else {
                            rawCommentary.take(650).trimEnd() + "…"
                        }
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = tadabburFontSizeSp.sp,
                                lineHeight = (tadabburFontSizeSp * 1.75f).sp
                            ),
                            color = palette.ink
                        )
                        if (isLongCommentary) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = if (expanded) "طيّ السرد ▲" else "قراءة السرد التدبري كاملاً ▼",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = activeBookAccent
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "هذا الموضع غير مشمول في النسخة المنشورة من هذا الكتاب. اختر كتاباً آخر من الشريط العلوي (مثل: تدبر وعمل، السعدي، ابن عاشور، المنير).",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                }
            }
        }
    }
}
