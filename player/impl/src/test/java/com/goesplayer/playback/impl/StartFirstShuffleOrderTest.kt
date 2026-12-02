package com.goesplayer.playback.impl

import androidx.media3.common.C
import androidx.media3.exoplayer.source.ShuffleOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StartFirstShuffleOrderTest {

    @Test
    fun newOrder_isAPermutation_startingAtTheStartIndex() {
        for (length in 1..8) {
            for (start in 0 until length) {
                repeat(5) { seed ->
                    val order = StartFirstShuffleOrder(length, start, Random(seed))

                    assertPermutation(length, order)
                    assertEquals(start, order.firstIndex)
                }
            }
        }
    }

    @Test
    fun newOrder_withoutAValidStartIndex_isAPermutation() {
        listOf(C.INDEX_UNSET, -2, 5, 6).forEach { start ->
            assertPermutation(5, StartFirstShuffleOrder(5, start, Random(1)))
        }
    }

    @Test
    fun newOrder_ofNothing_hasNoFirstOrLast() {
        val order = StartFirstShuffleOrder(0, 0, Random(1))

        assertEquals(0, order.length)
        assertEquals(C.INDEX_UNSET, order.firstIndex)
        assertEquals(C.INDEX_UNSET, order.lastIndex)
    }

    @Test
    fun newOrder_shufflesTheOtherSongs() {
        val rests = List(20) { seed -> StartFirstShuffleOrder(10, 3, Random(seed)).toList().drop(1) }

        assertTrue(rests.distinct().size > 1)
    }

    @Test
    fun newOrder_withTheSameSeed_isTheSame() {
        assertEquals(
            StartFirstShuffleOrder(10, 3, Random(42)).toList(),
            StartFirstShuffleOrder(10, 3, Random(42)).toList(),
        )
    }

    @Test
    fun cloneAndSet_startsAtTheStartIndex_againAndAgain() {
        var order: ShuffleOrder = StartFirstShuffleOrder(0, C.INDEX_UNSET, Random(7))

        listOf(4 to 2, 6 to 0, 6 to 5, 1 to 0, 9 to 8).forEach { (length, start) ->
            order = order.cloneAndSet(length, start)

            assertPermutation(length, order)
            assertEquals(start, order.firstIndex)
        }
    }

    @Test
    fun cloneAndSet_withoutAStartIndex_isARandomPermutation() {
        val firsts = List(30) { seed ->
            val order = StartFirstShuffleOrder(0, C.INDEX_UNSET, Random(seed)).cloneAndSet(10, C.INDEX_UNSET)
            assertPermutation(10, order)
            order.firstIndex
        }

        assertTrue(firsts.distinct().size > 1)
    }

    @Test
    fun cloneAndInsert_keepsAPermutation_andTheOldOrder() {
        val order = StartFirstShuffleOrder(5, 2, Random(3))

        val inserted = order.cloneAndInsert(2, 3)

        assertPermutation(8, inserted)
        val shifted = order.toList().map { if (it >= 2) it + 3 else it }
        assertEquals(shifted, inserted.toList().filter { it !in 2..4 })
    }

    @Test
    fun cloneAndInsert_intoNothing_isAPermutation() {
        assertPermutation(6, StartFirstShuffleOrder(0, 0, Random(3)).cloneAndInsert(0, 6))
    }

    @Test
    fun cloneAndRemove_keepsAPermutation_andTheOrderOfTheRest() {
        val order = StartFirstShuffleOrder(8, 5, Random(4))

        val removed = order.cloneAndRemove(1, 4)

        assertPermutation(5, removed)
        val rest = order.toList().filter { it !in 1..3 }.map { if (it >= 4) it - 3 else it }
        assertEquals(rest, removed.toList())
    }

    @Test
    fun cloneAndClear_isEmpty() {
        val cleared = StartFirstShuffleOrder(8, 5, Random(4)).cloneAndClear()

        assertEquals(0, cleared.length)
        assertEquals(C.INDEX_UNSET, cleared.firstIndex)
    }

    @Test
    fun clones_keepStartingAtTheChosenSong_onTheNextSet() {
        val clones = StartFirstShuffleOrder(5, 0, Random(5)).let {
            listOf(it.cloneAndInsert(1, 2), it.cloneAndRemove(0, 1), it.cloneAndClear(), it.cloneAndMove(0, 1, 2))
        }

        clones.forEach { clone ->
            val set = clone.cloneAndSet(7, 4)
            assertPermutation(7, set)
            assertEquals(4, set.firstIndex)
        }
    }

    private fun assertPermutation(length: Int, order: ShuffleOrder) {
        val list = order.toList()
        assertEquals(length, order.length)
        assertEquals((0 until length).toList(), list.sorted())
        assertEquals(list.last(), order.lastIndex)
        assertEquals(list.reversed(), order.toReversedList())
        assertNotEquals(C.INDEX_UNSET, order.firstIndex)
    }

    private fun ShuffleOrder.toList(): List<Int> =
        generateSequence(firstIndex.takeIf { it != C.INDEX_UNSET }) { getNextIndex(it).takeIf { it != C.INDEX_UNSET } }
            .toList()

    private fun ShuffleOrder.toReversedList(): List<Int> =
        generateSequence(lastIndex.takeIf { it != C.INDEX_UNSET }) {
            getPreviousIndex(it).takeIf { it != C.INDEX_UNSET }
        }.toList()
}
