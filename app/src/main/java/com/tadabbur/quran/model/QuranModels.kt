package com.tadabbur.quran.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QuranDataset(
    val bismillah: String,
    val surahs: List<Surah>
)

@Serializable
data class Surah(
    val number: Int,
    val name: String,
    val shortName: String,
    val englishName: String,
    val revelationType: String,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int,
    val ayahs: List<Ayah>
) {
    val isMeccan: Boolean get() = revelationType.equals("Meccan", ignoreCase = true)
    val revelationArabic: String get() = if (isMeccan) "مكية" else "مدنية"
}

@Serializable
data class Ayah(
    @SerialName("n") val globalNumber: Int,
    @SerialName("i") val numberInSurah: Int,
    @SerialName("t") val textUthmani: String,
    @SerialName("s") val textSimple: String,
    @SerialName("j") val juz: Int,
    @SerialName("p") val page: Int,
    @SerialName("h") val hizbQuarter: Int,
    @SerialName("sj") val isSajda: Boolean = false
)

@Serializable
data class AyahRef(
    val surah: Int,
    val ayah: Int
)

data class QuranSearchHit(
    val surahNumber: Int,
    val surahShortName: String,
    val ayahNumber: Int,
    val textUthmani: String,
    val juz: Int,
    val page: Int
)

data class JuzInfo(
    val juzNumber: Int,
    val startSurah: Int,
    val startSurahName: String,
    val startAyah: Int,
    val startPage: Int
)

data class PageSurahSegment(
    val surah: Surah,
    val startsHere: Boolean,
    val ayahs: List<Ayah>
)

data class MushafPageInfo(
    val pageNumber: Int,
    val juzNumber: Int,
    val primarySurahName: String,
    val primarySurahNumber: Int,
    val segments: List<PageSurahSegment>
)
