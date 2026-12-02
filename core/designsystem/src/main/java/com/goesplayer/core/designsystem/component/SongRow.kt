package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.goesplayer.core.designsystem.R
import com.goesplayer.core.designsystem.Spacing
import kotlin.math.roundToInt

enum class SongRowPlayback { None, Paused, Playing }

fun songRowPlayback(isCurrent: Boolean, isPlaying: Boolean): SongRowPlayback = when {
    !isCurrent -> SongRowPlayback.None
    isPlaying -> SongRowPlayback.Playing
    else -> SongRowPlayback.Paused
}

@Composable
fun SongRow(
    title: String,
    artist: String,
    durationMs: Long,
    artworkUri: String,
    playback: SongRowPlayback,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(end = Spacing.extraSmall),
    ) {
        SongButton(
            title = title,
            artist = artist,
            durationMs = durationMs,
            artworkUri = artworkUri,
            playback = playback,
            onClick = onClick,
            onLongClick = onOptionsClick,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onOptionsClick, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.song_options_button_content_description, title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SongButton(
    title: String,
    artist: String,
    durationMs: Long,
    artworkUri: String,
    playback: SongRowPlayback,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artwork = remember(artworkUri) { artworkUri.toUri() }
    val playbackDescription = playback.description()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier = modifier
            .combinedClickable(
                onClickLabel = stringResource(R.string.play_button_content_description),
                onLongClickLabel = stringResource(R.string.song_options_action),
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { if (playbackDescription != null) stateDescription = playbackDescription }
            .heightIn(min = 72.dp)
            .padding(start = Spacing.medium, top = Spacing.small, bottom = Spacing.small),
    ) {
        AlbumImage(
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small),
            albumUri = artwork,
        )
        SongTexts(
            title = title,
            artist = artist,
            durationMs = durationMs,
            isCurrent = playback != SongRowPlayback.None,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SongTexts(
    title: String,
    artist: String,
    durationMs: Long,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    val hasDuration = durationMs > 0
    val description = if (hasDuration) {
        stringResource(R.string.song_row_content_description, title, artist, spokenDuration(durationMs))
    } else {
        stringResource(R.string.song_row_content_description_without_duration, title, artist)
    }
    val largeFont = LocalDensity.current.fontScale > 1f
    val maxLines = if (largeFont) LARGE_FONT_MAX_LINES else 1
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        TitleLine(
            title = title,
            isCurrent = isCurrent,
            maxLines = maxLines,
        )
        if (largeFont && hasDuration) {
            SubtitleText(text = artist, maxLines = maxLines)
            SubtitleText(text = formatDuration(durationMs), maxLines = 1)
        } else {
            SubtitleText(
                text = if (hasDuration) {
                    stringResource(R.string.song_subtitle, artist, formatDuration(durationMs))
                } else {
                    artist
                },
                maxLines = maxLines,
            )
        }
    }
}

@Composable
private fun TitleLine(title: String, isCurrent: Boolean, maxLines: Int) {
    val firstLine = remember { FirstLine() }
    Layout(
        content = {
            if (isCurrent) {
                Icon(
                    Icons.Filled.Equalizer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(with(LocalDensity.current) { 16.sp.toDp() }),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { firstLine.bottom = it.getLineBottom(0) },
            )
        },
    ) { measurables, constraints ->
        val icon = if (measurables.size > 1) measurables.first().measure(Constraints()) else null
        val textStart = icon?.let { it.width + ICON_GAP.roundToPx() } ?: 0
        val text = measurables.last().measure(
            Constraints(maxWidth = (constraints.maxWidth - textStart).coerceAtLeast(0)),
        )
        val iconTop = icon?.let { (firstLine.bottom / 2).roundToInt() - it.height / 2 } ?: 0
        val textTop = (-iconTop).coerceAtLeast(0)
        val height = maxOf(textTop + text.height, textTop + iconTop + (icon?.height ?: 0))
        layout(textStart + text.width, height) {
            icon?.placeRelative(0, textTop + iconTop)
            text.placeRelative(textStart, textTop)
        }
    }
}

private class FirstLine {
    var bottom = 0f
}

@Composable
private fun SubtitleText(text: String, maxLines: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SongRowPlayback.description(): String? = when (this) {
    SongRowPlayback.None -> null
    SongRowPlayback.Paused -> stringResource(R.string.song_row_current_state)
    SongRowPlayback.Playing -> stringResource(R.string.song_row_playing_state)
}

private const val LARGE_FONT_MAX_LINES = 3
private val ICON_GAP = 6.dp
