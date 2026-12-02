package com.goesplayer.library.impl.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore

data class FakeSong(
    val id: Long,
    val title: String?,
    val displayName: String,
    val artist: String?,
    val artistId: Long,
    val album: String?,
    val albumId: Long,
    val durationMs: Long,
    val relativePath: String?,
    val data: String?,
    val genre: String?,
    val isMusic: Boolean = true,
)

class FakeMediaStoreProvider : ContentProvider() {

    val songs = mutableListOf<FakeSong>()

    val queriedUris = mutableListOf<Uri>()

    var openedFiles = 0
        private set

    var unavailable = false

    var version = "1"

    var onSongsQuery: () -> Unit = {}

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (unavailable) return null
        if (uri.pathSegments == listOf("none", "version")) return versionCursor()
        queriedUris += uri
        val columns = requireNotNull(projection) { "The app must ask for explicit columns" }
        val segments = uri.pathSegments
        return when {
            uri == MediaStore.Audio.Media.EXTERNAL_CONTENT_URI -> songsCursor(columns, selection)
            uri == MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI -> genresCursor(columns)
            segments.size == 5 && segments.last() == "members" -> membersCursor(columns, segments[3].toLong())
            else -> error("Unexpected query: $uri")
        }
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        check(method == "get_version") { "Unexpected call: $method" }
        return Bundle().apply { putString(Intent.EXTRA_TEXT, version) }
    }

    private fun versionCursor(): Cursor =
        MatrixCursor(arrayOf("version")).apply { addRow(arrayOf(version)) }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        openedFiles++
        return null
    }

    private fun songsCursor(columns: Array<out String>, selection: String?): Cursor {
        onSongsQuery()
        check(selection == "${MediaStore.Audio.Media.IS_MUSIC} != 0") { "Unexpected selection: $selection" }
        val cursor = MatrixCursor(columns)
        songs.filter { it.isMusic }.forEach { song ->
            cursor.addRow(columns.map { column -> song.valueOf(column) })
        }
        return cursor
    }

    private fun genreNames(): List<String> = songs.mapNotNull { it.genre }.distinct()

    private fun genresCursor(columns: Array<out String>): Cursor {
        val cursor = MatrixCursor(columns)
        genreNames().forEachIndexed { index, name ->
            cursor.addRow(
                columns.map { column ->
                    when (column) {
                        MediaStore.Audio.Genres._ID -> index + 1L
                        MediaStore.Audio.Genres.NAME -> name
                        else -> error("Unexpected column: $column")
                    }
                }
            )
        }
        return cursor
    }

    private fun membersCursor(columns: Array<out String>, genreId: Long): Cursor {
        val cursor = MatrixCursor(columns)
        val name = genreNames()[(genreId - 1).toInt()]
        songs.filter { it.genre == name }.forEach { song ->
            cursor.addRow(
                columns.map { column ->
                    when (column) {
                        MediaStore.Audio.Genres.Members.AUDIO_ID -> song.id
                        else -> error("Unexpected column: $column")
                    }
                }
            )
        }
        return cursor
    }

    @Suppress("DEPRECATION")
    private fun FakeSong.valueOf(column: String): Any? = when (column) {
        MediaStore.Audio.Media._ID -> id
        MediaStore.Audio.Media.TITLE -> title
        MediaStore.Audio.Media.DISPLAY_NAME -> displayName
        MediaStore.Audio.Media.ARTIST -> artist
        MediaStore.Audio.Media.ARTIST_ID -> artistId
        MediaStore.Audio.Media.ALBUM -> album
        MediaStore.Audio.Media.ALBUM_ID -> albumId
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
