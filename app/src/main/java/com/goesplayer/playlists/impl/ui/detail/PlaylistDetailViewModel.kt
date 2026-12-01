package com.goesplayer.playlists.impl.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.currentSong
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistEntry
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val playlistId = PlaylistId(savedStateHandle.toRoute<PlaylistDetailRoute>().playlistId)
    private val request = MutableStateFlow<Request?>(null)
    private var deleting = false

    private val content: Flow<PlaylistDetailUiState.Loaded?> = combine(
        playlistRepository.observePlaylist(playlistId),
        playlistRepository.observeEntries(playlistId),
    ) { playlist, entries ->
        playlist?.let {
            PlaylistDetailUiState.Loaded(
                name = it.name,
                coverUris = entries.coverUris(),
                totalDurationMs = entries.sumOf { entry -> entry.song.durationMs.coerceAtLeast(0) },
                entries = entries,
            )
        }
    }.filterNot { content ->
        deleting && content?.entries?.isEmpty() == true
    }.onEach { content ->
        request.update { request -> request?.takeIf { it !is EntryRequest || content?.entryOf(it) != null } }
    }

    val uiState: StateFlow<PlaylistDetailUiState> = combine(
        content,
        playbackController.currentSong,
        request,
    ) { content, currentSong, request ->
        content?.copy(
            currentSong = currentSong,
            options = (request as? Request.Options)?.let { content.entryOf(it) }?.options(),
            entryToRemove = (request as? Request.Remove)?.let { content.entryOf(it) },
            confirmingDelete = request == Request.Delete,
        ) ?: PlaylistDetailUiState.Gone(deletedHere = deleting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistDetailUiState.Loading)

    private val loaded: PlaylistDetailUiState.Loaded?
        get() = uiState.value as? PlaylistDetailUiState.Loaded

    private val loadedEntries: List<PlaylistEntry>
        get() = loaded?.entries.orEmpty()

    private val queue: List<SongId>
        get() = loadedEntries.map { it.song.id }

    fun play(position: Int) {
        val startIndex = loadedEntries.indexOfFirst { it.position == position }
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    fun playAll() {
        val queue = queue
        if (queue.isEmpty()) return
        playbackController.play(queue, startIndex = 0)
    }

    fun playShuffled() = playbackController.playShuffled(queue)

    fun openOptions(position: Int) {
        val entry = loadedEntries.firstOrNull { it.position == position } ?: return
        request.value = Request.Options(entry.position, entry.song.id)
    }

    fun requestRemove(position: Int) {
        val entry = loadedEntries.firstOrNull { it.position == position } ?: return
        request.value = Request.Remove(entry.position, entry.song.id)
    }

    fun confirmRemove() {
        val entry = loaded?.entryToRemove ?: return
        dismiss()
        viewModelScope.launch { playlistRepository.removeEntry(playlistId, entry.position) }
    }

    fun requestDelete() {
        request.value = Request.Delete
    }

    fun confirmDelete() {
        if (request.value != Request.Delete) return
        dismiss()
        deleting = true
        viewModelScope.launch { playlistRepository.deletePlaylist(playlistId) }
    }

    fun dismissOptions() {
        request.update { if (it is Request.Options) null else it }
    }

    fun dismiss() {
        request.value = null
    }

    private fun PlaylistDetailUiState.Loaded.entryOf(request: EntryRequest): PlaylistEntry? =
        entries.firstOrNull { it.position == request.position && it.song.id == request.songId }

    private fun PlaylistEntry.options() = PlaylistEntryOptions(
        entry = this,
        canOpenAlbum = song.album != null,
        canOpenArtist = song.artist != null,
    )

    private fun List<PlaylistEntry>.coverUris(): List<String> {
        val covers = distinctBy { it.song.albumId }.map { it.song.uri }
        return covers.take(if (covers.size < MOSAIC_SIZE) 1 else MOSAIC_SIZE)
    }

    private sealed interface Request {
        data class Options(override val position: Int, override val songId: SongId) : EntryRequest
        data class Remove(override val position: Int, override val songId: SongId) : EntryRequest
        data object Delete : Request
    }

    private sealed interface EntryRequest : Request {
        val position: Int
        val songId: SongId
    }

    private companion object {
        const val MOSAIC_SIZE = 4
    }
}
