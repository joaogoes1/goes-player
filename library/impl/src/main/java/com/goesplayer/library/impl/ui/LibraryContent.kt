package com.goesplayer.library.impl.ui

import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.runningReduce

internal sealed interface LibraryContent<out T> {
    data object Loading : LibraryContent<Nothing>

    data class Empty(val isSyncing: Boolean) : LibraryContent<Nothing>

    data class Loaded<T>(val items: List<T>) : LibraryContent<T>
}

internal fun <T> Flow<List<T>>.toLibraryContent(syncStatus: Flow<LibrarySyncStatus>): Flow<LibraryContent<T>> =
    combine(syncStatus) { items, status ->
        when {
            items.isNotEmpty() -> LibraryContent.Loaded(items)
            status.lastResult.hasNothingToShow() -> LibraryContent.Empty(isSyncing = status.isSyncing)
            else -> LibraryContent.Loading
        }
    }.stayingEmptyWhileLoading()

internal fun <T> Flow<LibraryContent<T>>.stayingEmptyWhileLoading(): Flow<LibraryContent<T>> =
    runningReduce { previous, next ->
        when {
            previous is LibraryContent.Empty && next is LibraryContent.Loading ->
                LibraryContent.Empty(isSyncing = true)
            else -> next
        }
    }

private fun LibrarySyncResult?.hasNothingToShow(): Boolean =
    this == LibrarySyncResult.NoSongs || this == LibrarySyncResult.Unavailable
