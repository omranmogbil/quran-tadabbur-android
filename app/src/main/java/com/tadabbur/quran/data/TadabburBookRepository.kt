package com.tadabbur.quran.data

import android.content.Context
import com.tadabbur.quran.model.DisplayPassageBlock
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TadabburBookData
import com.tadabbur.quran.model.TadabburBookMeta
import com.tadabbur.quran.model.TadabburPassage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class TadabburBookRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()
    // LRU-style bounded cache (keep up to 10 decompressed books in memory for snappy integrated dossier & switching)
    private val loadedBooks = LinkedHashMap<String, TadabburBookData>(10, 0.75f, true)
    // Per-surah cache for on-demand encyclopedias (key: "bookId_surahNum")
    private val surahMemCache = LinkedHashMap<String, List<TadabburPassage>>(24, 0.75f, true)

    private val downloadedBooksDir: File
        get() = File(context.filesDir, "books").apply { mkdirs() }

    private val surahCacheDir: File
        get() = File(context.filesDir, "surah_cache").apply { mkdirs() }

    private fun downloadedBookFile(bookId: String): File = File(downloadedBooksDir, "$bookId.jgz")

    fun isBookAvailableOffline(meta: TadabburBookMeta): Boolean =
        meta.bundledOffline || downloadedBookFile(meta.id).exists()

    fun listDownloadedBookIds(): Set<String> =
        downloadedBooksDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jgz") && it.length() > 128 }
            ?.map { it.name.removeSuffix(".jgz") }
            ?.toSet()
            .orEmpty()

    suspend fun getBook(meta: TadabburBookMeta): TadabburBookData? = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadedBooks[meta.id]?.let { return@withContext it }
        }
        val decoded: TadabburBookData? = when {
            meta.bundledOffline && meta.assetPath.isNotBlank() -> runCatching {
                context.assets.open(meta.assetPath).use { raw ->
                    GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { reader ->
                        json.decodeFromString<TadabburBookData>(reader.readText())
                    }
                }
            }.getOrNull()

            downloadedBookFile(meta.id).exists() -> runCatching {
                downloadedBookFile(meta.id).inputStream().use { raw ->
                    GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { reader ->
                        json.decodeFromString<TadabburBookData>(reader.readText())
                    }
                }
            }.getOrNull()

            else -> null
        }

        if (decoded != null) {
            mutex.withLock {
                if (loadedBooks.size >= 10) {
                    val oldestKey = loadedBooks.keys.firstOrNull()
                    if (oldestKey != null) loadedBooks.remove(oldestKey)
                }
                loadedBooks[meta.id] = decoded
            }
        }
        decoded
    }

    /**
     * Fetches a single Surah of any authentic encyclopedia on-demand from jsDelivr (spa5k/tafsir_api)
     * and caches it locally in [surahCacheDir] so subsequent reads are instant & offline.
     */
    suspend fun getOrFetchSurahPassages(
        meta: TadabburBookMeta,
        surahNumber: Int
    ): List<TadabburPassage> = withContext(Dispatchers.IO) {
        // 1. Check full offline book first
        if (isBookAvailableOffline(meta)) {
            val book = getBook(meta)
            if (book != null) return@withContext book.passagesForSurah(surahNumber)
        }
        val cacheKey = "${meta.id}_$surahNumber"
        mutex.withLock {
            surahMemCache[cacheKey]?.let { return@withContext it }
        }
        val diskFile = File(surahCacheDir, "$cacheKey.json")
        if (diskFile.exists() && diskFile.length() > 4) {
            val cached = runCatching {
                json.decodeFromString<List<TadabburPassage>>(diskFile.readText(Charsets.UTF_8))
            }.getOrNull()
            if (cached != null) {
                mutex.withLock { surahMemCache[cacheKey] = cached }
                return@withContext cached
            }
        }
        // 2. Fetch live from jsDelivr CDN (spa5k/tafsir_api)
        val fetched = fetchSurahFromCdn(meta.sourceSlug, surahNumber)
        if (fetched.isNotEmpty()) {
            runCatching { diskFile.writeText(json.encodeToString(fetched), Charsets.UTF_8) }
            mutex.withLock {
                if (surahMemCache.size >= 24) {
                    val oldest = surahMemCache.keys.firstOrNull()
                    if (oldest != null) surahMemCache.remove(oldest)
                }
                surahMemCache[cacheKey] = fetched
            }
        }
        fetched
    }

    suspend fun getPassageForAyahOnDemand(
        meta: TadabburBookMeta,
        surahNumber: Int,
        ayahNumber: Int
    ): TadabburPassage? {
        val passages = getOrFetchSurahPassages(meta, surahNumber)
        return passages.firstOrNull { ayahNumber in it.startAyah..it.endAyah }
    }

    /**
     * Downloads all 114 Surahs of an encyclopedia from jsDelivr CDN and stores it
     * permanently as a compressed .jgz file in private app storage for 100% offline study.
     */
    suspend fun downloadFullBookOffline(
        meta: TadabburBookMeta,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (meta.bundledOffline) {
            onProgress(1f)
            return@withContext true
        }
        runCatching {
            val sem = Semaphore(6)
            var done = 0
            val surahMap = LinkedHashMap<String, List<TadabburPassage>>()
            val results = coroutineScope {
                (1..114).map { sNum ->
                    async {
                        sem.withPermit {
                            val list = fetchSurahFromCdn(meta.sourceSlug, sNum)
                            synchronized(surahMap) {
                                done++
                                onProgress(done / 114f)
                            }
                            sNum to list
                        }
                    }
                }.awaitAll()
            }
            for ((sNum, list) in results.sortedBy { it.first }) {
                if (list.isNotEmpty()) {
                    surahMap[sNum.toString()] = list
                }
            }
            if (surahMap.isEmpty()) return@withContext false

            val bookData = TadabburBookData(
                id = meta.id,
                title = meta.title,
                author = meta.author,
                surahs = surahMap
            )
            val tmpFile = File(downloadedBooksDir, "${meta.id}.jgz.tmp")
            val destFile = downloadedBookFile(meta.id)
            GZIPOutputStream(tmpFile.outputStream()).bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(json.encodeToString(bookData))
            }
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            mutex.withLock { loadedBooks[meta.id] = bookData }
            onProgress(1f)
            true
        }.getOrDefault(false)
    }

    suspend fun getAyahComparisonAcrossBooks(
        books: List<TadabburBookMeta>,
        surahNumber: Int,
        ayahNumber: Int
    ): Map<String, TadabburPassage?> = withContext(Dispatchers.IO) {
        val sem = Semaphore(4)
        val pairs = coroutineScope {
            books.map { meta ->
                async {
                    sem.withPermit {
                        val passage = if (isBookAvailableOffline(meta)) {
                            getBook(meta)?.passageForAyah(surahNumber, ayahNumber)
                        } else {
                            val diskFile = File(surahCacheDir, "${meta.id}_$surahNumber.json")
                            if (diskFile.exists() && diskFile.length() > 4) {
                                runCatching {
                                    json.decodeFromString<List<TadabburPassage>>(diskFile.readText(Charsets.UTF_8))
                                }.getOrNull()?.firstOrNull { ayahNumber in it.startAyah..it.endAyah }
                            } else null
                        }
                        meta.id to passage
                    }
                }
            }.awaitAll()
        }
        val result = LinkedHashMap<String, TadabburPassage?>(pairs.size)
        for ((id, passage) in pairs) {
            result[id] = passage
        }
        result
    }

    fun buildPassageBlocks(surah: Surah, bookData: TadabburBookData?): List<DisplayPassageBlock> {
        val rawPassages = bookData?.passagesForSurah(surah.number).orEmpty()
        return buildPassageBlocksFromList(surah, rawPassages)
    }

    fun buildPassageBlocksFromList(surah: Surah, rawPassages: List<TadabburPassage>): List<DisplayPassageBlock> {
        val ayahs = surah.ayahs
        if (ayahs.isEmpty()) return emptyList()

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

        val passageMap = rawPassages.associateBy { it.startAyah }
        val blocks = ArrayList<DisplayPassageBlock>()
        val pageGroups = ayahs.groupBy { it.page }.values
        for (pageAyahs in pageGroups) {
            for (chunk in pageAyahs.chunked(5)) {
                val start = chunk.first().numberInSurah
                val end = chunk.last().numberInSurah
                val combinedText = buildString {
                    chunk.forEach { ayah ->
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

    private fun fetchSurahFromCdn(sourceSlug: String, surahNumber: Int): List<TadabburPassage> {
        val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$sourceSlug/$surahNumber.json"
        for (attempt in 0 until 2) {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "QuranTadabburApp/3.0")
                }
                val code = conn.responseCode
                if (code == 200) {
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    conn.disconnect()
                    return parseSpa5kSurahJson(raw)
                }
                conn.disconnect()
            } catch (_: Exception) {
                // retry once
            }
        }
        return emptyList()
    }

    private fun parseSpa5kSurahJson(raw: String): List<TadabburPassage> {
        val root: JsonElement = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return emptyList()
        val arr: JsonArray = when (root) {
            is JsonArray -> root
            else -> root.jsonObject["ayahs"]?.jsonArray ?: return emptyList()
        }
        val items = arr.mapNotNull { el ->
            runCatching {
                val obj = el.jsonObject
                val anum = obj["ayah"]?.jsonPrimitive?.int ?: return@mapNotNull null
                val txt = cleanHtml(obj["text"]?.jsonPrimitive?.content.orEmpty())
                if (anum <= 0 || txt.isBlank()) null else anum to txt
            }.getOrNull()
        }.sortedBy { it.first }

        val passages = ArrayList<TadabburPassage>()
        for ((anum, txt) in items) {
            val prev = passages.lastOrNull()
            if (prev != null && prev.text == txt && prev.endAyah == anum - 1) {
                passages[passages.lastIndex] = prev.copy(endAyah = anum)
            } else {
                passages.add(TadabburPassage(startAyah = anum, endAyah = anum, text = txt))
            }
        }
        return passages
    }

    private fun cleanHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("</p>", "\n")
            .replace("<br>", "\n")
            .replace("<br/>", "\n")
            .replace("<br />", "\n")
            .replace(HTML_TAG_REGEX, "")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }

    companion object {
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
    }
}
