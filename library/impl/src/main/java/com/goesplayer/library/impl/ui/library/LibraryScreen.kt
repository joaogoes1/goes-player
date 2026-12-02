package com.goesplayer.library.impl.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.goesplayer.library.impl.R
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.albums.AlbumsTabRoute
import com.goesplayer.library.impl.ui.artists.ArtistsTabRoute
import com.goesplayer.library.impl.ui.folders.FoldersTabRoute
import com.goesplayer.library.impl.ui.genres.GenresTabRoute
import com.goesplayer.library.impl.ui.songs.SongsTabRoute
import com.goesplayer.core.designsystem.component.DestinationHeader
import kotlinx.coroutines.launch

@Composable
fun LibraryRoute(
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
) {
    LibraryScreen { section ->
        when (section) {
            LibrarySection.Songs -> SongsTabRoute(
                onOpenAddToPlaylist = onOpenAddToPlaylist,
                onOpenCollection = onOpenCollection,
            )
            LibrarySection.Albums -> AlbumsTabRoute(onOpenCollection = onOpenCollection)
            LibrarySection.Artists -> ArtistsTabRoute(onOpenCollection = onOpenCollection)
            LibrarySection.Genres -> GenresTabRoute(onOpenCollection = onOpenCollection)
            LibrarySection.Folders -> FoldersTabRoute(onOpenCollection = onOpenCollection)
        }
    }
}

@Composable
fun LibraryScreen(
    sectionContent: @Composable (LibrarySection) -> Unit,
) {
    val sections = LibrarySection.entries
    val pagerState = rememberPagerState { sections.size }
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = {
            Column {
                DestinationHeader(stringResource(R.string.library_title))
                LibrarySectionChips(
                    selected = sections[pagerState.targetPage],
                    onSelect = { section ->
                        scope.launch { pagerState.animateScrollToPage(section.ordinal) }
                    },
                )
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) { page ->
            sectionContent(sections[page])
        }
    }
}
