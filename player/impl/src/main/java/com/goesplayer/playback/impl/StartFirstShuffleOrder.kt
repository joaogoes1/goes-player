package com.goesplayer.playback.impl

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import kotlin.random.Random

@OptIn(UnstableApi::class)
internal class StartFirstShuffleOrder private constructor(
    private val order: ShuffleOrder,
    private val random: Random,
) : ShuffleOrder by order {

    constructor(length: Int, startIndex: Int, random: Random) : this(
        DefaultShuffleOrder(shuffledIndices(length, startIndex, random), random.nextLong()),
        random,
    )

    override fun cloneAndSet(insertionCount: Int, startIndex: Int): ShuffleOrder =
        StartFirstShuffleOrder(insertionCount, startIndex, random)

    override fun cloneAndInsert(insertionIndex: Int, insertionCount: Int): ShuffleOrder =
        StartFirstShuffleOrder(order.cloneAndInsert(insertionIndex, insertionCount), random)

    override fun cloneAndRemove(indexFrom: Int, indexToExclusive: Int): ShuffleOrder =
        StartFirstShuffleOrder(order.cloneAndRemove(indexFrom, indexToExclusive), random)

    override fun cloneAndMove(indexFrom: Int, indexToExclusive: Int, newIndexFrom: Int): ShuffleOrder =
        StartFirstShuffleOrder(order.cloneAndMove(indexFrom, indexToExclusive, newIndexFrom), random)

    override fun cloneAndClear(): ShuffleOrder = StartFirstShuffleOrder(order.cloneAndClear(), random)
}

@OptIn(UnstableApi::class)
internal fun ExoPlayer.shuffleFromTheCurrentSong(random: Random = Random.Default) {
    shuffleOrder = StartFirstShuffleOrder(mediaItemCount, currentMediaItemIndex, random)
    addListener(object : Player.Listener {
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            val length = shuffleOrder.length
            if (shuffleModeEnabled && length > 0) {
                shuffleOrder = StartFirstShuffleOrder(length, currentMediaItemIndex, random)
            }
        }
    })
}

private fun shuffledIndices(length: Int, startIndex: Int, random: Random): IntArray {
    val start = startIndex.takeIf { it in 0 until length }
    val rest = (0 until length).filter { it != start }.shuffled(random)
    return (listOfNotNull(start) + rest).toIntArray()
}
