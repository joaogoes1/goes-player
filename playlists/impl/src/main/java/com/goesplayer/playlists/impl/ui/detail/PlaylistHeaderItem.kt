package com.goesplayer.playlists.impl.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playlists.impl.ui.playlistSongCount
import com.goesplayer.core.designsystem.component.PlayButtons
import com.goesplayer.core.designsystem.component.SongTotalsText
import com.goesplayer.core.designsystem.component.isLowWindow

@Composable
internal fun PlaylistHeaderItem(
    name: String,
    coverUris: List<String>,
    songCount: Int,
    totalDurationMs: Long,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            modifier = Modifier
                .padding(horizontal = Spacing.medium)
                .padding(top = Spacing.small, bottom = Spacing.medium),
        ) {
            Identity(
                name = name,
                coverUris = coverUris,
                songCount = songCount,
                totalDurationMs = totalDurationMs,
            )
            if (songCount > 0) {
                PlayButtons(
                    onPlayClick = onPlayClick,
                    onShuffleClick = onShuffleClick,
                    modifier = Modifier.widthIn(max = 480.dp),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
private fun Identity(
    name: String,
    coverUris: List<String>,
    songCount: Int,
    totalDurationMs: Long,
) {
    val coverSize = if (isLowWindow()) 72.dp else 120.dp
    val minTextWidth = with(LocalDensity.current) {
        MaterialTheme.typography.headlineMedium.fontSize.toDp() * MIN_TEXT_WIDTH_IN_EMS
    }
    BoxWithConstraints {
        if (maxWidth - coverSize - Spacing.medium < minTextWidth) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                PlaylistCover(coverUris, coverSize)
                NameAndTotals(name, songCount, totalDurationMs)
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                PlaylistCover(coverUris, coverSize)
                NameAndTotals(name, songCount, totalDurationMs, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NameAndTotals(
    name: String,
    songCount: Int,
    totalDurationMs: Long,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        modifier = modifier,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        SongTotalsText(count = playlistSongCount(songCount), totalDurationMs = totalDurationMs)
    }
}

private const val MIN_TEXT_WIDTH_IN_EMS = 6
