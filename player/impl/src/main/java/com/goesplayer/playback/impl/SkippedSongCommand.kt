package com.goesplayer.playback.impl

import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaSession.ControllerInfo
import androidx.media3.session.SessionCommand
import com.goesplayer.playback.SkippedSong

internal val SkippedSongCommand = SessionCommand("com.goesplayer.playback.SKIPPED_SONG", Bundle.EMPTY)

internal fun MediaItem.toSkippedSongArgs(): Bundle =
    bundleOf(MEDIA_ID to mediaId, TITLE to mediaMetadata.title?.toString().orEmpty())

internal fun Bundle.toSkippedSong(): SkippedSong? {
    val songId = getString(MEDIA_ID)?.toSongIdOrNull() ?: return null
    return SkippedSong(songId, getString(TITLE).orEmpty())
}

internal fun List<ControllerInfo>.receiversOfSkippedSongs(
    packageName: String,
    isMediaNotificationController: (ControllerInfo) -> Boolean,
): List<ControllerInfo> = filter { it.packageName == packageName && !isMediaNotificationController(it) }

private const val MEDIA_ID = "media_id"
private const val TITLE = "title"
