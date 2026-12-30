package com.tadabbur.quran.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val scholarById = remember(content.scholars) { content.scholars.associateBy { it.id } }
    val norm = remember(search) { ArabicNormalizer.normalizeForSearch(search) }
    val filtered = remember(uiState.allLectures, uiState.selectedScholarFilter, norm) {
        uiState.allLectures.filter { lec ->
            val matchScholar = uiState.selectedScholarFilter == null || lec.scholarId == uiState.selectedScholarFilter
            val matchSearch = if (norm.isBlank()) true else {
                ArabicNormalizer.normalizeForSearch(lec.title).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.seriesTitle).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.topic).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(lec.summary).contains(norm)
            }
            matchScholar && matchSearch
        }
    }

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
                    text = "دليل سلاسل ٨ علماء + إرفاق وتشغيل ملفاتك الصوتية أوفلاين",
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
            placeholder = { Text("ابحث في السلاسل والمحاضرات والموضوعات...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.selectedScholarFilter == null,
                    onClick = { onSelectScholarFilter(null) },
                    label = { Text("الكل (${ArabicNormalizer.toArabicDigits(uiState.allLectures.size)})") }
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
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${scholar?.shortName ?: "محاضرة"} • ${lec.seriesTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                            val surahNames = lec.linkedSurahs.take(3).mapNotNull { n ->
                                content.quran.surahs.getOrNull(n - 1)?.shortName
                            }.joinToString("، ")
                            Text(
                                text = if (surahNames.isNotBlank()) "السور: $surahNames" else lec.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = lec.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                    color = accent.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${scholar?.shortName ?: "محاضرة"} • ${lecture.seriesTitle}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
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
            Text(lecture.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Offline Local Audio Controls
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TadabburColors.softTint(accent, isDark),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تشغيل صوتي محلي أوفلاين / رابط السلسلة",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (lecture.localAudioPath != null) {
                            Button(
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
                            FilledTonalButton(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إرفاق صوت MP3 أوفلاين")
                            }
                        }

                        if (lecture.searchQueryUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lecture.searchQueryUrl)))
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("يوتيوب")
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
                    text = "السور والآيات المرتبطة (اضغط للانتقال للمصحف):",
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
