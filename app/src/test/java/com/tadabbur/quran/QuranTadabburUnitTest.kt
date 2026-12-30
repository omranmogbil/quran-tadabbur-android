package com.tadabbur.quran

import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.model.AyahTadabbur
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.Lecture
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.ScholarLens
import com.tadabbur.quran.model.ScholarProfile
import com.tadabbur.quran.model.SurahTadabbur
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranTadabburUnitTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun assetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun arabicNormalizer_stripsDiacriticsAndUnifiesLetters() {
        val normalized = ArabicNormalizer.normalizeForSearch("إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ")
        assertEquals("اياك نعبد واياك نستعين", normalized)
        assertEquals("١١٤", ArabicNormalizer.toArabicDigits(114))
        assertEquals(" ﴿٧﴾ ", ArabicNormalizer.ayahEndOrnament(7))
    }

    @Test
    fun bundledQuranDataset_has114SurahsAnd6236Ayahs() {
        val file = File(assetsDir(), "quran_uthmani.json")
        val dataset = json.decodeFromString<QuranDataset>(file.readText(Charsets.UTF_8))

        assertEquals(114, dataset.surahs.size)
        val totalAyahs = dataset.surahs.sumOf { it.ayahs.size }
        assertEquals(6236, totalAyahs)
        assertTrue(dataset.bismillah.isNotBlank())
        assertEquals(7, dataset.surahs[0].ayahCount)
        assertEquals(286, dataset.surahs[1].ayahCount)
        assertEquals(6, dataset.surahs[113].ayahCount)
    }

    @Test
    fun bundledTadabburAndLectures_areCompleteAndReferentiallyValid() {
        val dir = assetsDir()
        val quran = json.decodeFromString<QuranDataset>(File(dir, "quran_uthmani.json").readText(Charsets.UTF_8))
        val scholars = json.decodeFromString<List<ScholarProfile>>(File(dir, "scholars.json").readText(Charsets.UTF_8))
        val surahTadabbur = json.decodeFromString<List<SurahTadabbur>>(File(dir, "surah_tadabbur.json").readText(Charsets.UTF_8))
        val ayahTadabbur = json.decodeFromString<List<AyahTadabbur>>(File(dir, "ayah_tadabbur.json").readText(Charsets.UTF_8))
        val lectures = json.decodeFromString<List<Lecture>>(File(dir, "lectures.json").readText(Charsets.UTF_8))

        val ayahCountBySurah = quran.surahs.associate { it.number to it.ayahCount }

        assertEquals(3, scholars.size)
        assertEquals((1..114).toList(), surahTadabbur.map { it.surahNumber })
        for (st in surahTadabbur) {
            val maxAyah = ayahCountBySurah.getValue(st.surahNumber)
            assertTrue(st.centralTheme.isNotBlank())
            assertTrue(st.ahmedLens.isNotBlank())
            assertTrue(st.gamalLens.isNotBlank())
            assertTrue(st.masariLens.isNotBlank())
            st.pivotalAyahs.forEach { a ->
                assertTrue("Invalid pivotal ayah ${st.surahNumber}:$a", a in 1..maxAyah)
            }
        }

        assertTrue(ayahTadabbur.size >= 30)
        for (at in ayahTadabbur) {
            val maxAyah = ayahCountBySurah.getValue(at.surah)
            assertTrue("Invalid ayah reflection ${at.surah}:${at.ayah}", at.ayah in 1..maxAyah)
        }

        assertTrue(lectures.size >= 24)
        val scholarIds = scholars.map { it.id }.toSet()
        for (lec in lectures) {
            assertTrue(lec.scholarId in scholarIds)
            lec.linkedAyahs.forEach { ref ->
                val maxAyah = ayahCountBySurah.getValue(ref.surah)
                assertTrue("Invalid lecture ayah ref ${ref.surah}:${ref.ayah}", ref.ayah in 1..maxAyah)
            }
        }
    }

    @Test
    fun recitersAndScholarLenses_resolveCorrectly() {
        assertEquals(ScholarLens.AHMED, ScholarLens.fromId("ahmed_abdelmoneim"))
        assertEquals(ScholarLens.GAMAL, ScholarLens.fromId("gamal_abdelsattar"))
        assertEquals(ScholarLens.MASARI, ScholarLens.fromId("muhammad_almasari"))

        val reciter = BuiltInReciters.byId("ar.alafasy")
        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",
            reciter.ayahAudioUrl(1)
        )
    }
}
