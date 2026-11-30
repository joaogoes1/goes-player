package com.goesplayer.library

import kotlinx.serialization.Serializable

@Serializable
data class CollectionRoute(val kind: Kind, val key: String) {
    enum class Kind { Artist, Album, Genre, UnknownGenre, Folder }
}

fun SongCollection.toRoute(): CollectionRoute = when (this) {
    is SongCollection.ByArtist -> CollectionRoute(CollectionRoute.Kind.Artist, id.value.toString())
    is SongCollection.ByAlbum -> CollectionRoute(CollectionRoute.Kind.Album, id.value.toString())
    is SongCollection.ByGenre -> when (name) {
        null -> CollectionRoute(CollectionRoute.Kind.UnknownGenre, "")
        else -> CollectionRoute(CollectionRoute.Kind.Genre, name)
    }
    is SongCollection.ByFolder -> CollectionRoute(CollectionRoute.Kind.Folder, path)
}

fun CollectionRoute.toCollection(): SongCollection = when (kind) {
    CollectionRoute.Kind.Artist -> SongCollection.ByArtist(ArtistId(key.toLong()))
    CollectionRoute.Kind.Album -> SongCollection.ByAlbum(AlbumId(key.toLong()))
    CollectionRoute.Kind.Genre -> SongCollection.ByGenre(key)
    CollectionRoute.Kind.UnknownGenre -> SongCollection.ByGenre(null)
    CollectionRoute.Kind.Folder -> SongCollection.ByFolder(key)
}
