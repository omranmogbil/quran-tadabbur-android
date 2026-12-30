package com.tadabbur.quran.model

import kotlinx.serialization.Serializable

enum class ScholarLens(val id: String, val displayName: String, val shortTitle: String) {
    AHMED("ahmed_abdelmoneim", "د. أحمد عبد المنعم", "تربوي ونفسي"),
    GAMAL("gamal_abdelsattar", "د. جمال عبد الستار", "دعوي وواقعي"),
    MASARI("muhammad_almasari", "د. محمد المسعري", "تحليلي ومفهومي");

    companion object {
        fun fromId(id: String): ScholarLens = entries.firstOrNull { it.id == id } ?: AHMED
    }
}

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
    val famousSeries: List<String>
)

@Serializable
data class SurahTadabbur(
    val surahNumber: Int,
    val centralTheme: String,
    val openingClosingLink: String,
    val ahmedLens: String,
    val gamalLens: String,
    val masariLens: String,
    val keyConcepts: List<String>,
    val pivotalAyahs: List<Int>,
    val reflectionQuestion: String
) {
    fun textForLens(lens: ScholarLens): String = when (lens) {
        ScholarLens.AHMED -> ahmedLens
        ScholarLens.GAMAL -> gamalLens
        ScholarLens.MASARI -> masariLens
    }
}

@Serializable
data class AyahTadabbur(
    val surah: Int,
    val ayah: Int,
    val title: String,
    val keyTerm: String,
    val ahmedNote: String,
    val gamalNote: String,
    val masariNote: String,
    val actionStep: String
) {
    fun noteForLens(lens: ScholarLens): String = when (lens) {
        ScholarLens.AHMED -> ahmedNote
        ScholarLens.GAMAL -> gamalNote
        ScholarLens.MASARI -> masariNote
    }
}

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
    val localAudioPath: String? = null,
    val isUserAdded: Boolean = false
)

@Serializable
data class JournalEntry(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val scholarLensId: String,
    val title: String,
    val content: String,
    val actionPlan: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Serializable
data class BookmarkItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val label: String = "",
    val createdAtMillis: Long
)

@Serializable
enum class ReadingTheme(val labelAr: String) {
    PARCHMENT("ورقي كلاسيكي"),
    SEPIA("بني دافئ"),
    NIGHT("ليلي زمردي")
}

@Serializable
data class AppSettings(
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val quranFontSizeSp: Float = 26f,
    val readingTheme: ReadingTheme = ReadingTheme.PARCHMENT,
    val mushafContinuousMode: Boolean = false,
    val selectedReciterId: String = "ar.alafasy",
    val completedLectureIds: Set<String> = emptySet(),
    val attachedLectureAudio: Map<String, String> = emptyMap()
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
