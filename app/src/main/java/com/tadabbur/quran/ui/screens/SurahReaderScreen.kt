package com.tadabbur.quran.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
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
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.components.ScholarLensChip
import com.tadabbur.quran.ui.components.SurahOrnamentalBanner
import com.tadabbur.quran.ui.components.ThreeLensTadabburCard
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors
import com.tadabbur.quran.ui.theme.toPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    targetAyah: Int,
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    onBack: () -> Unit,
    onNavigateSurah: (Int, Int) -> Unit,
    onOpenLecture: (String) -> Unit,
    onPlayAyah: (Int, Int) -> Unit,
    onDownloadSurahAudio: (Int) -> Unit,
    onSelectReciter: (String) -> Unit,
    onToggleBookmark: (Int, Int) -> Unit,
    onSaveJournal: (surah: Int, ayah: Int, title: String, body: String, action: String, lens: ScholarLens) -> Unit,
    onSetTheme: (ReadingTheme) -> Unit,
    onAdjustFont: (Float) -> Unit,
    onToggleContinuous: () -> Unit
) {
    val surah = content.quran.surahs.getOrNull(surahNumber - 1) ?: return
    val surahTadabbur = content.surahTadabburMap[surahNumber]
    val relatedLectures = remember(surahNumber, uiState.allLectures) {
        uiState.allLectures.filter { it.linkedSurahs.contains(surahNumber) }
    }
    val palette = uiState.settings.readingTheme.toPalette()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showSurahTadabburCard by remember(surahNumber) { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var selectedAyahForSheet by remember { mutableStateOf<Ayah?>(null) }
    var journalTargetAyah by remember { mutableStateOf<Ayah?>(null) }

    val cacheKey = "${uiState.settings.selectedReciterId}_${surah.number}"
    val isSurahCached = audioState.downloadedSurahKeys.contains(cacheKey)
    val isDownloadingThis = audioState.downloadingSurahKey == cacheKey

    // Scroll to target ayah when opening from search/bookmark/lecture
    LaunchedEffect(surahNumber, targetAyah, uiState.settings.mushafContinuousMode) {
        if (targetAyah > 1 && !uiState.settings.mushafContinuousMode) {
            val headerOffset = 2 + (if (showSurahTadabburCard) 1 else 0) + (if (relatedLectures.isNotEmpty()) 1 else 0)
            val idx = (headerOffset + targetAyah - 1).coerceAtMost(surah.ayahs.size + headerOffset)
            listState.scrollToItem(idx)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Reader Top Bar
        Surface(
            color = if (palette.isDark) TadabburColors.NightSurface else TadabburColors.EmeraldDark,
            shadowElevation = 4.dp
        ) {
            Column {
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
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = "رجوع",
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "سورة ${surah.shortName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${surah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية",
                                style = MaterialTheme.typography.labelSmall,
                                color = TadabburColors.GoldPrimary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Play from Ayah 1
                        IconButton(onClick = { onPlayAyah(surah.number, 1) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = "تشغيل السورة",
                                tint = TadabburColors.GoldPrimary
                            )
                        }
                        // Download Surah Audio Offline
                        IconButton(
                            onClick = { if (!isSurahCached && !isDownloadingThis) onDownloadSurahAudio(surah.number) }
                        ) {
                            Icon(
                                imageVector = if (isSurahCached) Icons.Rounded.OfflinePin else Icons.Rounded.DownloadForOffline,
                                contentDescription = "تحميل التلاوة أوفلاين",
                                tint = if (isSurahCached) Color(0xFF7BE0B8) else Color.White
                            )
                        }
                        // Toggle Surah 3-Lens Tadabbur Banner
                        IconButton(onClick = { showSurahTadabburCard = !showSurahTadabburCard }) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "بطاقة التدبر الثلاثية",
                                tint = if (showSurahTadabburCard) TadabburColors.GoldPrimary else Color.White.copy(alpha = 0.7f)
                            )
                        }
                        // Reader Display & Reciter Settings
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "إعدادات القراءة",
                                tint = Color.White
                            )
                        }
                    }
                }

                if (isDownloadingThis) {
                    LinearProgressIndicator(
                        progress = { audioState.downloadProgress },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = TadabburColors.GoldPrimary,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }
        }

        // Main Reader Content
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ornamental Surah Header + Bismillah
            item(key = "banner") {
                SurahOrnamentalBanner(
                    surah = surah,
                    bismillah = content.quran.bismillah
                )
            }

            // Surah 3-Lens Tadabbur Card
            if (showSurahTadabburCard && surahTadabbur != null) {
                item(key = "surah_tadabbur") {
                    ThreeLensTadabburCard(
                        surahTadabbur = surahTadabbur,
                        surahShortName = surah.shortName,
                        isDark = palette.isDark,
                        onAyahClick = { ayahNum ->
                            val target = surah.ayahs.firstOrNull { it.numberInSurah == ayahNum }
                            if (target != null) {
                                selectedAyahForSheet = target
                            }
                            if (!uiState.settings.mushafContinuousMode) {
                                scope.launch {
                                    val offset = 2 + (if (relatedLectures.isNotEmpty()) 1 else 0)
                                    listState.animateScrollToItem((offset + ayahNum - 1).coerceAtLeast(0))
                                }
                            }
                        }
                    )
                }
            }

            // Linked Scholar Lectures strip
            if (relatedLectures.isNotEmpty()) {
                item(key = "related_lectures") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "محاضرات مرتبطة بسورة ${surah.shortName}:",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(relatedLectures, key = { it.id }) { lec ->
                                val lens = ScholarLens.fromId(lec.scholarId)
                                val accent = TadabburColors.lensAccent(lens)
                                Surface(
                                    modifier = Modifier.clickable { onOpenLecture(lec.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Headphones,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = lens.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                            Text(
                                                text = lec.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.ink,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mode Hint
            item(key = "mode_hint") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اضغط على أي آية لفتح بطاقة التدبر الثلاثية أو التدوين أو التلاوة",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                    TextButton(
                        onClick = onToggleContinuous,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (uiState.settings.mushafContinuousMode) "عرض آية بآية" else "وضع المصحف المتصل",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                }
            }

            // Ayahs Rendering
            if (uiState.settings.mushafContinuousMode) {
                item(key = "continuous_mushaf") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        val annotated = remember(surah, audioState.currentAyahNumber, audioState.currentSurahNumber, palette) {
                            buildAnnotatedString {
                                surah.ayahs.forEach { ayah ->
                                    val isPlayingThis = audioState.currentSurahNumber == surah.number &&
                                        audioState.currentAyahNumber == ayah.numberInSurah
                                    withStyle(
                                        SpanStyle(
                                            color = if (isPlayingThis) palette.accent else palette.ink,
                                            background = if (isPlayingThis) palette.highlightAyahBg else Color.Transparent
                                        )
                                    ) {
                                        append(ayah.textUthmani)
                                    }
                                    withStyle(SpanStyle(color = palette.gold)) {
                                        append(ArabicNormalizer.ayahEndOrnament(ayah.numberInSurah))
                                    }
                                }
                            }
                        }
                        Text(
                            text = annotated,
                            fontFamily = QuranFontFamily,
                            fontSize = uiState.settings.quranFontSizeSp.sp,
                            lineHeight = (uiState.settings.quranFontSizeSp * 1.95f).sp,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.fillMaxWidth().padding(18.dp)
                        )
                    }
                }
            } else {
                items(surah.ayahs, key = { it.globalNumber }) { ayah ->
                    val isPlayingThis = audioState.currentSurahNumber == surah.number &&
                        audioState.currentAyahNumber == ayah.numberInSurah
                    val hasDeepTadabbur = content.ayahTadabburMap.containsKey(surah.number to ayah.numberInSurah)
                    val isBookmarked = uiState.bookmarks.any {
                        it.surahNumber == surah.number && it.ayahNumber == ayah.numberInSurah
                    }
                    val noteCount = uiState.journal.count {
                        it.surahNumber == surah.number && it.ayahNumber == ayah.numberInSurah
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAyahForSheet = ayah },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isPlayingThis) palette.highlightAyahBg else palette.surface,
                        border = BorderStroke(
                            width = if (isPlayingThis || hasDeepTadabbur) 1.4.dp else 1.dp,
                            color = when {
                                isPlayingThis -> palette.accent
                                hasDeepTadabbur -> palette.gold.copy(alpha = 0.7f)
                                else -> palette.border
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Ayah Top Meta Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.surfaceVariant)
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "﴿${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}﴾",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.gold
                                        )
                                    }
                                    if (hasDeepTadabbur) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = TadabburColors.GoldPrimary.copy(alpha = 0.18f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = palette.gold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "وقفة تدبرية ثلاثية",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.gold
                                                )
                                            }
                                        }
                                    }
                                    if (ayah.isSajda) {
                                        Text(
                                            text = "۩ سجدة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (noteCount > 0) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = "ملاحظات شخصية",
                                            tint = TadabburColors.MasariBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlayAyah(surah.number, ayah.numberInSurah) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis && audioState.isPlaying) Icons.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                                            contentDescription = "استماع للآية",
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
                                            contentDescription = "علامة مرجعية",
                                            tint = if (isBookmarked) palette.gold else palette.mutedInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Authentic Uthmani Verse Text
                            Text(
                                text = ayah.textUthmani,
                                fontFamily = QuranFontFamily,
                                fontSize = uiState.settings.quranFontSizeSp.sp,
                                lineHeight = (uiState.settings.quranFontSizeSp * 1.9f).sp,
                                color = palette.ink,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Next / Previous Surah Footer
            item(key = "surah_footer") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (surah.number > 1) {
                        OutlinedButton(onClick = { onNavigateSurah(surah.number - 1, 1) }) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("السورة السابقة")
                        }
                    } else Spacer(Modifier.width(1.dp))

                    if (surah.number < 114) {
                        Button(onClick = { onNavigateSurah(surah.number + 1, 1) }) {
                            Text("السورة التالية")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    // Ayah Three-Lens Tadabbur & Actions Bottom Sheet
    selectedAyahForSheet?.let { ayah ->
        val deepTadabbur = content.ayahTadabburMap[surah.number to ayah.numberInSurah]
        val ayahNotes = uiState.journal.filter {
            it.surahNumber == surah.number && it.ayahNumber == ayah.numberInSurah
        }
        val isBookmarked = uiState.bookmarks.any {
            it.surahNumber == surah.number && it.ayahNumber == ayah.numberInSurah
        }
        var activeLens by remember(ayah.globalNumber) { mutableStateOf(ScholarLens.AHMED) }

        ModalBottomSheet(
            onDismissRequest = { selectedAyahForSheet = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "تدبّر سورة ${surah.shortName} • الآية ${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "${ayah.textUthmani} ﴿${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}﴾",
                        fontFamily = QuranFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    )
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onPlayAyah(surah.number, ayah.numberInSurah) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استماع", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = {
                            selectedAyahForSheet = null
                            journalTargetAyah = ayah
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تدوين", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { onToggleBookmark(surah.number, ayah.numberInSurah) }) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "علامة",
                            tint = TadabburColors.GoldDark
                        )
                    }
                    IconButton(onClick = {
                        val shareText = buildString {
                            appendLine("${ayah.textUthmani} ﴿${surah.shortName}: ${ayah.numberInSurah}﴾")
                            if (deepTadabbur != null) {
                                appendLine()
                                appendLine("✦ ${deepTadabbur.title}")
                                appendLine(deepTadabbur.noteForLens(activeLens))
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة الآية والتدبر"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "مشاركة")
                    }
                }

                // 3-Lens Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScholarLens.entries.forEach { lens ->
                        ScholarLensChip(
                            lens = lens,
                            selected = activeLens == lens,
                            onClick = { activeLens = lens },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val accent = TadabburColors.lensAccent(activeLens)
                val softBg = TadabburColors.lensSoftBg(activeLens, palette.isDark)
                val scholarProfile = content.scholars.firstOrNull { it.id == activeLens.id }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = softBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (deepTadabbur != null) {
                            Text(
                                text = "✦ ${deepTadabbur.title} (${deepTadabbur.keyTerm})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text(
                                text = deepTadabbur.noteForLens(activeLens),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            HorizontalDivider(color = accent.copy(alpha = 0.2f))
                            Text(
                                text = "خطوة عملية مقترحة: ${deepTadabbur.actionStep}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = accent
                            )
                        } else {
                            Text(
                                text = "منهج ${activeLens.displayName} في سورة ${surah.shortName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            if (surahTadabbur != null) {
                                Text(
                                    text = surahTadabbur.textForLens(activeLens),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (scholarProfile != null) {
                                HorizontalDivider(color = accent.copy(alpha = 0.2f))
                                Text(
                                    text = "أسئلة التدبر لهذه الآية وفق هذا المنهج:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                                scholarProfile.guidingQuestions.take(3).forEach { q ->
                                    Text(
                                        text = "• $q",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                // Existing User Journal Reflections on this Ayah
                if (ayahNotes.isNotEmpty()) {
                    Text(
                        text = "وقفاتك المسجلة على هذه الآية:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ayahNotes.forEach { note ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall)
                                Text(note.content, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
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

                // Theme selector
                Text("مظهر القراءة:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = uiState.settings.readingTheme == theme,
                            onClick = { onSetTheme(theme) },
                            label = { Text(theme.labelAr) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Font Size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حجم الخط العثماني (${ArabicNormalizer.toArabicDigits(uiState.settings.quranFontSizeSp.toInt())})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = { onAdjustFont(-2f) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "تصغير")
                        }
                        FilledTonalIconButton(onClick = { onAdjustFont(2f) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "تكبير")
                        }
                    }
                }

                HorizontalDivider()

                // Reciter selector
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

    // Personal Journal Editor Dialog
    journalTargetAyah?.let { ayah ->
        JournalEditorDialog(
            initialSurahNumber = surah.number,
            initialAyahNumber = ayah.numberInSurah,
            surahName = surah.shortName,
            onDismiss = { journalTargetAyah = null },
            onSave = { title, body, action, lens ->
                onSaveJournal(surah.number, ayah.numberInSurah, title, body, action, lens)
                journalTargetAyah = null
            }
        )
    }
}
