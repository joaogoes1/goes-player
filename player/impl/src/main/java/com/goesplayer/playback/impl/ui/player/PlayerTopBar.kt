package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.AlbumId

@Composable
internal fun PlayerTopBar(
    song: PlayerUiState.Playing?,
    onBack: () -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onOptionsClick: () -> Unit,
) {
    val insets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(insets)
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.extraSmall),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(ButtonSize)) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_minimize_button_content_description),
                modifier = Modifier.size(28.dp),
            )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
            song?.album?.let { album -> PlayerAlbum(album, song.albumId, onAlbumClick) }
        }
        if (song == null) {
            Spacer(Modifier.size(ButtonSize))
        } else {
            IconButton(onClick = onOptionsClick, modifier = Modifier.size(ButtonSize)) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.song_options_button_content_description, song.title),
                )
            }
        }
    }
}

@Composable
private fun PlayerAlbum(album: String, albumId: AlbumId?, onAlbumClick: (AlbumId) -> Unit) {
    val click = if (albumId == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier.clickable(
            onClickLabel = stringResource(R.string.song_options_open_album),
            role = Role.Button,
            onClick = { onAlbumClick(albumId) },
        )
    }
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    Box(
        modifier = Modifier
            .heightIn(max = windowHeight * MAX_HEIGHT_FRACTION)
            .verticalScroll(rememberScrollState()),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .then(click)
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .padding(horizontal = Spacing.small),
        ) {
            Text(
                text = stringResource(R.string.collection_kind_album),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = album,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                maxLines = if (LocalDensity.current.fontScale > 1f) Int.MAX_VALUE else MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val ButtonSize = 48.dp
private const val MAX_LINES = 2
private const val MAX_HEIGHT_FRACTION = 0.3f
