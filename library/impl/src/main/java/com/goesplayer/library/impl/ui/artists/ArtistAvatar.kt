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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.goesplayer.core.designsystem.component.CollectionAvatar
import com.goesplayer.core.designsystem.component.CollectionAvatarSize
import com.goesplayer.core.designsystem.component.CollectionIconAvatar

@Composable
internal fun ArtistAvatar(name: String?, size: Dp = CollectionAvatarSize) {
    val initials = remember(name) { name?.let(::artistInitials) }
    if (initials == null) {
        CollectionIconAvatar(Icons.Filled.Person, size)
    } else {
        CollectionAvatar(size) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = with(LocalDensity.current) { (size * INITIALS_SCALE).toSp() },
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

private const val INITIALS_SCALE = 17f / 48f
