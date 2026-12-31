package com.tadabbur.quran

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tadabbur.quran.model.ReaderMode
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.ui.MainTab
import com.tadabbur.quran.ui.MainViewModel
import com.tadabbur.quran.ui.ReaderDestination
import com.tadabbur.quran.ui.components.MiniAudioPlayerBar
import com.tadabbur.quran.ui.components.SourcesVerificationSheet
import com.tadabbur.quran.ui.screens.HomeScreen
import com.tadabbur.quran.ui.screens.JournalScreen
import com.tadabbur.quran.ui.screens.LectureDetailSheet
import com.tadabbur.quran.ui.screens.LecturesScreen
import com.tadabbur.quran.ui.screens.MushafPageScreen
import com.tadabbur.quran.ui.screens.MushafScreen
import com.tadabbur.quran.ui.screens.SurahReaderScreen
import com.tadabbur.quran.ui.screens.TadabburHubScreen
import com.tadabbur.quran.ui.theme.QuranTadabburTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                QuranTadabburApp()
            }
        }
    }
}

@Composable
fun QuranTadabburApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Guarantee settings (last page, last ayah, font sizes, theme) are flushed to disk on background/exit
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushSettingsNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT

    QuranTadabburTheme(darkTheme = isDark) {
        val readerDest = uiState.readerDest
        if (readerDest != null) {
            BackHandler {
                viewModel.clearAyahComparison()
                viewModel.closeReader()
            }
        }

        val configuration = LocalConfiguration.current
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
                configuration.screenWidthDp > configuration.screenHeightDp
            val useNavigationRail = isLandscape && maxWidth >= 600.dp && readerDest == null
            val isImmersiveReader = readerDest != null

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (isImmersiveReader) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
                bottomBar = {
                    Column {
                        MiniAudioPlayerBar(
                            audioState = audioState,
                            onTogglePlay = { viewModel.audioManager.togglePlayPause() },
                            onNext = { viewModel.audioManager.nextAyah() },
                            onPrev = { viewModel.audioManager.previousAyah() },
                            onSeekRelative = { viewModel.audioManager.seekRelative(it) },
                            onCycleSpeed = { viewModel.audioManager.cyclePlaybackSpeed() },
                            onStop = { viewModel.audioManager.stop() }
                        )

                        if (readerDest == null && !useNavigationRail) {
                            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = uiState.activeTab == tab,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { TabIcon(tab) },
                                        label = {
                                            Text(
                                                text = tab.titleAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Adaptive RTL NavigationRail on Tablets & Unfolded Foldables
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.height(12.dp))
                            MainTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = uiState.activeTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab) },
                                    label = {
                                        Text(
                                            text = tab.titleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        VerticalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val content = uiState.content
                        when {
                            uiState.isLoading -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(
                                            text = "جاري تحميل المصحف ومكتبة التدبر الموثّقة...",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }

                            uiState.loadError != null || content == null -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = uiState.loadError ?: "تعذّر تحميل البيانات.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }

                            readerDest is ReaderDestination.PageView -> {
                                MushafPageScreen(
                                    initialPage = readerDest.pageNumber,
                                    highlightSurah = readerDest.highlightSurah,
                                    highlightAyah = readerDest.highlightAyah,
                                    uiState = uiState,
                                    audioState = audioState,
                                    content = content,
                                    onBack = {
                                        viewModel.clearAyahComparison()
                                        viewModel.closeReader()
                                    },
                                    onPageChanged = { viewModel.updateCurrentPageOnly(it) },
                                    onSwitchToPassageMode = { viewModel.setReaderMode(ReaderMode.PASSAGE_TADABBUR) },
                                    onSetTabletPageMode = { viewModel.setTabletPageMode(it) },
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onLoadBookOnDemand = { bid, s, a -> viewModel.loadBookPassageOnDemand(bid, s, a) },
                                    onDownloadBookOffline = { viewModel.downloadBookOffline(it) },
                                    onSetActiveMuayashahSurah = { viewModel.setActiveMuayashahSurah(it) },
                                    onToggleSurahMilestone = { s, mId -> viewModel.toggleSurahMilestone(s, mId) },
                                    onSaveSurahMuayashahNotes = { s, issue, concern -> viewModel.updateSurahMuayashahNotes(s, issue, concern) },
                                    onIncrementSurahQiyam = { viewModel.incrementSurahQiyamCount(it) },
                                    onInspectAyah = { s, a -> viewModel.loadAyahComparison(s, a) },
                                    onClearInspectAyah = { viewModel.clearAyahComparison() },
                                    onMarkStoppedAyah = { s, a -> viewModel.markStoppedAyah(s, a) },
                                    onPlayAyah = { s, a -> viewModel.playSurahFromAyah(s, a) },
                                    onToggleBookmark = { s, a -> viewModel.toggleBookmark(s, a) },
                                    onSaveJournal = { s, a, title, body, action, bookId ->
                                        viewModel.saveJournalEntry(null, s, a, bookId, title, body, action)
                                    },
                                    onSetTheme = { viewModel.setReadingTheme(it) },
                                    onSetShowPageFrame = { viewModel.setShowMushafPageFrame(it) },
                                    onSetAutoFitMushafPage = { viewModel.setAutoFitMushafPage(it) },
                                    onAdjustFont = { viewModel.adjustFontSize(it) },
                                    onSetFontSize = { viewModel.setFontSize(it) },
                                    onAdjustTadabburFont = { viewModel.adjustTadabburFontSize(it) },
                                    onSetTadabburFontSize = { viewModel.setTadabburFontSize(it) }
                                )
                            }

                            readerDest is ReaderDestination.SurahView -> {
                                val passageBlocks = remember(
                                    readerDest.surahNumber,
                                    uiState.activeBookData,
                                    uiState.activeSurahPassagesOverride
                                ) {
                                    viewModel.buildPassagesForSurah(readerDest.surahNumber)
                                }
                                SurahReaderScreen(
                                    surahNumber = readerDest.surahNumber,
                                    targetAyah = readerDest.targetAyah,
                                    uiState = uiState,
                                    audioState = audioState,
                                    content = content,
                                    passageBlocks = passageBlocks,
                                    onBack = {
                                        viewModel.clearAyahComparison()
                                        viewModel.closeReader()
                                    },
                                    onNavigateSurah = { s, a ->
                                        viewModel.clearAyahComparison()
                                        viewModel.openSurah(s, a)
                                    },
                                    onOpenMushafPage = { p, s, a ->
                                        viewModel.clearAyahComparison()
                                        viewModel.openMushafPage(p, s, a)
                                    },
                                    onSetReaderMode = { viewModel.setReaderMode(it) },
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onEnsureActiveBookForSurah = { viewModel.ensureActiveBookForSurah(it) },
                                    onLoadBookOnDemand = { bid, s, a -> viewModel.loadBookPassageOnDemand(bid, s, a) },
                                    onDownloadBookOffline = { viewModel.downloadBookOffline(it) },
                                    onSetActiveMuayashahSurah = { viewModel.setActiveMuayashahSurah(it) },
                                    onToggleSurahMilestone = { s, mId -> viewModel.toggleSurahMilestone(s, mId) },
                                    onSaveSurahMuayashahNotes = { s, issue, concern -> viewModel.updateSurahMuayashahNotes(s, issue, concern) },
                                    onIncrementSurahQiyam = { viewModel.incrementSurahQiyamCount(it) },
                                    onInspectAyah = { s, a -> viewModel.loadAyahComparison(s, a) },
                                    onClearInspectAyah = { viewModel.clearAyahComparison() },
                                    onMarkStoppedAyah = { s, a -> viewModel.markStoppedAyah(s, a) },
                                    onOpenLecture = { viewModel.openLecture(it) },
                                    onPlayAyah = { s, a -> viewModel.playSurahFromAyah(s, a) },
                                    onDownloadSurahAudio = { viewModel.downloadSurahAudio(it) },
                                    onSelectReciter = { viewModel.selectReciter(it) },
                                    onToggleBookmark = { s, a -> viewModel.toggleBookmark(s, a) },
                                    onSaveJournal = { s, a, title, body, action, bookId ->
                                        viewModel.saveJournalEntry(null, s, a, bookId, title, body, action)
                                    },
                                    onSetTheme = { viewModel.setReadingTheme(it) },
                                    onAdjustFont = { viewModel.adjustFontSize(it) },
                                    onSetFontSize = { viewModel.setFontSize(it) },
                                    onAdjustTadabburFont = { viewModel.adjustTadabburFontSize(it) },
                                    onSetTadabburFontSize = { viewModel.setTadabburFontSize(it) },
                                    onVisibleAyahChanged = { s, a -> viewModel.updateVisibleAyah(s, a) }
                                )
                            }

                            else -> {
                                when (uiState.activeTab) {
                                    MainTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        content = content,
                                        dailyPair = viewModel.dailyAyahPair(),
                                        onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                        onOpenMushafPage = { p, s, a -> viewModel.openMushafPage(p, s, a) },
                                        onResumeStopped = { preferPage -> viewModel.resumeStoppedAyah(preferPage) },
                                        onSelectBookAndOpen = { bookId ->
                                            viewModel.selectBook(bookId)
                                            viewModel.resumeStoppedAyah(false)
                                        },
                                        onSelectTab = { viewModel.selectTab(it) },
                                        onOpenScholarLectures = { viewModel.openLecturesForScholar(it) },
                                        onOpenSourcesVerification = { viewModel.setShowSourcesVerification(true) },
                                        onCycleTheme = {
                                            val all = ReadingTheme.entries
                                            val nextIdx = (all.indexOf(uiState.settings.readingTheme) + 1) % all.size
                                            viewModel.setReadingTheme(all[nextIdx])
                                        }
                                    )

                                    MainTab.MUSHAF -> MushafScreen(
                                        uiState = uiState,
                                        audioState = audioState,
                                        content = content,
                                        onSearchChange = { viewModel.updateSearchQuery(it) },
                                        onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                        onOpenMushafPage = { p, s, a -> viewModel.openMushafPage(p, s, a) }
                                    )

                                    MainTab.TADABBUR -> TadabburHubScreen(
                                        uiState = uiState,
                                        content = content,
                                        onSelectBook = { viewModel.selectBook(it) },
                                        onDownloadBookOffline = { viewModel.downloadBookOffline(it) },
                                        onOpenMushafPage = { p, s, a -> viewModel.openMushafPage(p, s, a) },
                                        onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                        onSetActiveMuayashahSurah = { viewModel.setActiveMuayashahSurah(it) },
                                        onToggleSurahMilestone = { s, mId -> viewModel.toggleSurahMilestone(s, mId) },
                                        onSaveSurahMuayashahNotes = { s, issue, concern -> viewModel.updateSurahMuayashahNotes(s, issue, concern) },
                                        onIncrementSurahQiyam = { viewModel.incrementSurahQiyamCount(it) },
                                        onOpenSourcesVerification = { viewModel.setShowSourcesVerification(true) },
                                        onOpenScholarLectures = { viewModel.openLecturesForScholar(it) }
                                    )

                                    MainTab.LECTURES -> LecturesScreen(
                                        uiState = uiState,
                                        audioState = audioState,
                                        content = content,
                                        onSelectScholarFilter = { viewModel.setScholarFilter(it) },
                                        onOpenLecture = { viewModel.openLecture(it) },
                                        onAddCustomLecture = { title, scholarId, series, topic, surahNum, summary, url, uri ->
                                            viewModel.addCustomLecture(title, scholarId, series, topic, surahNum, summary, url, uri)
                                        }
                                    )

                                    MainTab.JOURNAL -> JournalScreen(
                                        uiState = uiState,
                                        content = content,
                                        onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                        onOpenMushafPage = { p, s, a -> viewModel.openMushafPage(p, s, a) },
                                        onSaveJournal = { id, s, a, title, body, action, bookId ->
                                            viewModel.saveJournalEntry(id, s, a, bookId, title, body, action)
                                        },
                                        onDeleteJournal = { viewModel.deleteJournalEntry(it) },
                                        onRemoveBookmark = { s, a -> viewModel.toggleBookmark(s, a) },
                                        onBuildExportText = { viewModel.buildJournalExportText() }
                                    )
                                }
                            }
                        }

                        // Lecture Detail Modal Sheet
                        val selectedLec = uiState.selectedLectureId?.let { id ->
                            uiState.allLectures.firstOrNull { it.id == id }
                        }
                        if (selectedLec != null && content != null) {
                            LectureDetailSheet(
                                lecture = selectedLec,
                                uiState = uiState,
                                audioState = audioState,
                                content = content,
                                onDismiss = { viewModel.openLecture(null) },
                                onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                onPlayLocalAudio = { viewModel.playLectureAudio(it) },
                                onAttachAudio = { id, uri -> viewModel.attachLocalAudioToLecture(id, uri) },
                                onToggleCompleted = { viewModel.toggleLectureCompleted(it) },
                                onDeleteCustomLecture = { viewModel.deleteCustomLecture(it) }
                            )
                        }

                        // Sources & SHA-256 Verification Sheet
                        if (uiState.showSourcesVerificationSheet && content != null) {
                            SourcesVerificationSheet(
                                manifest = content.manifest,
                                verifiedChecksums = uiState.verifiedChecksums,
                                isVerifying = uiState.isVerifyingChecksums,
                                onRunVerification = { viewModel.verifyAllAssetsChecksums() },
                                onDismiss = { viewModel.setShowSourcesVerification(false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: MainTab) {
    Icon(
        imageVector = when (tab) {
            MainTab.HOME -> Icons.Rounded.Home
            MainTab.MUSHAF -> Icons.AutoMirrored.Rounded.MenuBook
            MainTab.TADABBUR -> Icons.Rounded.Verified
            MainTab.LECTURES -> Icons.Rounded.Headphones
            MainTab.JOURNAL -> Icons.Rounded.EditNote
        },
        contentDescription = tab.titleAr
    )
}
