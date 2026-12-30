package com.tadabbur.quran.data

import android.content.Context
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.AyahTadabbur
import com.tadabbur.quran.model.JuzInfo
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.QuranSearchHit
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.SurahTadabbur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.Calendar

data class BundledContent(
    val quran: QuranDataset,
    val scholars: List<ScholarProfile>,
    val surahTadabburMap: Map<Int, SurahTadabbur>,
    val ayahTadabburList: List<AyahTadabbur>,
    val ayahTadabburMap: Map<Pair<Int, Int>, AyahTadabbur>,
    val lectures: List<Lecture>,
    val juzList: List<JuzInfo>,
    val normalizedAyahIndex: List<IndexedAyah>
)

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
        val scholars = readAsset<List<ScholarProfile>>("scholars.json")
        val surahTadabburList = readAsset<List<SurahTadabbur>>("surah_tadabbur.json")
        val ayahTadabburList = readAsset<List<AyahTadabbur>>("ayah_tadabbur.json")
        val lectures = readAsset<List<Lecture>>("lectures.json")

        val surahMap = surahTadabburList.associateBy { it.surahNumber }
        val ayahMap = ayahTadabburList.associateBy { it.surah to it.ayah }

        val juzFirstSeen = LinkedHashMap<Int, JuzInfo>()
        val indexedAyahs = ArrayList<IndexedAyah>(6300)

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
            }
        }

        val bundle = BundledContent(
            quran = quran,
            scholars = scholars,
            surahTadabburMap = surahMap,
            ayahTadabburList = ayahTadabburList,
            ayahTadabburMap = ayahMap,
            lectures = lectures,
            juzList = juzFirstSeen.values.sortedBy { it.juzNumber },
            normalizedAyahIndex = indexedAyahs
        )
        cached = bundle
        bundle
    }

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

    fun getDailyAyahTadabbur(content: BundledContent): AyahTadabbur {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val idx = dayOfYear % content.ayahTadabburList.size
        return content.ayahTadabburList[idx]
    }

    fun findSurah(content: BundledContent, surahNumber: Int): Surah? =
        content.quran.surahs.getOrNull(surahNumber - 1)?.takeIf { it.number == surahNumber }
            ?: content.quran.surahs.firstOrNull { it.number == surahNumber }

    fun findAyah(content: BundledContent, surahNumber: Int, ayahNumber: Int): Ayah? =
        findSurah(content, surahNumber)?.ayahs?.getOrNull(ayahNumber - 1)
            ?.takeIf { it.numberInSurah == ayahNumber }
}
