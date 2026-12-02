package com.goesplayer.home.impl.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StartViewModel @Inject constructor(
    private val playbackController: PlaybackController,
    private val libraryRepository: LibraryRepository,
    librarySynchronizer: LibrarySynchronizer,
    playlistRepository: PlaylistRepository,
) : ViewModel() {

    private var queueKnown = playbackController.state.value.nowPlaying != null
    private var shuffleJob: Job? = null

    private val playback: StateFlow<Playback?> = playbackController.state
        .map { Playback(it.nowPlaying, it.isPlaying, it.durationMs) }
        .distinctUntilChanged()
        .transformLatest { playback ->
            if (playback.nowPlaying == null && !queueKnown) delay(QUEUE_RESTORE_GRACE_MS)
            queueKnown = true
            emit(playback)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val listening: Flow<Listening> = playback
        .map { it?.let { playback -> SongKey(playback.nowPlaying?.songId) } }
        .distinctUntilChanged()
        .flatMapLatest { key ->
            val songId = key?.songId
            when {
                key == null -> flowOf(Listening.Unknown)
                songId == null -> flowOf(Listening.None)
                else -> listeningTo(songId)
            }
        }

    private val library: Flow<LibraryState> = combine(
        libraryRepository.observeHasSongs(),
        librarySynchronizer.status,
    ) { hasSongs, status ->
        when {
            hasSongs -> LibraryState.HasSongs
            status.lastResult == LibrarySyncResult.NoSongs || status.lastResult == LibrarySyncResult.Unavailable ->
                LibraryState.Empty
            else -> LibraryState.Loading
        }
    }.runningReduce { previous, next ->
        if (previous == LibraryState.Empty && next == LibraryState.Loading) previous else next
    }

    val uiState: StateFlow<StartUiState> = combine(
        library,
        listening,
        playlistRepository.observePlaylists(),
    ) { library, listening, playlists ->
        when {
            library == LibraryState.Empty -> StartUiState.EmptyLibrary
            library == LibraryState.Loading || listening == Listening.Unknown -> StartUiState.Loading
            else -> StartUiState.Loaded(
                continueListening = (listening as? Listening.Song)?.continueListening,
                playlists = playlists.take(MAX_PLAYLISTS),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState.Loading)

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun playAllShuffled() {
        if (shuffleJob?.isActive == true) return
        shuffleJob = viewModelScope.launch {
            playbackController.playShuffled(libraryRepository.observeSongs().first().map { it.id })
        }
    }

    private fun listeningTo(songId: SongId): Flow<Listening> = combine(
        libraryRepository.observeSongs(listOf(songId)).map { it.firstOrNull() },
        playback
            .map { playback -> playback?.takeIf { it.nowPlaying?.songId == songId } }
            .filterNotNull()
            .flatMapLatest { playback -> statusOf(playback).map { playback to it } },
    ) { song, (playback, status) ->
        playback.nowPlaying?.let { Listening.Song(it.toContinueListening(playback.durationMs, song, status)) }
            ?: Listening.None
    }

    private fun statusOf(playback: Playback): Flow<PlayerStatus> =
        if (playback.isPlaying) {
            flowOf(PlayerStatus.Playing)
        } else {
            playbackController.position
                .map { it.coerceAtLeast(0) / SECOND_MS * SECOND_MS }
                .distinctUntilChanged()
                .map { PlayerStatus.Paused(it) }
        }

    private data class Playback(val nowPlaying: NowPlaying?, val isPlaying: Boolean, val durationMs: Long)

    private data class SongKey(val songId: SongId?)

    private sealed interface Listening {
        data object Unknown : Listening
        data object None : Listening
        data class Song(val continueListening: ContinueListening) : Listening
    }

    private sealed interface PlayerStatus {
        data object Playing : PlayerStatus
        data class Paused(val positionMs: Long) : PlayerStatus
    }

    private enum class LibraryState { Loading, Empty, HasSongs }

    private fun NowPlaying.toContinueListening(
        playerDurationMs: Long,
        song: Song?,
        status: PlayerStatus,
    ): ContinueListening {
        val currentSong = song?.takeIf { it.id == songId }
        return ContinueListening(
            title = title,
            artist = artist,
            album = currentSong?.album,
            artworkUri = artworkUri,
            status = when (status) {
                PlayerStatus.Playing -> ListeningStatus.Playing
                is PlayerStatus.Paused -> {
                    val duration = playerDurationMs.takeIf { it > 0 } ?: currentSong?.durationMs?.coerceAtLeast(0) ?: 0
                    val position = if (duration > 0) status.positionMs.coerceAtMost(duration) else status.positionMs
                    ListeningStatus.Paused(positionMs = position, durationMs = duration)
                }
            },
        )
    }

    private companion object {
        const val QUEUE_RESTORE_GRACE_MS = 1_500L
        const val MAX_PLAYLISTS = 10
        const val SECOND_MS = 1_000L
    }
}
