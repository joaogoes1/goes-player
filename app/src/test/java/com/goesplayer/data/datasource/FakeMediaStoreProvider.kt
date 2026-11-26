package com.goesplayer.data.datasource

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore

data class FakeSong(
    val id: Long,
    val title: String,
    val displayName: String,
    val artist: String,
    val durationMs: Long,
    val relativePath: String?,
    val data: String?,
    val genre: String?,
)

class FakeMediaStoreProvider : ContentProvider() {

    val songs = mutableListOf<FakeSong>()

    val queriedUris = mutableListOf<Uri>()

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        queriedUris += uri
        val segments = uri.pathSegments
        return when {
            uri == MediaStore.Audio.Media.EXTERNAL_CONTENT_URI -> songsCursor(projection)
            segments.size == 5 && segments.last() == "genres" -> genreCursor(segments[3].toLong())
            else -> error("Unexpected query: $uri")
        }
    }

    private fun songsCursor(projection: Array<out String>?): Cursor {
        val columns = requireNotNull(projection) { "The app must ask for explicit columns" }
        val cursor = MatrixCursor(columns)
        songs.forEach { song ->
            cursor.addRow(columns.map { column -> song.valueOf(column) })
        }
        return cursor
    }

    private fun genreCursor(songId: Long): Cursor {
        val cursor = MatrixCursor(arrayOf(MediaStore.Audio.Genres.NAME))
        songs.firstOrNull { it.id == songId }?.genre?.let { cursor.addRow(arrayOf(it)) }
        return cursor
    }

    @Suppress("DEPRECATION")
    private fun FakeSong.valueOf(column: String): Any? = when (column) {
        MediaStore.Audio.Media._ID -> id
        MediaStore.Audio.Media.TITLE -> title
        MediaStore.Audio.Media.DISPLAY_NAME -> displayName
        MediaStore.Audio.Media.ARTIST -> artist
        MediaStore.Audio.Media.DURATION -> durationMs
        MediaStore.Audio.Media.RELATIVE_PATH -> relativePath
        MediaStore.Audio.Media.DATA -> data
        MediaStore.Audio.Media.GENRE -> genre
        else -> error("Unexpected column: $column")
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ) = 0
}
