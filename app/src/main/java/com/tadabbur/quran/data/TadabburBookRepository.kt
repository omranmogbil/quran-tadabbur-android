package com.tadabbur.quran.data

import android.content.Context
import com.tadabbur.quran.model.DisplayPassageBlock
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TadabburBookData
import com.tadabbur.quran.model.TadabburBookMeta
import com.tadabbur.quran.model.TadabburPassage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

class TadabburBookRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()
    // LRU-style bounded cache (keep up to 4 decompressed books in memory for snappy switching)
    private val loadedBooks = LinkedHashMap<String, TadabburBookData>(4, 0.75f, true)

    suspend fun getBook(meta: TadabburBookMeta): TadabburBookData = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadedBooks[meta.id]?.let { return@withContext it }
        }
        val decoded = context.assets.open(meta.assetPath).use { raw ->
            GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { reader ->
                json.decodeFromString<TadabburBookData>(reader.readText())
            }
        }
        mutex.withLock {
            if (loadedBooks.size >= 4) {
                val oldestKey = loadedBooks.keys.firstOrNull()
                if (oldestKey != null) loadedBooks.remove(oldestKey)
            }
            loadedBooks[meta.id] = decoded
        }
        decoded
    }

    suspend fun getAyahComparisonAcrossBooks(
        books: List<TadabburBookMeta>,
        surahNumber: Int,
        ayahNumber: Int
    ): Map<String, TadabburPassage?> = withContext(Dispatchers.IO) {
        val result = LinkedHashMap<String, TadabburPassage?>()
        for (meta in books) {
            val data = getBook(meta)
            result[meta.id] = data.passageForAyah(surahNumber, ayahNumber)
        }
        result
    }

    fun buildPassageBlocks(surah: Surah, bookData: TadabburBookData?): List<DisplayPassageBlock> {
        val ayahs = surah.ayahs
        if (ayahs.isEmpty()) return emptyList()
        val rawPassages = bookData?.passagesForSurah(surah.number).orEmpty()

        // If book has no entries for this Surah (e.g., Shaarawi on uncovered Surahs),
        // group by Mushaf page segments cleanly so user can still read by passage and switch books.
        if (rawPassages.isEmpty()) {
            return ayahs.groupBy { it.page }.values.map { group ->
                DisplayPassageBlock(
                    startAyah = group.first().numberInSurah,
                    endAyah = group.last().numberInSurah,
                    ayahs = group,
                    commentaryText = null,
                    commentaryRangeLabel = null
                )
            }
        }

        // Check if this book naturally groups multiple ayahs together (like Tadabbur wa Amal, Saadi, Munir)
        val hasMultiAyahGrouping = rawPassages.any { it.endAyah > it.startAyah }
        if (hasMultiAyahGrouping) {
            val blocks = ArrayList<DisplayPassageBlock>()
            var cursor = 1
            for (p in rawPassages.sortedBy { it.startAyah }) {
                if (p.startAyah > cursor) {
                    val gapAyahs = ayahs.filter { it.numberInSurah in cursor until p.startAyah }
                    if (gapAyahs.isNotEmpty()) {
                        blocks.add(
                            DisplayPassageBlock(
                                startAyah = gapAyahs.first().numberInSurah,
                                endAyah = gapAyahs.last().numberInSurah,
                                ayahs = gapAyahs,
                                commentaryText = null,
                                commentaryRangeLabel = null
                            )
                        )
                    }
                }
                val slice = ayahs.filter { it.numberInSurah in p.startAyah..p.endAyah }
                if (slice.isNotEmpty()) {
                    val rangeLabel = if (p.startAyah == p.endAyah) {
                        "الآية ${ArabicNormalizer.toArabicDigits(p.startAyah)}"
                    } else {
                        "الآيات ${ArabicNormalizer.toArabicDigits(p.startAyah)} – ${ArabicNormalizer.toArabicDigits(p.endAyah)}"
                    }
                    blocks.add(
                        DisplayPassageBlock(
                            startAyah = p.startAyah,
                            endAyah = p.endAyah,
                            ayahs = slice,
                            commentaryText = p.text,
                            commentaryRangeLabel = rangeLabel
                        )
                    )
                }
                cursor = (p.endAyah + 1).coerceAtLeast(cursor)
            }
            if (cursor <= surah.ayahCount) {
                val tail = ayahs.filter { it.numberInSurah >= cursor }
                if (tail.isNotEmpty()) {
                    blocks.add(
                        DisplayPassageBlock(
                            startAyah = tail.first().numberInSurah,
                            endAyah = tail.last().numberInSurah,
                            ayahs = tail,
                            commentaryText = null,
                            commentaryRangeLabel = null
                        )
                    )
                }
            }
            return blocks
        }

        // Book is strictly ayah-by-ayah (e.g. Mukhtasar, Gharib, Ibn Ashur on short surahs):
        // Group consecutive ayahs into balanced thematic/page chunks (up to 5 ayahs per block)
        // and combine their verbatim ayah-numbered commentaries cleanly.
        val passageMap = rawPassages.associateBy { it.startAyah }
        val blocks = ArrayList<DisplayPassageBlock>()
        val pageGroups = ayahs.groupBy { it.page }.values
        for (pageAyahs in pageGroups) {
            for (chunk in pageAyahs.chunked(5)) {
                val start = chunk.first().numberInSurah
                val end = chunk.last().numberInSurah
                val combinedText = buildString {
                    chunk.forEachIndexed { idx, ayah ->
                        val note = passageMap[ayah.numberInSurah]?.text
                        if (!note.isNullOrBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append("﴿${ArabicNormalizer.toArabicDigits(ayah.numberInSurah)}﴾ ")
                            append(note)
                        }
                    }
                }.ifBlank { null }

                val rangeLabel = if (start == end) {
                    "الآية ${ArabicNormalizer.toArabicDigits(start)}"
                } else {
                    "الآيات ${ArabicNormalizer.toArabicDigits(start)} – ${ArabicNormalizer.toArabicDigits(end)}"
                }
                blocks.add(
                    DisplayPassageBlock(
                        startAyah = start,
                        endAyah = end,
                        ayahs = chunk,
                        commentaryText = combinedText,
                        commentaryRangeLabel = rangeLabel
                    )
                )
            }
        }
        return blocks
    }

    suspend fun computeAssetSha256(assetPath: String): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        context.assets.open(assetPath).use { input ->
            val buf = ByteArray(16 * 1024)
            var read = input.read(buf)
            while (read > 0) {
                digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }
}
