package com.goesplayer.home.impl.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.presentation.components.AlbumImage
import com.goesplayer.presentation.components.DestinationHeader

@Composable
fun StartRoute(
    viewModel: StartViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StartScreen(uiState = uiState)
}

@Composable
fun StartScreen(
    uiState: StartUiState,
) {
    Scaffold(
        topBar = { DestinationHeader(stringResource(R.string.start_title)) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 32.dp, bottom = 16.dp)
                    .width(150.dp)
                    .height(150.dp)
                    .clip(shape = CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .align(Alignment.CenterHorizontally),
            )
            Text(
                stringResource(R.string.home_fragment_welcome_text),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.weight(1f))
            if (uiState is StartUiState.LastSong) {
                val artworkUri = remember(uiState.artworkUri) { uiState.artworkUri?.toUri() }
                Text(
                    stringResource(R.string.home_fragment_last_music_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row {
                    AlbumImage(modifier = Modifier.size(48.dp), artworkUri)
                    Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                        Text(uiState.title, style = MaterialTheme.typography.labelLarge)
                        Text(
                            uiState.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
