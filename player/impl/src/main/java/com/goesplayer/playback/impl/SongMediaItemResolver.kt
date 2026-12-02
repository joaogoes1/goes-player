package com.goesplayer.playback.impl

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import com.goesplayer.playback.impl.R
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.SongId
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@OptIn(UnstableApi::class)
class SongMediaItemResolver @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val libraryRepository: LibraryRepository,
) {
    suspend fun resolve(mediaItems: List<MediaItem>): List<MediaItem> {
        val found = findSongs(mediaItems)
        return mediaItems.mapNotNull { found.lookup(it) }
    }

    suspend fun resolve(
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): MediaItemsWithStartPosition =
        resolveQueue(mediaItems, startIndex, startPositionMs, findSongs(mediaItems))

    private suspend fun findSongs(mediaItems: List<MediaItem>): Map<SongId, MediaItem> {
        val unknownArtist = context.getString(R.string.unknown_artist)
        return libraryRepository
            .getSongs(mediaItems.mapNotNull { it.mediaId.toSongIdOrNull() })
            .associate { it.id to it.toMediaItem(unknownArtist) }
    }
}

@OptIn(UnstableApi::class)
internal fun resolveQueue(
    requested: List<MediaItem>,
    startIndex: Int,
    startPositionMs: Long,
    found: Map<SongId, MediaItem>,
): MediaItemsWithStartPosition {
    val items = mutableListOf<MediaItem>()
    var resolvedStartIndex = C.INDEX_UNSET
    var startItemKept = false
    requested.forEachIndexed { index, item ->
        val resolved = found.lookup(item)
        if (index == startIndex) {
            resolvedStartIndex = items.size
            startItemKept = resolved != null
        }
        if (resolved != null) items += resolved
    }

    return when {
        startIndex == C.INDEX_UNSET -> MediaItemsWithStartPosition(items, C.INDEX_UNSET, startPositionMs)
        items.isEmpty() -> MediaItemsWithStartPosition(items, 0, C.TIME_UNSET)
        startItemKept -> MediaItemsWithStartPosition(items, resolvedStartIndex, startPositionMs)
        else -> MediaItemsWithStartPosition(
            items,
            resolvedStartIndex.takeIf { it != C.INDEX_UNSET }?.coerceAtMost(items.lastIndex) ?: items.lastIndex,
            C.TIME_UNSET,
        )
    }
}

private fun Map<SongId, MediaItem>.lookup(item: MediaItem): MediaItem? =
    item.mediaId.toSongIdOrNull()?.let(::get)
