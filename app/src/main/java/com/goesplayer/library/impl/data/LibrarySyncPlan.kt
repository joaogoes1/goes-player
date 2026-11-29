package com.goesplayer.library.impl.data

import com.goesplayer.core.database.library.SongEntity

data class LibrarySyncPlan(
    val inserted: List<SongEntity>,
    val updated: List<SongEntity>,
    val deletedIds: List<Long>,
)

fun planLibrarySync(
    stored: List<SongEntity>,
    scanned: List<MediaStoreSong>,
    mediaStoreRebuilt: Boolean,
): LibrarySyncPlan {
    val byMediaStoreId = stored.associateBy { it.mediaStoreId }
    val byLocation = stored.filter { it.folderPath != null }.associateBy { it.location() }
    val unmatched = stored.mapTo(mutableSetOf()) { it.id }
    val inserted = mutableListOf<SongEntity>()
    val updated = mutableListOf<SongEntity>()

    scanned.forEach { song ->
        val match = if (mediaStoreRebuilt) {
            song.location()?.let(byLocation::get)
        } else {
            byMediaStoreId[song.mediaStoreId]
        }
        if (match == null || !unmatched.remove(match.id)) {
            inserted += song.toEntity()
        } else {
            val entity = song.toEntity(id = match.id)
            if (entity != match) updated += entity
        }
    }

    return LibrarySyncPlan(inserted, updated, unmatched.toList())
}

private fun SongEntity.location(): Pair<String, String> = requireNotNull(folderPath) to fileName

private fun MediaStoreSong.location(): Pair<String, String>? = folderPath?.let { it to fileName }

internal fun MediaStoreSong.toEntity(id: Long = 0): SongEntity =
    SongEntity(
        id = id,
        mediaStoreId = mediaStoreId,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        genre = genre,
        durationMs = durationMs,
        fileName = fileName,
        folderPath = folderPath,
        folderName = folderName,
    )
