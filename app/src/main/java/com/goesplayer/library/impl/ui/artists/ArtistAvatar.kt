package com.goesplayer.library.impl.ui.artists

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.goesplayer.presentation.components.CollectionAvatar
import com.goesplayer.presentation.components.CollectionIconAvatar

@Composable
internal fun ArtistAvatar(name: String?) {
    val initials = remember(name) { name?.let(::artistInitials) }
    if (initials == null) {
        CollectionIconAvatar(Icons.Filled.Person)
    } else {
        CollectionAvatar {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = with(LocalDensity.current) { 17.dp.toSp() },
                    lineHeight = TextUnit.Unspecified,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}
