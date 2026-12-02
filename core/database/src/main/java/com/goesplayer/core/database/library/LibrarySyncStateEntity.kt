package com.goesplayer.core.database.library

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "library_sync_state")
data class LibrarySyncStateEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "media_store_version") val mediaStoreVersion: String,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
