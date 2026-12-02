package com.goesplayer.library.impl.ui.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.LibraryContent
import com.goesplayer.library.impl.ui.toLibraryContent
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.currentSong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class SongsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val librarySynchronizer: LibrarySynchronizer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val optionsSongId = MutableStateFlow<SongId?>(null)

    private val songs: Flow<List<Song>> = libraryRepository.observeSongs().onEach { songs ->
        optionsSongId.update { id -> id?.takeIf { songs.any { song -> song.id == id } } }
    }

    val uiState: StateFlow<SongsUiState> = combine(
        songs.toLibraryContent(librarySynchronizer.status),
        playbackController.currentSong,
        optionsSongId,
    ) { content, currentSong, optionsSongId ->
        when (content) {
            LibraryContent.Loading -> SongsUiState.Loading
            is LibraryContent.Empty -> SongsUiState.Empty(isSyncing = content.isSyncing)
            is LibraryContent.Loaded -> SongsUiState.Loaded(
                songs = content.items,
                currentSong = currentSong,
                optionsSong = optionsSongId?.let { id -> content.items.firstOrNull { it.id == id } },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SongsUiState.Loading)

    private val queue: List<SongId>
        get() = (uiState.value as? SongsUiState.Loaded)?.songs.orEmpty().map { it.id }

    fun play(songId: SongId) {
        val queue = queue
        val startIndex = queue.indexOf(songId)
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    fun playShuffled() = playbackController.playShuffled(queue)

    fun requestSync() = librarySynchronizer.requestSync()

    fun openOptions(songId: SongId) {
        optionsSongId.value = songId
    }

    fun dismissOptions() {
        optionsSongId.value = null
    }
}
