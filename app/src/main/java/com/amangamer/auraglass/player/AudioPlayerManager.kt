package com.amangamer.auraglass.player

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerUiState(
    val currentTrack: MusicTrack? = null,
    val queue: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val eqEnabled: Boolean = false,
    val eqBands: List<Pair<String, Short>> = emptyList(),
    val eqBandRange: Pair<Short, Short> = Pair(-1500, 1500),
    val bassBoostStrength: Short = 0
)

class AudioPlayerManager(context: Context) {
    private val audioAttributes = AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .build()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                val track = _uiState.value.queue.getOrNull(idx)
                _uiState.value = _uiState.value.copy(
                    currentIndex = idx,
                    currentTrack = track,
                    durationMs = player.duration.coerceAtLeast(track?.durationMs ?: 0L)
                )
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    ensureAudioEffects()
                    _uiState.value = _uiState.value.copy(durationMs = player.duration.coerceAtLeast(0L))
                }
            }
        })
    }

    private fun ensureAudioEffects() {
        val sessionId = player.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || equalizer != null) return
        try {
            val eq = Equalizer(0, sessionId).apply { enabled = false }
            val bb = BassBoost(0, sessionId).apply { enabled = false }
            equalizer = eq
            bassBoost = bb
            val bands = (0 until eq.numberOfBands).map { i ->
                val hz = eq.getCenterFreq(i.toShort()) / 1000
                (if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz") to eq.getBandLevel(i.toShort())
            }
            val range = eq.bandLevelRange
            _uiState.value = _uiState.value.copy(eqBands = bands, eqBandRange = range[0] to range[1])
        } catch (_: Exception) {}
    }

    fun playQueue(tracks: List<MusicTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val items = tracks.map { track ->
            MediaItem.Builder().setMediaId(track.id).setUri(track.contentUri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).setAlbumTitle(track.album).setArtworkUri(track.artworkUri).build())
                .build()
        }
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _uiState.value = _uiState.value.copy(queue = tracks, currentIndex = safeIdx, currentTrack = tracks[safeIdx], durationMs = tracks[safeIdx].durationMs)
        player.setMediaItems(items, safeIdx, 0L)
        player.prepare()
        player.play()
    }

    fun togglePlayPause() { if (player.isPlaying) player.pause() else player.play() }
    fun skipNext() { if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
    fun skipPrevious() { if (player.currentPosition > 3_000L) player.seekTo(0L) else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem() }
    fun seekTo(ms: Long) { player.seekTo(ms.coerceAtLeast(0L)); _uiState.value = _uiState.value.copy(positionMs = ms.coerceAtLeast(0L)) }
    fun toggleShuffle() { val next = !player.shuffleModeEnabled; player.shuffleModeEnabled = next; _uiState.value = _uiState.value.copy(shuffleEnabled = next) }
    fun cycleRepeatMode() {
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
        _uiState.value = _uiState.value.copy(repeatMode = next)
    }
    fun syncPosition() {
        _uiState.value = _uiState.value.copy(
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.coerceAtLeast(_uiState.value.currentTrack?.durationMs ?: 0L)
        )
    }
    fun setEqEnabled(enabled: Boolean) {
        ensureAudioEffects()
        equalizer?.enabled = enabled
        bassBoost?.enabled = enabled && _uiState.value.bassBoostStrength > 0
        _uiState.value = _uiState.value.copy(eqEnabled = enabled)
    }
    fun setEqBandLevel(bandIndex: Int, levelMb: Short) {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val clamped = levelMb.coerceIn(range[0], range[1])
        eq.setBandLevel(bandIndex.toShort(), clamped)
        _uiState.value = _uiState.value.copy(eqBands = _uiState.value.eqBands.mapIndexed { idx, pair -> if (idx == bandIndex) pair.first to clamped else pair })
    }
    fun setBassBoost(strength: Short) {
        ensureAudioEffects()
        val clamped = strength.coerceIn(0, 1000)
        bassBoost?.apply { setStrength(clamped); enabled = _uiState.value.eqEnabled && clamped > 0 }
        _uiState.value = _uiState.value.copy(bassBoostStrength = clamped)
    }
    fun release() { equalizer?.release(); bassBoost?.release(); player.release() }
}
