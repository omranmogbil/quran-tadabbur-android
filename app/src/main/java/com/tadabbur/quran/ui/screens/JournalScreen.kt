package com.tadabbur.quran.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class JournalTab(val label: String) {
    NOTES("دفتري التدبري"),
    BOOKMARKS("العلامات المرجعية"),
    STOPS("مواضع التوقف")
}

@Composable
fun JournalScreen(
    uiState: MainUiState,
    content: BundledContent,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenMushafPage: (Int, Int, Int) -> Unit,
    onSaveJournal: (existingId: String?, surah: Int, ayah: Int, title: String, body: String, action: String, bookId: String) -> Unit,
    onDeleteJournal: (String) -> Unit,
    onRemoveBookmark: (Int, Int) -> Unit,
    onBuildExportText: () -> String
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(JournalTab.NOTES) }
    var search by remember { mutableStateOf("") }
    var bookFilter by remember { mutableStateOf<String?>(null) }

    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showNewEntryDialog by remember { mutableStateOf(false) }

    val bookById = remember(content.manifest.books) { content.manifest.books.associateBy { it.id } }
    val norm = remember(search) { ArabicNormalizer.normalizeForSearch(search) }
    val filteredNotes = remember(uiState.journal, bookFilter, norm) {
        uiState.journal.filter { entry ->
            val matchBook = bookFilter == null || entry.sourceBookId == bookFilter
            val matchText = if (norm.isBlank()) true else {
                ArabicNormalizer.normalizeForSearch(entry.title).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(entry.content).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(entry.actionPlan).contains(norm)
            }
            matchBook && matchText
        }
    }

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
                Text("دفتري وتوقفاتي", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "خواطرك وعلاماتك ومواضع التوقف محفوظة محلياً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (uiState.journal.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val export = onBuildExportText()
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, export)
                                    },
                                    "تصدير دفتر التدبر"
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "تصدير الدفتر")
                    }
                }
                FilledTonalButton(
                    onClick = { showNewEntryDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تدوين")
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = activeTab == JournalTab.NOTES,
                onClick = { activeTab = JournalTab.NOTES },
                label = { Text("دفتري (${ArabicNormalizer.toArabicDigits(uiState.journal.size)})", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeTab == JournalTab.BOOKMARKS,
                onClick = { activeTab = JournalTab.BOOKMARKS },
                label = { Text("علاماتي (${ArabicNormalizer.toArabicDigits(uiState.bookmarks.size)})", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeTab == JournalTab.STOPS,
                onClick = { activeTab = JournalTab.STOPS },
                label = { Text("توقفاتي (${ArabicNormalizer.toArabicDigits(uiState.settings.recentStops.size)})", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        when (activeTab) {
            JournalTab.NOTES -> {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث في خواطرك وتدبراتك الشخصية...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = bookFilter == null,
                            onClick = { bookFilter = null },
                            label = { Text("كل المصادر") }
                        )
                    }
                    items(content.manifest.books, key = { it.id }) { b ->
                        FilterChip(
                            selected = bookFilter == b.id,
                            onClick = { bookFilter = b.id },
                            label = { Text(b.shortTitle) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (filteredNotes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(48.dp))
                            Text("ابدأ دفتر تدبرك الشخصي", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "دوّن ما يفتح الله به على قلبك أثناء القراءة واربطه بالآية والمقطع.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { showNewEntryDialog = true }) { Text("إضافة أول وقفة تدبرية") }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredNotes, key = { it.id }) { entry ->
                            val bMeta = bookById[entry.sourceBookId]
                            val accent = bMeta?.let { TadabburColors.parseHex(it.accentHex) } ?: TadabburColors.EmeraldPrimary
                            val surah = content.quran.surahs.getOrNull(entry.surahNumber - 1)

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(entry.surahNumber, entry.ayahNumber) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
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
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = accent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "سورة ${surah?.shortName ?: entry.surahNumber}: ${ArabicNormalizer.toArabicDigits(entry.ayahNumber)} • ${bMeta?.shortTitle ?: "شخصي"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { editingEntry = entry }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDeleteJournal(entry.id) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                                    if (entry.actionPlan.isNotBlank()) {
                                        Text(
                                            text = "✦ التطبيق: ${entry.actionPlan}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            JournalTab.BOOKMARKS -> {
                if (uiState.bookmarks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(48.dp))
                            Text("لا توجد علامات مرجعية بعد", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(uiState.bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
                            val surah = content.quran.surahs.getOrNull(bm.surahNumber - 1)
                            val ayah = surah?.ayahs?.getOrNull(bm.ayahNumber - 1)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(bm.surahNumber, bm.ayahNumber) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سورة ${surah?.shortName ?: bm.surahNumber} • الآية ${ArabicNormalizer.toArabicDigits(bm.ayahNumber)} • ص ${ArabicNormalizer.toArabicDigits(bm.pageNumber)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = { onRemoveBookmark(bm.surahNumber, bm.ayahNumber) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.BookmarkRemove, contentDescription = "إزالة", tint = TadabburColors.GoldDark)
                                        }
                                    }
                                    if (ayah != null) {
                                        Text(ayah.textUthmani, fontFamily = QuranFontFamily, fontSize = 20.sp, lineHeight = 36.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            JournalTab.STOPS -> {
                if (uiState.settings.recentStops.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.OutlinedFlag, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(48.dp))
                            Text("لم تحفظ موضع توقف بعد", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "اضغط على أيقونة العلم ⚑ بجانب أي آية أو مقطع أو داخل صفحة المصحف لحفظ موضع توقفك والعودة إليه فوراً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(uiState.settings.recentStops) { stop ->
                            val surah = content.quran.surahs.getOrNull(stop.surahNumber - 1)
                            val isCurrent = uiState.settings.stoppedAyah == stop
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    if (isCurrent) 1.5.dp else 1.dp,
                                    if (isCurrent) TadabburColors.GoldDark else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = TadabburColors.GoldDark, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "سورة ${surah?.shortName ?: stop.surahNumber} • الآية ${ArabicNormalizer.toArabicDigits(stop.ayahNumber)}",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Text(
                                            text = "ص ${ArabicNormalizer.toArabicDigits(stop.pageNumber)} • ج ${ArabicNormalizer.toArabicDigits(stop.juzNumber)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { onOpenSurah(stop.surahNumber, stop.ayahNumber) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("فتح بالمقاطع") }
                                        OutlinedButton(
                                            onClick = { onOpenMushafPage(stop.pageNumber, stop.surahNumber, stop.ayahNumber) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("فتح بالصفحة") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewEntryDialog) {
        val lastSurahNum = uiState.settings.stoppedAyah?.surahNumber ?: uiState.settings.lastSurahNumber
        val lastAyahNum = uiState.settings.stoppedAyah?.ayahNumber ?: uiState.settings.lastAyahNumber
        val lastSurahName = content.quran.surahs.getOrNull(lastSurahNum - 1)?.shortName ?: "الفاتحة"
        JournalEditorDialog(
            initialSurahNumber = lastSurahNum,
            initialAyahNumber = lastAyahNum,
            surahName = lastSurahName,
            books = content.manifest.books,
            defaultBookId = uiState.settings.selectedBookId,
            onDismiss = { showNewEntryDialog = false },
            onSave = { title, body, action, bookId ->
                onSaveJournal(null, lastSurahNum, lastAyahNum, title, body, action, bookId)
                showNewEntryDialog = false
            }
        )
    }

    editingEntry?.let { entry ->
        val sName = content.quran.surahs.getOrNull(entry.surahNumber - 1)?.shortName ?: "سورة ${entry.surahNumber}"
        JournalEditorDialog(
            initialSurahNumber = entry.surahNumber,
            initialAyahNumber = entry.ayahNumber,
            surahName = sName,
            books = content.manifest.books,
            defaultBookId = entry.sourceBookId,
            existingEntry = entry,
            onDismiss = { editingEntry = null },
            onSave = { title, body, action, bookId ->
                onSaveJournal(entry.id, entry.surahNumber, entry.ayahNumber, title, body, action, bookId)
                editingEntry = null
            }
        )
    }
}
