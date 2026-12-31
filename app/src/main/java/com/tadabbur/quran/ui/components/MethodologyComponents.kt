package com.tadabbur.quran.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.SurahPropertiesReport
import com.tadabbur.quran.model.PassageLecture
import com.tadabbur.quran.model.RelevantLectures
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SurahMilestone
import com.tadabbur.quran.model.SurahStudyProgress
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

fun openExternalYouTubeUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun formatDurationAr(sec: Int): String {
    if (sec <= 0) return ""
    val mins = (sec + 30) / 60
    return if (mins >= 60) {
        val h = mins / 60
        val m = mins % 60
        "${ArabicNormalizer.toArabicDigits(h)} س ${ArabicNormalizer.toArabicDigits(m)} د"
    } else {
        "${ArabicNormalizer.toArabicDigits(mins)} دقيقة"
    }
}

/**
 * Page-scoped lectures sheet: shows ONLY verified YouTube lectures that specifically address
 * the exact ayahs/surah(s) on the current Mushaf page (never unrelated lectures!).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageRelevantLecturesSheet(
    headerLabel: String,
    relevant: RelevantLectures,
    scholars: List<ScholarProfile>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scholarMap = remember(scholars) { scholars.associateBy { it.id } }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFFD32F2F))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "محاضرات هذه الصفحة فقط",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (relevant.isEmpty) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "لا توجد محاضرات مسجّلة ومطابقة لآيات هذه الصفحة حالياً. يمكنك تصفح مكتبة المحاضرات الكاملة من تبويب «المحاضرات».",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                if (relevant.ayahSpecific.isNotEmpty()) {
                    Text(
                        text = "محاضرات تتناول هذه الآيات تحديداً (${ArabicNormalizer.toArabicDigits(relevant.ayahSpecific.size)}):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    relevant.ayahSpecific.forEach { lec ->
                        PassageLectureCard(
                            lecture = lec,
                            scholar = scholarMap[lec.scholarId],
                            onOpen = { openExternalYouTubeUrl(context, lec.youtubeUrl) }
                        )
                    }
                }

                if (relevant.wholeSurah.isNotEmpty()) {
                    Text(
                        text = "محاضرات في تفسير وتدبر السورة (${ArabicNormalizer.toArabicDigits(relevant.wholeSurah.size)}):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TadabburColors.GoldDark
                    )
                    relevant.wholeSurah.forEach { lec ->
                        PassageLectureCard(
                            lecture = lec,
                            scholar = scholarMap[lec.scholarId],
                            onOpen = { openExternalYouTubeUrl(context, lec.youtubeUrl) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PassageLectureCard(
    lecture: PassageLecture,
    scholar: ScholarProfile?,
    onOpen: () -> Unit
) {
    val accent = scholar?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = scholar?.shortName ?: lecture.channel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!lecture.isWholeSurah) {
                        val rangeTxt = if (lecture.fromAyah == lecture.toAyah) {
                            "آية ${ArabicNormalizer.toArabicDigits(lecture.fromAyah)}"
                        } else {
                            "آية ${ArabicNormalizer.toArabicDigits(lecture.fromAyah)}–${ArabicNormalizer.toArabicDigits(lecture.toAyah)}"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TadabburColors.GoldPrimary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = rangeTxt,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TadabburColors.GoldDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val dur = formatDurationAr(lecture.durationSec)
                    if (dur.isNotBlank()) {
                        Text(
                            text = dur,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = lecture.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lecture.channel.ifBlank { "يوتيوب" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "فتح في يوتيوب",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFD32F2F)
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontal row of ONLY the relevant lectures for the currently visible Ayah/Page
 * inside SurahReaderScreen.
 */
