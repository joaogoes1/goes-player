package com.goesplayer.library.impl.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySyncPlanTest {

    @Test
    fun emptyLibrary_insertsEverySong() {
        val plan = planLibrarySync(emptyList(), listOf(mediaStoreSong(10), mediaStoreSong(11)), mediaStoreRebuilt = false)

        assertEquals(listOf(10L, 11L), plan.inserted.map { it.mediaStoreId })
        assertEquals(listOf(0L, 0L), plan.inserted.map { it.id })
        assertEquals(emptyList<Long>(), plan.deletedIds)
    }

    @Test
    fun sameMediaStoreId_updatesKeepingTheOwnId() {
        val stored = listOf(songEntity(1, mediaStoreSong(10, title = "Old")))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(10, title = "New")), mediaStoreRebuilt = false)

        assertEquals(listOf(songEntity(1, mediaStoreSong(10, title = "New"))), plan.updated)
        assertEquals(emptyList<Long>(), plan.inserted.map { it.id })
    }

    @Test
    fun unchangedSong_isLeftAlone() {
        val stored = listOf(songEntity(1, mediaStoreSong(10)))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(10)), mediaStoreRebuilt = false)

        assertEquals(LibrarySyncPlan(emptyList(), emptyList(), emptyList()), plan)
    }

    @Test
    fun songGoneFromTheMediaStore_isDeleted() {
        val stored = listOf(songEntity(1, mediaStoreSong(10)), songEntity(2, mediaStoreSong(11)))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(11)), mediaStoreRebuilt = false)

        assertEquals(listOf(1L), plan.deletedIds)
    }

    @Test
    fun sameMediaStore_newIdAtTheSamePath_isANewSong() {
        val stored = listOf(songEntity(1, mediaStoreSong(10)))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(20, fileName = "song_10.mp3")), mediaStoreRebuilt = false)

        assertEquals(listOf(20L), plan.inserted.map { it.mediaStoreId })
        assertEquals(listOf(1L), plan.deletedIds)
    }

    @Test
    fun rebuiltMediaStore_relinksByPathKeepingTheOwnId() {
        val stored = listOf(
            songEntity(1, mediaStoreSong(10, fileName = "a.mp3")),
            songEntity(2, mediaStoreSong(11, fileName = "b.mp3")),
        )
        val scanned = listOf(
            mediaStoreSong(11, fileName = "a.mp3"),
            mediaStoreSong(10, fileName = "b.mp3"),
        )

        val plan = planLibrarySync(stored, scanned, mediaStoreRebuilt = true)

        assertEquals(listOf(1L to 11L, 2L to 10L), plan.updated.map { it.id to it.mediaStoreId })
        assertEquals(emptyList<Long>(), plan.inserted.map { it.id })
        assertEquals(emptyList<Long>(), plan.deletedIds)
    }

    @Test
    fun rebuiltMediaStore_ignoresTheOldMediaStoreIds() {
        val stored = listOf(songEntity(1, mediaStoreSong(10, fileName = "a.mp3")))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(10, fileName = "other.mp3")), mediaStoreRebuilt = true)

        assertEquals(listOf(0L), plan.inserted.map { it.id })
        assertEquals(listOf(1L), plan.deletedIds)
    }

    @Test
    fun rebuiltMediaStore_songWithoutFolder_isANewSong() {
        val stored = listOf(songEntity(1, mediaStoreSong(10, folderPath = null)))

        val plan = planLibrarySync(stored, listOf(mediaStoreSong(30, fileName = "song_10.mp3", folderPath = null)), mediaStoreRebuilt = true)

        assertEquals(listOf(30L), plan.inserted.map { it.mediaStoreId })
        assertEquals(listOf(1L), plan.deletedIds)
    }
}
