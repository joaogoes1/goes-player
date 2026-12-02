package com.goesplayer.playlists

import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakePlaylistRepository(
    private val library: FakeLibraryRepository = FakeLibraryRepository(),
) : PlaylistRepository {

    data class Entry(val position: Int, val songId: SongId)

    val playlists = MutableStateFlow(emptyList<Playlist>())
    val entries = MutableStateFlow(emptyMap<PlaylistId, List<Entry>>())
    val deleted = mutableListOf<PlaylistId>()
    val added = mutableListOf<SongId>()
    var writeGate: CompletableDeferred<Unit>? = null
    var addGate: CompletableDeferred<Unit>? = null
    var afterAddSong: suspend () -> Unit = {}
    var deleteGate: CompletableDeferred<Unit>? = null
    var removeGate: CompletableDeferred<Unit>? = null
    private var nextId = 1L

    fun songsIn(id: PlaylistId): List<SongId> = entries.value[id].orEmpty().map { it.songId }

    override fun observePlaylists(): Flow<List<Playlist>> =
        combine(playlists, entries) { playlists, entries ->
            playlists.map { it.copy(songCount = entries[it.id].orEmpty().size) }
        }

    override fun observePlaylist(id: PlaylistId): Flow<Playlist?> =
        observePlaylists().map { playlists -> playlists.firstOrNull { it.id == id } }

    override fun observeEntries(id: PlaylistId): Flow<List<PlaylistEntry>> =
        combine(entries, library.songs) { entries, songs ->
            val byId = songs.associateBy { it.id }
            entries[id].orEmpty().mapNotNull { entry ->
                byId[entry.songId]?.let { PlaylistEntry(entry.position, it) }
            }
        }

    override suspend fun createPlaylist(name: String): CreatePlaylistResult {
        writeGate?.await()
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> CreatePlaylistResult.EmptyName
            playlists.value.any { it.name.equals(trimmed, ignoreCase = true) } -> CreatePlaylistResult.DuplicateName
            else -> {
                val id = PlaylistId(nextId++)
                playlists.update { it + Playlist(id, trimmed, songCount = 0) }
                CreatePlaylistResult.Created(id)
            }
        }
    }

    override suspend fun deletePlaylist(id: PlaylistId) {
        deleteGate?.await()
        deleted += id
        playlists.update { playlists -> playlists.filterNot { it.id == id } }
        entries.update { it - id }
    }

    override suspend fun addSong(id: PlaylistId, songId: SongId, allowDuplicate: Boolean): AddToPlaylistResult {
        writeGate?.await()
        addGate?.await()
        added += songId
        return add(id, songId, allowDuplicate).also { afterAddSong() }
    }

    private fun add(id: PlaylistId, songId: SongId, allowDuplicate: Boolean): AddToPlaylistResult {
        if (playlists.value.none { it.id == id }) return AddToPlaylistResult.PlaylistUnavailable
        if (library.songs.value.none { it.id == songId }) return AddToPlaylistResult.SongUnavailable
        val current = entries.value[id].orEmpty()
        if (!allowDuplicate && current.any { it.songId == songId }) return AddToPlaylistResult.AlreadyInPlaylist
        val position = (current.maxOfOrNull { it.position } ?: -1) + 1
        entries.update { it + (id to current + Entry(position, songId)) }
        return AddToPlaylistResult.Added
    }

    override suspend fun removeEntry(id: PlaylistId, position: Int) {
        removeGate?.await()
        entries.update { entries ->
            entries + (id to entries[id].orEmpty().filterNot { it.position == position })
        }
    }
}
