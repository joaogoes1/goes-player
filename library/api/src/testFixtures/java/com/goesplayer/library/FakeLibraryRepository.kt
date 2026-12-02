package com.goesplayer.library

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class FakeLibraryRepository : LibraryRepository {
    val songs = MutableStateFlow(emptyList<Song>())
    val artists = MutableStateFlow(emptyList<Artist>())
    val albums = MutableStateFlow(emptyList<Album>())
    val genres = MutableStateFlow(emptyList<Genre>())
    val folders = MutableStateFlow(emptyList<Folder>())
    var getSongsGate: CompletableDeferred<Unit>? = null
    var allSongsGate: CompletableDeferred<Unit>? = null

    override fun observeHasSongs(): Flow<Boolean> = songs.map { it.isNotEmpty() }.distinctUntilChanged()

    override fun observeSongs(): Flow<List<Song>> = songs.onStart { allSongsGate?.await() }

    override fun observeSongs(ids: List<SongId>): Flow<List<Song>> = songs.map { it.pick(ids) }

    override fun observeSongs(collection: SongCollection): Flow<List<Song>> =
        songs.map { songs -> songs.filter { it.belongsTo(collection) } }

    override suspend fun getSongs(ids: List<SongId>): List<Song> {
        getSongsGate?.await()
        return songs.value.pick(ids)
    }

    override fun observeArtists(): Flow<List<Artist>> = artists

    override fun observeAlbums(): Flow<List<Album>> = albums

    override fun observeGenres(): Flow<List<Genre>> = genres

    override fun observeFolders(): Flow<List<Folder>> = folders

    private fun List<Song>.pick(ids: List<SongId>): List<Song> {
        val byId = associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    private fun Song.belongsTo(collection: SongCollection): Boolean = when (collection) {
        is SongCollection.ByArtist -> artistId == collection.id
        is SongCollection.ByAlbum -> albumId == collection.id
        is SongCollection.ByGenre -> genre == collection.name
        is SongCollection.ByFolder -> folderPath == collection.path
    }
}

fun song(
    id: Long,
    title: String = "Song $id",
    artist: String? = "Artist",
    album: String? = "Album",
    genre: String? = "Rock",
    folderPath: String? = "Music",
    durationMs: Long = 180_000,
) = Song(
    id = SongId(id),
    title = title,
    artist = artist,
    artistId = ArtistId(1),
    album = album,
    albumId = AlbumId(1),
    genre = genre,
    durationMs = durationMs,
    uri = "content://media/external/audio/media/$id",
    folderPath = folderPath,
    folderName = folderPath?.substringAfterLast('/'),
)
