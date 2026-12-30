package com.tadabbur.quran.data

import android.content.Context
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.AyahRange
import com.tadabbur.quran.model.PassageLecture
import com.tadabbur.quran.model.PassageLectureMatcher
import com.tadabbur.quran.model.RelevantLectures
import com.tadabbur.quran.model.JuzInfo
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.MushafPageInfo
import com.tadabbur.quran.model.PageSurahSegment
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.QuranSearchHit
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SourcesManifest
import com.tadabbur.quran.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Calendar

data class BundledContent(
    val quran: QuranDataset,
    val manifest: SourcesManifest,
    val scholars: List<ScholarProfile>,
    val lectures: List<Lecture>,
    val juzList: List<JuzInfo>,
    val pages: List<MushafPageInfo>,
    val normalizedAyahIndex: List<IndexedAyah>,
    val passageLecturesBySurah: Map<Int, List<PassageLecture>> = emptyMap()
) {
    fun pageByNumber(pageNumber: Int): MushafPageInfo? =
        pages.getOrNull(pageNumber - 1)?.takeIf { it.pageNumber == pageNumber }
            ?: pages.firstOrNull { it.pageNumber == pageNumber }

    /** Only the lectures that talk about these exact on-screen ayat / surahs. */
    fun relevantLectures(ranges: List<AyahRange>): RelevantLectures =
        PassageLectureMatcher.match(passageLecturesBySurah, ranges, scholars.map { it.id })

    fun relevantLecturesForPage(vararg pages: MushafPageInfo?): RelevantLectures =
        relevantLectures(pages.filterNotNull().flatMap { p ->
            p.segments.map { seg -> AyahRange(seg.surah.number, seg.ayahs.first().numberInSurah, seg.ayahs.last().numberInSurah) }
        })
}

data class IndexedAyah(
    val surahNumber: Int,
    val surahShortName: String,
    val ayah: Ayah,
    val normalizedText: String
)

class AssetsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cached: BundledContent? = null

    suspend fun loadAll(): BundledContent = withContext(Dispatchers.IO) {
        cached?.let { return@withContext it }

        val quran = readAsset<QuranDataset>("quran_uthmani.json")
        val manifest = readAsset<SourcesManifest>("sources_manifest.json")
        val scholars = readAsset<List<ScholarProfile>>("scholars.json")
        val lectures = readAsset<List<Lecture>>("lectures.json")

        val juzFirstSeen = LinkedHashMap<Int, JuzInfo>()
        val indexedAyahs = ArrayList<IndexedAyah>(6300)
        // pageNumber -> ordered map of surahNumber -> mutable list of ayahs
        val pageMap = HashMap<Int, LinkedHashMap<Int, MutableList<Ayah>>>(610)
        val surahByNum = quran.surahs.associateBy { it.number }

        for (surah in quran.surahs) {
            for (ayah in surah.ayahs) {
                if (!juzFirstSeen.containsKey(ayah.juz)) {
                    juzFirstSeen[ayah.juz] = JuzInfo(
                        juzNumber = ayah.juz,
                        startSurah = surah.number,
                        startSurahName = surah.shortName,
                        startAyah = ayah.numberInSurah,
                        startPage = ayah.page
                    )
                }
                indexedAyahs.add(
                    IndexedAyah(
                        surahNumber = surah.number,
                        surahShortName = surah.shortName,
                        ayah = ayah,
                        normalizedText = ArabicNormalizer.normalizeForSearch(ayah.textSimple)
                    )
                )
                val perPage = pageMap.getOrPut(ayah.page) { LinkedHashMap() }
                perPage.getOrPut(surah.number) { ArrayList() }.add(ayah)
            }
        }

        val pages = (1..604).mapNotNull { pageNum ->
            val segMap = pageMap[pageNum] ?: return@mapNotNull null
            val segments = segMap.mapNotNull { (sn, list) ->
                val s = surahByNum[sn] ?: return@mapNotNull null
                PageSurahSegment(
                    surah = s,
                    startsHere = list.first().numberInSurah == 1,
                    ayahs = list
                )
            }
            if (segments.isEmpty()) return@mapNotNull null
            val firstSeg = segments.first()
            MushafPageInfo(
                pageNumber = pageNum,
                juzNumber = firstSeg.ayahs.first().juz,
                primarySurahName = firstSeg.surah.shortName,
                primarySurahNumber = firstSeg.surah.number,
                segments = segments
            )
        }

        val bundle = BundledContent(
            quran = quran,
            manifest = manifest,
            scholars = scholars,
            lectures = lectures,
            juzList = juzFirstSeen.values.sortedBy { it.juzNumber },
            pages = pages,
            normalizedAyahIndex = indexedAyahs,
            passageLecturesBySurah = loadPassageLectures().groupBy { it.surah }
        )
        cached = bundle
        bundle
    }

    /**
     * Compact rows: [surah, fromAyah, toAyah, scholarId, videoId, title, durationSec, channel, part]
     * (fromAyah = 0 → whole-surah tafsir).
     */
    private fun loadPassageLectures(): List<PassageLecture> = runCatching {
        val raw = context.assets.open("passage_lectures.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val rows = json.parseToJsonElement(raw).jsonObject["items"]?.jsonArray ?: JsonArray(emptyList())
        rows.mapNotNull { el ->
            runCatching {
                val r = el.jsonArray
                PassageLecture(
                    surah = r[0].jsonPrimitive.int,
                    fromAyah = r[1].jsonPrimitive.int,
                    toAyah = r[2].jsonPrimitive.int,
                    scholarId = r[3].jsonPrimitive.content,
                    videoId = r[4].jsonPrimitive.content,
                    title = r[5].jsonPrimitive.content,
                    durationSec = r[6].jsonPrimitive.int,
                    channel = r[7].jsonPrimitive.content,
                    part = r.getOrNull(8)?.jsonPrimitive?.int ?: 0
                )
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    private inline fun <reified T> readAsset(fileName: String): T {
        val raw = context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return json.decodeFromString(raw)
    }

    fun searchAyahs(content: BundledContent, query: String, limit: Int = 80): List<QuranSearchHit> {
        val normQuery = ArabicNormalizer.normalizeForSearch(query)
        if (normQuery.length < 2) return emptyList()

        val hits = ArrayList<QuranSearchHit>()
        for (item in content.normalizedAyahIndex) {
            if (item.normalizedText.contains(normQuery)) {
                hits.add(
                    QuranSearchHit(
                        surahNumber = item.surahNumber,
                        surahShortName = item.surahShortName,
                        ayahNumber = item.ayah.numberInSurah,
                        textUthmani = item.ayah.textUthmani,
                        juz = item.ayah.juz,
                        page = item.ayah.page
                    )
                )
                if (hits.size >= limit) break
            }
        }
        return hits
    }

    fun getDailyAyah(content: BundledContent): Pair<Surah, Ayah> {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val idx = (day * 17) % content.normalizedAyahIndex.size
        val item = content.normalizedAyahIndex[idx]
        val surah = findSurah(content, item.surahNumber) ?: content.quran.surahs.first()
        return surah to item.ayah
    }

    fun findSurah(content: BundledContent, surahNumber: Int): Surah? =
        content.quran.surahs.getOrNull(surahNumber - 1)?.takeIf { it.number == surahNumber }
            ?: content.quran.surahs.firstOrNull { it.number == surahNumber }

    fun findAyah(content: BundledContent, surahNumber: Int, ayahNumber: Int): Ayah? =
        findSurah(content, surahNumber)?.ayahs?.getOrNull(ayahNumber - 1)
            ?.takeIf { it.numberInSurah == ayahNumber }
}
