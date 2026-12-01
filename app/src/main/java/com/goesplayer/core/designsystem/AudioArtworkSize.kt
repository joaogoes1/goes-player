package com.goesplayer.core.designsystem

import coil3.size.Size
import coil3.size.pxOrElse

const val MAX_AUDIO_ARTWORK_SIZE_PX = 1024

private const val MIN_AUDIO_ARTWORK_SIZE_PX = 64

internal fun Size.toAudioArtworkSizePx(): Int {
    val requested = maxOf(
        width.pxOrElse { MAX_AUDIO_ARTWORK_SIZE_PX },
        height.pxOrElse { MAX_AUDIO_ARTWORK_SIZE_PX },
    )
    val limited = requested.coerceIn(MIN_AUDIO_ARTWORK_SIZE_PX, MAX_AUDIO_ARTWORK_SIZE_PX)
    val powerOfTwo = limited.takeHighestOneBit()
    return if (powerOfTwo == limited) limited else powerOfTwo * 2
}
