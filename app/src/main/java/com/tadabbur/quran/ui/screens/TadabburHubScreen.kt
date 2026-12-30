package com.tadabbur.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.ScholarLensChip
import com.tadabbur.quran.ui.components.ThreeLensTadabburCard
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class TadabburSection(val label: String) {
    SCHOOLS("المدارس الثلاث"),
    SURAHS("تدبر السور"),
    AYAHS("وقفات الآيات")
}

@Composable
fun TadabburHubScreen(
    uiState: MainUiState,
    content: BundledContent,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenScholarLectures: (String) -> Unit
) {
    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT
    var section by remember { mutableStateOf(TadabburSection.SCHOOLS) }
    var surahSearch by remember { mutableStateOf("") }
    var selectedAyahLens by remember { mutableStateOf(ScholarLens.AHMED) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "منهج التدبر الثلاثي",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "رؤية تكاملية تجمع البعد التربوي والدعوي والتحليلي المفهومي",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TadabburSection.entries.forEach { tab ->
                FilterChip(
                    selected = section == tab,
                    onClick = { section = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (section) {
            TadabburSection.SCHOOLS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(content.scholars, key = { it.id }) { scholar ->
                        val lens = ScholarLens.fromId(scholar.id)
                        val accent = TadabburColors.lensAccent(lens)
                        val softBg = TadabburColors.lensSoftBg(lens, isDark)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(softBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (lens) {
                                                ScholarLens.AHMED -> Icons.Rounded.Favorite
                                                ScholarLens.GAMAL -> Icons.Rounded.Public
                                                ScholarLens.MASARI -> Icons.Rounded.Balance
                                            },
                                            contentDescription = null,
                                            tint = accent
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = scholar.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = scholar.lensTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                    }
                                }

                                Text(
                                    text = scholar.methodologySummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Core Principles
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = softBg
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "مرتكزات المنهج:",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                        scholar.principles.forEachIndexed { idx, p ->
                                            Text(
                                                text = "${ArabicNormalizer.toArabicDigits(idx + 1)}. $p",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Guiding Questions
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "أسئلة تطرحها عند التدبر وفق هذا المنهج:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    scholar.guidingQuestions.forEach { q ->
                                        Text(
                                            text = "✦ $q",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Famous Series
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "السلاسل: ${scholar.famousSeries.take(2).joinToString(" • ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalButton(
                                        onClick = { onOpenScholarLectures(scholar.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("محاضراته", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TadabburSection.SURAHS -> {
                OutlinedTextField(
                    value = surahSearch,
                    onValueChange = { surahSearch = it },
                    placeholder = { Text("ابحث باسم السورة أو الموضوع (مثل: الصبر، الشورى، الكهف)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                val norm = remember(surahSearch) { ArabicNormalizer.normalizeForSearch(surahSearch) }
                val list = remember(content.quran.surahs, norm) {
                    content.quran.surahs.filter { s ->
                        if (norm.isBlank()) true else {
                            val td = content.surahTadabburMap[s.number]
                            ArabicNormalizer.normalizeForSearch(s.shortName).contains(norm) ||
                                (td != null && (
                                    ArabicNormalizer.normalizeForSearch(td.centralTheme).contains(norm) ||
                                        ArabicNormalizer.normalizeForSearch(td.ahmedLens).contains(norm) ||
                                        ArabicNormalizer.normalizeForSearch(td.gamalLens).contains(norm) ||
                                        ArabicNormalizer.normalizeForSearch(td.masariLens).contains(norm)
                                    ))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(list, key = { it.number }) { surah ->
                        val td = content.surahTadabburMap[surah.number]
                        if (td != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ThreeLensTadabburCard(
                                    surahTadabbur = td,
                                    surahShortName = surah.shortName,
                                    isDark = isDark,
                                    onAyahClick = { ayahNum -> onOpenSurah(surah.number, ayahNum) }
                                )
                                TextButton(
                                    onClick = { onOpenSurah(surah.number, 1) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("فتح سورة ${surah.shortName} كاملة في المصحف")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            TadabburSection.AYAHS -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScholarLens.entries.forEach { lens ->
                        ScholarLensChip(
                            lens = lens,
                            selected = selectedAyahLens == lens,
                            onClick = { selectedAyahLens = lens },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val accent = TadabburColors.lensAccent(selectedAyahLens)
                val softBg = TadabburColors.lensSoftBg(selectedAyahLens, isDark)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(content.ayahTadabburList, key = { "${it.surah}_${it.ayah}" }) { item ->
                        val surah = content.quran.surahs.getOrNull(item.surah - 1)
                        val ayah = surah?.ayahs?.getOrNull(item.ayah - 1)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSurah(item.surah, item.ayah) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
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
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "${surah?.shortName ?: ""}: ${ArabicNormalizer.toArabicDigits(item.ayah)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (ayah != null) {
                                    Text(
                                        text = ayah.textUthmani,
                                        fontFamily = QuranFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 36.sp,
                                        textAlign = TextAlign.Start,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = softBg,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            text = "${selectedAyahLens.displayName} • «${item.keyTerm}»",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = item.noteForLens(selectedAyahLens),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }

                                Text(
                                    text = "✦ خطوة عملية: ${item.actionStep}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
