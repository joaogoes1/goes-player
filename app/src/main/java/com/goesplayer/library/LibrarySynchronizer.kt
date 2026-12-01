package com.goesplayer.library

import kotlinx.coroutines.flow.StateFlow

interface LibrarySynchronizer {
    val status: StateFlow<LibrarySyncStatus>

    fun requestSync()
}

data class LibrarySyncStatus(
    val isSyncing: Boolean = false,
    val lastResult: LibrarySyncResult? = null,
)

enum class LibrarySyncResult { SongsFound, NoSongs, Unavailable }
