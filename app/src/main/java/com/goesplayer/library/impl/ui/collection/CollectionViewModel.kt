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
import com.goesplayer.library.impl.ui.displayNames
import com.goesplayer.library.toCollection
import com.goesplayer.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CollectionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val collection = savedStateHandle.toRoute<CollectionRoute>().toCollection()

    private val folderTitle: Flow<String?> = when (collection) {
        is SongCollection.ByFolder -> libraryRepository.observeFolders().map { folders ->
            folders.zip(folders.displayNames()).firstOrNull { (folder, _) -> folder.path == collection.path }?.second
        }
        else -> flowOf(null)
    }

    val uiState: StateFlow<CollectionUiState> = combine(
        libraryRepository.observeSongs(collection),
        folderTitle,
    ) { songs, folderTitle ->
        if (songs.isEmpty()) {
            CollectionUiState.Gone
        } else {
            CollectionUiState.Loaded(
                title = folderTitle?.let(CollectionTitle::Named) ?: songs.title(),
                songs = songs,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUiState.Loading)

    fun play(songId: SongId) {
        val songs = (uiState.value as? CollectionUiState.Loaded)?.songs ?: return
        val queue = songs.map { it.id }
        val startIndex = queue.indexOf(songId)
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    private fun List<Song>.title(): CollectionTitle = when (collection) {
        is SongCollection.ByArtist ->
            mapNotNull { it.artist }.minOrNull()?.let(CollectionTitle::Named) ?: CollectionTitle.UnknownArtist
        is SongCollection.ByAlbum ->
            mapNotNull { it.album }.minOrNull()?.let(CollectionTitle::Named) ?: CollectionTitle.UnknownAlbum
        is SongCollection.ByGenre -> collection.name?.let(CollectionTitle::Named) ?: CollectionTitle.UnknownGenre
        is SongCollection.ByFolder -> CollectionTitle.Named(first().folderName ?: collection.path)
    }
}
