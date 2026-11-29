package com.goesplayer.presentation.musiclist

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.goesplayer.data.model.Music
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

@Composable
fun MusicListScreen(
    onClickAction: (List<SongId>, Int) -> Unit,
    title: String,
    songList: List<Music>,
) {
    val navController = rememberNavController()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = { BackButton(navController) }
            )
        }
    ) { innerPadding ->
        DoubleTextWithAlbumArtList(
            modifier = Modifier.padding(innerPadding),
            onClick = { index -> onClickAction(songList.map { SongId(it.id) }, index) },
            onLongClick = {},
            title = "Músicas",
            emptyStateMessage = "",
            items = songList.map {
                DoubleTextWithAlbumItemView(
                    it.id,
                    it.title,
                    it.artist,
                    it.songUri,
                    thumb = null,
                )
            },
        )
    }
}