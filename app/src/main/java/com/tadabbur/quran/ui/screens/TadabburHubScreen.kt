package com.tadabbur.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.data.SurahPropertiesAnalyzer
import com.tadabbur.quran.model.MethodologyCurriculum
import com.tadabbur.quran.model.MethodologyStage
import com.tadabbur.quran.model.SurahMilestone
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.SurahPropertiesSheet
import com.tadabbur.quran.ui.components.openExternalYouTubeUrl
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class HubSection(val labelAr: String) {
    MUAYASHAH("معايشة سورة"),
    TAFSIR_MAP("خريطة التفاسير"),
    REFERENCE_LIB("المكتبة المرجعية"),
    SCHOLARS("أعلام التدبر")
}

@Composable
fun TadabburHubScreen(
    uiState: MainUiState,
    content: BundledContent,
    onSelectBook: (String) -> Unit,
    onDownloadBookOffline: (String) -> Unit,
    onOpenMushafPage: (Int, Int, Int) -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onSetActiveMuayashahSurah: (Int) -> Unit,
    onToggleSurahMilestone: (Int, String) -> Unit,
    onSaveSurahMuayashahNotes: (Int, String, String) -> Unit,
    onIncrementSurahQiyam: (Int) -> Unit,
    onOpenSourcesVerification: () -> Unit,
    onOpenScholarLectures: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableStateOf(HubSection.MUAYASHAH) }
    var stageFilter by remember { mutableStateOf<MethodologyStage?>(null) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showPropertiesSheet by remember { mutableStateOf(false) }

    val activeSurahNum = uiState.settings.activeMuayashahSurahNumber.coerceIn(1, 114)
    val activeSurah = content.quran.surahs.getOrNull(activeSurahNum - 1) ?: content.quran.surahs.first()
    val progress = uiState.surahProgress(activeSurah.number)

    var centralIssueInput by remember(activeSurah.number, progress.surahCentralIssue) {
        mutableStateOf(progress.surahCentralIssue)
    }
    var personalConcernInput by remember(activeSurah.number, progress.personalConcern) {
        mutableStateOf(progress.personalConcern)
    }

    val bundledCount = content.manifest.books.count { uiState.isBookOffline(it) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ─── HERO: Dr. Ahmed Abdelmoneim Reference Methodology Card ───
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(TadabburColors.EmeraldDark, TadabburColors.EmeraldPrimary)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TadabburColors.GoldPrimary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "دليل ومنهجية تدبّر ومعايشة السور",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TadabburColors.GoldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSourcesVerification,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "فحص وتوثيق الكتب",
                                tint = Color(0xFF7BE0B8)
                            )
                        }
                    }

                    Text(
                        text = "منهجية تدبّر ومعايشة سور القرآن الكريم",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "مستفاد من أصول التفسير ودرس: «${MethodologyCurriculum.REFERENCE_VIDEO_TITLE}»",
                        style = MaterialTheme.typography.labelMedium,
                        color = TadabburColors.GoldPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = "✦ المعادلة الكبرى: ${MethodologyCurriculum.CORE_EQUATION}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFAF3E0),
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { openExternalYouTubeUrl(context, MethodologyCurriculum.REFERENCE_VIDEO_URL) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TadabburColors.GoldPrimary,
                                contentColor = TadabburColors.EmeraldDark
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شاهد الدرس المرجعي", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenSourcesVerification,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("${ArabicNormalizer.toArabicDigits(bundledCount)} أوفلاين", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // ─── Section Tabs ───
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HubSection.entries, key = { it.name }) { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSection = sec },
                        label = {
                            Text(
                                text = sec.labelAr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (activeSection == sec) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    )
                }
            }
        }

        when (activeSection) {
            // ═══════════════════════════════════════════════════════════════
            // TAB 1: مشروع معايشة سورة (Co-Living with a Surah — 6 Milestones)
            // ═══════════════════════════════════════════════════════════════
            HubSection.MUAYASHAH -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, TadabburColors.GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سورة معايشَتك الحالية (مذهب التخلّق):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TadabburColors.GoldDark
                                    )
                                    Text(
                                        text = "سورة ${activeSurah.shortName}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${activeSurah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(activeSurah.ayahCount)} آية • ص ${ArabicNormalizer.toArabicDigits(activeSurah.startPage)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { showSurahPicker = true }) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تغيير السورة")
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress.progressFraction },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = TadabburColors.GoldPrimary
                            )
                            Text(
                                text = "أنجزت ${ArabicNormalizer.toArabicDigits(progress.completedMilestones.size)} من ٦ محطات • قيام الليل بها: ${ArabicNormalizer.toArabicDigits(progress.qiyamCount)} مرة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenMushafPage(activeSurah.startPage, activeSurah.number, 1) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("بالمصحف", style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = { showPropertiesSheet = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خواصها", style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = { onIncrementSurahQiyam(activeSurah.number) }
                                ) {
                                    Icon(Icons.Rounded.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("قيام +١", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Golden Rules Summary Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "القواعد الذهبية في منهج د. أحمد عبد المنعم",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("• ${MethodologyCurriculum.GOLDEN_ATHAR_RULE}.", style = MaterialTheme.typography.bodySmall)
                            Text("• ${MethodologyCurriculum.GOLDEN_ORDER}.", style = MaterialTheme.typography.bodySmall)
                            Text("• ${MethodologyCurriculum.GOLDEN_BALANCE}.", style = MaterialTheme.typography.bodySmall)
                            Text("• ${MethodologyCurriculum.GOLDEN_NEED_RULE}.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // The 6 Milestones Checklist
                item {
                    Text(
                        text = "خطة معايشة سورة ${activeSurah.shortName} (الجانبان: العلمي + المعايشة)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(SurahMilestone.entries, key = { it.id }) { m ->
                    val done = progress.completedMilestones.contains(m.id)
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleSurahMilestone(activeSurah.number, m.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (done) TadabburColors.EmeraldPrimary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (done) TadabburColors.EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = done,
                                onCheckedChange = { onToggleSurahMilestone(activeSurah.number, m.id) }
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(m.pillarAr, style = MaterialTheme.typography.labelSmall, color = TadabburColors.GoldDark)
                                Text(m.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(m.guidanceAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            val book = content.manifest.books.firstOrNull {
                                                it.stageEnum == m.linkedStage && uiState.isBookOffline(it)
                                            }
                                            if (book != null) onSelectBook(book.id)
                                            onOpenSurah(activeSurah.number, 1)
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("تطبيق على السورة الآن ←", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Personal Concern & Central Issue Editor
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "واقع التلقي وصناعة الهموم — سورة ${activeSurah.shortName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = centralIssueInput,
                                onValueChange = { centralIssueInput = it },
                                label = { Text("قضية السورة (صياغة عميقة لا تختزل في كلمة واحدة)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = personalConcernInput,
                                onValueChange = { personalConcernInput = it },
                                label = { Text("همّي واحتياجي الذي أعايش به السورة") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSaveSurahMuayashahNotes(activeSurah.number, centralIssueInput, personalConcernInput) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ مذكرة معايشة سورة ${activeSurah.shortName}")
                            }
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════════════
            // TAB 2: خريطة التفاسير التفاعلية (14 مدمجة أوفلاين + 12 موسوعة قابلة للتحميل)
            // ═══════════════════════════════════════════════════════════════
            HubSection.TAFSIR_MAP -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = stageFilter == null,
                                onClick = { stageFilter = null },
                                label = { Text("الكل (${ArabicNormalizer.toArabicDigits(content.manifest.books.size)})") }
                            )
                        }
                        items(MethodologyStage.entries, key = { it.name }) { st ->
                            FilterChip(
                                selected = stageFilter == st,
                                onClick = { stageFilter = if (stageFilter == st) null else st },
                                label = { Text(st.shortTabAr) }
                            )
                        }
                    }
                }

                val shownStages = stageFilter?.let { listOf(it) } ?: MethodologyStage.entries
                shownStages.forEach { stage ->
                    val stageBooks = content.manifest.books.filter { it.stageEnum == stage }
                    if (stageBooks.isNotEmpty()) {
                        item(key = "hdr_${stage.name}") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${stage.shortTabAr} — ${stage.titleAr}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stage.subtitleAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(stageBooks, key = { it.id }) { book ->
                            val accent = TadabburColors.parseHex(book.accentHex)
                            val isSelected = uiState.settings.selectedBookId == book.id
                            val isOffline = uiState.isBookOffline(book)
                            val isDownloading = uiState.downloadingBookId == book.id

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) TadabburColors.softTint(accent, false)
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                            Text(book.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isOffline) TadabburColors.AhmedGreen.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = if (book.bundledOffline) "مدمج أوفلاين"
                                                else if (isOffline) "محمّل أوفلاين ✓"
                                                else "عند الطلب / تحميل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isOffline) TadabburColors.AhmedGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(book.description, style = MaterialTheme.typography.bodySmall)
                                    if (book.methodologyRole.isNotBlank()) {
                                        Text(
                                            text = "✦ في المنهج: ${book.methodologyRole}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                    if (book.cautionNote.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFFFB300).copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "⚠ ${book.cautionNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                                            )
                                        }
                                    }

                                    if (isDownloading) {
                                        LinearProgressIndicator(
                                            progress = { uiState.bookDownloadProgress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "جاري تحميل السور للاستخدام أوفلاين (${(uiState.bookDownloadProgress * 100).toInt()}%)...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    onSelectBook(book.id)
                                                    onOpenSurah(activeSurah.number, 1)
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isSelected) "قراءة سورة ${activeSurah.shortName}" else "اعتمده واقرأ به",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                            if (!isOffline) {
                                                OutlinedButton(
                                                    onClick = { onDownloadBookOffline(book.id) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("تحميل أوفلاين", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════════════
            // TAB 3: المكتبة المرجعية الشاملة (كل الكتب المذكورة في محاضرة د. أحمد)
            // ═══════════════════════════════════════════════════════════════
            HubSection.REFERENCE_LIB -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = stageFilter == null,
                                onClick = { stageFilter = null },
                                label = { Text("جميع الكتب (${ArabicNormalizer.toArabicDigits(MethodologyCurriculum.referenceBooks.size)})") }
                            )
                        }
                        items(MethodologyStage.entries, key = { it.name }) { st ->
                            FilterChip(
                                selected = stageFilter == st,
                                onClick = { stageFilter = if (stageFilter == st) null else st },
                                label = { Text(st.shortTabAr) }
                            )
                        }
                    }
                }

                val filteredRefBooks = MethodologyCurriculum.referenceBooks.filter {
                    stageFilter == null || it.stage == stageFilter
                }
                items(filteredRefBooks) { rb ->
                    Card(
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rb.categoryAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TadabburColors.GoldDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = rb.stage.shortTabAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(rb.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("المؤلف: ${rb.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(rb.roleNote, style = MaterialTheme.typography.bodySmall)
                            if (rb.cautionNote != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFB300).copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "⚠ ${rb.cautionNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                                    )
                                }
                            }
                            if (rb.linkedTafsirBookId != null) {
                                TextButton(
                                    onClick = {
                                        onSelectBook(rb.linkedTafsirBookId)
                                        onOpenSurah(activeSurah.number, 1)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("افتح هذا الكتاب داخل التطبيق ←")
                                }
                            }
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════════════
            // TAB 4: أعلام ومدارس التدبر (١٨ عالماً)
            // ═══════════════════════════════════════════════════════════════
            HubSection.SCHOLARS -> {
                items(content.scholars, key = { it.id }) { scholar ->
                    val accent = TadabburColors.parseHex(scholar.accentHex)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(scholar.name, style = MaterialTheme.typography.titleMedium, color = accent)
                            Text(scholar.lensTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(scholar.methodologySummary, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenScholarLectures(scholar.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("محاضراته (${scholar.shortName})", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Surah Picker Dialog for «مشروع معايشة سورة»
    if (showSurahPicker) {
        var filterTxt by remember { mutableStateOf("") }
        val filtered = remember(filterTxt) {
            val q = ArabicNormalizer.normalizeForSearch(filterTxt)
            content.quran.surahs.filter {
                q.isBlank() ||
                    ArabicNormalizer.normalizeForSearch(it.shortName).contains(q) ||
                    it.number.toString() == q
            }
        }
        AlertDialog(
            onDismissRequest = { showSurahPicker = false },
            title = { Text("اختر سورة لمشروع المعايشة") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filterTxt,
                        onValueChange = { filterTxt = it },
                        label = { Text("ابحث باسم السورة أو رقمها...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(filtered, key = { it.number }) { s ->
                            val prog = uiState.surahProgress(s.number)
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onSetActiveMuayashahSurah(s.number)
                                    showSurahPicker = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (s.number == activeSurah.number) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ArabicNormalizer.toArabicDigits(s.number)}. سورة ${s.shortName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (prog.completedMilestones.isNotEmpty()) "${ArabicNormalizer.toArabicDigits(prog.completedMilestones.size)}/٦" else s.revelationArabic,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TadabburColors.GoldDark
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSurahPicker = false }) { Text("إغلاق") }
            }
        )
    }

    if (showPropertiesSheet) {
        val report = remember(activeSurah.number) {
            SurahPropertiesAnalyzer.analyze(activeSurah, content.quran)
        }
        SurahPropertiesSheet(
            report = report,
            progress = progress,
            isActiveMuayashahSurah = true,
            onSetActiveMuayashah = { onSetActiveMuayashahSurah(activeSurah.number) },
            onToggleMilestone = { mId -> onToggleSurahMilestone(activeSurah.number, mId) },
            onSaveNotes = { issue, concern -> onSaveSurahMuayashahNotes(activeSurah.number, issue, concern) },
            onIncrementQiyam = { onIncrementSurahQiyam(activeSurah.number) },
            onJumpToAyah = { ayahNum ->
                val targetP = activeSurah.ayahs.firstOrNull { it.numberInSurah == ayahNum }?.page ?: activeSurah.startPage
                onOpenMushafPage(targetP, activeSurah.number, ayahNum)
            },
            onDismiss = { showPropertiesSheet = false }
        )
    }
}
