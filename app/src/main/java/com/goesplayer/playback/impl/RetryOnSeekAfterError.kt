package com.goesplayer.playback.impl

import androidx.media3.common.Player

internal class RetryOnSeekAfterError(private val player: Player) : Player.Listener {

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK && player.playerError != null) player.prepare()
    }
}
