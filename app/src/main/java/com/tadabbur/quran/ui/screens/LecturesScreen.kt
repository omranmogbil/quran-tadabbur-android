package com.tadabbur.quran.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.AddLectureDialog
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class LectureMediaFilter(val labelAr: String) {
    ALL("الكل"),
    PLAYLISTS("قوائم تشغيل (سلاسل)"),
    VIDEOS("محاضرات مفردة")
}

private fun openYouTubeDirect(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@Composable
fun LecturesScreen(
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    onSelectScholarFilter: (String?) -> Unit,
    onOpenLecture: (String) -> Unit,
    onAddCustomLecture: (
        title: String,
        scholarId: String,
        series: String,
        topic: String,
        surahNumber: Int?,
        summary: String,
        url: String,
        audioUri: Uri?
    ) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var mediaFilter by remember { mutableStateOf(LectureMediaFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val scholarById = remember(content.scholars) { content.scholars.associateBy { it.id } }
    val norm = remember(search) { ArabicNormalizer.normalizeForSearch(search) }
    val filtered = remember(uiState.allLectures, uiState.selectedScholarFilter, mediaFilter, norm) {
        uiState.allLectures.filter { lec ->
            val matchScholar = uiState.selectedScholarFilter == null || lec.scholarId == uiState.selectedScholarFilter
            val matchMedia = when (mediaFilter) {
                LectureMediaFilter.ALL -> true
                LectureMediaFilter.PLAYLISTS -> lec.isPlaylist
                LectureMediaFilter.VIDEOS -> !lec.isPlaylist
            }
            val matchSearch = if (norm.isBlank()) true else {
                val scholarName = scholarById[lec.scholarId]?.name.orEmpty()
                val surahNames = lec.linkedSurahs.mapNotNull { n -> content.quran.surahs.getOrNull(n - 1)?.shortName }.joinToString(" ")
                ArabicNormalizer.normalizeForSearch(lec.title).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.seriesTitle).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.topic).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.summary).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(scholarName).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(surahNames).contains(norm)
            }
            matchScholar && matchMedia && matchSearch
        }
    }

    val totalPlaylists = remember(uiState.allLectures) { uiState.allLectures.count { it.isPlaylist } }
    val totalVideos = remember(uiState.allLectures) { uiState.allLectures.count { !it.isPlaylist } }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مكتبة المحاضرات والسلاسل", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${ArabicNormalizer.toArabicDigits(uiState.allLectures.size)} سلسلة ومحاضرة لـ ${ArabicNormalizer.toArabicDigits(content.scholars.size)} عالماً • تشغيل مباشر في يوتيوب",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = { showAddDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("إضافة")
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث باسم الشيخ أو السورة أو السلسلة (مثل: البقرة، الفاتحة، جزء عم)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotBlank()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        // Filter by Media Type: All / Playlists / Single Videos
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LectureMediaFilter.entries) { filter ->
                val count = when (filter) {
                    LectureMediaFilter.ALL -> uiState.allLectures.size
                    LectureMediaFilter.PLAYLISTS -> totalPlaylists
                    LectureMediaFilter.VIDEOS -> totalVideos
                }
                FilterChip(
                    selected = mediaFilter == filter,
                    onClick = { mediaFilter = filter },
                    leadingIcon = {
                        val icon = when (filter) {
                            LectureMediaFilter.ALL -> Icons.Rounded.LibraryBooks
                            LectureMediaFilter.PLAYLISTS -> Icons.AutoMirrored.Rounded.PlaylistPlay
                            LectureMediaFilter.VIDEOS -> Icons.Rounded.PlayCircle
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("${filter.labelAr} (${ArabicNormalizer.toArabicDigits(count)})", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Filter by Scholar (18 scholars)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.selectedScholarFilter == null,
                    onClick = { onSelectScholarFilter(null) },
                    label = { Text("كل العلماء (${ArabicNormalizer.toArabicDigits(content.scholars.size)})") }
                )
            }
            items(content.scholars, key = { it.id }) { sc ->
                val count = uiState.allLectures.count { it.scholarId == sc.id }
                FilterChip(
                    selected = uiState.selectedScholarFilter == sc.id,
                    onClick = { onSelectScholarFilter(sc.id) },
                    label = { Text("${sc.shortName} (${ArabicNormalizer.toArabicDigits(count)})") }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "لا توجد محاضرات مطابقة للبحث الحالي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { lec ->
                    val scholar = scholarById[lec.scholarId]
                    val accent = scholar?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary
                    val isDone = uiState.settings.completedLectureIds.contains(lec.id)
                    val isPlaying = audioState.currentLectureId == lec.id && audioState.isPlaying

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLecture(lec.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (isPlaying) 1.5.dp else 1.dp,
                            color = if (isPlaying) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = "${scholar?.shortName ?: "محاضرة"} • ${lec.seriesTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (lec.isPlaylist) Color(0xFFB71C1C).copy(alpha = 0.12f)
                                        else TadabburColors.EmeraldPrimary.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (lec.isPlaylist) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Rounded.PlayCircle,
                                                contentDescription = null,
                                                tint = if (lec.isPlaylist) Color(0xFFB71C1C) else TadabburColors.EmeraldPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (lec.isPlaylist) "قائمة تشغيل" else "فيديو",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (lec.isPlaylist) Color(0xFFB71C1C) else TadabburColors.EmeraldPrimary
                                            )
                                        }
                                    }
                                    if (lec.localAudioPath != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.OfflinePin,
                                            contentDescription = "صوت محلي جاهز أوفلاين",
                                            tint = TadabburColors.AhmedGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "مكتملة",
                                            tint = TadabburColors.GoldDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Text(lec.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = lec.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val surahNames = lec.linkedSurahs.take(3).mapNotNull { n ->
                                        content.quran.surahs.getOrNull(n - 1)?.shortName
                                    }.joinToString("، ")
                                    Text(
                                        text = if (surahNames.isNotBlank()) "السور: $surahNames" else lec.topic,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (lec.channelName.isNotBlank()) {
                                        Text(
                                            text = "القناة: ${lec.channelName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (lec.searchQueryUrl.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = { openYouTubeDirect(context, lec.searchQueryUrl) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFFB71C1C).copy(alpha = 0.12f),
                                            contentColor = Color(0xFFB71C1C)
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (lec.isPlaylist) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (lec.isPlaylist) "فتح القائمة" else "تشغيل يوتيوب",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLectureDialog(
            surahs = content.quran.surahs,
            scholars = content.scholars,
            onDismiss = { showAddDialog = false },
            onAdd = { title, scholarId, series, topic, surahNum, summary, url, audioUri ->
                onAddCustomLecture(title, scholarId, series, topic, surahNum, summary, url, audioUri)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LectureDetailSheet(
    lecture: Lecture,
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    onDismiss: () -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onPlayLocalAudio: (Lecture) -> Unit,
    onAttachAudio: (String, Uri) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteCustomLecture: (String) -> Unit
) {
    val context = LocalContext.current
    val scholar = content.scholars.firstOrNull { it.id == lecture.scholarId }
    val accent = scholar?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary
    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT
    val isDone = uiState.settings.completedLectureIds.contains(lecture.id)
    val isPlayingThis = audioState.currentLectureId == lecture.id && audioState.isPlaying

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachAudio(lecture.id, uri)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.15f),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "${scholar?.shortName ?: "محاضرة"} • ${lecture.seriesTitle}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(onClick = { onToggleCompleted(lecture.id) }) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                            contentDescription = "تحديد كمكتملة",
                            tint = if (isDone) TadabburColors.GoldDark else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (lecture.isUserAdded) {
                        IconButton(onClick = { onDeleteCustomLecture(lecture.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                        }
                    }
                }
            }

            Text(lecture.title, style = MaterialTheme.typography.headlineSmall)

            if (lecture.channelName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (lecture.isPlaylist) Color(0xFFB71C1C).copy(alpha = 0.12f)
                        else TadabburColors.EmeraldPrimary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (lecture.isPlaylist) "قائمة تشغيل كاملة على يوتيوب" else "محاضرة فيديو مباشرة على يوتيوب",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (lecture.isPlaylist) Color(0xFFB71C1C) else TadabburColors.EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "القناة: ${lecture.channelName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(lecture.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Direct YouTube Playback + Offline Local Audio Controls
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TadabburColors.softTint(accent, isDark),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (lecture.searchQueryUrl.isNotBlank()) {
                        Button(
                            onClick = { openYouTubeDirect(context, lecture.searchQueryUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC62828),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (lecture.isPlaylist) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (lecture.isPlaylist) "فتح قائمة التشغيل في يوتيوب" else "تشغيل المحاضرة في يوتيوب",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (lecture.localAudioPath != null) {
                            FilledTonalButton(
                                onClick = { onPlayLocalAudio(lecture) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPlayingThis) "قيد التشغيل أوفلاين" else "تشغيل الصوت المحلي")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إرفاق صوت MP3 للاستماع أوفلاين")
                            }
                        }
                    }
                    if (lecture.localAudioPath != null) {
                        TextButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("تغيير الملف الصوتي المحلي", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Linked Surahs & Ayahs
            if (lecture.linkedAyahs.isNotEmpty() || lecture.linkedSurahs.isNotEmpty()) {
                Text(
                    text = "السور المرتبطة (اضغط للانتقال للمصحف):",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lecture.linkedSurahs) { sn ->
                        val sName = content.quran.surahs.getOrNull(sn - 1)?.shortName ?: "سورة $sn"
                        AssistChip(
                            onClick = { onOpenSurah(sn, 1) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("سورة $sName") }
                        )
                    }
                }
            }

            if (lecture.keyTakeaways.isNotEmpty()) {
                Text("ملاحظات منهجية وتوصية المدارسة:", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                lecture.keyTakeaways.forEach { item ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(16.dp).padding(top = 3.dp))
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
