package com.tadabbur.quran.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QuranSourceInfo(
    val title: String,
    val apiSource: String,
    val surahCount: Int,
    val ayahCount: Int,
    val pageCount: Int,
    val sha256: String
)

@Serializable
data class TadabburBookMeta(
    val id: String,
    val title: String,
    val shortTitle: String,
    val author: String,
    val schoolTag: String,
    val description: String,
    val accentHex: String,
    val assetPath: String = "",
    val sourceRepoUrl: String,
    val sourceSlug: String,
    val coveredSurahs: Int = 114,
    val coveredAyahs: Int = 6236,
    val passageCount: Int = 0,
    val compressedBytes: Long = 0L,
    val sha256: String = "",
    val methodologyStage: String = "IJMALI",
    val bundledOffline: Boolean = true,
    val methodologyRole: String = "",
    val cautionNote: String = ""
) {
    val stageEnum: MethodologyStage
        get() = MethodologyStage.fromKey(methodologyStage)
}

@Serializable
data class SourcesManifest(
    val version: String,
    val quranSource: QuranSourceInfo,
    val books: List<TadabburBookMeta>
)

@Serializable
data class TadabburPassage(
    @SerialName("s") val startAyah: Int,
    @SerialName("e") val endAyah: Int,
    @SerialName("t") val text: String
)

@Serializable
data class TadabburBookData(
    val id: String,
    val title: String,
    val author: String,
    val surahs: Map<String, List<TadabburPassage>>
) {
    fun passagesForSurah(surahNumber: Int): List<TadabburPassage> =
        surahs[surahNumber.toString()].orEmpty()

    fun passageForAyah(surahNumber: Int, ayahNumber: Int): TadabburPassage? =
        passagesForSurah(surahNumber).firstOrNull { ayahNumber in it.startAyah..it.endAyah }
}

data class DisplayPassageBlock(
    val startAyah: Int,
    val endAyah: Int,
    val ayahs: List<Ayah>,
    val commentaryText: String?,
    val commentaryRangeLabel: String?
)

@Serializable
data class ScholarProfile(
    val id: String,
    val name: String,
    val shortName: String,
    val lensTitle: String,
    val lensShort: String,
    val tagline: String,
    val accentHex: String,
    val methodologySummary: String,
    val principles: List<String>,
    val guidingQuestions: List<String>,
    val famousSeries: List<String>,
    val recommendedBookId: String = "tadabbur_wa_amal"
)

@Serializable
data class LectureOutlineSegment(
    val timestampLabel: String,
    val heading: String,
    val details: String
)

@Serializable
data class Lecture(
    val id: String,
    val scholarId: String,
    val seriesTitle: String,
    val title: String,
    val topic: String,
    val durationMinutes: Int,
    val linkedSurahs: List<Int> = emptyList(),
    val linkedAyahs: List<AyahRef> = emptyList(),
    val summary: String,
    val outline: List<LectureOutlineSegment> = emptyList(),
    val keyTakeaways: List<String> = emptyList(),
    val searchQueryUrl: String = "",
    val youtubeType: String = "video",
    val channelName: String = "",
    val localAudioPath: String? = null,
    val isUserAdded: Boolean = false
) {
    val isPlaylist: Boolean
        get() = youtubeType == "playlist" || searchQueryUrl.contains("playlist?list=")
}

@Serializable
data class JournalEntry(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val sourceBookId: String = "tadabbur_wa_amal",
    val title: String,
    val content: String,
    val realityAndConcern: String = "",
    val actionPlan: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Serializable
data class BookmarkItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int = 1,
    val label: String = "",
    val createdAtMillis: Long
)

@Serializable
data class StoppedAyahMarker(
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val note: String = "",
    val savedAtMillis: Long
)

@Serializable
enum class ReadingTheme(val labelAr: String) {
    PARCHMENT("المدينة السماوي"),
    CLASSIC_GREEN("الأخضر الهادئ"),
    SOFT_MAUVE("العنابي الهادئ"),
    SEPIA("ورقي دافئ"),
    NIGHT("ليلي مريح")
}

@Serializable
enum class ReaderMode(val labelAr: String) {
    PASSAGE_TADABBUR("المقاطع والتدبر"),
    MUSHAF_PAGE("المصحف بالصفحة"),
    AYAH_BY_AYAH("آية بآية")
}

@Serializable
enum class TabletPageMode(val labelAr: String) {
    DUAL_MUSHAF_PAGES("صفحتان متقابلتان"),
    PAGE_AND_TADABBUR("صفحة + لوحة التدبر")
}

@Serializable
data class AppSettings(
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val lastPageNumber: Int = 1,
    val lastDestinationType: String = "NONE", // "NONE", "PAGE", "SURAH"
    val lastActiveTab: String = "HOME",
    val stoppedAyah: StoppedAyahMarker? = null,
    val recentStops: List<StoppedAyahMarker> = emptyList(),
    val selectedBookId: String = "tadabbur_wa_amal",
    val readerMode: ReaderMode = ReaderMode.PASSAGE_TADABBUR,
    val tabletPageMode: TabletPageMode = TabletPageMode.DUAL_MUSHAF_PAGES,
    val quranFontSizeSp: Float = 25f,
    val tadabburFontSizeSp: Float = 16f,
    val readingTheme: ReadingTheme = ReadingTheme.PARCHMENT,
    val showMushafPageFrame: Boolean = false,
    val autoFitMushafPage: Boolean = true,
    val selectedReciterId: String = "ar.alafasy",
    val completedLectureIds: Set<String> = emptySet(),
    val attachedLectureAudio: Map<String, String> = emptyMap(),
    val activeMuayashahSurahNumber: Int = 19,
    val surahProgressMap: Map<String, SurahStudyProgress> = emptyMap()
)

data class Reciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val cdnBitrate: Int = 128
) {
    fun ayahAudioUrl(globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/$cdnBitrate/$id/$globalAyahNumber.mp3"
}

object BuiltInReciters {
    val all = listOf(
        Reciter("ar.alafasy", "مشاري راشد العفاسي", "مرتل", 128),
        Reciter("ar.husary", "محمود خليل الحصري", "مرتل متقن", 128),
        Reciter("ar.minshawi", "محمد صديق المنشاوي", "مرتل خاشع", 128),
        Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "مرتل", 192),
        Reciter("ar.mahermuaiqly", "ماهر المعيقلي", "مرتل", 128),
        Reciter("ar.ahmedajamy", "أحمد بن علي العجمي", "مرتل", 128)
    )

    fun byId(id: String): Reciter = all.firstOrNull { it.id == id } ?: all.first()
}
