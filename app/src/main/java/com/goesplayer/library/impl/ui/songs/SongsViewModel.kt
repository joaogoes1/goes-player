package com.goesplayer.library.impl.ui.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.currentSong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SongsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val librarySynchronizer: LibrarySynchronizer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val optionsSongId = MutableStateFlow<SongId?>(null)

    val uiState: StateFlow<SongsUiState> = combine(
        libraryRepository.observeSongs(),
        librarySynchronizer.status,
        playbackController.currentSong,
        optionsSongId,
    ) { songs, syncStatus, currentSong, optionsSongId ->
        when {
            songs.isNotEmpty() -> SongsUiState.Loaded(
                songs = songs,
                currentSong = currentSong,
                optionsSong = optionsSongId?.let { id -> songs.firstOrNull { it.id == id } },
            )
            syncStatus.lastResult.hasNothingToShow() -> SongsUiState.Empty(isSyncing = syncStatus.isSyncing)
            else -> SongsUiState.Loading
        }
    }.runningReduce { previous, next ->
        when {
            previous is SongsUiState.Empty && next is SongsUiState.Loading -> SongsUiState.Empty(isSyncing = true)
            else -> next
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SongsUiState.Loading)

    private val songs: List<Song>
        get() = (uiState.value as? SongsUiState.Loaded)?.songs.orEmpty()

    fun play(songId: SongId) {
        val queue = songs.map { it.id }
        val startIndex = queue.indexOf(songId)
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    fun playShuffled() = playbackController.playShuffled(songs.map { it.id })

    fun requestSync() = librarySynchronizer.requestSync()

    fun openOptions(songId: SongId) {
        optionsSongId.value = songId
    }

    fun dismissOptions() {
        optionsSongId.value = null
    }
}

private fun LibrarySyncResult?.hasNothingToShow(): Boolean =
    this == LibrarySyncResult.NoSongs || this == LibrarySyncResult.Unavailable
