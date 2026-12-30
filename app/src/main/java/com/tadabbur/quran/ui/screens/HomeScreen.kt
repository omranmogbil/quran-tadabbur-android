package com.tadabbur.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.ui.MainTab
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.ScholarLensChip
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

@Composable
fun HomeScreen(
    uiState: MainUiState,
    content: BundledContent,
    dailyAyah: com.tadabbur.quran.model.AyahTadabbur?,
    onOpenSurah: (Int, Int) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenScholarLectures: (String) -> Unit,
    onOpenLecture: (String) -> Unit,
    onCycleTheme: () -> Unit
) {
    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT
    val lastSurah = content.quran.surahs.getOrNull(uiState.settings.lastSurahNumber - 1)
    var dailyLens by remember { mutableStateOf(ScholarLens.AHMED) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                TadabburColors.EmeraldDark,
                                TadabburColors.EmeraldPrimary,
                                Color(0xFF0A2C22)
                            )
                        )
                    )
                    .border(1.dp, TadabburColors.GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = TadabburColors.GoldPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "أوفلاين بالكامل • مصحف وتدبر ومحاضرات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TadabburColors.GoldPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "تدبّر القرآن الكريم",
                                fontFamily = EditorialFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = Color(0xFFFAF6EE)
                            )
                            Text(
                                text = "على منهج د. أحمد عبد المنعم، د. جمال عبد الستار، ود. محمد المسعري",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E5DF)
                            )
                        }
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                imageVector = when (uiState.settings.readingTheme) {
                                    ReadingTheme.PARCHMENT -> Icons.Rounded.LightMode
                                    ReadingTheme.SEPIA -> Icons.Rounded.AutoStories
                                    ReadingTheme.NIGHT -> Icons.Rounded.DarkMode
                                },
                                contentDescription = "تبديل مظهر القراءة",
                                tint = TadabburColors.GoldPrimary
                            )
                        }
                    }

                    // Continue Reading Pill
                    if (lastSurah != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenSurah(lastSurah.number, uiState.settings.lastAyahNumber)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, TadabburColors.GoldPrimary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = TadabburColors.GoldPrimary
                                    )
                                    Column {
                                        Text(
                                            text = "متابعة القراءة والتدبر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD7E6E0)
                                        )
                                        Text(
                                            text = "سورة ${lastSurah.shortName} • الآية ${ArabicNormalizer.toArabicDigits(uiState.settings.lastAyahNumber)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = "فتح",
                                    tint = TadabburColors.GoldPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Stats Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickStatCard(
                    title = "السور",
                    value = ArabicNormalizer.toArabicDigits(114),
                    icon = Icons.Rounded.AutoStories,
                    onClick = { onSelectTab(MainTab.MUSHAF) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "المحاضرات",
                    value = ArabicNormalizer.toArabicDigits(uiState.allLectures.size),
                    icon = Icons.Rounded.Headphones,
                    onClick = { onSelectTab(MainTab.LECTURES) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "دفتري",
                    value = ArabicNormalizer.toArabicDigits(uiState.journal.size),
                    icon = Icons.Rounded.EditNote,
                    onClick = { onSelectTab(MainTab.JOURNAL) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "علاماتي",
                    value = ArabicNormalizer.toArabicDigits(uiState.bookmarks.size),
                    icon = Icons.Rounded.Bookmark,
                    onClick = { onSelectTab(MainTab.JOURNAL) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Ayah & Three-Lens Spotlight
        if (dailyAyah != null) {
            val surah = content.quran.surahs.getOrNull(dailyAyah.surah - 1)
            val ayah = surah?.ayahs?.getOrNull(dailyAyah.ayah - 1)
            if (surah != null && ayah != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WbSunny,
                                        contentDescription = null,
                                        tint = TadabburColors.GoldDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "وقفة اليوم التدبرية",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(onClick = { onOpenSurah(surah.number, ayah.numberInSurah) }) {
                                    Text("سورة ${surah.shortName}: ${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}")
                                }
                            }

                            // Uthmani Verse Display
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "${ayah.textUthmani} ﴿${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}﴾",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 42.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                                )
                            }

                            Text(
                                text = dailyAyah.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TadabburColors.GoldDark
                            )

                            // 3-Lens Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScholarLens.entries.forEach { lens ->
                                    ScholarLensChip(
                                        lens = lens,
                                        selected = dailyLens == lens,
                                        onClick = { dailyLens = lens },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            val accent = TadabburColors.lensAccent(dailyLens)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TadabburColors.lensSoftBg(dailyLens, isDark),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = dailyAyah.noteForLens(dailyLens),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "التطبيق العملي: ${dailyAyah.actionStep}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // The Three Scholarly Methodologies Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المدارس التدبرية الثلاث",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = { onSelectTab(MainTab.TADABBUR) }) {
                    Text("استكشاف المنهج")
                }
            }
        }

        items(content.scholars.size) { index ->
            val scholar = content.scholars[index]
            val lens = ScholarLens.fromId(scholar.id)
            val accent = TadabburColors.lensAccent(lens)
            val count = uiState.allLectures.count { it.scholarId == scholar.id }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenScholarLectures(scholar.id) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(TadabburColors.lensSoftBg(lens, isDark)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (lens) {
                                ScholarLens.AHMED -> Icons.Rounded.Favorite
                                ScholarLens.GAMAL -> Icons.Rounded.Public
                                ScholarLens.MASARI -> Icons.Rounded.Balance
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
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
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = scholar.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${ArabicNormalizer.toArabicDigits(count)} محاضرة",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Featured Lectures
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مجالس ومحاضرات مختارة",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = { onSelectTab(MainTab.LECTURES) }) {
                    Text("عرض الكل")
                }
            }
        }

        val featured = listOfNotNull(
            uiState.allLectures.firstOrNull { it.scholarId == ScholarLens.AHMED.id },
            uiState.allLectures.firstOrNull { it.scholarId == ScholarLens.GAMAL.id },
            uiState.allLectures.firstOrNull { it.scholarId == ScholarLens.MASARI.id }
        )

        items(featured.size) { idx ->
            val lec = featured[idx]
            val lens = ScholarLens.fromId(lec.scholarId)
            val accent = TadabburColors.lensAccent(lens)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLecture(lec.id) },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${lens.displayName} • ${lec.seriesTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Text(
                            text = "${ArabicNormalizer.toArabicDigits(lec.durationMinutes)} د",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = lec.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lec.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
