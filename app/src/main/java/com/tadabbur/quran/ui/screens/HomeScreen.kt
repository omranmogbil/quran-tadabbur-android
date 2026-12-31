package com.tadabbur.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.ui.MainTab
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

@Composable
fun HomeScreen(
    uiState: MainUiState,
    content: BundledContent,
    dailyPair: Pair<Surah, Ayah>?,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenMushafPage: (Int, Int?, Int?) -> Unit,
    onResumeStopped: (Boolean) -> Unit,
    onSelectBookAndOpen: (String) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenScholarLectures: (String) -> Unit,
    onOpenSourcesVerification: () -> Unit,
    onCycleTheme: () -> Unit
) {
    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT
    val stopped = uiState.settings.stoppedAyah
    val resumeSurahNum = stopped?.surahNumber ?: uiState.settings.lastSurahNumber
    val resumeAyahNum = stopped?.ayahNumber ?: uiState.settings.lastAyahNumber
    val resumePageNum = stopped?.pageNumber ?: uiState.settings.lastPageNumber
    val resumeSurah = content.quran.surahs.getOrNull(resumeSurahNum - 1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Calm, Airy Sage-Olive Hero Card + Direct Last-Stopped Resume Actions
        item {
            val heroBg = if (isDark) {
                Brush.linearGradient(listOf(TadabburColors.NightSurfaceAlt, TadabburColors.NightSurface))
            } else {
                Brush.linearGradient(listOf(TadabburColors.EmeraldPrimary, TadabburColors.EmeraldDark))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(heroBg)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                modifier = Modifier.clickable(onClick = onOpenSourcesVerification),
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFFF6E2A5),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    val offlineCount = content.manifest.books.count { uiState.isBookOffline(it) }
                                    Text(
                                        text = "${ArabicNormalizer.toArabicDigits(offlineCount)} كتاباً موثّقاً أوفلاين • تحقق SHA-256",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.94f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "تدبّر ومعايشة القرآن",
                                fontFamily = EditorialFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                color = Color.White
                            )
                            Text(
                                text = "مصحف هادئ مع تدبر متكامل لكل آية: المعنى والمفردات والأثر بأسانيده",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onCycleTheme),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = when (uiState.settings.readingTheme) {
                                        ReadingTheme.PARCHMENT -> Icons.Rounded.Palette
                                        ReadingTheme.CLASSIC_GREEN -> Icons.Rounded.Eco
                                        ReadingTheme.SOFT_MAUVE -> Icons.Rounded.ColorLens
                                        ReadingTheme.SEPIA -> Icons.Rounded.AutoStories
                                        ReadingTheme.NIGHT -> Icons.Rounded.DarkMode
                                    },
                                    contentDescription = "تبديل ألوان المصحف",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.settings.readingTheme.labelAr.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    // Clean Flat Resume Card with 2 Direct Resume Buttons
                    if (resumeSurah != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = if (isDark) 0.08f else 0.14f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (stopped != null) Icons.Rounded.Flag else Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = Color(0xFFF6E2A5),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (stopped != null) "آخر آية توقفت عندها ⚑" else "متابعة القراءة الأخيرة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.84f)
                                        )
                                        Text(
                                            text = "سورة ${resumeSurah.shortName} • الآية ${ArabicNormalizer.toArabicDigits(resumeAyahNum)} • صفحة ${ArabicNormalizer.toArabicDigits(resumePageNum)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onResumeStopped(true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = TadabburColors.EmeraldDark
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                                    ) {
                                        Text("بصفحة المصحف", style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = { onResumeStopped(false) },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)
                                    ) {
                                        Text("بالمقاطع والتدبر", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Stops History Strip (if more than 1 stop saved)
        if (uiState.settings.recentStops.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "مواضع توقفك الأخيرة:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.settings.recentStops) { stop ->
                            val sName = content.quran.surahs.getOrNull(stop.surahNumber - 1)?.shortName ?: "سورة ${stop.surahNumber}"
                            AssistChip(
                                onClick = { onOpenSurah(stop.surahNumber, stop.ayahNumber) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text("$sName: ${ArabicNormalizer.toArabicDigits(stop.ayahNumber)} (ص ${ArabicNormalizer.toArabicDigits(stop.pageNumber)})")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions / Stats Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStatCard(
                    title = "المصحف",
                    value = "٦٠٤ ص",
                    icon = Icons.Rounded.AutoStories,
                    onClick = { onOpenMushafPage(resumePageNum, resumeSurahNum, resumeAyahNum) },
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    title = "كتب موثقة",
                    value = ArabicNormalizer.toArabicDigits(content.manifest.books.size),
                    icon = Icons.Rounded.Verified,
                    onClick = { onSelectTab(MainTab.TADABBUR) },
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
            }
        }

        // Daily Ayah + Authentic Verbatim "Tadabbur wa Amal" Passage Excerpt
        if (dailyPair != null) {
            val (surah, ayah) = dailyPair
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(20.dp))
                                Text("وقفة اليوم الموثّقة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = { onOpenSurah(surah.number, ayah.numberInSurah) }) {
                                Text("سورة ${surah.shortName}: ${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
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

                        if (!uiState.dailyPassageText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TadabburColors.softTint(TadabburColors.AhmedGreen, isDark),
                                border = BorderStroke(1.dp, TadabburColors.AhmedGreen.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "من كتاب «القرآن تدبر وعمل» (مركز المنهاج):",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TadabburColors.AhmedGreen
                                    )
                                    Text(
                                        text = uiState.dailyPassageText.take(360).trimEnd() + "…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = { onOpenSurah(surah.number, ayah.numberInSurah) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("فتح المقطع والتدبر المتكامل ←")
                        }
                    }
                }
            }
        }

        // Authentic 8 Books Shelf
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مكتبة التدبر والتفسير الموثّقة (أوفلاين)", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenSourcesVerification) { Text("تحقق SHA-256") }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(content.manifest.books, key = { it.id }) { book ->
                    val accent = TadabburColors.parseHex(book.accentHex)
                    val selected = book.id == uiState.settings.selectedBookId
                    Card(
                        modifier = Modifier
                            .width(220.dp)
                            .clickable { onSelectBookAndOpen(book.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(if (selected) 1.6.dp else 1.dp, accent.copy(alpha = if (selected) 0.9f else 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = book.schoolTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = book.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ArabicNormalizer.toArabicDigits(book.coveredSurahs)} سورة • ${ArabicNormalizer.toArabicDigits(book.coveredAyahs)} آية",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // Contemporary Scholars Directory Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("علماء ومشايخ التدبر المعاصرون", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onSelectTab(MainTab.TADABBUR) }) { Text("عرض الكل (٨)") }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(content.scholars, key = { it.id }) { sc ->
                    val accent = TadabburColors.parseHex(sc.accentHex)
                    Card(
                        modifier = Modifier
                            .width(210.dp)
                            .clickable { onOpenScholarLectures(sc.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(sc.shortName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                            Text(sc.lensTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = sc.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
