package com.goesplayer.library.impl.data

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.database.getStringOrNull
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class MediaStoreSong(
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val genre: String?,
    val durationMs: Long,
    val fileName: String,
    val folderPath: String?,
    val folderName: String?,
)

class MediaStoreSongSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun loadSongs(): List<MediaStoreSong>? {
        val genres = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) null else genresBySongId() ?: return null
        val cursor = query(
            uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection = songProjection(),
            selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0",
        ) ?: return null
        return cursor.use { it.readSongs(genres) }
    }

    fun version(): String? =
        try {
            MediaStore.getVersion(context)
        } catch (_: SecurityException) {
            null
        }

    private fun Cursor.readSongs(genres: Map<Long, String>?): List<MediaStoreSong> {
        val id = getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val title = getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artist = getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val artistId = getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
        val album = getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumId = getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val duration = getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val displayName = getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        return buildList {
            while (moveToNext()) {
                val songId = getLong(id)
                val fileName = getStringOrNull(displayName).orEmpty()
                val folder = readFolder()
                add(
                    MediaStoreSong(
                        mediaStoreId = songId,
                        title = getStringOrNull(title) ?: fileName,
                        artist = getStringOrNull(artist) ?: MediaStore.UNKNOWN_STRING,
                        artistId = getLong(artistId),
                        album = getStringOrNull(album) ?: MediaStore.UNKNOWN_STRING,
                        albumId = getLong(albumId),
                        genre = genres?.get(songId) ?: readGenreColumn(),
                        durationMs = getLong(duration),
                        fileName = fileName,
                        folderPath = folder?.path,
                        folderName = folder?.name,
                    )
                )
            }
        }
    }

    private fun songProjection(): Array<String> = buildList {
        add(MediaStore.Audio.Media._ID)
        add(MediaStore.Audio.Media.TITLE)
        add(MediaStore.Audio.Media.ARTIST)
        add(MediaStore.Audio.Media.ARTIST_ID)
        add(MediaStore.Audio.Media.ALBUM)
        add(MediaStore.Audio.Media.ALBUM_ID)
        add(MediaStore.Audio.Media.DURATION)
        add(MediaStore.Audio.Media.DISPLAY_NAME)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(MediaStore.Audio.Media.GENRE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }
    }.toTypedArray()

    private fun Cursor.readFolder(): MusicFolder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            musicFolderFromRelativePath(getStringOrNull(MediaStore.Audio.Media.RELATIVE_PATH))
        } else {
            @Suppress("DEPRECATION")
            musicFolderFromFilePath(getStringOrNull(MediaStore.Audio.Media.DATA))
        }

    private fun Cursor.readGenreColumn(): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getStringOrNull(MediaStore.Audio.Media.GENRE)
        } else {
            null
        }

    private fun genresBySongId(): Map<Long, String>? {
        val genres = query(
            uri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
            projection = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
        )?.use { it.readGenres() } ?: return null

        val songGenres = mutableMapOf<Long, String>()
        for ((genreId, name) in genres) {
            val members = query(
                uri = MediaStore.Audio.Genres.Members.getContentUri(EXTERNAL_VOLUME, genreId),
                projection = arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
            )?.use { it.readMemberIds() } ?: return null
            members.forEach { songGenres.putIfAbsent(it, name) }
        }
        return songGenres
    }

    private fun Cursor.readGenres(): List<Pair<Long, String>> {
        val id = getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
        val name = getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
        val genres = mutableListOf<Pair<Long, String>>()
        while (moveToNext()) {
            getStringOrNull(name)?.let { genres += getLong(id) to it }
        }
        return genres
    }

    private fun Cursor.readMemberIds(): List<Long> {
        val audioId = getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
        val ids = mutableListOf<Long>()
        while (moveToNext()) {
            ids += getLong(audioId)
        }
        return ids
    }

    private fun query(uri: Uri, projection: Array<String>, selection: String? = null): Cursor? =
        try {
            context.contentResolver.query(uri, projection, selection, null, null)
        } catch (_: SecurityException) {
            null
        }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) null else getString(index)
    }

    private companion object {
        const val EXTERNAL_VOLUME = "external"
    }
}
