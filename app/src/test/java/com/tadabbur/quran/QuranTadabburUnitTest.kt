package com.tadabbur.quran

import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SourcesManifest
import com.tadabbur.quran.model.TadabburBookData
import kotlinx.serialization.json.Json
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
    fun allEightAuthenticBooks_decompressMatchSha256AndAreDistinct() {
        val dir = assetsDir()
        val manifest = json.decodeFromString<SourcesManifest>(File(dir, "sources_manifest.json").readText(Charsets.UTF_8))
        assertEquals(8, manifest.books.size)

        val firstAyahSamples = mutableSetOf<String>()

        for (meta in manifest.books) {
            val file = File(dir, meta.assetPath)
            assertTrue("Missing book file ${meta.assetPath}", file.exists())
            assertEquals("SHA-256 mismatch for ${meta.id}", meta.sha256, sha256(file))

            val decoded = GZIPInputStream(file.inputStream()).bufferedReader(Charsets.UTF_8).use {
                json.decodeFromString<TadabburBookData>(it.readText())
            }
            assertEquals(meta.id, decoded.id)
            assertEquals(meta.coveredSurahs, decoded.surahs.size)

            val fatiha = decoded.passageForAyah(1, 1)
            assertTrue("Fatiha 1:1 missing in ${meta.id}", fatiha != null && fatiha.text.isNotBlank())
            firstAyahSamples.add(fatiha!!.text.take(80))

            // Verify full-Quran books cover Surah 114 too
            if (meta.coveredSurahs == 114) {
                val nas = decoded.passageForAyah(114, 1)
                assertTrue("An-Nas 114:1 missing in ${meta.id}", nas != null && nas.text.isNotBlank())
            }
        }

        // Guarantee all 8 books are genuinely distinct (zero upstream slug duplication)
        assertEquals(8, firstAyahSamples.size)
    }

    @Test
    fun scholarsAndLecturesCatalog_areReferentiallyValid() {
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
        assertTrue("Expected at least 80 lectures, got ${lectures.size}", lectures.size >= 80)
        val playlists = lectures.count { it.isPlaylist }
        val videos = lectures.count { !it.isPlaylist }
        assertTrue("Expected at least 50 playlists, got $playlists", playlists >= 50)
        assertTrue("Expected at least 15 direct videos, got $videos", videos >= 15)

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
