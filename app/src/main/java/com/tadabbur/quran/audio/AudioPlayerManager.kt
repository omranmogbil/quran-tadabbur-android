package com.tadabbur.quran.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import com.tadabbur.quran.model.BuiltInReciters
import com.tadabbur.quran.model.Surah
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class AudioMode { NONE, QURAN, LECTURE }

data class AudioUiState(
    val mode: AudioMode = AudioMode.NONE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val currentSurahNumber: Int? = null,
    val currentAyahNumber: Int? = null,
    val currentLectureId: String? = null,
    val reciterId: String = BuiltInReciters.all.first().id,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val downloadingSurahKey: String? = null,
    val downloadProgress: Float = 0f,
    val downloadedSurahKeys: Set<String> = emptySet()
)

class AudioPlayerManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var downloadJob: Job? = null

    private var activeSurah: Surah? = null
    private var activeAyahIndex: Int = 0

    private val _state = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = _state.asStateFlow()

    init {
        refreshDownloadedCache()
    }

    private fun surahCacheDir(reciterId: String, surahNumber: Int): File =
        File(context.filesDir, "quran_audio/$reciterId/s$surahNumber")

    private fun ayahCacheFile(reciterId: String, surahNumber: Int, ayahInSurah: Int): File =
        File(surahCacheDir(reciterId, surahNumber), "a$ayahInSurah.mp3")

    fun cacheKey(reciterId: String, surahNumber: Int): String = "${reciterId}_$surahNumber"

    fun refreshDownloadedCache() {
        scope.launch(Dispatchers.IO) {
            val root = File(context.filesDir, "quran_audio")
            val keys = mutableSetOf<String>()
            if (root.exists()) {
                root.listFiles()?.forEach { reciterDir ->
                    if (reciterDir.isDirectory) {
                        reciterDir.listFiles()?.forEach { surahDir ->
                            if (surahDir.isDirectory && surahDir.name.startsWith("s")) {
                                val doneMarker = File(surahDir, ".complete")
                                if (doneMarker.exists()) {
                                    val sn = surahDir.name.removePrefix("s").toIntOrNull()
                                    if (sn != null) keys.add(cacheKey(reciterDir.name, sn))
                                }
                            }
                        }
                    }
                }
            }
            _state.update { it.copy(downloadedSurahKeys = keys) }
        }
    }

    fun isSurahDownloaded(reciterId: String, surahNumber: Int): Boolean =
        _state.value.downloadedSurahKeys.contains(cacheKey(reciterId, surahNumber))

    fun setReciter(reciterId: String) {
        _state.update { it.copy(reciterId = reciterId) }
    }

    fun playQuranAyah(surah: Surah, ayahNumberInSurah: Int, reciterId: String = _state.value.reciterId) {
        val idx = surah.ayahs.indexOfFirst { it.numberInSurah == ayahNumberInSurah }.coerceAtLeast(0)
        activeSurah = surah
        activeAyahIndex = idx
        playActiveQuranIndex(reciterId)
    }

    private fun playActiveQuranIndex(reciterId: String) {
        val surah = activeSurah ?: return
        val ayah = surah.ayahs.getOrNull(activeAyahIndex) ?: run {
            stop()
            return
        }
        val reciter = BuiltInReciters.byId(reciterId)
        val cachedFile = ayahCacheFile(reciterId, surah.number, ayah.numberInSurah)
        val sourcePath = if (cachedFile.exists() && cachedFile.length() > 512) {
            cachedFile.absolutePath
        } else {
            reciter.ayahAudioUrl(ayah.globalNumber)
        }
        val isLocal = cachedFile.exists() && cachedFile.length() > 512

        _state.update {
            it.copy(
                mode = AudioMode.QURAN,
                isPlaying = false,
                isBuffering = true,
                title = "سورة ${surah.shortName} — الآية ${ayah.numberInSurah}",
                subtitle = "${reciter.nameAr}${if (isLocal) " • أوفلاين" else " • بث مباشر"}",
                currentSurahNumber = surah.number,
                currentAyahNumber = ayah.numberInSurah,
                currentLectureId = null,
                reciterId = reciterId,
                errorMessage = null
            )
        }

        startMediaPlayer(
            source = sourcePath,
            onComplete = {
                val nextIdx = activeAyahIndex + 1
                if (nextIdx < surah.ayahs.size) {
                    activeAyahIndex = nextIdx
                    playActiveQuranIndex(reciterId)
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = 0) }
                }
            },
            offlineHint = "تعذّر تشغيل التلاوة. تأكد من الاتصال بالإنترنت أو قم بتحميل السورة مسبقاً للاستماع بدون إنترنت."
        )
    }

    fun playLocalLecture(lectureId: String, title: String, scholarName: String, localFilePath: String) {
        val file = File(localFilePath)
        if (!file.exists()) {
            _state.update {
                it.copy(errorMessage = "ملف الصوت المحلي غير موجود. يرجى إعادة إرفاقه من الجهاز.")
            }
            return
        }
        activeSurah = null
        _state.update {
            it.copy(
                mode = AudioMode.LECTURE,
                isPlaying = false,
                isBuffering = true,
                title = title,
                subtitle = "$scholarName • محاضرة أوفلاين",
                currentSurahNumber = null,
                currentAyahNumber = null,
                currentLectureId = lectureId,
                errorMessage = null
            )
        }
        startMediaPlayer(
            source = localFilePath,
            onComplete = {
                _state.update { it.copy(isPlaying = false, positionMs = 0) }
            },
            offlineHint = "تعذّر تشغيل الملف الصوتي المحلي. تأكد أن صيغة الملف مدعومة (MP3 / M4A / WAV)."
        )
    }

    private fun startMediaPlayer(source: String, onComplete: () -> Unit, offlineHint: String) {
        releasePlayerOnly()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { player ->
                    applySpeed(player, _state.value.playbackSpeed)
                    player.start()
                    _state.update {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = player.duration.coerceAtLeast(0),
                            positionMs = 0,
                            errorMessage = null
                        )
                    }
                    startProgressPolling()
                }
                setOnCompletionListener {
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = offlineHint
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = offlineHint
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _state.update { it.copy(isPlaying = false) }
            } else {
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                startProgressPolling()
            }
        }
    }

    fun nextAyah() {
        val surah = activeSurah ?: return
        if (activeAyahIndex + 1 < surah.ayahs.size) {
            activeAyahIndex += 1
            playActiveQuranIndex(_state.value.reciterId)
        }
    }

    fun previousAyah() {
        val surah = activeSurah ?: return
        if (activeAyahIndex > 0) {
            activeAyahIndex -= 1
            playActiveQuranIndex(_state.value.reciterId)
        }
    }

    fun seekTo(ms: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            val clamped = ms.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
            mp.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun seekRelative(deltaMs: Int) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
        val currentIdx = speeds.indexOfFirst { kotlin.math.abs(it - _state.value.playbackSpeed) < 0.05f }
        val nextSpeed = speeds[(currentIdx + 1) % speeds.size]
        _state.update { it.copy(playbackSpeed = nextSpeed) }
        mediaPlayer?.let { applySpeed(it, nextSpeed) }
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = player.playbackParams
                params.speed = speed
                player.playbackParams = params
            }
        }
    }

    fun downloadSurahForOffline(surah: Surah, reciterId: String = _state.value.reciterId) {
        val key = cacheKey(reciterId, surah.number)
        if (_state.value.downloadingSurahKey != null) return
        val reciter = BuiltInReciters.byId(reciterId)

        downloadJob?.cancel()
        downloadJob = scope.launch(Dispatchers.IO) {
            _state.update {
                it.copy(
                    downloadingSurahKey = key,
                    downloadProgress = 0.01f,
                    errorMessage = null
                )
            }
            val dir = surahCacheDir(reciterId, surah.number).apply { mkdirs() }
            val total = surah.ayahs.size.coerceAtLeast(1)
            var failed = false

            for ((index, ayah) in surah.ayahs.withIndex()) {
                if (!isActive) {
                    failed = true
                    break
                }
                val dest = ayahCacheFile(reciterId, surah.number, ayah.numberInSurah)
                if (!dest.exists() || dest.length() < 512) {
                    val ok = downloadFile(reciter.ayahAudioUrl(ayah.globalNumber), dest)
                    if (!ok) {
                        failed = true
                        break
                    }
                }
                _state.update {
                    it.copy(downloadProgress = (index + 1).toFloat() / total.toFloat())
                }
            }

            if (!failed) {
                File(dir, ".complete").writeText("ok")
                _state.update {
                    it.copy(
                        downloadingSurahKey = null,
                        downloadProgress = 0f,
                        downloadedSurahKeys = it.downloadedSurahKeys + key
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        downloadingSurahKey = null,
                        downloadProgress = 0f,
                        errorMessage = "تعذّر تحميل تلاوة السورة. يرجى التأكد من توفر اتصال بالإنترنت ثم المحاولة مجدداً."
                    )
                }
            }
        }
    }

    private fun downloadFile(urlStr: String, dest: File): Boolean {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 20_000
                requestMethod = "GET"
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return false
            }
            val tmp = File(dest.parentFile, "${dest.name}.part")
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            conn.disconnect()
            tmp.renameTo(dest)
        }.getOrDefault(false)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stop() {
        releasePlayerOnly()
        activeSurah = null
        _state.update {
            it.copy(
                mode = AudioMode.NONE,
                isPlaying = false,
                isBuffering = false,
                currentSurahNumber = null,
                currentAyahNumber = null,
                currentLectureId = null,
                positionMs = 0,
                durationMs = 0
            )
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    runCatching {
                        _state.update {
                            it.copy(
                                positionMs = mp.currentPosition.coerceAtLeast(0),
                                durationMs = mp.duration.coerceAtLeast(it.durationMs)
                            )
                        }
                    }
                }
                delay(350)
            }
        }
    }

    private fun releasePlayerOnly() {
        progressJob?.cancel()
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            reset()
            release()
        }
        mediaPlayer = null
    }

    fun release() {
        downloadJob?.cancel()
        releasePlayerOnly()
    }
}
