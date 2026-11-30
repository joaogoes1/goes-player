package com.goesplayer.presentation.musiclist

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

@Composable
fun MusicListScreen(
    onBack: () -> Unit,
    onClickAction: (List<SongId>, Int) -> Unit,
    title: String,
    songList: List<Song>,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = { BackButton(onBack) }
            )
        }
    ) { innerPadding ->
        DoubleTextWithAlbumArtList(
            modifier = Modifier.padding(innerPadding),
            onClick = { id ->
                val queue = songList.map { it.id }
                onClickAction(queue, queue.indexOf(SongId(id)))
            },
            onLongClick = {},
            title = stringResource(R.string.songs_list_title),
            emptyStateMessage = "",
            items = songList.map {
                DoubleTextWithAlbumItemView(
                    it.id.value,
                    it.title,
                    it.artist,
                    it.uri.toUri(),
                    thumb = null,
                )
            },
        )
    }
}