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
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.ui.MainUiState
import com.tadabbur.quran.ui.components.JournalEditorDialog
import com.tadabbur.quran.ui.theme.QuranFontFamily
import com.tadabbur.quran.ui.theme.TadabburColors

private enum class JournalTab(val label: String) {
    NOTES("دفتري التدبري"),
    BOOKMARKS("العلامات المرجعية")
}

@Composable
fun JournalScreen(
    uiState: MainUiState,
    content: BundledContent,
    onOpenSurah: (Int, Int) -> Unit,
    onSaveJournal: (existingId: String?, surah: Int, ayah: Int, title: String, body: String, action: String, lens: ScholarLens) -> Unit,
    onDeleteJournal: (String) -> Unit,
    onRemoveBookmark: (Int, Int) -> Unit,
    onBuildExportText: () -> String
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(JournalTab.NOTES) }
    var search by remember { mutableStateOf("") }
    var lensFilter by remember { mutableStateOf<String?>(null) }

    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showNewEntryDialog by remember { mutableStateOf(false) }

    val norm = remember(search) { ArabicNormalizer.normalizeForSearch(search) }
    val filteredNotes = remember(uiState.journal, lensFilter, norm) {
        uiState.journal.filter { entry ->
            val matchLens = lensFilter == null || entry.scholarLensId == lensFilter
            val matchText = if (norm.isBlank()) true else {
                ArabicNormalizer.normalizeForSearch(entry.title).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(entry.content).contains(norm) ||
                    ArabicNormalizer.normalizeForSearch(entry.actionPlan).contains(norm)
            }
            matchLens && matchText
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
                Text("دفتري وعلاماتي", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "تأملاتك وخواطرك التدبرية محفوظة محلياً على جهازك",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (uiState.journal.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val export = onBuildExportText()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, export)
                            }
                            context.startActivity(Intent.createChooser(intent, "تصدير دفتر التدبر"))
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeTab == JournalTab.NOTES,
                onClick = { activeTab = JournalTab.NOTES },
                label = { Text("${JournalTab.NOTES.label} (${ArabicNormalizer.toArabicDigits(uiState.journal.size)})") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeTab == JournalTab.BOOKMARKS,
                onClick = { activeTab = JournalTab.BOOKMARKS },
                label = { Text("${JournalTab.BOOKMARKS.label} (${ArabicNormalizer.toArabicDigits(uiState.bookmarks.size)})") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        if (activeTab == JournalTab.NOTES) {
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
                        selected = lensFilter == null,
                        onClick = { lensFilter = null },
                        label = { Text("كل العدسات") }
                    )
                }
                items(ScholarLens.entries) { lens ->
                    FilterChip(
                        selected = lensFilter == lens.id,
                        onClick = { lensFilter = lens.id },
                        label = { Text(lens.shortTitle) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = TadabburColors.GoldDark,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "ابدأ دفتر تدبرك الشخصي",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "دوّن ما يفتح الله به على قلبك أثناء القراءة أو الاستماع للمحاضرات واربطه بالآية والسورة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showNewEntryDialog = true }) {
                            Text("إضافة أول وقفة تدبرية")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { entry ->
                        val lens = ScholarLens.fromId(entry.scholarLensId)
                        val accent = TadabburColors.lensAccent(lens)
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
                                            text = "سورة ${surah?.shortName ?: entry.surahNumber}: ${ArabicNormalizer.toArabicDigits(entry.ayahNumber)} • ${lens.shortTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { editingEntry = entry },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteJournal(entry.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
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
        } else {
            // Bookmarks Tab
            if (uiState.bookmarks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = TadabburColors.GoldDark,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("لا توجد علامات مرجعية بعد", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "اضغط على أيقونة العلامة بجانب أي آية في المصحف لحفظها هنا.",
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
                                        text = "سورة ${surah?.shortName ?: bm.surahNumber} • الآية ${ArabicNormalizer.toArabicDigits(bm.ayahNumber)}",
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
                                    Text(
                                        text = ayah.textUthmani,
                                        fontFamily = QuranFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 36.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewEntryDialog) {
        val lastSurahNum = uiState.settings.lastSurahNumber
        val lastAyahNum = uiState.settings.lastAyahNumber
        val lastSurahName = content.quran.surahs.getOrNull(lastSurahNum - 1)?.shortName ?: "الفاتحة"
        JournalEditorDialog(
            initialSurahNumber = lastSurahNum,
            initialAyahNumber = lastAyahNum,
            surahName = lastSurahName,
            onDismiss = { showNewEntryDialog = false },
            onSave = { title, body, action, lens ->
                onSaveJournal(null, lastSurahNum, lastAyahNum, title, body, action, lens)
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
            existingEntry = entry,
            onDismiss = { editingEntry = null },
            onSave = { title, body, action, lens ->
                onSaveJournal(entry.id, entry.surahNumber, entry.ayahNumber, title, body, action, lens)
                editingEntry = null
            }
        )
    }
}
