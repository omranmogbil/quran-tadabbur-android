package com.tadabbur.quran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.ui.MainTab
import com.tadabbur.quran.ui.MainViewModel
import com.tadabbur.quran.ui.components.MiniAudioPlayerBar
import com.tadabbur.quran.ui.screens.HomeScreen
import com.tadabbur.quran.ui.screens.JournalScreen
import com.tadabbur.quran.ui.screens.LectureDetailSheet
import com.tadabbur.quran.ui.screens.LecturesScreen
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

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT

    QuranTadabburTheme(darkTheme = isDark) {
        val readerRoute = uiState.readerRoute
        if (readerRoute != null) {
            BackHandler { viewModel.closeReader() }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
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

                    if (readerRoute == null) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = uiState.activeTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = when (tab) {
                                                MainTab.HOME -> Icons.Rounded.Home
                                                MainTab.MUSHAF -> Icons.Rounded.MenuBook
                                                MainTab.TADABBUR -> Icons.Rounded.AutoAwesome
                                                MainTab.LECTURES -> Icons.Rounded.Headphones
                                                MainTab.JOURNAL -> Icons.Rounded.EditNote
                                            },
                                            contentDescription = tab.titleAr
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.titleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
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
                                    text = "جاري تحميل المصحف الشريف ومنهج التدبر...",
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

                    readerRoute != null -> {
                        SurahReaderScreen(
                            surahNumber = readerRoute.surahNumber,
                            targetAyah = readerRoute.targetAyah,
                            uiState = uiState,
                            audioState = audioState,
                            content = content,
                            onBack = { viewModel.closeReader() },
                            onNavigateSurah = { s, a -> viewModel.openSurah(s, a) },
                            onOpenLecture = { lecId -> viewModel.openLecture(lecId) },
                            onPlayAyah = { s, a -> viewModel.playSurahFromAyah(s, a) },
                            onDownloadSurahAudio = { s -> viewModel.downloadSurahAudio(s) },
                            onSelectReciter = { id -> viewModel.selectReciter(id) },
                            onToggleBookmark = { s, a -> viewModel.toggleBookmark(s, a) },
                            onSaveJournal = { s, a, title, body, action, lens ->
                                viewModel.saveJournalEntry(null, s, a, lens, title, body, action)
                            },
                            onSetTheme = { viewModel.setReadingTheme(it) },
                            onAdjustFont = { viewModel.adjustFontSize(it) },
                            onToggleContinuous = { viewModel.toggleContinuousMode() }
                        )
                    }

                    else -> {
                        when (uiState.activeTab) {
                            MainTab.HOME -> HomeScreen(
                                uiState = uiState,
                                content = content,
                                dailyAyah = viewModel.dailyAyahTadabbur(),
                                onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
                                onSelectTab = { viewModel.selectTab(it) },
                                onOpenScholarLectures = { viewModel.openLecturesForScholar(it) },
                                onOpenLecture = { viewModel.openLecture(it) },
                                onCycleTheme = {
                                    val next = when (uiState.settings.readingTheme) {
                                        ReadingTheme.PARCHMENT -> ReadingTheme.SEPIA
                                        ReadingTheme.SEPIA -> ReadingTheme.NIGHT
                                        ReadingTheme.NIGHT -> ReadingTheme.PARCHMENT
                                    }
                                    viewModel.setReadingTheme(next)
                                }
                            )

                            MainTab.MUSHAF -> MushafScreen(
                                uiState = uiState,
                                audioState = audioState,
                                content = content,
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onOpenSurah = { s, a -> viewModel.openSurah(s, a) }
                            )

                            MainTab.TADABBUR -> TadabburHubScreen(
                                uiState = uiState,
                                content = content,
                                onOpenSurah = { s, a -> viewModel.openSurah(s, a) },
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
                                onSaveJournal = { id, s, a, title, body, action, lens ->
                                    viewModel.saveJournalEntry(id, s, a, lens, title, body, action)
                                },
                                onDeleteJournal = { viewModel.deleteJournalEntry(it) },
                                onRemoveBookmark = { s, a -> viewModel.toggleBookmark(s, a) },
                                onBuildExportText = { viewModel.buildJournalExportText() }
                            )
                        }
                    }
                }

                // Lecture Detail Modal Sheet (accessible from Home, Reader, or Lectures tab)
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
            }
        }
    }
}
