package com.goesplayer.playlists.impl.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri
import com.goesplayer.core.designsystem.component.AlbumImage

@Composable
internal fun PlaylistCover(coverUris: List<String>, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        when {
            coverUris.isEmpty() -> Icon(
                Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size / 2),
            )
            coverUris.size < MOSAIC_COLUMNS * MOSAIC_COLUMNS -> Cover(coverUris.first(), size)
            else -> Column {
                coverUris.chunked(MOSAIC_COLUMNS).take(MOSAIC_COLUMNS).forEach { row ->
                    Row { row.forEach { Cover(it, size / MOSAIC_COLUMNS) } }
                }
            }
        }
    }
}

@Composable
private fun Cover(uri: String, size: Dp) {
    val artwork = remember(uri) { uri.toUri() }
    AlbumImage(modifier = Modifier.size(size), albumUri = artwork, placeholderSize = size / 2)
}

private const val MOSAIC_COLUMNS = 2
