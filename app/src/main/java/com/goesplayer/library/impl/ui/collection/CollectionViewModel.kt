package com.goesplayer.library.impl.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.CollectionRoute
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.withDisplayNames
import com.goesplayer.library.toCollection
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.currentSong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class CollectionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val collection = savedStateHandle.toRoute<CollectionRoute>().toCollection()

    private val optionsSongId = MutableStateFlow<SongId?>(null)

    private val folderName: Flow<String?> = when (collection) {
        is SongCollection.ByFolder -> libraryRepository.observeFolders().map { folders ->
            folders.withDisplayNames().firstOrNull { (folder, _) -> folder.path == collection.path }?.second
        }
        else -> flowOf(null)
    }

    private val content: Flow<CollectionUiState.Loaded?> = combine(
        libraryRepository.observeSongs(collection),
        folderName,
    ) { songs, folderName ->
        if (songs.isEmpty()) {
            null
        } else {
            CollectionUiState.Loaded(
                header = songs.header(folderName),
                totalDurationMs = songs.sumOf { it.durationMs.coerceAtLeast(0) },
                songs = songs,
            )
        }
    }.onEach { content ->
        optionsSongId.update { id -> id?.takeIf { content?.songs.orEmpty().any { song -> song.id == id } } }
    }

    val uiState: StateFlow<CollectionUiState> = combine(
        content,
        playbackController.currentSong,
        optionsSongId,
    ) { content, currentSong, optionsSongId ->
        content?.copy(
            currentSong = currentSong,
            options = content.songs.firstOrNull { it.id == optionsSongId }?.options(),
        ) ?: CollectionUiState.Gone
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUiState.Loading)

    private val queue: List<SongId>
        get() = (uiState.value as? CollectionUiState.Loaded)?.songs.orEmpty().map { it.id }

    fun play(songId: SongId) {
        val queue = queue
        val startIndex = queue.indexOf(songId)
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    fun playAll() {
        val queue = queue
        if (queue.isEmpty()) return
        playbackController.play(queue, startIndex = 0)
    }

    fun playShuffled() = playbackController.playShuffled(queue)

    fun openOptions(songId: SongId) {
        optionsSongId.value = songId
    }

    fun dismissOptions() {
        optionsSongId.value = null
    }

    private fun List<Song>.header(folderName: String?): CollectionHeader = when (collection) {
        is SongCollection.ByArtist -> CollectionHeader.Artist(name = mapNotNull { it.artist }.minOrNull())
        is SongCollection.ByAlbum -> CollectionHeader.Album(
            title = mapNotNull { it.album }.minOrNull(),
            artist = mapNotNull { song -> song.artist?.let { AlbumArtist(song.artistId, it) } }.minByOrNull { it.name },
            artworkUri = first().uri,
        )
        is SongCollection.ByGenre -> CollectionHeader.Genre(name = collection.name)
        is SongCollection.ByFolder -> CollectionHeader.Folder(
            name = folderName ?: first().folderName ?: collection.path,
        )
    }

    private fun Song.options() = CollectionSongOptions(
        song = this,
        canOpenAlbum = album != null && collection !is SongCollection.ByAlbum,
        canOpenArtist = artist != null && collection !is SongCollection.ByArtist,
    )
}
