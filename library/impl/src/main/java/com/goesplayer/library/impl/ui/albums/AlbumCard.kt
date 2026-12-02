package com.goesplayer.library.impl.ui.albums

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.core.designsystem.component.AlbumImage
import com.goesplayer.core.designsystem.component.CollectionTexts

@Composable
internal fun AlbumCard(
    title: String,
    artist: String,
    songCount: String,
    artworkUri: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artwork = remember(artworkUri) { artworkUri.toUri() }
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = Spacing.small),
    ) {
        AlbumImage(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium),
            albumUri = artwork,
            placeholderSize = 48.dp,
        )
        CollectionTexts(
            title = title,
            details = listOf(artist),
            count = songCount,
            titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            titleMaxLines = 1,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
