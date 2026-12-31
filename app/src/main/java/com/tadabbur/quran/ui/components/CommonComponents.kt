package com.tadabbur.quran.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.audio.AudioMode
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.model.MethodologyStage
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SourcesManifest
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TadabburBookMeta
import com.tadabbur.quran.model.TadabburPassage
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.ReaderPalette
import com.tadabbur.quran.ui.theme.TadabburColors
import com.tadabbur.quran.ui.theme.toPalette

@Composable
fun BookSelectorStrip(
    books: List<TadabburBookMeta>,
    selectedBookId: String,
    onSelectBook: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(books, key = { it.id }) { book ->
            val selected = book.id == selectedBookId
            val accent = TadabburColors.parseHex(book.accentHex)
            Surface(
                modifier = Modifier.clickable { onSelectBook(book.id) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) accent else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = book.shortTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AyahMultiBookComparisonContent(
    surah: Surah,
    ayah: Ayah,
    books: List<TadabburBookMeta>,
    selectedBookId: String,
    comparedBooksMap: Map<String, TadabburPassage?>,
    isComparing: Boolean,
    isStoppedHere: Boolean,
    isBookmarked: Boolean,
    ayahNotes: List<JournalEntry>,
    isDark: Boolean,
    tadabburFontSizeSp: Float = 16f,
    bundledContent: BundledContent? = null,
    downloadedBookIds: Set<String> = emptySet(),
    downloadingBookId: String? = null,
    bookDownloadProgress: Float = 0f,
    loadingOnDemandBookId: String? = null,
    onLoadBookOnDemand: ((String) -> Unit)? = null,
    onDownloadBookOffline: ((String) -> Unit)? = null,
    onPreviewTadabburFont: ((Float) -> Unit)? = null,
    onCommitTadabburFont: ((Float) -> Unit)? = null,
    onTadabburPinchActive: ((Boolean) -> Unit)? = null,
    onSelectBook: (String) -> Unit,
    onMarkStoppedHere: () -> Unit,
    onPlayAyah: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Default to the ready-made Integrated Methodology Tadabbur Dossier (0 = Integrated, 1 = Browse 26 Books)
    var inspectorMode by remember { mutableIntStateOf(0) }
    val activeBook = books.firstOrNull { it.id == selectedBookId } ?: books.firstOrNull()
    var activeStage by remember(selectedBookId) {
        mutableStateOf(activeBook?.stageEnum ?: MethodologyStage.IJMALI)
    }
    val stageBooks = remember(books, activeStage) {
        books.filter { it.stageEnum == activeStage }.ifEmpty { books }
    }
    val displayedBook = remember(activeBook, stageBooks) {
        if (activeBook != null && stageBooks.any { it.id == activeBook.id }) activeBook
        else stageBooks.firstOrNull() ?: activeBook
    }
    val activeAccent = displayedBook?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary
    val passage = displayedBook?.let { comparedBooksMap[it.id] }
    val isDisplayedOffline = displayedBook?.let { it.bundledOffline || downloadedBookIds.contains(it.id) } ?: true

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سورة ${surah.shortName} • الآية ${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "صفحة ${ArabicNormalizer.toArabicDigits(ayah.page)} • الجزء ${ArabicNormalizer.toArabicDigits(ayah.juz)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onMarkStoppedHere,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isStoppedHere) TadabburColors.GoldPrimary else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (isStoppedHere) TadabburColors.EmeraldDark else MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isStoppedHere) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isStoppedHere) "موضع توقفك" else "حفظ التوقف هنا",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Uthmani Verse Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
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

        // Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onPlayAyah,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("تلاوة", style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = onAddJournal,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("تدوين التخلّق", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "علامة مرجعية",
                    tint = TadabburColors.GoldDark
                )
            }
            IconButton(onClick = {
                val share = buildString {
                    appendLine("${ayah.textUthmani} ﴿${surah.shortName}: ${ayah.numberInSurah}﴾")
                    if (passage != null && displayedBook != null) {
                        appendLine()
                        appendLine("— من كتاب «${displayedBook.title}» (${displayedBook.author}):")
                        appendLine(passage.text.take(900))
                    }
                }
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, share)
                        },
                        "مشاركة الآية والتدبر"
                    )
                )
            }) {
                Icon(Icons.Rounded.Share, contentDescription = "مشاركة")
            }
        }

        // ─── مفتاح التبديل: التدبر المنهجي الجاهز (الافتراضي) ← مقابل → تصفّح الكتب (٢٦ كتاباً) ───
        val tadabburPinchMod = if (onPreviewTadabburFont != null && onCommitTadabburFont != null) {
            Modifier.pinchToZoomFont(
                currentFontSizeSp = tadabburFontSizeSp,
                minSp = 12f,
                maxSp = 32f,
                onPreviewFontSize = onPreviewTadabburFont,
                onCommitFontSize = onCommitTadabburFont,
                onPinchActiveChanged = { onTadabburPinchActive?.invoke(it) }
            )
        } else {
            Modifier
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = inspectorMode == 0,
                onClick = { inspectorMode = 0 },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text(
                        text = "التدبر المنهجي الجاهز",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = inspectorMode == 1,
                onClick = { inspectorMode = 1 },
                leadingIcon = {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text(
                        text = "الكتب (${ArabicNormalizer.toArabicDigits(books.size)})",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }

        if (inspectorMode == 0) {
            IntegratedAyahTadabburDossier(
                surah = surah,
                ayah = ayah,
                comparedBooksMap = comparedBooksMap,
                isComparing = isComparing,
                isDark = isDark,
                tadabburFontSizeSp = tadabburFontSizeSp,
                content = bundledContent,
                onOpenFullBook = { bookId ->
                    onSelectBook(bookId)
                    inspectorMode = 1
                },
                onAddJournal = onAddJournal,
                modifier = tadabburPinchMod
            )
        } else {
        // ─── المراحل الأربع لتصفّح كتب التفسير والتدبر ───
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "مراحل مدارسة الآية (الإجمالي ← الأثر ← اللغة والبلاغة ← المتأخرة):",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MethodologyStage.entries, key = { it.name }) { stage ->
                    val sel = stage == activeStage
                    FilterChip(
                        selected = sel,
                        onClick = {
                            activeStage = stage
                            val firstInStage = books.firstOrNull { it.stageEnum == stage && (it.bundledOffline || downloadedBookIds.contains(it.id)) }
                                ?: books.firstOrNull { it.stageEnum == stage }
                            if (firstInStage != null) onSelectBook(firstInStage.id)
                        },
                        label = {
                            Text(
                                text = stage.shortTabAr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    )
                }
            }
            Text(
                text = activeStage.subtitleAr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Books inside the selected Methodology Stage
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stageBooks, key = { it.id }) { book ->
                val sel = book.id == displayedBook?.id
                val acc = TadabburColors.parseHex(book.accentHex)
                val isOffline = book.bundledOffline || downloadedBookIds.contains(book.id)
                val hasText = comparedBooksMap[book.id] != null
                Surface(
                    modifier = Modifier.clickable {
                        onSelectBook(book.id)
                        if (!isOffline && !hasText) {
                            onLoadBookOnDemand?.invoke(book.id)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) acc else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (sel) acc else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isOffline && !hasText) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = "متاح للتحميل",
                                tint = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = book.shortTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Verbatim Book Content Box (independent 2-finger pinch-to-zoom for Tadabbur text!)
        if (displayedBook != null) {
            val pinchMod = if (onPreviewTadabburFont != null && onCommitTadabburFont != null) {
                Modifier.pinchToZoomFont(
                    currentFontSizeSp = tadabburFontSizeSp,
                    minSp = 12f,
                    maxSp = 32f,
                    onPreviewFontSize = onPreviewTadabburFont,
                    onCommitFontSize = onCommitTadabburFont,
                    onPinchActiveChanged = { onTadabburPinchActive?.invoke(it) }
                )
            } else {
                Modifier
            }
            Surface(
                modifier = pinchMod,
                shape = RoundedCornerShape(16.dp),
                color = TadabburColors.softTint(activeAccent, isDark),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayedBook.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = activeAccent
                            )
                            Text(
                                text = "${displayedBook.author} • ${displayedBook.schoolTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (passage != null && passage.endAyah > passage.startAyah) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = activeAccent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "مقطع ${ArabicNormalizer.toArabicDigits(passage.startAyah)}–${ArabicNormalizer.toArabicDigits(passage.endAyah)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (displayedBook.methodologyRole.isNotBlank()) {
                        Text(
                            text = "✦ موقعه في المنهج: ${displayedBook.methodologyRole}",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeAccent.copy(alpha = 0.9f)
                        )
                    }

                    if (displayedBook.cautionNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFFB300).copy(alpha = 0.15f),
                            border = BorderStroke(0.8.dp, Color(0xFFD49B00).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "⚠ ${displayedBook.cautionNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = activeAccent.copy(alpha = 0.2f))

                    val isLoadingThisOnDemand = loadingOnDemandBookId == displayedBook.id
                    val isDownloadingThis = downloadingBookId == displayedBook.id

                    if (isDownloadingThis) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "جاري تحميل «${displayedBook.shortTitle}» كاملاً للاستخدام أوفلاين (${(bookDownloadProgress * 100).toInt()}%)...",
                                style = MaterialTheme.typography.labelMedium,
                                color = activeAccent
                            )
                            LinearProgressIndicator(
                                progress = { bookDownloadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if ((isComparing && isDisplayedOffline && passage == null) || isLoadingThisOnDemand) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("جاري قراءة النص الموثّق من «${displayedBook.shortTitle}»...", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (passage != null) {
                        Text(
                            text = passage.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = tadabburFontSizeSp.sp,
                                lineHeight = (tadabburFontSizeSp * 1.75f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!isDisplayedOffline && onDownloadBookOffline != null) {
                            OutlinedButton(
                                onClick = { onDownloadBookOffline(displayedBook.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تحميل «${displayedBook.shortTitle}» كاملاً للعمل أوفلاين")
                            }
                        }
                    } else if (!isDisplayedOffline) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "«${displayedBook.title}» من الموسوعات التفسيرية الإضافية المذكورة في درس د. أحمد عبد المنعم. يمكنك جلب تفسير هذه السورة فوراً أو تحميل الموسوعة كاملة للعمل أوفلاين:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (onLoadBookOnDemand != null) {
                                    Button(
                                        onClick = { onLoadBookOnDemand(displayedBook.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("عرض هذه الآية الآن", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (onDownloadBookOffline != null) {
                                    OutlinedButton(
                                        onClick = { onDownloadBookOffline(displayedBook.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("تحميل أوفلاين", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "هذا الموضع غير مشمول في النسخة المنشورة من «${displayedBook.shortTitle}» (مثال: بعض الآيات ليس لها سبب نزول خاص أو قراءة خلافية أو لفظ غريب). انتقل إلى كتاب آخر في هذه المرحلة أو المراحل الأخرى أعلاه.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Muayashah & Takhalluq reflection prompt
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = TadabburColors.GoldPrimary.copy(alpha = 0.12f),
            border = BorderStroke(0.8.dp, TadabburColors.GoldDark.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "معادلة المعايشة والتخلّق",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TadabburColors.GoldDark
                    )
                    Text(
                        text = "بعد فهم المفردة والأثر والبلاغة: ما واقع نزولها؟ وما همّك واحتياجك فيها اليوم؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onAddJournal) {
                    Text("دوّن الآن")
                }
            }
        }
        } // end inspectorMode == 1

        // User's Personal Journal notes on this Ayah
        if (ayahNotes.isNotEmpty()) {
            Text(
                text = "وقفات المعايشة المسجلة على هذه الآية:",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            ayahNotes.forEach { note ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(note.title, style = MaterialTheme.typography.titleSmall)
                        Text(note.content, style = MaterialTheme.typography.bodySmall)
                        if (note.realityAndConcern.isNotBlank()) {
                            Text("واقع التلقي والهمّ: ${note.realityAndConcern}", style = MaterialTheme.typography.labelSmall, color = TadabburColors.GoldDark)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesVerificationSheet(
    manifest: SourcesManifest,
    verifiedChecksums: Map<String, Boolean>,
    isVerifying: Boolean,
    onRunVerification: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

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
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = TadabburColors.AhmedGreen
                )
                Text(
                    text = "توثيق المصادر والتحقق من صحة النصوص",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            val bundledCount = manifest.books.count { it.bundledOffline }
            val expandableCount = manifest.books.size - bundledCount

            Text(
                text = "جميع النصوص القرآنية والكتب المدمجة (${ArabicNormalizer.toArabicDigits(bundledCount)} كتاباً أوفلاين) بالإضافة إلى ${ArabicNormalizer.toArabicDigits(expandableCount)} موسوعة قابلة للتحميل، منقولة حرفياً من مستودعات مفتوحة موثّقة بدون أي تلخيص آلي. يمكنك فحص البصمة الرقمية SHA-256 لكل ملف مدمج على جهازك الآن.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onRunVerification,
                enabled = !isVerifying,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("جاري فحص البصمات الرقمية (SHA-256)...")
                } else {
                    Icon(Icons.Rounded.Verified, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فحص سلامة المصحف وجميع الكتب المدمجة (${ArabicNormalizer.toArabicDigits(bundledCount)} كتاباً)")
                }
            }

            // Quran Uthmani Card
            val qOk = verifiedChecksums["quran_uthmani"]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(manifest.quranSource.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (qOk == true) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "مطابق", tint = TadabburColors.AhmedGreen)
                        }
                    }
                    Text(
                        text = "المصدر: ${manifest.quranSource.apiSource}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${ArabicNormalizer.toArabicDigits(manifest.quranSource.surahCount)} سورة • ${ArabicNormalizer.toArabicDigits(manifest.quranSource.ayahCount)} آية • ${ArabicNormalizer.toArabicDigits(manifest.quranSource.pageCount)} صفحة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "SHA-256: ${manifest.quranSource.sha256.take(24)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // All 26 Books (Bundled + Expandable)
            manifest.books.forEach { book ->
                val ok = verifiedChecksums[book.id]
                val accent = TadabburColors.parseHex(book.accentHex)
                val sizeMb = if (book.compressedBytes > 0) String.format("%.2f MB", book.compressedBytes / (1024.0 * 1024.0)) else "تحميل عند الطلب"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                modifier = Modifier.weight(1f)
                            )
                            if (ok == true) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "مطابق", tint = TadabburColors.AhmedGreen, modifier = Modifier.size(18.dp))
                            } else if (!book.bundledOffline) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = "قابل للتحميل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("${book.author} • ${book.stageEnum.shortTabAr}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (book.bundledOffline) {
                                "مدمج أوفلاين • ${ArabicNormalizer.toArabicDigits(book.coveredSurahs)} سورة • ${ArabicNormalizer.toArabicDigits(book.coveredAyahs)} آية • $sizeMb"
                            } else {
                                "موسوعة قابلة للتحميل أوفلاين من المستودع الموثّق (${book.sourceSlug})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (book.sha256.isNotBlank()) "SHA-256: ${book.sha256.take(18)}..." else "تحقق تلقائي عند التحميل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(book.sourceRepoUrl)))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("المستودع المصدري", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(3.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SurahOrnamentalBanner(
    surah: Surah,
    bismillah: String,
    compact: Boolean = false,
    palette: ReaderPalette? = null,
    modifier: Modifier = Modifier
) {
    val activePalette = palette ?: ReadingTheme.PARCHMENT.toPalette()
    val bannerHeight = if (compact) 46.dp else 56.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Authentic vector illuminated Madinah Mushaf Surah cartouche (crisp at all DPIs)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val primary = activePalette.bannerPrimary
                val fillTint = activePalette.bannerSecondary
                val paper = activePalette.surface
                val strokeOuter = 1.25.dp.toPx()
                val strokeInner = 0.75.dp.toPx()
                val inset = 3.2.dp.toPx()
                val corner = 6.dp.toPx()

                // Soft tinted horizontal cartouche band
                drawRoundRect(
                    color = fillTint,
                    topLeft = Offset(0f, 0f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(corner, corner)
                )

                // Outer & inner hairline rectangular borders
                drawRoundRect(
                    color = primary.copy(alpha = 0.85f),
                    topLeft = Offset(strokeOuter / 2f, strokeOuter / 2f),
                    size = Size(w - strokeOuter, h - strokeOuter),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokeOuter)
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.42f),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f),
                    style = Stroke(width = strokeInner)
                )

                // Subtle arabesque diamond motif across left & right wings
                val wingStep = 14.dp.toPx()
                val cy = h / 2f
                val dR = (h * 0.24f).coerceAtMost(9.dp.toPx())
                val medallionHalfW = (w * 0.30f).coerceIn(78.dp.toPx(), 132.dp.toPx())
                val leftEnd = (w / 2f - medallionHalfW - 6.dp.toPx()).coerceAtLeast(inset + dR)
                val rightStart = (w / 2f + medallionHalfW + 6.dp.toPx()).coerceAtMost(w - inset - dR)

                fun drawWingDiamonds(startX: Float, endX: Float) {
                    var x = startX + dR + 4.dp.toPx()
                    while (x + dR < endX) {
                        val p = Path().apply {
                            moveTo(x, cy - dR)
                            lineTo(x + dR * 0.85f, cy)
                            lineTo(x, cy + dR)
                            lineTo(x - dR * 0.85f, cy)
                            close()
                        }
                        drawPath(p, color = primary.copy(alpha = 0.16f))
                        drawPath(p, color = primary.copy(alpha = 0.42f), style = Stroke(width = 0.7.dp.toPx()))
                        drawCircle(
                            color = primary.copy(alpha = 0.55f),
                            radius = 1.3.dp.toPx(),
                            center = Offset(x, cy)
                        )
                        x += wingStep
                    }
                }
                drawWingDiamonds(inset + 2.dp.toPx(), leftEnd)
                drawWingDiamonds(rightStart, w - inset - 2.dp.toPx())

                // Centered scalloped / pointed Mushaf medallion filled with clean page surface
                val cx = w / 2f
                val mTop = 2.5.dp.toPx()
                val mBot = h - 2.5.dp.toPx()
                val mLeft = cx - medallionHalfW
                val mRight = cx + medallionHalfW
                val tipOffset = 10.dp.toPx()

                val medallion = Path().apply {
                    moveTo(mLeft, cy)
                    cubicTo(mLeft + tipOffset, mTop, mLeft + tipOffset * 2.2f, mTop, cx, mTop)
                    cubicTo(mRight - tipOffset * 2.2f, mTop, mRight - tipOffset, mTop, mRight, cy)
                    cubicTo(mRight - tipOffset, mBot, mRight - tipOffset * 2.2f, mBot, cx, mBot)
                    cubicTo(mLeft + tipOffset * 2.2f, mBot, mLeft + tipOffset, mBot, mLeft, cy)
                    close()
                }
                drawPath(medallion, color = paper)
                drawPath(medallion, color = primary.copy(alpha = 0.9f), style = Stroke(width = 1.25.dp.toPx()))

                // Small decorative dots flanking the medallion tips
                drawCircle(color = primary.copy(alpha = 0.75f), radius = 2.dp.toPx(), center = Offset(mLeft - 4.dp.toPx(), cy))
                drawCircle(color = primary.copy(alpha = 0.75f), radius = 2.dp.toPx(), center = Offset(mRight + 4.dp.toPx(), cy))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = surah.name,
                    fontFamily = EditorialFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 18.sp else 21.sp,
                    color = activePalette.bannerText,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                if (!compact) {
                    Text(
                        text = "${surah.revelationArabic} • ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية • ص ${ArabicNormalizer.toArabicDigits(surah.startPage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = activePalette.metaInk,
                        maxLines = 1
                    )
                }
            }
        }

        if (surah.number != 1 && surah.number != 9) {
            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
            Text(
                text = bismillah,
                fontFamily = QuranFontFamily,
                fontSize = if (compact) 21.sp else 24.sp,
                color = activePalette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/**
 * Optional delicate double-hairline Mushaf page frame with corner diamond accents
 * (matches the optional classic green/Madani printed Mushaf margin border).
 */
@Composable
fun MushafPageFrameOverlay(
    showFrame: Boolean,
    palette: ReaderPalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        if (showFrame) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val outerPad = 5.dp.toPx()
                val innerPad = 8.5.dp.toPx()
                val strokeColor = palette.frameStroke
                val w = size.width
                val h = size.height

                drawRoundRect(
                    color = strokeColor.copy(alpha = 0.78f),
                    topLeft = Offset(outerPad, outerPad),
                    size = Size(w - outerPad * 2f, h - outerPad * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawRoundRect(
                    color = strokeColor.copy(alpha = 0.36f),
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(w - innerPad * 2f, h - innerPad * 2f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = Stroke(width = 0.65.dp.toPx())
                )

                // Subtle corner diamonds
                val cR = 2.6.dp.toPx()
                val corners = listOf(
                    Offset(outerPad, outerPad),
                    Offset(w - outerPad, outerPad),
                    Offset(outerPad, h - outerPad),
                    Offset(w - outerPad, h - outerPad)
                )
                corners.forEach { c ->
                    drawCircle(color = strokeColor.copy(alpha = 0.85f), radius = cR, center = c)
                }
            }
        }
        content()
    }
}

/**
 * Visual 5-Theme Printed Mushaf Colorway Picker (shows paper color + cartouche tint + ink preview).
 */
@Composable
fun MushafThemeSwatchPicker(
    selectedTheme: ReadingTheme,
    onSelectTheme: (ReadingTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ReadingTheme.entries, key = { it.name }) { theme ->
            val p = theme.toPalette()
            val selected = theme == selectedTheme
            Column(
                modifier = Modifier
                    .width(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTheme(theme) }
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Mini Mushaf page thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(p.surface)
                        .border(0.8.dp, p.frameStroke.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                        .padding(6.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Mini Surah cartouche bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(p.bannerSecondary)
                                .border(0.8.dp, p.bannerPrimary, RoundedCornerShape(3.dp))
                        )
                        // Mini Quran lines preview
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(p.ink.copy(alpha = 0.65f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(p.ink.copy(alpha = 0.5f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(p.ayahRosette.copy(alpha = 0.7f))
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(15.dp)
                        )
                    }
                }
                Text(
                    text = theme.labelAr,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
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
    books: List<TadabburBookMeta>,
    defaultBookId: String,
    existingEntry: JournalEntry? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, actionPlan: String, bookId: String) -> Unit
) {
    var title by remember { mutableStateOf(existingEntry?.title ?: "") }
    var content by remember { mutableStateOf(existingEntry?.content ?: "") }
    var actionPlan by remember { mutableStateOf(existingEntry?.actionPlan ?: "") }
    var bookId by remember { mutableStateOf(existingEntry?.sourceBookId ?: defaultBookId) }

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
                Text("المصدر المرتبط:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(books, key = { it.id }) { b ->
                        FilterChip(
                            selected = bookId == b.id,
                            onClick = { bookId = b.id },
                            label = { Text(b.shortTitle, style = MaterialTheme.typography.labelSmall) }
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
                    label = { Text("تأملك وتدبرك للآية أو المقطع...") },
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
                        onSave(title, content, actionPlan, bookId)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) {
                Text("حفظ في دفتري")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AddLectureDialog(
    surahs: List<Surah>,
    scholars: List<ScholarProfile>,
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
    var selectedScholarId by remember { mutableStateOf(scholars.firstOrNull()?.id ?: "ahmed_abdelmoneim") }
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
                Text("الشيخ / العالم:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scholars, key = { it.id }) { sc ->
                        FilterChip(
                            selected = selectedScholarId == sc.id,
                            onClick = { selectedScholarId = sc.id },
                            label = { Text(sc.shortName, style = MaterialTheme.typography.labelSmall) }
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
                    label = { Text("اسم السلسلة") },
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
                            selectedScholarId,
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
