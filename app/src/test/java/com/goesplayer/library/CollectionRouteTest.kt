package com.goesplayer.library

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionRouteTest {

    @Test
    fun everyCollection_survivesTheRoute() {
        listOf(
            SongCollection.ByArtist(ArtistId(7)),
            SongCollection.ByAlbum(AlbumId(-3)),
            SongCollection.ByGenre("Rock"),
            SongCollection.ByGenre(null),
            SongCollection.ByFolder("Music/Teste A"),
        ).forEach { collection ->
            assertEquals(collection, collection.toRoute().toCollection())
        }
    }
}