@Composable
fun PageRelevantLecturesCompactRow(
    relevant: RelevantLectures,
    scholars: List<ScholarProfile>,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
    onHorizontalTouchActive: ((Boolean) -> Unit)? = null
) {
    if (relevant.isEmpty) return
    val context = LocalContext.current
    val scholarMap = remember(scholars) { scholars.associateBy { it.id } }
    val preview = remember(relevant) {
        (relevant.ayahSpecific + relevant.wholeSurah).take(8)
    }

    DisposableEffect(onHorizontalTouchActive) {
        onDispose { onHorizontalTouchActive?.invoke(false) }
    }

    val touchGuardModifier = if (onHorizontalTouchActive != null) {
        Modifier.pointerInput(onHorizontalTouchActive) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onHorizontalTouchActive(true)
                try {
                    do {
                        val ev = awaitPointerEvent(pass = PointerEventPass.Initial)
                    } while (ev.changes.any { it.pressed })
                } finally {
                    onHorizontalTouchActive(false)
                }
            }
        }
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(touchGuardModifier),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "محاضرات مرتبطة بموضع قراءتك (${ArabicNormalizer.toArabicDigits(relevant.total)}):",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = onShowAll,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text("عرض الكل", style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(preview, key = { it.videoId }) { lec ->
                val sc = scholarMap[lec.scholarId]
                val badge = if (!lec.isWholeSurah) {
                    " (${ArabicNormalizer.toArabicDigits(lec.fromAyah)}–${ArabicNormalizer.toArabicDigits(lec.toAyah)})"
                } else ""
                AssistChip(
                    onClick = { openExternalYouTubeUrl(context, lec.youtubeUrl) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${sc?.shortName ?: lec.channel}$badge",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

/**
 * Interactive «خواص السورة الاجتهادية وواقع النزول ومشروع المعايشة» Bottom Sheet,
 * directly implementing Dr. Ahmed Abdelmoneim's methodology (Section 2: المعايشة).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahPropertiesSheet(
    report: SurahPropertiesReport,
    progress: SurahStudyProgress,
    isActiveMuayashahSurah: Boolean,
    onSetActiveMuayashah: () -> Unit,
    onToggleMilestone: (String) -> Unit,
    onSaveNotes: (centralIssue: String, personalConcern: String) -> Unit,
    onIncrementQiyam: () -> Unit,
    onJumpToAyah: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var centralIssue by remember(progress.surahCentralIssue) { mutableStateOf(progress.surahCentralIssue) }
    var personalConcern by remember(progress.personalConcern) { mutableStateOf(progress.personalConcern) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "خواص ومعايشة سورة ${report.surah.shortName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${report.surah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(report.surah.ayahCount)} آية • ص ${ArabicNormalizer.toArabicDigits(report.surah.startPage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onSetActiveMuayashah,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isActiveMuayashahSurah) TadabburColors.GoldPrimary else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isActiveMuayashahSurah) TadabburColors.EmeraldDark else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isActiveMuayashahSurah) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isActiveMuayashahSurah) "سورة معايشَتك الحالية" else "اجعلها سورة الشهر",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // 1. واقع النزول (العهد المكي / المدني)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "١) واقع النزول والخلفية الدرامية للسيرة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = report.nuzulContextGuide, style = MaterialTheme.typography.bodySmall)
                }
            }

            // 2. الخواص الاجتهادية المحسوبة مباشرة من النص القرآني
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "٢) الخواص الاجتهادية للسورة (مستخرجة آلياً من النص القرآني)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TadabburColors.GoldDark
                    )

                    if (report.repeatedKeywords.isNotEmpty()) {
                        Text("أكثر الألفاظ المحورية تكراراً في السورة:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(report.repeatedKeywords) { (word, count) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TadabburColors.EmeraldPrimary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "$word (${ArabicNormalizer.toArabicDigits(count)})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (report.uniqueWords.isNotEmpty()) {
                        Text("فرائد السورة (ألفاظ انفردت بها السورة في القرآن كله):", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(report.uniqueWords) { w ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TadabburColors.GoldPrimary.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = w,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TadabburColors.GoldDark,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "الأسئلة القرآنية في السورة: ${ArabicNormalizer.toArabicDigits(report.interrogativeAyahs.size)} موضعاً",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (report.interrogativeAyahs.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(report.interrogativeAyahs.take(16), key = { it.globalNumber }) { ayah ->
                                AssistChip(
                                    onClick = {
                                        onDismiss()
                                        onJumpToAyah(ayah.numberInSurah)
                                    },
                                    label = { Text("آية ${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}") }
                                )
                            }
                        }
                    }

                    if (report.openingAyah != null && report.closingAyah != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        Text("مطلع السورة وخاتمتها (للتأمل في التناسب):", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "المطلع: ${report.openingAyah.textUthmani} ﴿${ArabicNormalizer.toArabicDigits(report.openingAyah.numberInSurah)}﴾",
                            fontFamily = QuranFontFamily,
                            fontSize = 17.sp,
                            lineHeight = 30.sp
                        )
                        Text(
                            text = "الخاتمة: ${report.closingAyah.textUthmani} ﴿${ArabicNormalizer.toArabicDigits(report.closingAyah.numberInSurah)}﴾",
                            fontFamily = QuranFontFamily,
                            fontSize = 17.sp,
                            lineHeight = 30.sp
                        )
                    }
                }
            }

            // 3. خطوات مشروع معايشة السورة (٦ محطات من درس د. أحمد عبد المنعم)
            Text(
                text = "٣) خطوات معايشة السورة (${ArabicNormalizer.toArabicDigits(progress.completedMilestones.size)} / ٦)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            SurahMilestone.entries.forEach { m ->
                val done = progress.completedMilestones.contains(m.id)
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleMilestone(m.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (done) TadabburColors.EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (done) TadabburColors.EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(checked = done, onCheckedChange = { onToggleMilestone(m.id) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.pillarAr, style = MaterialTheme.typography.labelSmall, color = TadabburColors.GoldDark)
                            Text(m.titleAr, style = MaterialTheme.typography.titleSmall)
                            Text(m.guidanceAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 4. واقع التلقي وصناعة الهموم وقيام الليل
            Text(
                text = "٤) واقع التلقي، قضية السورة، وقيام الليل",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = centralIssue,
                onValueChange = { centralIssue = it },
                label = { Text("قضية السورة (صياغة عميقة — لا اختزال في كلمة واحدة)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = personalConcern,
                onValueChange = { personalConcern = it },
                label = { Text("همّي واحتياجي الذي أدخل به إلى هذه السورة (صناعة الهموم)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSaveNotes(centralIssue, personalConcern) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ المعايشة")
                }
                FilledTonalButton(
                    onClick = onIncrementQiyam,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("قيام ليل (${ArabicNormalizer.toArabicDigits(progress.qiyamCount)})")
                }
            }

            Spacer(Modifier.height(22.dp))
        }
    }
}
