package com.goesplayer.home.impl.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.goesplayer.home.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.core.designsystem.component.AlbumImage
import com.goesplayer.core.designsystem.component.formatDuration
import com.goesplayer.core.designsystem.component.spokenDuration

@Composable
internal fun ContinueListeningSection(
    continueListening: ContinueListening,
    onClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = Spacing.medium),
    ) {
        StartSectionTitle(stringResource(R.string.start_continue_listening_title))
        ContinueListeningCard(continueListening = continueListening, onClick = onClick)
    }
}

@Composable
private fun ContinueListeningCard(
    continueListening: ContinueListening,
    onClick: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val isPlaying = continueListening.status == ListeningStatus.Playing
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .clickable(
                    onClickLabel = stringResource(
                        if (isPlaying) R.string.start_pause_action else R.string.start_resume_action
                    ),
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(12.dp),
        ) {
            val textWidth = maxWidth - ArtworkSize - IndicatorSize - Gap * 2
            if (textWidth < MinTextWidth * fontScale.coerceAtLeast(1f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Artwork(continueListening.artworkUri)
                        Spacer(Modifier.weight(1f))
                        PlayPauseIndicator(isPlaying)
                    }
                    SongTexts(continueListening, largeFont = fontScale > 1f)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Gap),
                ) {
                    Artwork(continueListening.artworkUri)
                    SongTexts(continueListening, largeFont = fontScale > 1f, modifier = Modifier.weight(1f))
                    PlayPauseIndicator(isPlaying)
                }
            }
        }
    }
}

@Composable
private fun Artwork(artworkUri: String?) {
    val artwork = remember(artworkUri) { artworkUri?.toUri() }
    AlbumImage(
        modifier = Modifier
            .size(ArtworkSize)
            .clip(MaterialTheme.shapes.medium),
        albumUri = artwork,
        placeholderSize = 28.dp,
    )
}

@Composable
private fun SongTexts(
    continueListening: ContinueListening,
    largeFont: Boolean,
    modifier: Modifier = Modifier,
) {
    val artist = continueListening.artist ?: stringResource(R.string.unknown_artist)
    val subtitle = continueListening.album?.let { stringResource(R.string.collection_details, artist, it) } ?: artist
    val status = statusText(continueListening.status, spoken = false)
    val description = listOfNotNull(
        continueListening.title,
        artist,
        continueListening.album,
        statusText(continueListening.status, spoken = true),
    ).reduce { text, detail -> stringResource(R.string.collection_content_description, text, detail) }
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            text = continueListening.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = if (largeFont) LARGE_FONT_MAX_LINES else 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (largeFont) LARGE_FONT_MAX_LINES else 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun statusText(status: ListeningStatus, spoken: Boolean): String = when (status) {
    ListeningStatus.Playing -> stringResource(R.string.start_now_playing)
    is ListeningStatus.Paused -> if (status.durationMs > 0) {
        stringResource(
            R.string.start_paused_at,
            durationText(status.positionMs, spoken),
            durationText(status.durationMs, spoken),
        )
    } else {
        stringResource(R.string.start_paused_at_without_duration, durationText(status.positionMs, spoken))
    }
}

@Composable
private fun durationText(durationMs: Long, spoken: Boolean): String =
    if (spoken) spokenDuration(durationMs) else formatDuration(durationMs)

@Composable
private fun PlayPauseIndicator(isPlaying: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(IndicatorSize)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
    ) {
        Icon(
            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

private val ArtworkSize = 72.dp
private val IndicatorSize = 56.dp
private val Gap = 16.dp
private val MinTextWidth = 120.dp
private const val LARGE_FONT_MAX_LINES = 3
