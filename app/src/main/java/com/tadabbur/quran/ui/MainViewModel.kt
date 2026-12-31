package com.tadabbur.quran.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tadabbur.quran.audio.AudioPlayerManager
import com.tadabbur.quran.audio.AudioUiState
import com.tadabbur.quran.data.AssetsRepository
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.data.TadabburBookRepository
import com.tadabbur.quran.data.UserStorageRepository
import com.tadabbur.quran.model.AppSettings
import com.tadabbur.quran.model.AyahRef
import com.tadabbur.quran.model.BookmarkItem
import com.tadabbur.quran.model.DisplayPassageBlock
import com.tadabbur.quran.model.JournalEntry
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.QuranSearchHit
import com.tadabbur.quran.model.ReaderMode
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.StoppedAyahMarker
import com.tadabbur.quran.model.TadabburBookData
import com.tadabbur.quran.model.TadabburBookMeta
import com.tadabbur.quran.model.TadabburPassage
import com.tadabbur.quran.model.TabletPageMode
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
    TADABBUR("المنهج"),
    LECTURES("المحاضرات"),
    JOURNAL("التخلّق")
}

sealed interface ReaderDestination {
    data class SurahView(val surahNumber: Int, val targetAyah: Int = 1) : ReaderDestination
    data class PageView(val pageNumber: Int, val highlightSurah: Int? = null, val highlightAyah: Int? = null) : ReaderDestination
}

