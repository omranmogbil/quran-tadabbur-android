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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class IndexTab(val label: String) {
    SURAHS("السور (١١٤)"),
    JUZS("الأجزاء (٣٠)")
}

private enum class RevelationFilter(val label: String) {
    ALL("الكل"),
    MECCAN("مكية"),
    MEDINAN("مدنية")
}

@Composable
fun MushafScreen(
    uiState: MainUiState,
    audioState: AudioUiState,
    content: BundledContent,
    onSearchChange: (String) -> Unit,
    onOpenSurah: (Int, Int) -> Unit
) {
    var activeIndexTab by remember { mutableStateOf(IndexTab.SURAHS) }
    var revFilter by remember { mutableStateOf(RevelationFilter.ALL) }

    val query = uiState.searchQuery
    val normQuery = remember(query) { ArabicNormalizer.normalizeForSearch(query) }

    val filteredSurahs = remember(content.quran.surahs, normQuery, revFilter) {
        content.quran.surahs.filter { surah ->
            val matchesRev = when (revFilter) {
                RevelationFilter.ALL -> true
                RevelationFilter.MECCAN -> surah.isMeccan
                RevelationFilter.MEDINAN -> !surah.isMeccan
            }
            val matchesQuery = if (normQuery.isBlank()) true else {
                ArabicNormalizer.normalizeForSearch(surah.shortName).contains(normQuery) ||
                    surah.number.toString() == normQuery ||
                    (content.surahTadabburMap[surah.number]?.centralTheme?.let {
                        ArabicNormalizer.normalizeForSearch(it).contains(normQuery)
                    } == true)
            }
            matchesRev && matchesQuery
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "المصحف الشريف والبحث التدبري",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))

        // Offline Full-Text Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث في السور أو آيات القرآن الكريم (٦٬٢٣٦ آية أوفلاين)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        if (normQuery.length >= 2) {
            // Live Search Results (Surahs + Full-Text Ayahs)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (filteredSurahs.isNotEmpty()) {
                    item {
                        Text(
                            text = "السور المطابقة (${ArabicNormalizer.toArabicDigits(filteredSurahs.size)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(filteredSurahs.take(6), key = { "search_surah_${it.number}" }) { surah ->
                        SurahListRow(
                            surah = surah,
                            centralTheme = content.surahTadabburMap[surah.number]?.centralTheme.orEmpty(),
                            isAudioCached = audioState.downloadedSurahKeys.contains("${uiState.settings.selectedReciterId}_${surah.number}"),
                            onClick = { onOpenSurah(surah.number, 1) }
                        )
                    }
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الآيات المطابقة (${ArabicNormalizer.toArabicDigits(uiState.searchHits.size)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (uiState.isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        }
                    }
                }

                if (uiState.searchHits.isEmpty() && !uiState.isSearching) {
                    item {
                        Text(
                            text = "لم يُعثر على آيات مطابقة لـ «$query».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(
                        uiState.searchHits,
                        key = { "hit_${it.surahNumber}_${it.ayahNumber}" }
                    ) { hit ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSurah(hit.surahNumber, hit.ayahNumber) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "سورة ${hit.surahShortName} • آية ${ArabicNormalizer.toArabicDigits(hit.ayahNumber)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "صفحة ${ArabicNormalizer.toArabicDigits(hit.page)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = hit.textUthmani,
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 36.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Index Tabs (Surahs vs Juzs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndexTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeIndexTab == tab,
                        onClick = { activeIndexTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeIndexTab == IndexTab.SURAHS) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RevelationFilter.entries.forEach { f ->
                        FilterChip(
                            selected = revFilter == f,
                            onClick = { revFilter = f },
                            label = { Text(f.label) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        SurahListRow(
                            surah = surah,
                            centralTheme = content.surahTadabburMap[surah.number]?.centralTheme.orEmpty(),
                            isAudioCached = audioState.downloadedSurahKeys.contains("${uiState.settings.selectedReciterId}_${surah.number}"),
                            onClick = { onOpenSurah(surah.number, 1) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                ) {
                    items(content.juzList, key = { it.juzNumber }) { juz ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSurah(juz.startSurah, juz.startAyah) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ArabicNormalizer.toArabicDigits(juz.juzNumber),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "الجزء ${ArabicNormalizer.toArabicDigits(juz.juzNumber)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "يبدأ من سورة ${juz.startSurahName} • آية ${ArabicNormalizer.toArabicDigits(juz.startAyah)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "ص ${ArabicNormalizer.toArabicDigits(juz.startPage)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TadabburColors.GoldDark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahListRow(
    surah: com.tadabbur.quran.model.Surah,
    centralTheme: String,
    isAudioCached: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ArabicNormalizer.toArabicDigits(surah.number),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "سورة ${surah.shortName}",
                        fontFamily = EditorialFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isAudioCached) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "تلاوة محفوظة أوفلاين",
                            tint = TadabburColors.AhmedGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (centralTheme.isNotBlank()) {
                    Text(
                        text = centralTheme,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (surah.isMeccan) TadabburColors.GoldSoft else TadabburColors.EmeraldLight
                ) {
                    Text(
                        text = surah.revelationArabic,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (surah.isMeccan) TadabburColors.GoldDark else TadabburColors.EmeraldDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
