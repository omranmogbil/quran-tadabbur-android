package com.tadabbur.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class HubSection {
    BOOKS,
    SCHOLARS
}

@Composable
fun TadabburHubScreen(
    uiState: MainUiState,
    content: BundledContent,
    onSelectBookAndOpen: (String) -> Unit,
    onOpenScholarLectures: (String) -> Unit,
    onOpenSourcesVerification: () -> Unit
) {
    val isDark = uiState.settings.readingTheme == ReadingTheme.NIGHT
    var section by remember { mutableStateOf(HubSection.BOOKS) }
    val booksCountAr = ArabicNormalizer.toArabicDigits(content.manifest.books.size)
    val scholarsCountAr = ArabicNormalizer.toArabicDigits(content.scholars.size)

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
                Text("المصادر الموثّقة وعلماء التدبر", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "$booksCountAr كتب تدبر وتفسير كاملة بنصها الحرفي أوفلاين + دليل $scholarsCountAr عالماً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenSourcesVerification) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = "فحص وتوثيق المصادر", tint = TadabburColors.AhmedGreen)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubSection.entries.forEach { tab ->
                val label = when (tab) {
                    HubSection.BOOKS -> "الكتب الموثّقة ($booksCountAr)"
                    HubSection.SCHOLARS -> "علماء التدبر ($scholarsCountAr)"
                }
                FilterChip(
                    selected = section == tab,
                    onClick = { section = tab },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (section) {
            HubSection.BOOKS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "كل كتاب أدناه مُضمّن بنصه الحرفي المنشور وموثّق ببصمة SHA-256.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenSourcesVerification) {
                                    Text("فحص الآن")
                                }
                            }
                        }
                    }

                    items(content.manifest.books, key = { it.id }) { book ->
                        val accent = TadabburColors.parseHex(book.accentHex)
                        val isActive = uiState.settings.selectedBookId == book.id
                        val sizeMb = String.format("%.2f MB", book.compressedBytes / (1024.0 * 1024.0))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(if (isActive) 1.6.dp else 1.dp, accent.copy(alpha = if (isActive) 0.9f else 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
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
                                            text = book.schoolTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = accent
                                        ) {
                                            Text(
                                                text = "الكتاب النشط ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Text(book.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(book.author, style = MaterialTheme.typography.labelLarge, color = accent)
                                Text(book.description, style = MaterialTheme.typography.bodyMedium)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ArabicNormalizer.toArabicDigits(book.coveredSurahs)} سورة • ${ArabicNormalizer.toArabicDigits(book.coveredAyahs)} آية • $sizeMb",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilledTonalButton(
                                        onClick = { onSelectBookAndOpen(book.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("تفعيل والقراءة به", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HubSection.SCHOLARS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(content.scholars, key = { it.id }) { scholar ->
                        val accent = TadabburColors.parseHex(scholar.accentHex)
                        val softBg = TadabburColors.softTint(accent, isDark)
                        val recBook = content.manifest.books.firstOrNull { it.id == scholar.recommendedBookId }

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
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(scholar.name, style = MaterialTheme.typography.titleMedium)
                                        Text(scholar.lensTitle, style = MaterialTheme.typography.labelLarge, color = accent)
                                    }
                                }

                                Text(scholar.methodologySummary, style = MaterialTheme.typography.bodyMedium)

                                Surface(shape = RoundedCornerShape(14.dp), color = softBg) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("مرتكزات المنهج:", style = MaterialTheme.typography.labelLarge, color = accent)
                                        scholar.principles.forEachIndexed { idx, p ->
                                            Text("${ArabicNormalizer.toArabicDigits(idx + 1)}. $p", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (recBook != null) {
                                        OutlinedButton(
                                            onClick = { onSelectBookAndOpen(recBook.id) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text("كتاب مقارب: ${recBook.shortTitle}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenScholarLectures(scholar.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("سلاسله ومحاضراته", style = MaterialTheme.typography.labelMedium)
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