data class MainUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val content: BundledContent? = null,
    val activeTab: MainTab = MainTab.HOME,
    val readerDest: ReaderDestination? = null,
    val selectedLectureId: String? = null,
    val showSourcesVerificationSheet: Boolean = false,
    val verifiedChecksums: Map<String, Boolean> = emptyMap(),
    val isVerifyingChecksums: Boolean = false,
    // Authentic book loading + on-demand encyclopedias
    val activeBookData: TadabburBookData? = null,
    val activeSurahPassagesOverride: Pair<String, List<TadabburPassage>>? = null,
    val isLoadingBook: Boolean = false,
    val downloadedBookIds: Set<String> = emptySet(),
    val downloadingBookId: String? = null,
    val bookDownloadProgress: Float = 0f,
    val loadingOnDemandBookId: String? = null,
    val dailyPassageText: String? = null,
    // Multi-book Ayah comparison (4-stage methodology inspector)
    val comparedAyahRef: AyahRef? = null,
    val comparedBooksMap: Map<String, TadabburPassage?> = emptyMap(),
    val isComparingBooks: Boolean = false,
    // User state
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

    val activeBookMeta: TadabburBookMeta?
        get() = content?.manifest?.books?.firstOrNull { it.id == settings.selectedBookId }
            ?: content?.manifest?.books?.firstOrNull()

    fun isBookOffline(meta: TadabburBookMeta): Boolean =
        meta.bundledOffline || downloadedBookIds.contains(meta.id)

    fun surahProgress(surahNumber: Int): com.tadabbur.quran.model.SurahStudyProgress =
        settings.surahProgressMap[surahNumber.toString()]
            ?: com.tadabbur.quran.model.SurahStudyProgress(surahNumber = surahNumber)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val assetsRepo = AssetsRepository(application)
    val bookRepo = TadabburBookRepository(application)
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

                val initialBookMeta = bundle.manifest.books.firstOrNull { it.id == settings.selectedBookId }
                    ?: bundle.manifest.books.first()
                val downloadedIds = bookRepo.listDownloadedBookIds()

                val restoredTab = runCatching { MainTab.valueOf(settings.lastActiveTab) }.getOrDefault(MainTab.HOME)
                val restoredDest: ReaderDestination? = when (settings.lastDestinationType) {
                    "PAGE" -> ReaderDestination.PageView(
                        pageNumber = settings.lastPageNumber.coerceIn(1, 604),
                        highlightSurah = settings.lastSurahNumber.coerceIn(1, 114),
                        highlightAyah = settings.lastAyahNumber.coerceAtLeast(1)
                    )
                    "SURAH" -> ReaderDestination.SurahView(
                        surahNumber = settings.lastSurahNumber.coerceIn(1, 114),
                        targetAyah = settings.lastAyahNumber.coerceAtLeast(1)
                    )
                    else -> null
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        content = bundle,
                        activeTab = restoredTab,
                        readerDest = restoredDest,
                        downloadedBookIds = downloadedIds,
                        journal = journal.sortedByDescending { e -> e.updatedAtMillis },
                        bookmarks = bookmarks.sortedByDescending { b -> b.createdAtMillis },
                        userLectures = userLectures,
                        settings = settings,
                        isLoadingBook = true
                    )
                }

                // Load initial authentic book & daily passage asynchronously (never block Mushaf on book error)
                val bookData = runCatching { bookRepo.getBook(initialBookMeta) }.getOrNull()
                val (dailySurah, dailyAyah) = assetsRepo.getDailyAyah(bundle)
                val tadabburMeta = bundle.manifest.books.firstOrNull { it.id == "tadabbur_wa_amal" } ?: initialBookMeta
                val tadabburData = if (tadabburMeta.id == initialBookMeta.id) {
                    bookData
                } else {
                    runCatching { bookRepo.getBook(tadabburMeta) }.getOrNull()
                }
                val dailyText = tadabburData?.passageForAyah(dailySurah.number, dailyAyah.numberInSurah)?.text

                _uiState.update {
                    it.copy(
                        activeBookData = bookData,
                        isLoadingBook = false,
                        dailyPassageText = dailyText
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = "حدث خطأ أثناء تحميل بيانات المصحف والكتب: ${e.message}"
                    )
                }
            }
        }
    }

    fun selectBook(bookId: String) {
        val bundle = _uiState.value.content ?: return
        val meta = bundle.manifest.books.firstOrNull { it.id == bookId } ?: return
        persistSettings(_uiState.value.settings.copy(selectedBookId = bookId))
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBook = true, activeSurahPassagesOverride = null) }
            val loaded = bookRepo.getBook(meta)
            if (loaded != null) {
                _uiState.update { it.copy(activeBookData = loaded, isLoadingBook = false) }
            } else {
                // On-demand encyclopedia: fetch the currently viewed Surah right away!
                val targetSurah = when (val d = _uiState.value.readerDest) {
                    is ReaderDestination.SurahView -> d.surahNumber
                    is ReaderDestination.PageView -> d.highlightSurah ?: _uiState.value.settings.lastSurahNumber
                    null -> _uiState.value.settings.lastSurahNumber
                }.coerceIn(1, 114)
                val passages = bookRepo.getOrFetchSurahPassages(meta, targetSurah)
                _uiState.update {
                    it.copy(
                        activeBookData = null,
                        activeSurahPassagesOverride = "${meta.id}_$targetSurah" to passages,
                        isLoadingBook = false,
                        statusToast = if (passages.isEmpty()) "تعذّر جلب ${meta.shortTitle} حالياً — تحقق من الاتصال أو حمّله للاستخدام أوفلاين" else null
                    )
                }
            }
            // If inspecting an ayah right now and this book wasn't loaded for it yet, fetch it on demand!
            val ref = _uiState.value.comparedAyahRef
            if (ref != null && _uiState.value.comparedBooksMap[bookId] == null) {
                loadBookPassageOnDemand(bookId, ref.surah, ref.ayah)
            }
        }
    }

    fun ensureActiveBookForSurah(surahNumber: Int) {
        val state = _uiState.value
        val meta = state.activeBookMeta ?: return
        if (state.isBookOffline(meta)) return
        val key = "${meta.id}_$surahNumber"
        if (state.activeSurahPassagesOverride?.first == key) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBook = true) }
            val passages = bookRepo.getOrFetchSurahPassages(meta, surahNumber)
            _uiState.update {
                it.copy(
                    activeSurahPassagesOverride = key to passages,
                    isLoadingBook = false
                )
            }
        }
    }

    fun loadBookPassageOnDemand(bookId: String, surahNumber: Int, ayahNumber: Int) {
        val bundle = _uiState.value.content ?: return
        val meta = bundle.manifest.books.firstOrNull { it.id == bookId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingOnDemandBookId = bookId) }
            val passage = bookRepo.getPassageForAyahOnDemand(meta, surahNumber, ayahNumber)
            _uiState.update { state ->
                val updatedMap = state.comparedBooksMap.toMutableMap().apply {
                    put(bookId, passage)
                }
                state.copy(
                    comparedBooksMap = updatedMap,
                    loadingOnDemandBookId = if (state.loadingOnDemandBookId == bookId) null else state.loadingOnDemandBookId,
                    statusToast = if (passage == null) "لا يوجد نص مسجّل لهذه الآية في ${meta.shortTitle} (أو تحقق من الاتصال)" else null
                )
            }
        }
    }

    fun downloadBookOffline(bookId: String) {
        val bundle = _uiState.value.content ?: return
        val meta = bundle.manifest.books.firstOrNull { it.id == bookId } ?: return
        if (_uiState.value.downloadingBookId != null) {
            _uiState.update { it.copy(statusToast = "يجري حالياً تحميل كتاب آخر، يرجى الانتظار...") }
            return
        }
        if (_uiState.value.isBookOffline(meta)) {
            _uiState.update { it.copy(statusToast = "«${meta.shortTitle}» متاح بالفعل بالكامل أوفلاين") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingBookId = bookId,
                    bookDownloadProgress = 0.02f,
                    statusToast = "بدأ تحميل «${meta.shortTitle}» كاملاً للاستخدام أوفلاين..."
                )
            }
            val ok = bookRepo.downloadFullBookOffline(meta) { progress ->
                _uiState.update { it.copy(bookDownloadProgress = progress) }
            }
            val nextDownloaded = bookRepo.listDownloadedBookIds()
            _uiState.update {
                it.copy(
                    downloadingBookId = null,
                    bookDownloadProgress = 0f,
                    downloadedBookIds = nextDownloaded,
                    statusToast = if (ok) "تم تحميل «${meta.shortTitle}» بالكامل! يعمل الآن ١٠٠٪ أوفلاين"
                    else "تعذّر تحميل «${meta.shortTitle}» — تحقق من الاتصال بالإنترنت وأعد المحاولة"
                )
            }
            if (ok && _uiState.value.settings.selectedBookId == bookId) {
                selectBook(bookId)
            }
        }
    }

    fun buildPassagesForSurah(surahNumber: Int): List<DisplayPassageBlock> {
        val state = _uiState.value
        val bundle = state.content ?: return emptyList()
        val surah = assetsRepo.findSurah(bundle, surahNumber) ?: return emptyList()
        val meta = state.activeBookMeta
        if (meta != null && !state.isBookOffline(meta)) {
            val key = "${meta.id}_$surahNumber"
            val overrideList = state.activeSurahPassagesOverride?.takeIf { it.first == key }?.second.orEmpty()
            return bookRepo.buildPassageBlocksFromList(surah, overrideList)
        }
        return bookRepo.buildPassageBlocks(surah, state.activeBookData)
    }

    fun loadAyahComparison(surahNumber: Int, ayahNumber: Int) {
        val bundle = _uiState.value.content ?: return
        val ref = AyahRef(surahNumber, ayahNumber)
        _uiState.update {
            it.copy(
                comparedAyahRef = ref,
                isComparingBooks = true
            )
        }
        viewModelScope.launch {
            val map = bookRepo.getAyahComparisonAcrossBooks(bundle.manifest.books, surahNumber, ayahNumber)
            _uiState.update {
                if (it.comparedAyahRef == ref) {
                    it.copy(comparedBooksMap = map, isComparingBooks = false)
                } else it
            }
        }
    }

    fun clearAyahComparison() {
        _uiState.update { it.copy(comparedAyahRef = null, comparedBooksMap = emptyMap(), isComparingBooks = false) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, readerDest = null) }
        persistSettings(
            _uiState.value.settings.copy(
                lastActiveTab = tab.name,
                lastDestinationType = "NONE"
            )
        )
    }

    fun openSurah(surahNumber: Int, targetAyah: Int = 1) {
        val bundle = _uiState.value.content
        val clampedSurah = surahNumber.coerceIn(1, 114)
        val clampedAyah = targetAyah.coerceAtLeast(1)
        val page = bundle?.let { assetsRepo.findAyah(it, clampedSurah, clampedAyah)?.page } ?: 1
        _uiState.update {
            it.copy(
                readerDest = ReaderDestination.SurahView(clampedSurah, clampedAyah),
                selectedLectureId = null
            )
        }
        updateAutoProgress(clampedSurah, clampedAyah, page, destinationType = "SURAH")
    }

    fun openMushafPage(pageNumber: Int, highlightSurah: Int? = null, highlightAyah: Int? = null) {
        val clampedPage = pageNumber.coerceIn(1, 604)
        val bundle = _uiState.value.content
        val pageInfo = bundle?.pageByNumber(clampedPage)
        val surah = highlightSurah ?: pageInfo?.primarySurahNumber ?: 1
        val ayah = highlightAyah ?: pageInfo?.segments?.firstOrNull()?.ayahs?.firstOrNull()?.numberInSurah ?: 1
        _uiState.update {
            it.copy(
                readerDest = ReaderDestination.PageView(clampedPage, highlightSurah, highlightAyah),
                selectedLectureId = null
            )
        }
        updateAutoProgress(surah, ayah, clampedPage, destinationType = "PAGE")
    }

    fun resumeStoppedAyah(preferMushafPage: Boolean = false) {
        val stop = _uiState.value.settings.stoppedAyah
        if (stop != null) {
            if (preferMushafPage || _uiState.value.settings.readerMode == ReaderMode.MUSHAF_PAGE) {
                openMushafPage(stop.pageNumber, stop.surahNumber, stop.ayahNumber)
            } else {
                openSurah(stop.surahNumber, stop.ayahNumber)
            }
        } else {
            if (preferMushafPage || _uiState.value.settings.readerMode == ReaderMode.MUSHAF_PAGE) {
                openMushafPage(_uiState.value.settings.lastPageNumber)
            } else {
                openSurah(_uiState.value.settings.lastSurahNumber, _uiState.value.settings.lastAyahNumber)
            }
        }
    }

    fun markStoppedAyah(surahNumber: Int, ayahNumber: Int, note: String = "") {
        val bundle = _uiState.value.content ?: return
        val ayah = assetsRepo.findAyah(bundle, surahNumber, ayahNumber) ?: return
        val surah = assetsRepo.findSurah(bundle, surahNumber) ?: return
        val marker = StoppedAyahMarker(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            pageNumber = ayah.page,
            juzNumber = ayah.juz,
            note = note.trim(),
            savedAtMillis = System.currentTimeMillis()
        )
        val existingHistory = _uiState.value.settings.recentStops
            .filterNot { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        val nextHistory = (listOf(marker) + existingHistory).take(6)

        persistSettings(
            _uiState.value.settings.copy(
                stoppedAyah = marker,
                recentStops = nextHistory,
                lastSurahNumber = surahNumber,
                lastAyahNumber = ayahNumber,
                lastPageNumber = ayah.page
            )
        )
        _uiState.update {
            it.copy(
                statusToast = "تم حفظ موضع التوقف: سورة ${surah.shortName} • الآية $ayahNumber (صفحة ${ayah.page})"
            )
        }
    }

    fun updateCurrentPageOnly(pageNumber: Int) {
        val clamped = pageNumber.coerceIn(1, 604)
        val pageInfo = _uiState.value.content?.pageByNumber(clamped) ?: return
        val firstSeg = pageInfo.segments.firstOrNull() ?: return
        val firstAyah = firstSeg.ayahs.firstOrNull()?.numberInSurah ?: 1
        updateAutoProgress(firstSeg.surah.number, firstAyah, clamped, destinationType = "PAGE")
    }

    fun updateVisibleAyah(surahNumber: Int, ayahNumber: Int) {
        val bundle = _uiState.value.content ?: return
        val page = assetsRepo.findAyah(bundle, surahNumber, ayahNumber)?.page ?: _uiState.value.settings.lastPageNumber
        val cur = _uiState.value.settings
        if (cur.lastSurahNumber != surahNumber || cur.lastAyahNumber != ayahNumber || cur.lastPageNumber != page) {
            updateAutoProgress(surahNumber, ayahNumber, page, destinationType = cur.lastDestinationType)
        }
    }

    private fun updateAutoProgress(
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int,
        destinationType: String? = null
    ) {
        val cur = _uiState.value.settings
        persistSettings(
            cur.copy(
                lastSurahNumber = surahNumber,
                lastAyahNumber = ayahNumber,
                lastPageNumber = pageNumber,
                lastDestinationType = destinationType ?: cur.lastDestinationType
            )
        )
    }

    fun closeReader() {
        _uiState.update { it.copy(readerDest = null) }
        persistSettings(_uiState.value.settings.copy(lastDestinationType = "NONE"))
    }

    fun flushSettingsNow() {
        if (!_uiState.value.isLoading) {
            storageRepo.saveSettingsBlocking(_uiState.value.settings)
        }
    }

    fun setReaderMode(mode: ReaderMode) {
        persistSettings(_uiState.value.settings.copy(readerMode = mode))
        val cur = _uiState.value.readerDest ?: return
        when (mode) {
            ReaderMode.MUSHAF_PAGE -> {
                if (cur is ReaderDestination.SurahView) {
                    val page = _uiState.value.content?.let {
                        assetsRepo.findAyah(it, cur.surahNumber, cur.targetAyah)?.page
                    } ?: 1
                    openMushafPage(page, cur.surahNumber, cur.targetAyah)
                }
            }
            ReaderMode.PASSAGE_TADABBUR, ReaderMode.AYAH_BY_AYAH -> {
                if (cur is ReaderDestination.PageView) {
                    val pageInfo = _uiState.value.content?.pageByNumber(cur.pageNumber)
                    val s = cur.highlightSurah ?: pageInfo?.primarySurahNumber ?: 1
                    val a = cur.highlightAyah ?: pageInfo?.segments?.firstOrNull()?.ayahs?.firstOrNull()?.numberInSurah ?: 1
                    openSurah(s, a)
                }
            }
        }
    }

    fun setTabletPageMode(mode: TabletPageMode) {
        persistSettings(_uiState.value.settings.copy(tabletPageMode = mode))
    }

    fun setShowSourcesVerification(show: Boolean) {
        _uiState.update { it.copy(showSourcesVerificationSheet = show) }
    }

    fun verifyAllAssetsChecksums() {
        val manifest = _uiState.value.content?.manifest ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingChecksums = true) }
            val results = LinkedHashMap<String, Boolean>()
            val quranSha = bookRepo.computeAssetSha256("quran_uthmani.json")
            results["quran_uthmani"] = (quranSha == manifest.quranSource.sha256)
            val bundledBooks = manifest.books.filter { it.bundledOffline && it.assetPath.isNotBlank() && it.sha256.isNotBlank() }
            for (b in bundledBooks) {
                val sha = bookRepo.computeAssetSha256(b.assetPath)
                results[b.id] = (sha == b.sha256)
            }
            val allOk = results.values.all { it }
            _uiState.update {
                it.copy(
                    verifiedChecksums = results,
                    isVerifyingChecksums = false,
                    statusToast = if (allOk) "تم التحقق من سلامة المصحف وجميع الكتب المدمجة (${bundledBooks.size} كتاباً) بنجاح (SHA-256 مطابق ١٠٠٪)"
                    else "تنبيه: تعذّر تطابق بصمة أحد الملفات."
                )
            }
        }
    }

    // ─── مشروع معايشة سورة (منهج د. أحمد عبد المنعم) ───
    fun setActiveMuayashahSurah(surahNumber: Int) {
        val clamped = surahNumber.coerceIn(1, 114)
        persistSettings(_uiState.value.settings.copy(activeMuayashahSurahNumber = clamped))
    }

    fun toggleSurahMilestone(surahNumber: Int, milestoneId: String) {
        val cur = _uiState.value.settings
        val key = surahNumber.toString()
        val existing = cur.surahProgressMap[key] ?: com.tadabbur.quran.model.SurahStudyProgress(surahNumber = surahNumber)
        val nextSet = if (existing.completedMilestones.contains(milestoneId)) {
            existing.completedMilestones - milestoneId
        } else {
            existing.completedMilestones + milestoneId
        }
        val updated = existing.copy(
            completedMilestones = nextSet,
            updatedAtMillis = System.currentTimeMillis()
        )
        persistSettings(cur.copy(surahProgressMap = cur.surahProgressMap + (key to updated)))
    }

    fun updateSurahMuayashahNotes(surahNumber: Int, centralIssue: String, personalConcern: String) {
        val cur = _uiState.value.settings
        val key = surahNumber.toString()
        val existing = cur.surahProgressMap[key] ?: com.tadabbur.quran.model.SurahStudyProgress(surahNumber = surahNumber)
        val updated = existing.copy(
            surahCentralIssue = centralIssue.trim(),
            personalConcern = personalConcern.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        persistSettings(cur.copy(surahProgressMap = cur.surahProgressMap + (key to updated)))
        _uiState.update { it.copy(statusToast = "تم حفظ قضية السورة وهموم المعايشة بنجاح") }
    }

    fun incrementSurahQiyamCount(surahNumber: Int) {
        val cur = _uiState.value.settings
        val key = surahNumber.toString()
        val existing = cur.surahProgressMap[key] ?: com.tadabbur.quran.model.SurahStudyProgress(surahNumber = surahNumber)
        val updated = existing.copy(
            qiyamCount = existing.qiyamCount + 1,
            updatedAtMillis = System.currentTimeMillis()
        )
        persistSettings(cur.copy(surahProgressMap = cur.surahProgressMap + (key to updated)))
        _uiState.update { it.copy(statusToast = "تقبّل الله! تم تسجيل قيام الليل بهذه السورة (${updated.qiyamCount} مرة)") }
    }

    fun openLecture(lectureId: String?) {
        _uiState.update { it.copy(selectedLectureId = lectureId) }
    }

    fun openLecturesForScholar(scholarId: String) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.LECTURES,
                readerDest = null,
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

    fun setReadingTheme(theme: ReadingTheme) {
        persistSettings(_uiState.value.settings.copy(readingTheme = theme))
    }

    fun setShowMushafPageFrame(show: Boolean) {
        persistSettings(_uiState.value.settings.copy(showMushafPageFrame = show))
    }

    fun setAutoFitMushafPage(enabled: Boolean) {
        persistSettings(_uiState.value.settings.copy(autoFitMushafPage = enabled))
    }

    fun adjustFontSize(delta: Float) {
        setFontSize(_uiState.value.settings.quranFontSizeSp + delta)
    }

    fun setFontSize(sizeSp: Float) {
        val next = sizeSp.coerceIn(16f, 44f)
        if (kotlin.math.abs(next - _uiState.value.settings.quranFontSizeSp) >= 0.25f) {
            persistSettings(_uiState.value.settings.copy(quranFontSizeSp = next))
        }
    }

    fun adjustTadabburFontSize(delta: Float) {
        setTadabburFontSize(_uiState.value.settings.tadabburFontSizeSp + delta)
    }

    fun setTadabburFontSize(sizeSp: Float) {
        val next = sizeSp.coerceIn(12f, 32f)
        if (kotlin.math.abs(next - _uiState.value.settings.tadabburFontSizeSp) >= 0.25f) {
            persistSettings(_uiState.value.settings.copy(tadabburFontSizeSp = next))
        }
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

    fun toggleBookmark(surahNumber: Int, ayahNumber: Int, label: String = "") {
        val page = _uiState.value.content?.let { assetsRepo.findAyah(it, surahNumber, ayahNumber)?.page } ?: 1
        val current = _uiState.value.bookmarks
        val exists = current.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        val next = if (exists) {
            current.filterNot { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        } else {
            listOf(
                BookmarkItem(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    pageNumber = page,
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
        sourceBookId: String,
        title: String,
        content: String,
        actionPlan: String,
        realityAndConcern: String = ""
    ) {
        val now = System.currentTimeMillis()
        val current = _uiState.value.journal
        val next = if (existingId != null) {
            current.map { entry ->
                if (entry.id == existingId) {
                    entry.copy(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        sourceBookId = sourceBookId,
                        title = title.trim(),
                        content = content.trim(),
                        realityAndConcern = realityAndConcern.trim(),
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
                    sourceBookId = sourceBookId,
                    title = title.trim(),
                    content = content.trim(),
                    realityAndConcern = realityAndConcern.trim(),
                    actionPlan = actionPlan.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            ) + current
        }.sortedByDescending { it.updatedAtMillis }

        _uiState.update {
            it.copy(
                journal = next,
                statusToast = "تم حفظ وقفة المعايشة والتخلّق في دفترك بنجاح"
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
                        statusToast = "تم حفظ الصوت محلياً للمحاضرة (أوفلاين)"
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
                youtubeType = if (externalUrl.contains("playlist?list=")) "playlist" else "video",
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
        val scholarName = _uiState.value.content?.scholars?.firstOrNull { it.id == lecture.scholarId }?.shortName
            ?: "محاضرة محلية"
        audioManager.playLocalLecture(lecture.id, lecture.title, scholarName, path)
    }

    fun dailyAyahPair() = _uiState.value.content?.let { assetsRepo.getDailyAyah(it) }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
