package com.goesplayer.playback.impl.ui.miniplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.impl.ui.shortMessage
import com.goesplayer.core.designsystem.component.AlbumImage
import com.goesplayer.core.designsystem.component.PlayPauseButtonIcon

@Composable
fun MiniPlayerRoute(
    onOpenPlayer: () -> Unit,
    viewModel: MiniPlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    MiniPlayer(
        uiState = uiState,
        progress = { progress },
        onClick = onOpenPlayer,
        onPlayPauseClick = viewModel::togglePlayPause,
        onNextClick = viewModel::skipToNext,
    )
}

@Composable
fun MiniPlayer(
    uiState: MiniPlayerUiState,
    progress: () -> Float,
    onClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
) {
    if (uiState is MiniPlayerUiState.Showing) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall)
                .testTag("mini_player"),
        ) {
            Box {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = Spacing.extraSmall),
                    ) {
                        CurrentSong(
                            song = uiState,
                            onClick = onClick,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onPlayPauseClick, modifier = Modifier.size(ButtonSize)) {
                            PlayPauseButtonIcon(uiState.isPlaying, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = onNextClick, modifier = Modifier.size(ButtonSize)) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = stringResource(R.string.skip_next_button_content_description),
                            )
                        }
                    }
                    ErrorLine(uiState.error)
                }
                ProgressBar(
                    progress = progress,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = Spacing.medium),
                )
            }
        }
    }
}

@Composable
private fun CurrentSong(
    song: MiniPlayerUiState.Showing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artworkUri = remember(song.artworkUri) { song.artworkUri?.toUri() }
    val artist = song.artist ?: stringResource(R.string.unknown_artist)
    val description = stringResource(R.string.mini_player_current_song_content_description, song.title, artist)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .clickable(
                onClickLabel = stringResource(R.string.mini_player_open_action),
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 64.dp)
            .padding(Spacing.small),
    ) {
        AlbumImage(
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small),
            albumUri = artworkUri,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = description },
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ErrorLine(error: PlaybackError?) {
    Box(modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        if (error != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier = Modifier.padding(start = Spacing.small, end = Spacing.medium, bottom = Spacing.small),
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(with(LocalDensity.current) { ErrorIconSize.toDp() }),
                )
                Text(
                    text = stringResource(error.shortMessage),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = ERROR_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: () -> Float, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = TRACK_ALPHA)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .drawBehind {
                val cornerRadius = CornerRadius(size.height / 2)
                drawRoundRect(trackColor, cornerRadius = cornerRadius)
                val progressSize = size.copy(width = size.width * progress())
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - progressSize.width else 0f
                drawRoundRect(color, Offset(left, 0f), progressSize, cornerRadius)
            }
    )
}

private val ButtonSize = 48.dp
private val ErrorIconSize = 16.sp
private const val TRACK_ALPHA = 0.8f
private const val ERROR_MAX_LINES = 2
