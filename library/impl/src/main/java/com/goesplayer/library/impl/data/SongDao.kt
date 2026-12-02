package com.goesplayer.library.impl.data

import android.provider.MediaStore
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.goesplayer.core.database.library.LibrarySyncStateEntity
import com.goesplayer.core.database.library.SongEntity
import kotlinx.coroutines.flow.Flow

data class ArtistRow(val id: Long, val name: String?, val albumCount: Int, val songCount: Int)

data class AlbumRow(
    val id: Long,
    val title: String?,
    val artist: String?,
    val songCount: Int,
    val artworkMediaStoreId: Long,
)

data class GenreRow(val name: String?, val songCount: Int)

data class FolderRow(val path: String, val name: String, val songCount: Int)

@Dao
interface SongDao {
    @Query("SELECT EXISTS(SELECT 1 FROM song)")
    fun observeHasSongs(): Flow<Boolean>

    @Query("SELECT * FROM song ORDER BY title COLLATE NOCASE, id")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE id IN (:ids)")
    fun observeByIds(ids: List<Long>): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<SongEntity>

    @Query("SELECT * FROM song WHERE artist_id = :artistId ORDER BY album COLLATE NOCASE, title COLLATE NOCASE, id")
    fun observeByArtist(artistId: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE album_id = :albumId ORDER BY title COLLATE NOCASE, id")
    fun observeByAlbum(albumId: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE NULLIF(genre, '$UNKNOWN') IS :genre ORDER BY title COLLATE NOCASE, id")
    fun observeByGenre(genre: String?): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE folder_path = :folderPath ORDER BY title COLLATE NOCASE, id")
    fun observeByFolder(folderPath: String): Flow<List<SongEntity>>

    @Query(
        "SELECT artist_id AS id, MIN(NULLIF(artist, '$UNKNOWN')) AS name, " +
            "COUNT(DISTINCT CASE WHEN album != '$UNKNOWN' THEN album_id END) AS albumCount, " +
            "COUNT(*) AS songCount FROM song " +
            "GROUP BY artist_id ORDER BY name IS NULL, name COLLATE NOCASE, id"
    )
    fun observeArtists(): Flow<List<ArtistRow>>

    @Query(
        "SELECT album_id AS id, MIN(NULLIF(album, '$UNKNOWN')) AS title, " +
            "MIN(NULLIF(artist, '$UNKNOWN')) AS artist, COUNT(*) AS songCount, " +
            "(SELECT cover.media_store_id FROM song AS cover WHERE cover.album_id = song.album_id " +
            "ORDER BY cover.title COLLATE NOCASE, cover.id LIMIT 1) AS artworkMediaStoreId " +
            "FROM song GROUP BY album_id " +
            "ORDER BY MIN(NULLIF(album, '$UNKNOWN')) IS NULL, title COLLATE NOCASE, id"
    )
    fun observeAlbums(): Flow<List<AlbumRow>>

    @Query(
        "SELECT NULLIF(genre, '$UNKNOWN') AS name, COUNT(*) AS songCount FROM song " +
            "GROUP BY NULLIF(genre, '$UNKNOWN') ORDER BY name IS NULL, name COLLATE NOCASE, name"
    )
    fun observeGenres(): Flow<List<GenreRow>>

    @Query(
        "SELECT folder_path AS path, MIN(folder_name) AS name, COUNT(*) AS songCount FROM song " +
            "WHERE folder_path IS NOT NULL GROUP BY folder_path ORDER BY name COLLATE NOCASE, path"
    )
    fun observeFolders(): Flow<List<FolderRow>>

    @Query("SELECT * FROM song")
    suspend fun getAll(): List<SongEntity>

    @Query("SELECT media_store_version FROM library_sync_state WHERE id = ${LibrarySyncStateEntity.SINGLE_ROW_ID}")
    suspend fun getMediaStoreVersion(): String?

    @Transaction
    suspend fun applySync(plan: LibrarySyncPlan, mediaStoreVersion: String) {
        plan.deletedIds.chunked(MAX_IDS_PER_QUERY).forEach { deleteByIds(it) }
        plan.updated.map { it.id }.chunked(MAX_IDS_PER_QUERY).forEach { releaseMediaStoreIds(it) }
        update(plan.updated)
        insert(plan.inserted)
        upsertSyncState(LibrarySyncStateEntity(mediaStoreVersion = mediaStoreVersion))
    }

    @Query("DELETE FROM song WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE song SET media_store_id = -id WHERE id IN (:ids)")
    suspend fun releaseMediaStoreIds(ids: List<Long>)

    @Update
    suspend fun update(songs: List<SongEntity>)

    @Insert
    suspend fun insert(songs: List<SongEntity>)

    @Upsert
    suspend fun upsertSyncState(state: LibrarySyncStateEntity)

    companion object {
        const val MAX_IDS_PER_QUERY = 500
        private const val UNKNOWN = MediaStore.UNKNOWN_STRING
    }
}
