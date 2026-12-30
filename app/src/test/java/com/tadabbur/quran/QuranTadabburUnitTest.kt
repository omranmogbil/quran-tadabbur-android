package com.tadabbur.quran

import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.SurahPropertiesAnalyzer
import com.tadabbur.quran.model.AyahRange
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.MethodologyCurriculum
import com.tadabbur.quran.model.MethodologyStage
import com.tadabbur.quran.model.PassageLecture
import com.tadabbur.quran.model.PassageLectureMatcher
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SourcesManifest
import com.tadabbur.quran.model.TadabburBookData
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

class QuranTadabburUnitTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun assetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.first { it.exists() }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var r = input.read(buf)
            while (r > 0) {
                md.update(buf, 0, r)
                r = input.read(buf)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun arabicNormalizer_stripsDiacriticsAndUnifiesLetters() {
        val normalized = ArabicNormalizer.normalizeForSearch("إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ")
        assertEquals("اياك نعبد واياك نستعين", normalized)
        assertEquals("٦٠٤", ArabicNormalizer.toArabicDigits(604))
        assertEquals(" ﴿٧﴾ ", ArabicNormalizer.ayahEndOrnament(7))
    }

    @Test
    fun bundledQuranDataset_has114Surahs6236Ayahs604PagesAndValidSha256() {
        val dir = assetsDir()
        val quranFile = File(dir, "quran_uthmani.json")
        val manifest = json.decodeFromString<SourcesManifest>(File(dir, "sources_manifest.json").readText(Charsets.UTF_8))
        val dataset = json.decodeFromString<QuranDataset>(quranFile.readText(Charsets.UTF_8))

        assertEquals(114, dataset.surahs.size)
        val allAyahs = dataset.surahs.flatMap { it.ayahs }
        assertEquals(6236, allAyahs.size)

        val uniquePages = allAyahs.map { it.page }.toSet()
        assertEquals(604, uniquePages.size)
        assertEquals((1..604).toSet(), uniquePages)

        assertEquals(manifest.quranSource.sha256, sha256(quranFile))
    }

    @Test
    fun allSixteenBundledBooksAndTenExpandable_validSha256AndAllFourStagesCovered() {
        val dir = assetsDir()
        val manifest = json.decodeFromString<SourcesManifest>(File(dir, "sources_manifest.json").readText(Charsets.UTF_8))
        val bundled = manifest.books.filter { it.bundledOffline }
        val expandable = manifest.books.filter { !it.bundledOffline }

        assertEquals(16, bundled.size)
        assertEquals(10, expandable.size)

        // Guarantee all 4 methodology stages have pre-bundled offline books
        for (stage in MethodologyStage.entries) {
            assertTrue(
                "Stage $stage must have at least 3 pre-bundled offline books",
                bundled.count { it.stageEnum == stage } >= 3
            )
        }

        val firstSampleTexts = mutableSetOf<String>()
        for (meta in bundled) {
            val file = File(dir, meta.assetPath)
            assertTrue("Missing book file ${meta.assetPath}", file.exists())
            assertEquals("SHA-256 mismatch for ${meta.id}", meta.sha256, sha256(file))

            val decoded = GZIPInputStream(file.inputStream()).bufferedReader(Charsets.UTF_8).use {
                json.decodeFromString<TadabburBookData>(it.readText())
            }
            assertEquals(meta.id, decoded.id)
            assertEquals(meta.coveredSurahs, decoded.surahs.size)

            val firstPassage = decoded.surahs.values.firstOrNull()?.firstOrNull()
            assertTrue("Book ${meta.id} has no passages", firstPassage != null && firstPassage.text.isNotBlank())
            firstSampleTexts.add("${meta.id}:${firstPassage!!.text.take(60)}")

            if (meta.coveredSurahs == 114) {
                val nas = decoded.passageForAyah(114, 1)
                assertTrue("An-Nas 114:1 missing in ${meta.id}", nas != null && nas.text.isNotBlank())
            }
        }
        assertEquals(16, firstSampleTexts.size)
    }

    @Test
    fun atharNarrationsExtractor_parsesRealIsnadsAndSchoolsFromTabariAndIbnAbiHatim() {
        val dir = assetsDir()
        val tabari = GZIPInputStream(File(dir, "books/tabari.jgz").inputStream()).bufferedReader(Charsets.UTF_8).use {
            json.decodeFromString<TadabburBookData>(it.readText())
        }
        val ibnAbiHatim = GZIPInputStream(File(dir, "books/ibn_abi_hatim.jgz").inputStream()).bufferedReader(Charsets.UTF_8).use {
            json.decodeFromString<TadabburBookData>(it.readText())
        }
        val dhariyat1 = tabari.passageForAyah(51, 1)?.text
        val dossier = com.tadabbur.quran.data.AtharNarrationsExtractor.extract(
            asbabNuzulText = null,
            tabariText = dhariyat1,
            ibnAbiHatimText = null,
            baghawiText = null
        )
        assertTrue("Expected Salaf narrations extracted from Tabari 51:1", dossier.narrations.isNotEmpty())
        assertTrue("Expected at least one separated Isnad chain", dossier.narrations.any { it.isnadChain.isNotBlank() })

        val fatiha2 = ibnAbiHatim.passageForAyah(1, 2)?.text
        val dossier2 = com.tadabbur.quran.data.AtharNarrationsExtractor.extract(
            asbabNuzulText = null,
            tabariText = null,
            ibnAbiHatimText = fatiha2,
            baghawiText = null
        )
        assertTrue("Expected Salaf narrations extracted from Ibn Abi Hatim 1:2", dossier2.narrations.isNotEmpty())
        assertTrue("Expected Meccan school (Ibn Abbas) detected on 1:2", dossier2.schoolsFound.contains(com.tadabbur.quran.data.AtharSchool.MECCAN))
    }

    @Test
    fun pageScopedLectures_coverAll114SurahsAndMatchOnlyCurrentPageAyahs() {
        val dir = assetsDir()
        val raw = File(dir, "passage_lectures.json").readText(Charsets.UTF_8)
        val rows = json.parseToJsonElement(raw).jsonObject["items"]!!.jsonArray
        val lectures = rows.map { el ->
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
        }
        assertTrue("Expected >= 4000 verified passage lectures, got ${lectures.size}", lectures.size >= 4000)
        val bySurah = lectures.groupBy { it.surah }
        assertEquals(114, bySurah.keys.size)

        // Verify Surah 51 (الذاريات) recommends Dr. Ahmed Abdelmoneim & strictly Surah 51
        val dhariyat = PassageLectureMatcher.match(bySurah, listOf(AyahRange(51, 1, 30)))
        assertTrue("Expected Surah 51 lectures", !dhariyat.isEmpty)
        assertTrue("All matched lectures must belong ONLY to Surah 51", (dhariyat.ayahSpecific + dhariyat.wholeSurah).all { it.surah == 51 })
        assertTrue(
            "Expected Dr. Ahmed Abdelmoneim on Surah 51",
            (dhariyat.ayahSpecific + dhariyat.wholeSurah).any { it.scholarId == "ahmed_abdelmoneim" }
        )

        // Verify Surah 2 (البقرة) ayahs 1..5 matches Shaarawi/Nabulsi/Ahmed ONLY overlapping 1..5 (not ayah 255!)
        val baqarahP2 = PassageLectureMatcher.match(bySurah, listOf(AyahRange(2, 1, 5)))
        assertTrue("Expected ayah-specific lectures for Baqarah 1..5", baqarahP2.ayahSpecific.isNotEmpty())
        assertTrue(
            "Every ayah-specific lecture must overlap 1..5",
            baqarahP2.ayahSpecific.all { it.surah == 2 && it.fromAyah <= 5 && it.toAyah >= 1 }
        )
    }

    @Test
    fun surahPropertiesAnalyzer_extractsRealKeywordsAndQuestions() {
        val dir = assetsDir()
        val dataset = json.decodeFromString<QuranDataset>(File(dir, "quran_uthmani.json").readText(Charsets.UTF_8))

        val maryam = dataset.surahs[18] // Surah 19
        val maryamReport = SurahPropertiesAnalyzer.analyze(maryam, dataset)
        assertTrue(maryamReport.repeatedKeywords.isNotEmpty())
        assertTrue(maryamReport.uniqueWords.isNotEmpty())

        val mulk = dataset.surahs[66] // Surah 67
        val mulkReport = SurahPropertiesAnalyzer.analyze(mulk, dataset)
        assertTrue("Surah Al-Mulk should detect multiple Quranic questions", mulkReport.interrogativeAyahs.size >= 5)
    }

    @Test
    fun scholarsAndLecturesCatalog_areReferentiallyValidAndPinMethodologyMasterclass() {
        val dir = assetsDir()
        val manifest = json.decodeFromString<SourcesManifest>(File(dir, "sources_manifest.json").readText(Charsets.UTF_8))
        val scholars = json.decodeFromString<List<ScholarProfile>>(File(dir, "scholars.json").readText(Charsets.UTF_8))
        val lectures = json.decodeFromString<List<Lecture>>(File(dir, "lectures.json").readText(Charsets.UTF_8))

        val bookIds = manifest.books.map { it.id }.toSet()
        val scholarIds = scholars.map { it.id }.toSet()

        assertEquals(18, scholars.size)
        scholars.forEach { sc ->
            assertTrue("Unknown recommendedBookId ${sc.recommendedBookId}", sc.recommendedBookId in bookIds)
        }
        assertTrue("Expected at least 85 lectures, got ${lectures.size}", lectures.size >= 85)
        assertTrue(
            "Reference video FD2pnGsMEcY must be pinned in lectures.json",
            lectures.any { it.searchQueryUrl.contains(MethodologyCurriculum.REFERENCE_VIDEO_ID) }
        )
        assertTrue("Expected >= 30 reference books from lecture", MethodologyCurriculum.referenceBooks.size >= 30)

        lectures.forEach { lec ->
            assertTrue("Unknown scholar ${lec.scholarId}", lec.scholarId in scholarIds)
            lec.linkedSurahs.forEach { sn -> assertTrue(sn in 1..114) }
            val url = lec.searchQueryUrl
            assertTrue(
                "Lecture ${lec.id} must link to a direct YouTube video or playlist, not search: $url",
                !url.contains("search_query") &&
                    (url.startsWith("https://www.youtube.com/playlist?list=") ||
                        url.startsWith("https://www.youtube.com/watch?v="))
            )
            assertTrue("Lecture ${lec.id} missing channelName", lec.channelName.isNotBlank())
        }

        val reciter = BuiltInReciters.byId("ar.alafasy")
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3", reciter.ayahAudioUrl(1))
    }
}
