package com.goesplayer.playback.impl.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackController: PlaybackController,
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val seek = MutableStateFlow<Seek?>(null)
    private val optionsOf = MutableStateFlow<NowPlaying?>(null)
    private var hasShownSong = playbackController.state.value.nowPlaying != null
    private var lastSample: PositionSample? = null
    private var lastPosition: PlayerPosition? = null
    private var lastIsPlaying = false

    private val playerState: StateFlow<PlayerState> = playbackController.state
        .transformLatest { state ->
            if (state.nowPlaying == null && hasShownSong) delay(EMPTY_DELAY_MS)
            emit(state)
        }
        .onEach { state -> if (state.nowPlaying != null) hasShownSong = true else optionsOf.value = null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), playbackController.state.value)

    private val librarySong: StateFlow<Song?> = playerState
        .map { it.nowPlaying?.songId }
        .distinctUntilChanged()
        .flatMapLatest { libraryRepository.observeSongs(listOfNotNull(it)) }
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val durationMs: Flow<Long> = combine(playerState, librarySong) { state, song -> state.durationMs(song) }

    private val options: Flow<PlayerSongOptions?> = optionsOf.flatMapLatest { nowPlaying ->
        if (nowPlaying == null) {
            flowOf(null)
        } else {
            libraryRepository.observeSongs(listOf(nowPlaying.songId)).map { nowPlaying.options(it.firstOrNull()) }
        }
    }

    val uiState: StateFlow<PlayerUiState> = combine(playerState, librarySong, options) { state, song, options ->
        state.toUiState(song, options) ?: if (hasShownSong) PlayerUiState.Empty else PlayerUiState.Loading
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = playbackController.state.value.toUiState(song = null, options = null) ?: PlayerUiState.Loading,
    )

    private val samples: Flow<PositionSample> = playbackController.position.map { positionMs ->
        val sample = PositionSample(playbackController.state.value.nowPlaying?.songId, positionMs)
        val previous = lastSample
        if (sample.songId != null || previous == null) lastSample = sample
        seek.update { if (it is Seek.Sent && it.isReachedBy(sample, previous)) null else it }
        lastSample ?: sample
    }

    val position: StateFlow<PlayerPosition?> = combine(
        samples,
        seek,
        playerState,
        durationMs,
    ) { sample, seek, state, duration ->
        val songId = state.nowPlaying?.songId ?: return@combine null
        val positionMs = when {
            seek != null && seek.songId == songId -> seek.positionMs
            sample.songId == songId -> sample.positionMs
            else -> 0
        }.coerceIn(0, duration)
        val previous = lastPosition?.takeIf { it.songId == songId }
        val speaksNow = previous == null || seek != null || !state.isPlaying || state.isPlaying != lastIsPlaying ||
            abs(positionMs - previous.positionMs) > JUMP_MS ||
            positionMs / SPOKEN_INTERVAL_MS != previous.spokenPositionMs / SPOKEN_INTERVAL_MS
        lastIsPlaying = state.isPlaying
        PlayerPosition(songId, positionMs, if (speaksNow) positionMs else previous.spokenPositionMs)
            .also { lastPosition = it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun onSeekChange(positionMs: Long) {
        val songId = playerState.value.nowPlaying?.songId
        seek.update { if (it is Seek.Dragging && it.songId != songId) it else Seek.Dragging(positionMs, songId) }
    }

    fun onSeekFinished() {
        val dragging = seek.value as? Seek.Dragging ?: return
        val songId = playerState.value.nowPlaying?.songId
        val durationMs = playerState.value.durationMs(librarySong.value)
        if (dragging.songId != songId || durationMs <= 0) {
            seek.value = null
            return
        }
        val sent = Seek.Sent(dragging.positionMs.coerceIn(0, durationMs), songId)
        seek.value = sent
        playbackController.seekTo(sent.positionMs)
        viewModelScope.launch {
            delay(SENT_TIMEOUT_MS)
            seek.update { if (it === sent) null else it }
        }
    }

    fun onSeekCancelled() {
        seek.update { if (it is Seek.Dragging) null else it }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun openOptions() {
        optionsOf.value = playerState.value.nowPlaying
    }

    fun dismissOptions() {
        optionsOf.value = null
    }

    private data class PositionSample(val songId: SongId?, val positionMs: Long)

    private sealed interface Seek {
        val positionMs: Long
        val songId: SongId?

        data class Dragging(override val positionMs: Long, override val songId: SongId?) : Seek

        class Sent(override val positionMs: Long, override val songId: SongId?) : Seek {
            fun isReachedBy(sample: PositionSample, previous: PositionSample?): Boolean =
                sample.songId != songId ||
                    abs(sample.positionMs - positionMs) <= REACHED_TOLERANCE_MS ||
                    sample.positionMs < positionMs - REACHED_TOLERANCE_MS &&
                    previous != null &&
                    previous.songId == songId &&
                    sample.positionMs < previous.positionMs - REACHED_TOLERANCE_MS
        }
    }

    private companion object {
        const val REACHED_TOLERANCE_MS = 1_000L
        const val SENT_TIMEOUT_MS = 1_000L
        const val EMPTY_DELAY_MS = 1_500L
        const val SPOKEN_INTERVAL_MS = 10_000L
        const val JUMP_MS = 2_000L
    }
}

private fun PlayerState.toUiState(song: Song?, options: PlayerSongOptions?): PlayerUiState.Playing? {
    val nowPlaying = nowPlaying ?: return null
    val currentSong = song?.takeIf { it.id == nowPlaying.songId }
    return PlayerUiState.Playing(
        songId = nowPlaying.songId,
        title = nowPlaying.title,
        artist = nowPlaying.artist,
        artistId = currentSong?.knownArtistId,
        album = song?.album,
        albumId = currentSong?.knownAlbumId,
        artworkUri = nowPlaying.artworkUri,
        durationMs = durationMs(song),
        isPlaying = isPlaying,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        options = options,
        error = error?.let { PlayerSongError(it, canSkipToNext = hasNext) },
    )
}

private fun PlayerState.durationMs(song: Song?): Long =
    if (durationMs > 0) durationMs else song?.takeIf { it.id == nowPlaying?.songId }?.durationMs?.coerceAtLeast(0) ?: 0

private fun NowPlaying.options(song: Song?) = PlayerSongOptions(
    songId = songId,
    title = title,
    artist = artist,
    artistId = song?.knownArtistId,
    album = song?.album,
    albumId = song?.knownAlbumId,
    artworkUri = artworkUri,
)

private val Song.knownArtistId: ArtistId?
    get() = artistId.takeIf { artist != null }

private val Song.knownAlbumId: AlbumId?
    get() = albumId.takeIf { album != null }
