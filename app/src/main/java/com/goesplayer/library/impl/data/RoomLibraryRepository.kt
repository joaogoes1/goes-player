package com.goesplayer.library.impl.data

import android.content.ContentUris
import android.provider.MediaStore
import com.goesplayer.core.database.library.SongEntity
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.Folder
import com.goesplayer.library.Genre
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomLibraryRepository @Inject constructor(
    private val songDao: SongDao,
) : LibraryRepository {

    override fun observeHasSongs(): Flow<Boolean> = songDao.observeHasSongs().distinctUntilChanged()

    override fun observeSongs(): Flow<List<Song>> =
        songDao.observeAll().map { songs -> songs.map { it.toSong() } }

    override fun observeSongs(ids: List<SongId>): Flow<List<Song>> {
        val chunks = ids.map { it.value }.distinct().chunked(SongDao.MAX_IDS_PER_QUERY)
        if (chunks.isEmpty()) return flowOf(emptyList())
        return combine(chunks.map(songDao::observeByIds)) { results ->
            results.toList().flatten().inOrderOf(ids)
        }
    }

    override fun observeSongs(collection: SongCollection): Flow<List<Song>> {
        val songs = when (collection) {
            is SongCollection.ByArtist -> songDao.observeByArtist(collection.id.value)
            is SongCollection.ByAlbum -> songDao.observeByAlbum(collection.id.value)
            is SongCollection.ByGenre -> songDao.observeByGenre(collection.name)
            is SongCollection.ByFolder -> songDao.observeByFolder(collection.path)
        }
        return songs.map { entities -> entities.map { it.toSong() } }
    }

    override suspend fun getSongs(ids: List<SongId>): List<Song> =
        ids.map { it.value }
            .distinct()
            .chunked(SongDao.MAX_IDS_PER_QUERY)
            .flatMap { songDao.getByIds(it) }
            .inOrderOf(ids)

    override fun observeArtists(): Flow<List<Artist>> =
        songDao.observeArtists().map { rows ->
            rows.map { Artist(ArtistId(it.id), it.name, it.albumCount, it.songCount) }
        }

    override fun observeAlbums(): Flow<List<Album>> =
        songDao.observeAlbums().map { rows ->
            rows.map { Album(AlbumId(it.id), it.title, it.artist, it.songCount, mediaStoreUri(it.artworkMediaStoreId)) }
        }

    override fun observeGenres(): Flow<List<Genre>> =
        songDao.observeGenres().map { rows -> rows.map { Genre(it.name, it.songCount) } }

    override fun observeFolders(): Flow<List<Folder>> =
        songDao.observeFolders().map { rows -> rows.map { Folder(it.path, it.name, it.songCount) } }

    private fun List<SongEntity>.inOrderOf(ids: List<SongId>): List<Song> {
        val byId = associateBy { it.id }
        return ids.mapNotNull { id -> byId[id.value]?.toSong() }
    }
}

internal fun SongEntity.toSong(): Song =
    Song(
        id = SongId(id),
        title = title,
        artist = artist.takeUnless { it == MediaStore.UNKNOWN_STRING },
        artistId = ArtistId(artistId),
        album = album.takeUnless { it == MediaStore.UNKNOWN_STRING },
        albumId = AlbumId(albumId),
        genre = genre.takeUnless { it == MediaStore.UNKNOWN_STRING },
        durationMs = durationMs,
        uri = mediaStoreUri(mediaStoreId),
        folderPath = folderPath,
        folderName = folderName,
    )

private fun mediaStoreUri(mediaStoreId: Long): String =
    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaStoreId).toString()
