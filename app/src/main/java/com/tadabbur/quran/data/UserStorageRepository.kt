package com.tadabbur.quran.data

import android.content.Context
import android.net.Uri
import com.tadabbur.quran.model.AppSettings
import com.tadabbur.quran.model.BookmarkItem
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.model.Lecture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class UserStorageRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val journalFile get() = File(context.filesDir, "user_journal.json")
    private val bookmarksFile get() = File(context.filesDir, "user_bookmarks.json")
    private val userLecturesFile get() = File(context.filesDir, "user_lectures.json")
    private val settingsFile get() = File(context.filesDir, "app_settings.json")
    private val localLecturesAudioDir: File
        get() = File(context.filesDir, "lecture_audio").apply { mkdirs() }

    suspend fun loadJournal(): List<JournalEntry> = withContext(Dispatchers.IO) {
        readJsonOrDefault(journalFile) { emptyList() }
    }

    suspend fun saveJournal(entries: List<JournalEntry>) = withContext(Dispatchers.IO) {
        writeJsonAtomic(journalFile, entries)
    }

    suspend fun loadBookmarks(): List<BookmarkItem> = withContext(Dispatchers.IO) {
        readJsonOrDefault(bookmarksFile) { emptyList() }
    }

    suspend fun saveBookmarks(items: List<BookmarkItem>) = withContext(Dispatchers.IO) {
        writeJsonAtomic(bookmarksFile, items)
    }

    suspend fun loadUserLectures(): List<Lecture> = withContext(Dispatchers.IO) {
        readJsonOrDefault(userLecturesFile) { emptyList() }
    }

    suspend fun saveUserLectures(lectures: List<Lecture>) = withContext(Dispatchers.IO) {
        writeJsonAtomic(userLecturesFile, lectures)
    }

    suspend fun loadSettings(): AppSettings = withContext(Dispatchers.IO) {
        readJsonOrDefault(settingsFile) { AppSettings() }
    }

    private val fileLock = Any()

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        writeJsonAtomic(settingsFile, settings)
    }

    fun saveSettingsBlocking(settings: AppSettings) {
        runCatching { writeJsonAtomic(settingsFile, settings) }
    }

    /**
     * Copies a user-selected audio file from a content URI into private app storage
     * so it remains playable offline permanently without losing URI permissions.
     */
    suspend fun copyAudioToOfflineStorage(uri: Uri, lectureId: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeId = lectureId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val dest = File(localLecturesAudioDir, "${safeId}_${System.currentTimeMillis()}.audio")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                dest.absolutePath
            }.getOrNull()
        }

    fun formatJournalForExport(entries: List<JournalEntry>, surahNameLookup: (Int) -> String): String {
        if (entries.isEmpty()) return "دفتر التدبر فارغ حالياً."
        val sb = StringBuilder()
        sb.appendLine("═══ دفتر تدبر القرآن الكريم ═══")
        sb.appendLine("عدد الوقفات: ${entries.size}")
        sb.appendLine()
        entries.forEachIndexed { idx, entry ->
            sb.appendLine("${idx + 1}. ${entry.title}")
            sb.appendLine("   السورة: ${surahNameLookup(entry.surahNumber)} — الآية: ${entry.ayahNumber}")
            sb.appendLine("   ${entry.content}")
            if (entry.actionPlan.isNotBlank()) {
                sb.appendLine("   ✦ خطوة عملية: ${entry.actionPlan}")
            }
            sb.appendLine("────────────────────────")
        }
        return sb.toString()
    }

    private inline fun <reified T> readJsonOrDefault(file: File, defaultProvider: () -> T): T {
        return synchronized(fileLock) {
            if (!file.exists()) return@synchronized defaultProvider()
            runCatching {
                json.decodeFromString<T>(file.readText(Charsets.UTF_8))
            }.getOrElse { defaultProvider() }
        }
    }

    private inline fun <reified T> writeJsonAtomic(file: File, data: T) {
        synchronized(fileLock) {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(data), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText(Charsets.UTF_8), Charsets.UTF_8)
                temp.delete()
            }
        }
    }
}
