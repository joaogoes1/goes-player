package com.goesplayer.library.impl.ui

import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryContentTest {

    private val items = MutableStateFlow(emptyList<Int>())
    private val status = MutableStateFlow(LibrarySyncStatus())
    private val contents = mutableListOf<LibraryContent<Int>>()

    private fun TestScope.collect() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            items.toLibraryContent(status).toList(contents)
        }
    }

    private fun finishSync(result: LibrarySyncResult) {
        status.value = LibrarySyncStatus(isSyncing = false, lastResult = result)
    }

    @Test
    fun beforeTheFirstSync_withoutItems_isLoading() = runTest {
        collect()
        status.value = LibrarySyncStatus(isSyncing = true)

        assertEquals(listOf<Any>(LibraryContent.Loading, LibraryContent.Loading), contents)
    }

    @Test
    fun beforeTheFirstSync_theSavedItemsAreShown() = runTest {
        items.value = listOf(1)
        collect()

        assertEquals(listOf<Any>(LibraryContent.Loaded(listOf(1))), contents)
    }

    @Test
    fun syncsThatHadNothingToShow_areEmpty() = runTest {
        collect()

        finishSync(LibrarySyncResult.NoSongs)
        assertEquals(LibraryContent.Empty(isSyncing = false), contents.last())

        finishSync(LibrarySyncResult.Unavailable)
        assertEquals(LibraryContent.Empty(isSyncing = false), contents.last())
    }

    @Test
    fun syncThatFoundSongs_waitsForTheItems() = runTest {
        collect()

        finishSync(LibrarySyncResult.SongsFound)
        assertEquals(LibraryContent.Loading, contents.last())

        items.value = listOf(1)
        assertEquals(LibraryContent.Loaded(listOf(1)), contents.last())
    }

    @Test
    fun emptyLibrary_neverGoesBackToLoading() = runTest {
        finishSync(LibrarySyncResult.NoSongs)
        collect()

        finishSync(LibrarySyncResult.SongsFound)
        assertEquals(LibraryContent.Empty(isSyncing = true), contents.last())

        items.value = listOf(1)
        assertEquals(LibraryContent.Loaded(listOf(1)), contents.last())
    }

    @Test
    fun itemsThatLeave_waitForTheSyncBeforeBeingEmpty() = runTest {
        items.value = listOf(1)
        status.value = LibrarySyncStatus(isSyncing = true, lastResult = LibrarySyncResult.SongsFound)
        collect()

        items.value = emptyList()
        assertEquals(LibraryContent.Loading, contents.last())

        finishSync(LibrarySyncResult.NoSongs)
        assertEquals(
            listOf(
                LibraryContent.Loaded(listOf(1)),
                LibraryContent.Loading,
                LibraryContent.Empty(isSyncing = false),
            ),
            contents,
        )
    }

    @Test
    fun itemsThatLeaveAfterASyncWithNothingToShow_areEmpty() = runTest {
        items.value = listOf(1)
        finishSync(LibrarySyncResult.Unavailable)
        collect()
        assertEquals(LibraryContent.Loaded(listOf(1)), contents.last())

        items.value = emptyList()

        assertEquals(LibraryContent.Empty(isSyncing = false), contents.last())
    }
}
