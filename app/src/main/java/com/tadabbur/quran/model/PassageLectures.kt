package com.tadabbur.quran.model

/**
 * A real YouTube lecture/lesson tied to a precise location in the Quran.
 *
 * - [fromAyah]..[toAyah] > 0  → the lecture explains exactly these ayat (e.g. الشعراوي: البقرة ٣٠–٣٣).
 * - [fromAyah] == 0           → the lecture is a tafsir/tadabbur of the whole surah (or a numbered part of it).
 *
 * Bundled in `assets/passage_lectures.json` (every videoId was taken from live YouTube results).
 */
data class PassageLecture(
    val surah: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val scholarId: String,
    val videoId: String,
    val title: String,
    val durationSec: Int,
    val channel: String,
    val part: Int = 0
) {
    val isWholeSurah: Boolean get() = fromAyah <= 0
    val youtubeUrl: String get() = "https://www.youtube.com/watch?v=$videoId"

    fun overlaps(surahNumber: Int, from: Int, to: Int): Boolean =
        surah == surahNumber && !isWholeSurah && fromAyah <= to && toAyah >= from
}

/** A contiguous run of ayat currently on screen (one Mushaf page may contain 2+ surahs). */
data class AyahRange(val surah: Int, val from: Int, val to: Int)

data class RelevantLectures(
    /** Lessons that explain the exact ayat on screen (most specific first). */
    val ayahSpecific: List<PassageLecture>,
    /** Whole-surah tafsir/tadabbur for the surah(s) on screen. */
    val wholeSurah: List<PassageLecture>
) {
    val total: Int get() = ayahSpecific.size + wholeSurah.size
    val isEmpty: Boolean get() = total == 0

    companion object {
        val EMPTY = RelevantLectures(emptyList(), emptyList())
    }
}

object PassageLectureMatcher {
    /**
     * Returns ONLY lectures related to the given on-screen ranges:
     * ayah-specific lessons that overlap the ayat, then whole-surah tafsir of those surahs.
     */
    fun match(
        bySurah: Map<Int, List<PassageLecture>>,
        ranges: List<AyahRange>,
        scholarOrder: List<String> = emptyList(),
        maxWholeSurahPerScholar: Int = 3
    ): RelevantLectures {
        if (ranges.isEmpty()) return RelevantLectures.EMPTY
        val rank = scholarOrder.withIndex().associate { it.value to it.index }
        val specific = LinkedHashMap<String, PassageLecture>()
        val whole = LinkedHashMap<String, PassageLecture>()
        for (r in ranges) {
            val list = bySurah[r.surah] ?: continue
            list.filter { it.overlaps(r.surah, r.from, r.to) }
                .sortedWith(
                    compareBy<PassageLecture>(
                        { rank[it.scholarId] ?: 99 },
                        { it.fromAyah },
                        { it.toAyah - it.fromAyah },
                        { it.part }
                    )
                )
                .forEach { specific.putIfAbsent(it.videoId, it) }
            list.filter { it.isWholeSurah && it.surah == r.surah }
                .groupBy { it.scholarId }
                .toList()
                .sortedBy { rank[it.first] ?: 99 }
                .forEach { (_, lecs) ->
                    lecs.sortedBy { if (it.part <= 0) Int.MAX_VALUE else it.part }
                        .take(maxWholeSurahPerScholar)
                        .forEach { whole.putIfAbsent(it.videoId, it) }
                }
        }
        return RelevantLectures(specific.values.toList(), whole.values.filter { it.videoId !in specific }.toList())
    }
}
