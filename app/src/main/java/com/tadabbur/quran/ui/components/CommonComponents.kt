package com.tadabbur.quran.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.audio.AudioMode
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.SurahTadabbur
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

@Composable
fun ScholarLensChip(
    lens: ScholarLens,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = TadabburColors.lensAccent(lens)
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = lens.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lens.shortTitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White.copy(alpha = 0.88f) else accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ThreeLensTadabburCard(
    surahTadabbur: SurahTadabbur,
    surahShortName: String,
    isDark: Boolean,
    initialLens: ScholarLens = ScholarLens.AHMED,
    onAyahClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedLens by remember(surahTadabbur.surahNumber) { mutableStateOf(initialLens) }
    val activeAccent = TadabburColors.lensAccent(selectedLens)
    val activeSoft = TadabburColors.lensSoftBg(selectedLens, isDark)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Central theme
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = TadabburColors.GoldDark,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "محور سورة $surahShortName ومقصدها",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = surahTadabbur.centralTheme,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Opening-Closing Link
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = TadabburColors.GoldDark,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = "الترابط البنيوي: ${surahTadabbur.openingClosingLink}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3 Scholar Lenses Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScholarLens.entries.forEach { lens ->
                    ScholarLensChip(
                        lens = lens,
                        selected = selectedLens == lens,
                        onClick = { selectedLens = lens },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Active Lens Content Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = activeSoft,
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${selectedLens.displayName} — ${selectedLens.shortTitle}",
                        style = MaterialTheme.typography.labelLarge,
                        color = activeAccent
                    )
                    Text(
                        text = surahTadabbur.textForLens(selectedLens),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Key Concepts
            if (surahTadabbur.keyConcepts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    surahTadabbur.keyConcepts.take(3).forEach { concept ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "# $concept",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Pivotal Ayahs quick jump
            if (surahTadabbur.pivotalAyahs.isNotEmpty() && onAyahClick != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "آيات محورية:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    surahTadabbur.pivotalAyahs.forEach { ayahNum ->
                        AssistChip(
                            onClick = { onAyahClick(ayahNum) },
                            label = {
                                Text(
                                    text = "آية ${ArabicNormalizer.toArabicDigits(ayahNum)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            // Reflection Question
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "سؤال التدبر والتأمل الشخصي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = surahTadabbur.reflectionQuestion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SurahOrnamentalBanner(
    surah: Surah,
    bismillah: String,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.horizontalGradient(
        colors = listOf(
            TadabburColors.EmeraldDark,
            TadabburColors.EmeraldPrimary,
            TadabburColors.EmeraldDark
        )
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(gradient)
                .border(1.5.dp, TadabburColors.GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(vertical = 16.dp, horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = surah.name,
                    fontFamily = EditorialFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Color(0xFFFAF3E0),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${surah.revelationArabic}  •  ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية  •  الجزء ${ArabicNormalizer.toArabicDigits(surah.startJuz)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TadabburColors.GoldPrimary
                )
            }
        }

        if (surah.number != 1 && surah.number != 9) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = bismillah,
                fontFamily = com.tadabbur.quran.ui.theme.QuranFontFamily,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    audioState: AudioUiState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekRelative: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (audioState.mode == AudioMode.NONE && audioState.errorMessage == null) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TadabburColors.EmeraldDark,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (audioState.errorMessage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = audioState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD89B),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onStop) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Play/Pause
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(TadabburColors.GoldPrimary)
                    ) {
                        if (audioState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = TadabburColors.EmeraldDark,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل/إيقاف",
                                tint = TadabburColors.EmeraldDark
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = audioState.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = audioState.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TadabburColors.GoldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (audioState.mode == AudioMode.QURAN) {
                        IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "السابقة", tint = Color.White)
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "التالية", tint = Color.White)
                        }
                    } else {
                        IconButton(onClick = { onSeekRelative(-15_000) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "رجوع", tint = Color.White)
                        }
                        TextButton(
                            onClick = onCycleSpeed,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "${audioState.playbackSpeed}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = TadabburColors.GoldPrimary
                            )
                        }
                    }

                    IconButton(onClick = onStop, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "إيقاف", tint = Color.White.copy(alpha = 0.8f))
                    }
                }

                if (audioState.durationMs > 0) {
                    val fraction = (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        color = TadabburColors.GoldPrimary,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
fun JournalEditorDialog(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    surahName: String,
    existingEntry: JournalEntry? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, actionPlan: String, lens: ScholarLens) -> Unit
) {
    var title by remember { mutableStateOf(existingEntry?.title ?: "") }
    var content by remember { mutableStateOf(existingEntry?.content ?: "") }
    var actionPlan by remember { mutableStateOf(existingEntry?.actionPlan ?: "") }
    var lens by remember {
        mutableStateOf(existingEntry?.let { ScholarLens.fromId(it.scholarLensId) } ?: ScholarLens.AHMED)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (existingEntry == null) "تدوين وقفة تدبرية جديدة" else "تعديل الوقفة التدبرية",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "سورة $surahName — الآية ${ArabicNormalizer.toArabicDigits(initialAyahNumber)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("عدسة التدبر المرتبطة:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScholarLens.entries.forEach { item ->
                        ScholarLensChip(
                            lens = item,
                            selected = lens == item,
                            onClick = { lens = item },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الخاطرة أو الفائدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("تأملك وتدبرك للآية...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actionPlan,
                    onValueChange = { actionPlan = it },
                    label = { Text("خطوة عملية للتطبيق (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(title, content, actionPlan, lens)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) {
                Text("حفظ في دفتري")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun AddLectureDialog(
    surahs: List<Surah>,
    onDismiss: () -> Unit,
    onAdd: (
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
    var title by remember { mutableStateOf("") }
    var series by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("تدبر وتفسير") }
    var summary by remember { mutableStateOf("") }
    var externalUrl by remember { mutableStateOf("") }
    var selectedLens by remember { mutableStateOf(ScholarLens.AHMED) }
    var selectedSurahNum by remember { mutableStateOf<Int?>(null) }
    var surahMenuExpanded by remember { mutableStateOf(false) }
    var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedAudioUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("إضافة محاضرة إلى المكتبة المحلية", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("الشيخ / المنهج:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScholarLens.entries.forEach { lens ->
                        ScholarLensChip(
                            lens = lens,
                            selected = selectedLens == lens,
                            onClick = { selectedLens = lens },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المحاضرة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = series,
                    onValueChange = { series = it },
                    label = { Text("اسم السلسلة (مثل: مجالس القرآن)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { surahMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val sName = selectedSurahNum?.let { n ->
                            surahs.firstOrNull { it.number == n }?.shortName?.let { "سورة $it" }
                        } ?: "ربط بسورة قرآنية (اختياري)"
                        Text(sName)
                    }
                    DropdownMenu(
                        expanded = surahMenuExpanded,
                        onDismissRequest = { surahMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("بدون تحديد سورة") },
                            onClick = {
                                selectedSurahNum = null
                                surahMenuExpanded = false
                            }
                        )
                        surahs.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${ArabicNormalizer.toArabicDigits(s.number)}. سورة ${s.shortName}") },
                                onClick = {
                                    selectedSurahNum = s.number
                                    surahMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("ملخص الفوائد والمحاور") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = externalUrl,
                    onValueChange = { externalUrl = it },
                    label = { Text("رابط يوتيوب أو مرجع خارجي (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedAudioUri != null) "تم اختيار ملف صوتي محلي ✓" else "إرفاق ملف صوتي من الجهاز (أوفلاين)"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAdd(
                            title,
                            selectedLens.id,
                            series,
                            topic,
                            selectedSurahNum,
                            summary,
                            externalUrl,
                            pickedAudioUri
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
