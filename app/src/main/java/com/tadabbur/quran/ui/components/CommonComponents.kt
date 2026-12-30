package com.tadabbur.quran.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SourcesManifest
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TadabburBookMeta
import com.tadabbur.quran.model.TadabburPassage
import com.tadabbur.quran.ui.theme.EditorialFontFamily
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (compact) {
            // Traditional calm Madinah Mushaf golden cartouche (no loud dark green bar!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TadabburColors.GoldPrimary.copy(alpha = 0.14f))
                    .border(1.dp, TadabburColors.GoldDark.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(vertical = 6.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✦  ${surah.name}  ✦",
                    fontFamily = EditorialFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val gradient = Brush.horizontalGradient(
                colors = listOf(
                    TadabburColors.EmeraldDark,
                    TadabburColors.EmeraldPrimary,
                    TadabburColors.EmeraldDark
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(gradient)
                    .border(1.3.dp, TadabburColors.GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .padding(vertical = 14.dp, horizontal = 14.dp),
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
                        text = "${surah.revelationArabic}  •  ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية  •  الجزء ${ArabicNormalizer.toArabicDigits(surah.startJuz)}  •  ص ${ArabicNormalizer.toArabicDigits(surah.startPage)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TadabburColors.GoldPrimary
                    )
                }
            }
        }

        if (surah.number != 1 && surah.number != 9) {
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            Text(
                text = bismillah,
                fontFamily = QuranFontFamily,
                fontSize = if (compact) 20.sp else 24.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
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
