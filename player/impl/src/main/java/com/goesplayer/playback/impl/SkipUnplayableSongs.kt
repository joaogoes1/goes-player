package com.goesplayer.playback.impl

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline

internal class SkipUnplayableSongs(
    private val player: Player,
    private val onSkipped: (MediaItem) -> Unit,
) : Player.Listener {

    private var failuresInARow = 0
    private var backwards = false
    private var skipping = false

    override fun onPlayerError(error: PlaybackException) {
        if (!error.isCausedByTheSong()) return
        failuresInARow++
        val failed = player.currentMediaItem ?: return
        val target = if (backwards) player.previousMediaItemIndex else player.nextMediaItemIndex
        if (target == C.INDEX_UNSET || failuresInARow >= player.mediaItemCount) return
        skipping = true
        player.seekToDefaultPosition(target)
        player.prepare()
        onSkipped(failed)
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        when {
            reason != Player.DISCONTINUITY_REASON_SEEK -> {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) backwards = false
            }
            skipping -> skipping = false
            else -> {
                failuresInARow = 0
                backwards = newPosition.mediaItemIndex != oldPosition.mediaItemIndex &&
                    newPosition.mediaItemIndex == previousIndexOf(oldPosition.mediaItemIndex)
            }
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            failuresInARow = 0
            backwards = false
        }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            failuresInARow = 0
            backwards = false
        }
    }

    private fun previousIndexOf(index: Int): Int {
        val timeline = player.currentTimeline
        if (index !in 0 until timeline.windowCount) return C.INDEX_UNSET
        val repeatMode = if (player.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else player.repeatMode
        return timeline.getPreviousWindowIndex(index, repeatMode, player.shuffleModeEnabled)
    }
}
