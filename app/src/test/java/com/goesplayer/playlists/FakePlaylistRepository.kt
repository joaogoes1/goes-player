package com.goesplayer.playlists

import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakePlaylistRepository(
    private val library: FakeLibraryRepository = FakeLibraryRepository(),
) : PlaylistRepository {
    val playlists = MutableStateFlow(emptyList<Playlist>())
    val entries = MutableStateFlow(emptyMap<PlaylistId, List<SongId>>())
    private var nextId = 1L

    override fun observePlaylists(): Flow<List<Playlist>> = playlists

    override fun observePlaylist(id: PlaylistId): Flow<Playlist?> =
        playlists.map { playlists -> playlists.firstOrNull { it.id == id } }

    override fun observeEntries(id: PlaylistId): Flow<List<PlaylistEntry>> =
        combine(entries, library.songs) { entries, songs ->
            val byId = songs.associateBy { it.id }
            entries[id].orEmpty().mapIndexedNotNull { position, songId ->
                byId[songId]?.let { PlaylistEntry(position, it) }
            }
        }

    override suspend fun createPlaylist(name: String): CreatePlaylistResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> CreatePlaylistResult.EmptyName
            playlists.value.any { it.name.equals(trimmed, ignoreCase = true) } -> CreatePlaylistResult.DuplicateName
            else -> {
                val id = PlaylistId(nextId++)
                playlists.update { it + Playlist(id, trimmed) }
                CreatePlaylistResult.Created(id)
            }
        }
    }

    override suspend fun deletePlaylist(id: PlaylistId) {
        playlists.update { playlists -> playlists.filterNot { it.id == id } }
        entries.update { it - id }
    }

    override suspend fun addSong(id: PlaylistId, songId: SongId, allowDuplicate: Boolean): AddToPlaylistResult {
        val current = entries.value[id].orEmpty()
        if (!allowDuplicate && songId in current) return AddToPlaylistResult.AlreadyInPlaylist
        entries.update { it + (id to current + songId) }
        return AddToPlaylistResult.Added
    }
}
