package com.tadabbur.quran.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tadabbur.quran.audio.AudioPlayerManager
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.AssetsRepository
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.data.UserStorageRepository
import com.tadabbur.quran.model.AppSettings
import com.tadabbur.quran.model.AyahRef
import com.tadabbur.quran.model.BookmarkItem
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.QuranSearchHit
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarLens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class MainTab(val titleAr: String) {
    HOME("الرئيسية"),
    MUSHAF("المصحف"),
    TADABBUR("التدبر"),
    LECTURES("المحاضرات"),
    JOURNAL("دفتري")
}

data class ReaderRoute(
    val surahNumber: Int,
    val targetAyah: Int = 1
)

data class MainUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val content: BundledContent? = null,
    val activeTab: MainTab = MainTab.HOME,
    val readerRoute: ReaderRoute? = null,
    val selectedLectureId: String? = null,
    val journal: List<JournalEntry> = emptyList(),
    val bookmarks: List<BookmarkItem> = emptyList(),
    val userLectures: List<Lecture> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val searchQuery: String = "",
    val searchHits: List<QuranSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val selectedScholarFilter: String? = null,
    val statusToast: String? = null
) {
    val allLectures: List<Lecture>
        get() {
            val bundled = content?.lectures.orEmpty().map { lec ->
                val attached = settings.attachedLectureAudio[lec.id]
                if (attached != null) lec.copy(localAudioPath = attached) else lec
            }
            return userLectures + bundled
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val assetsRepo = AssetsRepository(application)
    private val storageRepo = UserStorageRepository(application)
    val audioManager = AudioPlayerManager(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val audioState: StateFlow<AudioUiState> = audioManager.state

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            try {
                val bundle = assetsRepo.loadAll()
                val journal = storageRepo.loadJournal()
                val bookmarks = storageRepo.loadBookmarks()
                val userLectures = storageRepo.loadUserLectures()
                val settings = storageRepo.loadSettings()
                audioManager.setReciter(settings.selectedReciterId)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        content = bundle,
                        journal = journal.sortedByDescending { e -> e.updatedAtMillis },
                        bookmarks = bookmarks.sortedByDescending { b -> b.createdAtMillis },
                        userLectures = userLectures,
                        settings = settings
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = "حدث خطأ أثناء تحميل بيانات المصحف والتدبر: ${e.message}"
                    )
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, readerRoute = null) }
    }

    fun openSurah(surahNumber: Int, targetAyah: Int = 1) {
        val clampedSurah = surahNumber.coerceIn(1, 114)
        _uiState.update {
            it.copy(
                readerRoute = ReaderRoute(clampedSurah, targetAyah.coerceAtLeast(1)),
                selectedLectureId = null
            )
        }
        updateLastRead(clampedSurah, targetAyah.coerceAtLeast(1))
    }

    fun closeReader() {
        _uiState.update { it.copy(readerRoute = null) }
    }

    fun openLecture(lectureId: String?) {
        _uiState.update { it.copy(selectedLectureId = lectureId) }
    }

    fun openLecturesForScholar(scholarId: String) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.LECTURES,
                readerRoute = null,
                selectedScholarFilter = scholarId
            )
        }
    }

    fun setScholarFilter(scholarId: String?) {
        _uiState.update { it.copy(selectedScholarFilter = scholarId) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val bundle = _uiState.value.content ?: return
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchHits = emptyList(), isSearching = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val results = withContext(Dispatchers.Default) {
                assetsRepo.searchAyahs(bundle, query, limit = 80)
            }
            _uiState.update { it.copy(searchHits = results, isSearching = false) }
        }
    }

    fun updateLastRead(surahNumber: Int, ayahNumber: Int) {
        val updated = _uiState.value.settings.copy(
            lastSurahNumber = surahNumber,
            lastAyahNumber = ayahNumber
        )
        persistSettings(updated)
    }

    fun setReadingTheme(theme: ReadingTheme) {
        persistSettings(_uiState.value.settings.copy(readingTheme = theme))
    }

    fun adjustFontSize(delta: Float) {
        val next = (_uiState.value.settings.quranFontSizeSp + delta).coerceIn(18f, 40f)
        persistSettings(_uiState.value.settings.copy(quranFontSizeSp = next))
    }

    fun toggleContinuousMode() {
        val cur = _uiState.value.settings.mushafContinuousMode
        persistSettings(_uiState.value.settings.copy(mushafContinuousMode = !cur))
    }

    fun selectReciter(reciterId: String) {
        audioManager.setReciter(reciterId)
        persistSettings(_uiState.value.settings.copy(selectedReciterId = reciterId))
    }

    fun toggleLectureCompleted(lectureId: String) {
        val cur = _uiState.value.settings.completedLectureIds
        val next = if (cur.contains(lectureId)) cur - lectureId else cur + lectureId
        persistSettings(_uiState.value.settings.copy(completedLectureIds = next))
    }

    private fun persistSettings(updated: AppSettings) {
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch { storageRepo.saveSettings(updated) }
    }

    fun isBookmarked(surahNumber: Int, ayahNumber: Int): Boolean =
        _uiState.value.bookmarks.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }

    fun toggleBookmark(surahNumber: Int, ayahNumber: Int, label: String = "") {
        val current = _uiState.value.bookmarks
        val exists = current.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        val next = if (exists) {
            current.filterNot { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        } else {
            listOf(
                BookmarkItem(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    label = label,
                    createdAtMillis = System.currentTimeMillis()
                )
            ) + current
        }
        _uiState.update {
            it.copy(
                bookmarks = next,
                statusToast = if (exists) "تمت إزالة العلامة المرجعية" else "تم حفظ الآية في العلامات المرجعية"
            )
        }
        viewModelScope.launch { storageRepo.saveBookmarks(next) }
    }

    fun saveJournalEntry(
        existingId: String?,
        surahNumber: Int,
        ayahNumber: Int,
        scholarLens: ScholarLens,
        title: String,
        content: String,
        actionPlan: String
    ) {
        val now = System.currentTimeMillis()
        val current = _uiState.value.journal
        val next = if (existingId != null) {
            current.map { entry ->
                if (entry.id == existingId) {
                    entry.copy(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        scholarLensId = scholarLens.id,
                        title = title.trim(),
                        content = content.trim(),
                        actionPlan = actionPlan.trim(),
                        updatedAtMillis = now
                    )
                } else entry
            }
        } else {
            listOf(
                JournalEntry(
                    id = UUID.randomUUID().toString(),
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    scholarLensId = scholarLens.id,
                    title = title.trim(),
                    content = content.trim(),
                    actionPlan = actionPlan.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            ) + current
        }.sortedByDescending { it.updatedAtMillis }

        _uiState.update {
            it.copy(
                journal = next,
                statusToast = "تم حفظ وقفتك التدبرية في دفترك بنجاح"
            )
        }
        viewModelScope.launch { storageRepo.saveJournal(next) }
    }

    fun deleteJournalEntry(id: String) {
        val next = _uiState.value.journal.filterNot { it.id == id }
        _uiState.update {
            it.copy(journal = next, statusToast = "تم حذف الملاحظة من دفتر التدبر")
        }
        viewModelScope.launch { storageRepo.saveJournal(next) }
    }

    fun buildJournalExportText(): String {
        val bundle = _uiState.value.content
        return storageRepo.formatJournalForExport(_uiState.value.journal) { surahNum ->
            bundle?.let { assetsRepo.findSurah(it, surahNum)?.shortName } ?: "سورة $surahNum"
        }
    }

    fun attachLocalAudioToLecture(lectureId: String, uri: Uri) {
        viewModelScope.launch {
            val savedPath = storageRepo.copyAudioToOfflineStorage(uri, lectureId)
            if (savedPath == null) {
                _uiState.update { it.copy(statusToast = "تعذّر استيراد الملف الصوتي.") }
                return@launch
            }
            val isUserLec = _uiState.value.userLectures.any { it.id == lectureId }
            if (isUserLec) {
                val updatedUser = _uiState.value.userLectures.map {
                    if (it.id == lectureId) it.copy(localAudioPath = savedPath) else it
                }
                _uiState.update {
                    it.copy(
                        userLectures = updatedUser,
                        statusToast = "تم حفظ الصوت محلياً للمحاضرة (يعمل بدون إنترنت)"
                    )
                }
                storageRepo.saveUserLectures(updatedUser)
            } else {
                val nextMap = _uiState.value.settings.attachedLectureAudio + (lectureId to savedPath)
                persistSettings(_uiState.value.settings.copy(attachedLectureAudio = nextMap))
                _uiState.update {
                    it.copy(statusToast = "تم إرفاق الملف الصوتي للمحاضرة وحفظه أوفلاين")
                }
            }
        }
    }

    fun addCustomLecture(
        title: String,
        scholarId: String,
        seriesTitle: String,
        topic: String,
        surahNumber: Int?,
        summary: String,
        externalUrl: String,
        audioUri: Uri?
    ) {
        viewModelScope.launch {
            val id = "user_lec_${UUID.randomUUID()}"
            val savedAudio = audioUri?.let { storageRepo.copyAudioToOfflineStorage(it, id) }
            val newLecture = Lecture(
                id = id,
                scholarId = scholarId,
                seriesTitle = seriesTitle.ifBlank { "محاضراتي المضافة" },
                title = title.trim(),
                topic = topic.ifBlank { "تدبر وتفسير" },
                durationMinutes = 30,
                linkedSurahs = listOfNotNull(surahNumber),
                linkedAyahs = surahNumber?.let { listOf(AyahRef(it, 1)) } ?: emptyList(),
                summary = summary.trim().ifBlank { "محاضرة مضافة إلى المكتبة المحلية للتدبر." },
                keyTakeaways = emptyList(),
                searchQueryUrl = externalUrl.trim(),
                localAudioPath = savedAudio,
                isUserAdded = true
            )
            val next = listOf(newLecture) + _uiState.value.userLectures
            _uiState.update {
                it.copy(
                    userLectures = next,
                    statusToast = "تمت إضافة المحاضرة إلى مكتبتك المحلية"
                )
            }
            storageRepo.saveUserLectures(next)
        }
    }

    fun deleteCustomLecture(lectureId: String) {
        val next = _uiState.value.userLectures.filterNot { it.id == lectureId }
        _uiState.update {
            it.copy(
                userLectures = next,
                selectedLectureId = if (it.selectedLectureId == lectureId) null else it.selectedLectureId,
                statusToast = "تم حذف المحاضرة المضافة"
            )
        }
        viewModelScope.launch { storageRepo.saveUserLectures(next) }
    }

    fun playSurahFromAyah(surahNumber: Int, ayahNumber: Int) {
        val bundle = _uiState.value.content ?: return
        val surah = assetsRepo.findSurah(bundle, surahNumber) ?: return
        audioManager.playQuranAyah(surah, ayahNumber, _uiState.value.settings.selectedReciterId)
    }

    fun downloadSurahAudio(surahNumber: Int) {
        val bundle = _uiState.value.content ?: return
        val surah = assetsRepo.findSurah(bundle, surahNumber) ?: return
        audioManager.downloadSurahForOffline(surah, _uiState.value.settings.selectedReciterId)
    }

    fun playLectureAudio(lecture: Lecture) {
        val path = lecture.localAudioPath ?: return
        val scholarName = ScholarLens.fromId(lecture.scholarId).displayName
        audioManager.playLocalLecture(lecture.id, lecture.title, scholarName, path)
    }

    fun dailyAyahTadabbur() = _uiState.value.content?.let { assetsRepo.getDailyAyahTadabbur(it) }

    fun findSurah(surahNumber: Int) = _uiState.value.content?.let { assetsRepo.findSurah(it, surahNumber) }

    fun findAyah(surahNumber: Int, ayahNumber: Int) = _uiState.value.content?.let { assetsRepo.findAyah(it, surahNumber, ayahNumber) }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
