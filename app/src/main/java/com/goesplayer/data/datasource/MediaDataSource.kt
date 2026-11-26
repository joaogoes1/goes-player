package com.goesplayer.data.datasource

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import com.goesplayer.data.model.Music
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

private const val UNKNOWN_GENRE = "<unknown>"

class MediaDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun loadSongs(): List<Music> {
        val contentResolver = context.contentResolver
        val musicUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val musicCursor = contentResolver.query(musicUri, projection(), null, null, null)
        val musics = mutableListOf<Music>()

        if (musicCursor != null && musicCursor.moveToFirst()) {
            val titleColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val idColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val nameColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val durationColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media.DURATION)

            do {
                val id = musicCursor.getLong(idColumn)
                val thisTitle = musicCursor.getString(titleColumn)
                val thisArtist = musicCursor.getString(artistColumn)
                var thisAlbum = "<unknown>"
                val thisName = musicCursor.getString(nameColumn)
                val thisUri = ContentUris.withAppendedId(musicUri, id)
                val thisgenre = musicCursor.readGenre(id) ?: UNKNOWN_GENRE

                val media = MediaMetadataRetriever()
                try {
                    media.setDataSource(context, thisUri)
                    thisAlbum =
                        media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: ""
                    media.release()
                } catch (e: Exception) {
                    //Ignore it
                }

                val folder = musicCursor.readFolder()

                musics.add(
                    Music(
                        id = id,
                        fileName = thisName,
                        title = thisTitle,
                        artist = thisArtist,
                        album = thisAlbum,
                        genre = thisgenre,
                        songUri = thisUri,
                        folderPath = folder?.path,
                        folderName = folder?.name,
                        durationInSeconds = musicCursor.getLong(durationColumn) * 1000,
                    )
                )
            } while (musicCursor.moveToNext())
        }
        musicCursor?.close()
        return musics
    }

    private fun projection(): Array<String> = buildList {
        add(MediaStore.Audio.Media._ID)
        add(MediaStore.Audio.Media.TITLE)
        add(MediaStore.Audio.Media.DISPLAY_NAME)
        add(MediaStore.Audio.Media.ARTIST)
        add(MediaStore.Audio.Media.DURATION)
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
            musicFolderFromRelativePath(
                getStringOrNull(MediaStore.Audio.Media.RELATIVE_PATH)
            )
        } else {
            @Suppress("DEPRECATION")
            musicFolderFromFilePath(getStringOrNull(MediaStore.Audio.Media.DATA))
        }

    /**
     * Android 11+ has the genre in the song row. Older versions need one query per song to the
     * genres table.
     */
    private fun Cursor.readGenre(songId: Long): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getStringOrNull(MediaStore.Audio.Media.GENRE)
        } else {
            queryGenre(songId)
        }

    private fun queryGenre(songId: Long): String? {
        @Suppress("DEPRECATION")
        val genreUri = MediaStore.Audio.Genres.getContentUriForAudioId("external", songId.toInt())
        return context.contentResolver
            .query(genreUri, arrayOf(MediaStore.Audio.Genres.NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getStringOrNull(MediaStore.Audio.Genres.NAME) else null
            }
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndex(column)
        return if (index < 0 || isNull(index)) null else getString(index)
    }
}
