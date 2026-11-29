package com.goesplayer.core.database.playlists

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.Relation
import com.goesplayer.core.database.library.SongEntity


@Entity(primaryKeys = ["playlistId", "musicId"])
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val musicId: Long
)

data class PlaylistWithSongs(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "playlistId",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistSongCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "musicId",
        )
    )
    val musics: List<SongEntity>
)
