package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun isSafeAudioStreamUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val trimmed = url.trim()
    if (trimmed.any(Char::isWhitespace)) return false
    return trimmed.startsWith("https://", ignoreCase = true)
}

internal fun isSafeLocalAudioUri(uri: Uri?): Boolean {
    if (uri == null) return false
    val scheme = uri.scheme?.lowercase() ?: return false
    return scheme == "content" || scheme == "android.resource"
}

private val STREAM_HTTP_HEADERS: Map<String, String> = mapOf(
    "User-Agent" to "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36",
    "Accept" to "*/*"
)

data class MusicPlayerState(
    val tracks: List<AudioTrackItem> = defaultQuranStations,
    val selectedCategory: QuranStationCategory = QuranStationCategory.ALL,
    val currentIndex: Int = 0,
    val currentEpisodeIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val streamErrorAr: String? = null,
    val positionSeconds: Int = 0,
    val volume: Float = 0.85f,
    val isShuffle: Boolean = false,
    val isRepeat: Boolean = true
) {
    val currentTrack: AudioTrackItem
        get() = tracks.getOrElse(currentIndex) { tracks.first() }

    val currentEpisode: AudioEpisode?
        get() = currentTrack.episodes.getOrNull(currentEpisodeIndex)

    val activeSubtitleAr: String
        get() {
            val episode = currentEpisode
            return if (episode != null) {
                "${episode.titleAr} (${currentEpisodeIndex + 1}/${currentTrack.episodes.size})"
            } else {
                currentTrack.artist
            }
        }

    val filteredTracksWithIndices: List<Pair<Int, AudioTrackItem>>
        get() = tracks.mapIndexedNotNull { index, item ->
            if (selectedCategory == QuranStationCategory.ALL || item.category == selectedCategory) {
                index to item
            } else {
                null
            }
        }

    val progressFraction: Float
        get() = if (currentTrack.isLiveStream) {
            1f
        } else if (currentTrack.durationSeconds > 0) {
            (positionSeconds.toFloat() / currentTrack.durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

class CarAudioEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private val playerDispatcherLazy = lazy {
        Executors
            .newSingleThreadExecutor { r -> Thread(r, "HavalAudioPlayerThread").apply { isDaemon = true } }
            .asCoroutineDispatcher()
    }
    private val playerDispatcher: ExecutorCoroutineDispatcher get() = playerDispatcherLazy.value
    private val playbackRequestSeq = AtomicLong(0L)
    private val localTrackSeq = AtomicLong(0L)
    private val isReleased = AtomicBoolean(false)

    private var tickerJob: Job? = null
    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    private fun launchOnPlayerDispatcher(block: suspend () -> Unit) {
        if (isReleased.get()) return
        try {
            scope.launch(playerDispatcher) {
                if (!isReleased.get()) {
                    block()
                }
            }
        } catch (_: RejectedExecutionException) {
        }
    }

    fun selectCategory(category: QuranStationCategory) {
        _state.update { it.copy(selectedCategory = category) }
    }

    fun togglePlayPause() {
        val nextPlaying = !_state.value.isPlaying
        _state.update { it.copy(isPlaying = nextPlaying, streamErrorAr = null) }
        if (nextPlaying) {
            startPlayback()
        } else {
            stopPlaybackResources()
        }
    }

    fun nextTrack() {
        val current = _state.value
        val candidates = current.filteredTracksWithIndices.map { it.first }
            .ifEmpty { current.tracks.indices.toList() }
        val nextIdx = if (current.isShuffle && candidates.size > 1) {
            candidates.filter { it != current.currentIndex }.randomOrNull() ?: current.currentIndex
        } else {
            val pos = candidates.indexOf(current.currentIndex)
            if (pos >= 0) candidates[(pos + 1) % candidates.size] else candidates.first()
        }
        _state.update {
            it.copy(
                currentIndex = nextIdx,
                currentEpisodeIndex = 0,
                positionSeconds = 0,
                streamErrorAr = null
            )
        }
        if (_state.value.isPlaying) {
            startPlayback()
        } else {
            stopPlaybackResources()
        }
    }

    fun previousTrack() {
        val current = _state.value
        val candidates = current.filteredTracksWithIndices.map { it.first }
            .ifEmpty { current.tracks.indices.toList() }
        val prevIdx = if (!current.currentTrack.isLiveStream && current.positionSeconds > 4) {
            current.currentIndex
        } else {
            val pos = candidates.indexOf(current.currentIndex)
            if (pos > 0) candidates[pos - 1] else candidates.last()
        }
        val resetEpisode = prevIdx != current.currentIndex
        _state.update {
            it.copy(
                currentIndex = prevIdx,
                currentEpisodeIndex = if (resetEpisode) 0 else it.currentEpisodeIndex,
                positionSeconds = 0,
                streamErrorAr = null
            )
        }
        if (_state.value.isPlaying) {
            startPlayback()
        } else {
            stopPlaybackResources()
        }
    }

    fun selectTrack(index: Int) {
        if (index !in _state.value.tracks.indices) return
        val switchingTrack = index != _state.value.currentIndex
        _state.update {
            it.copy(
                currentIndex = index,
                currentEpisodeIndex = if (switchingTrack) 0 else it.currentEpisodeIndex,
                positionSeconds = 0,
                isPlaying = true,
                streamErrorAr = null
            )
        }
        startPlayback()
    }

    fun selectEpisode(episodeIndex: Int) {
        val current = _state.value
        val track = current.currentTrack
        if (episodeIndex !in track.episodes.indices) return
        _state.update {
            it.copy(
                currentEpisodeIndex = episodeIndex,
                positionSeconds = 0,
                isPlaying = true,
                streamErrorAr = null
            )
        }
        startPlayback()
    }

    fun nextEpisode() {
        val current = _state.value
        val episodes = current.currentTrack.episodes
        if (episodes.isEmpty()) {
            nextTrack()
            return
        }
        val nextEp = (current.currentEpisodeIndex + 1) % episodes.size
        selectEpisode(nextEp)
    }

    fun previousEpisode() {
        val current = _state.value
        val episodes = current.currentTrack.episodes
        if (episodes.isEmpty()) {
            previousTrack()
            return
        }
        val prevEp = if (current.currentEpisodeIndex > 0) current.currentEpisodeIndex - 1 else episodes.lastIndex
        selectEpisode(prevEp)
    }

    private fun onTrackOrEpisodeCompleted() {
        val current = _state.value
        val track = current.currentTrack
        if (track.isEpisodeSeries) {
            val nextEpIdx = current.currentEpisodeIndex + 1
            if (nextEpIdx in track.episodes.indices) {
                selectEpisode(nextEpIdx)
                return
            } else if (current.isRepeat) {
                selectEpisode(0)
                return
            }
        }
        if (current.isRepeat && current.tracks.size == 1) {
            _state.update { it.copy(positionSeconds = 0) }
            startPlayback()
        } else {
            nextTrack()
        }
    }

    fun seekToFraction(fraction: Float) {
        val currentTrack = _state.value.currentTrack
        if (currentTrack.isLiveStream) return
        val duration = currentTrack.durationSeconds
        if (duration <= 0) return
        val targetSec = (fraction.coerceIn(0f, 1f) * duration).toInt()
        _state.update { it.copy(positionSeconds = targetSec) }
        launchOnPlayerDispatcher {
            try {
                mediaPlayer?.seekTo(targetSec * 1000)
            } catch (_: Exception) {
            }
        }
    }

    private var duckJob: Job? = null

    fun setVolume(volume: Float) {
        val clamped = if (volume.isFinite()) volume.coerceIn(0f, 1f) else 0.85f
        _state.update { it.copy(volume = clamped) }
        launchOnPlayerDispatcher {
            try {
                mediaPlayer?.setVolume(clamped, clamped)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Temporarily lowers internal radio/Quran playback volume during a road-hazard alert
     * without ever pausing or interrupting continuous recitation/Adhkar.
     */
    fun duckTemporarily(durationMs: Long = 3_600L, duckFactor: Float = 0.22f) {
        if (isReleased.get()) return
        val clampedFactor = duckFactor.coerceIn(0.10f, 0.70f)
        duckJob?.cancel()
        launchOnPlayerDispatcher {
            try {
                val ducked = (_state.value.volume * clampedFactor).coerceIn(0.05f, 1f)
                mediaPlayer?.setVolume(ducked, ducked)
            } catch (_: Exception) {
            }
        }
        duckJob = scope.launch {
            delay(durationMs.coerceIn(800L, 10_000L))
            if (!isReleased.get()) {
                val restoreVol = _state.value.volume
                launchOnPlayerDispatcher {
                    try {
                        mediaPlayer?.setVolume(restoreVol, restoreVol)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun toggleRepeat() {
        _state.update { it.copy(isRepeat = !it.isRepeat) }
    }

    fun addLocalAudioUri(uri: Uri) {
        if (!isSafeLocalAudioUri(uri)) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    streamErrorAr = "مصدر الملف الصوتي غير مدعوم أمنياً"
                )
            }
            return
        }
        scope.launch(Dispatchers.IO) {
            val name = queryDisplayName(uri) ?: "تلاوة محلية"
            val customTrack = AudioTrackItem(
                id = "local_${System.currentTimeMillis()}_${localTrackSeq.incrementAndGet()}",
                title = name.substringBeforeLast('.'),
                artist = "ملف صوتي من الجهاز",
                category = QuranStationCategory.LOCAL,
                isLiveStream = false,
                durationSeconds = 180,
                uri = uri
            )
            _state.update { current ->
                val updated = current.tracks + customTrack
                current.copy(
                    tracks = updated,
                    currentIndex = updated.lastIndex,
                    currentEpisodeIndex = 0,
                    positionSeconds = 0,
                    isPlaying = true,
                    streamErrorAr = null
                )
            }
            startPlayback()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveCandidateStreamUrls(stateSnapshot: MusicPlayerState): List<String> {
        val track = stateSnapshot.currentTrack
        val primary = stateSnapshot.currentEpisode?.streamUrl ?: track.streamUrl
        val candidates = buildList {
            if (isSafeAudioStreamUrl(primary)) add(primary!!.trim())
            track.fallbackStreamUrls.forEach { fallback ->
                if (isSafeAudioStreamUrl(fallback) && !contains(fallback.trim())) {
                    add(fallback.trim())
                }
            }
        }
        return candidates
    }

    private fun startPlayback() {
        if (isReleased.get()) return
        val snapshot = _state.value
        val track = snapshot.currentTrack
        val reqId = playbackRequestSeq.incrementAndGet()
        tickerJob?.cancel()
        _state.update { it.copy(isBuffering = true, streamErrorAr = null) }

        val validUri = isSafeLocalAudioUri(track.uri)
        val candidateUrls = resolveCandidateStreamUrls(snapshot)
        if (!validUri && candidateUrls.isEmpty()) {
            stopPlaybackResources(bumpSeq = false)
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    streamErrorAr = "رابط البث غير صالح أو غير آمن"
                )
            }
            return
        }

        // All MediaPlayer teardown and setup runs off the Main Thread on playerDispatcher
        launchOnPlayerDispatcher {
            releasePlayerOnWorker()
            if (playbackRequestSeq.get() != reqId || !_state.value.isPlaying) return@launchOnPlayerDispatcher
            createAndPreparePlayerOnWorker(track, candidateUrls, attemptIndex = 0, reqId = reqId)
        }

        tickerJob = scope.launch {
            while (isActive && _state.value.isPlaying && !isReleased.get()) {
                delay(1000L)
                val current = _state.value
                if (!current.isPlaying || current.isBuffering || isReleased.get()) continue

                val mpPos = try {
                    withContext(playerDispatcher) {
                        mediaPlayer?.let { mp ->
                            try {
                                if (mp.isPlaying) mp.currentPosition / 1000 else null
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    null
                }
                if (mpPos != null) {
                    _state.update { it.copy(positionSeconds = mpPos) }
                } else if (!current.currentTrack.isLiveStream && current.currentTrack.uri != null) {
                    val nextPos = current.positionSeconds + 1
                    if (current.currentTrack.durationSeconds > 0 && nextPos >= current.currentTrack.durationSeconds) {
                        onTrackOrEpisodeCompleted()
                    } else {
                        _state.update { it.copy(positionSeconds = nextPos) }
                    }
                }
            }
        }
    }

    private fun releasePlayerOnWorker() {
        val existing = mediaPlayer
        mediaPlayer = null
        if (existing != null) {
            try {
                existing.setOnPreparedListener(null)
                existing.setOnCompletionListener(null)
                existing.setOnErrorListener(null)
                existing.reset()
            } catch (_: Exception) {
            }
            try {
                existing.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun createAndPreparePlayerOnWorker(
        track: AudioTrackItem,
        candidateUrls: List<String>,
        attemptIndex: Int,
        reqId: Long
    ) {
        var mp: MediaPlayer? = null
        try {
            mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                val localUri = track.uri
                val remoteUrl = candidateUrls.getOrNull(attemptIndex)
                if (localUri != null && isSafeLocalAudioUri(localUri)) {
                    setDataSource(context, localUri)
                } else if (remoteUrl != null && isSafeAudioStreamUrl(remoteUrl)) {
                    setDataSource(context, Uri.parse(remoteUrl), STREAM_HTTP_HEADERS)
                } else {
                    throw IllegalArgumentException("Unsupported media source")
                }
                setOnPreparedListener { player ->
                    if (isReleased.get() || playbackRequestSeq.get() != reqId || !_state.value.isPlaying) {
                        try {
                            player.reset()
                        } catch (_: Exception) {
                        }
                        try {
                            player.release()
                        } catch (_: Exception) {
                        }
                        return@setOnPreparedListener
                    }
                    val durationSec = if (track.isLiveStream) {
                        0
                    } else {
                        try {
                            (player.duration / 1000).coerceAtLeast(1)
                        } catch (_: Exception) {
                            180
                        }
                    }
                    _state.update { state ->
                        val updated = state.tracks.toMutableList()
                        if (!track.isLiveStream && state.currentIndex in updated.indices) {
                            updated[state.currentIndex] = updated[state.currentIndex].copy(durationSeconds = durationSec)
                        }
                        state.copy(tracks = updated, isBuffering = false, streamErrorAr = null)
                    }
                    val vol = _state.value.volume
                    try {
                        player.setVolume(vol, vol)
                        player.start()
                    } catch (_: Exception) {
                    }
                }
                setOnCompletionListener {
                    if (playbackRequestSeq.get() == reqId && !track.isLiveStream) {
                        onTrackOrEpisodeCompleted()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (playbackRequestSeq.get() == reqId) {
                        if (track.uri == null && attemptIndex + 1 < candidateUrls.size) {
                            launchOnPlayerDispatcher {
                                releasePlayerOnWorker()
                                if (playbackRequestSeq.get() == reqId && _state.value.isPlaying) {
                                    createAndPreparePlayerOnWorker(
                                        track = track,
                                        candidateUrls = candidateUrls,
                                        attemptIndex = attemptIndex + 1,
                                        reqId = reqId
                                    )
                                }
                            }
                        } else {
                            _state.update {
                                it.copy(
                                    isPlaying = false,
                                    isBuffering = false,
                                    streamErrorAr = "تعذر تشغيل البث حالياً — تأكد من اتصال الإنترنت أو جرّب قناة أخرى"
                                )
                            }
                        }
                    }
                    true
                }
                prepareAsync()
            }
            if (playbackRequestSeq.get() != reqId || !_state.value.isPlaying) {
                try {
                    mp.reset()
                } catch (_: Exception) {
                }
                try {
                    mp.release()
                } catch (_: Exception) {
                }
            } else {
                mediaPlayer = mp
            }
        } catch (_: Exception) {
            try {
                mp?.release()
            } catch (_: Exception) {
            }
            if (playbackRequestSeq.get() == reqId) {
                if (track.uri == null && attemptIndex + 1 < candidateUrls.size) {
                    createAndPreparePlayerOnWorker(
                        track = track,
                        candidateUrls = candidateUrls,
                        attemptIndex = attemptIndex + 1,
                        reqId = reqId
                    )
                } else {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            streamErrorAr = "تعذر الاتصال بالبث الصوتي — تأكد من الإنترنت"
                        )
                    }
                }
            }
        }
    }

    private fun stopPlaybackResources(bumpSeq: Boolean = true) {
        if (bumpSeq) {
            playbackRequestSeq.incrementAndGet()
        }
        tickerJob?.cancel()
        _state.update { it.copy(isBuffering = false) }
        launchOnPlayerDispatcher {
            releasePlayerOnWorker()
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        playbackRequestSeq.incrementAndGet()
        tickerJob?.cancel()
        duckJob?.cancel()
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
        if (!playerDispatcherLazy.isInitialized()) {
            releasePlayerOnWorker()
            return
        }
        try {
            scope.launch(playerDispatcher) {
                releasePlayerOnWorker()
                runCatching { playerDispatcher.close() }
            }
        } catch (_: RejectedExecutionException) {
            releasePlayerOnWorker()
            runCatching { playerDispatcher.close() }
        }
    }
}
