package com.goesplayer.library

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeLibrarySynchronizer : LibrarySynchronizer {

    private val mutableStatus = MutableStateFlow(LibrarySyncStatus())
    override val status: StateFlow<LibrarySyncStatus> = mutableStatus.asStateFlow()

    fun setStatus(status: LibrarySyncStatus) {
        mutableStatus.value = status
    }

    override fun requestSync() {
        mutableStatus.value = mutableStatus.value.copy(isSyncing = true)
    }
}
