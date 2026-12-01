package com.goesplayer.playlists.impl.data

import android.database.sqlite.SQLiteConstraintException
import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistEntry
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomPlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val libraryRepository: LibraryRepository,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : PlaylistRepository {

    override fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observeAll().map { playlists -> playlists.map { it.toPlaylist() } }

    override fun observePlaylist(id: PlaylistId): Flow<Playlist?> =
        playlistDao.observeById(id.value).map { it?.toPlaylist() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeEntries(id: PlaylistId): Flow<List<PlaylistEntry>> =
        playlistDao.observeEntries(id.value).flatMapLatest { entries ->
            libraryRepository.observeSongs(entries.map { SongId(it.songId) }.distinct()).map { songs ->
                val byId = songs.associateBy { it.id }
                entries.mapNotNull { entry ->
                    byId[SongId(entry.songId)]?.let { PlaylistEntry(entry.position, it) }
                }
            }
        }

    override suspend fun createPlaylist(name: String): CreatePlaylistResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return CreatePlaylistResult.EmptyName
        val id = playlistDao.insert(PlaylistEntity(name = trimmed, nameKey = playlistNameKey(trimmed)))
        return if (id == -1L) CreatePlaylistResult.DuplicateName else CreatePlaylistResult.Created(PlaylistId(id))
    }

    override suspend fun deletePlaylist(id: PlaylistId) =
        applicationScope.async { playlistDao.delete(id.value) }.await()

    override suspend fun addSong(id: PlaylistId, songId: SongId, allowDuplicate: Boolean): AddToPlaylistResult {
        val added = try {
            playlistDao.addSong(id.value, songId.value, allowDuplicate)
        } catch (_: SQLiteConstraintException) {
            return if (playlistDao.exists(id.value)) {
                AddToPlaylistResult.SongUnavailable
            } else {
                AddToPlaylistResult.PlaylistUnavailable
            }
        }
        return if (added) AddToPlaylistResult.Added else AddToPlaylistResult.AlreadyInPlaylist
    }

    override suspend fun removeEntry(id: PlaylistId, position: Int) =
        applicationScope.async { playlistDao.deleteEntry(id.value, position) }.await()

    private fun PlaylistWithCount.toPlaylist() = Playlist(PlaylistId(id), name, songCount)
}
