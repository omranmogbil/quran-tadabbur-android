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
    PAGES("الصفحات (٦٠٤)"),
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
    onOpenSurah: (Int, Int) -> Unit,
    onOpenMushafPage: (Int, Int?, Int?) -> Unit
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
                    surah.number.toString() == normQuery
            }
            matchesRev && matchesQuery
        }
    }

    val lastPage = uiState.settings.stoppedAyah?.pageNumber ?: uiState.settings.lastPageNumber

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "المصحف الشريف",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            FilledTonalButton(
                onClick = { onOpenMushafPage(lastPage, null, null) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("عرض بالصفحة (ص ${ArabicNormalizer.toArabicDigits(lastPage)})", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث في السور أو ٦٬٢٣٦ آية أو رقم صفحة (١–٦٠٤)...") },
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

        val numericPage = query.trim().toIntOrNull()?.takeIf { it in 1..604 }

        if (normQuery.length >= 2 || numericPage != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (numericPage != null) {
                    val pInfo = content.pageByNumber(numericPage)
                    if (pInfo != null) {
                        item(key = "jump_page_$numericPage") {
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenMushafPage(numericPage, null, null) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الانتقال إلى صفحة ${ArabicNormalizer.toArabicDigits(numericPage)} (سورة ${pInfo.primarySurahName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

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
                            isAudioCached = audioState.downloadedSurahKeys.contains("${uiState.settings.selectedReciterId}_${surah.number}"),
                            onOpenPassages = { onOpenSurah(surah.number, 1) },
                            onOpenPage = { onOpenMushafPage(surah.startPage, surah.number, 1) }
                        )
                    }
                }

                if (normQuery.length >= 2) {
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

                    items(uiState.searchHits, key = { "hit_${it.surahNumber}_${it.ayahNumber}" }) { hit ->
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
                                    lineHeight = 36.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // 3 Index Tabs: Surahs / Pages (604) / Juzs (30)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IndexTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeIndexTab == tab,
                        onClick = { activeIndexTab = tab },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeIndexTab) {
                IndexTab.SURAHS -> {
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
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
                    ) {
                        items(filteredSurahs, key = { it.number }) { surah ->
                            SurahListRow(
                                surah = surah,
                                isAudioCached = audioState.downloadedSurahKeys.contains("${uiState.settings.selectedReciterId}_${surah.number}"),
                                onOpenPassages = { onOpenSurah(surah.number, 1) },
                                onOpenPage = { onOpenMushafPage(surah.startPage, surah.number, 1) }
                            )
                        }
                    }
                }

                IndexTab.PAGES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                    ) {
                        items(content.pages, key = { it.pageNumber }) { page ->
                            val isStopPage = uiState.settings.stoppedAyah?.pageNumber == page.pageNumber
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMushafPage(page.pageNumber, null, null) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    if (isStopPage) 1.5.dp else 1.dp,
                                    if (isStopPage) TadabburColors.GoldDark else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ArabicNormalizer.toArabicDigits(page.pageNumber),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        val surahNames = page.segments.joinToString(" • ") { "سورة ${it.surah.shortName}" }
                                        Text(
                                            text = surahNames,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "الجزء ${ArabicNormalizer.toArabicDigits(page.juzNumber)} • ${ArabicNormalizer.toArabicDigits(page.segments.sumOf { it.ayahs.size })} آية في الصفحة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isStopPage) {
                                        Icon(Icons.Rounded.Flag, contentDescription = "موضع التوقف", tint = TadabburColors.GoldDark)
                                    }
                                }
                            }
                        }
                    }
                }

                IndexTab.JUZS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                    ) {
                        items(content.juzList, key = { it.juzNumber }) { juz ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMushafPage(juz.startPage, juz.startSurah, juz.startAyah) },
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
                                        Text("الجزء ${ArabicNormalizer.toArabicDigits(juz.juzNumber)}", style = MaterialTheme.typography.titleMedium)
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
}

@Composable
private fun SurahListRow(
    surah: com.tadabbur.quran.model.Surah,
    isAudioCached: Boolean,
    onOpenPassages: () -> Unit,
    onOpenPage: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPassages),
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
                        fontSize = 18.sp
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
                Text(
                    text = "${surah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية • الجزء ${ArabicNormalizer.toArabicDigits(surah.startJuz)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onOpenPage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("ص ${ArabicNormalizer.toArabicDigits(surah.startPage)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
