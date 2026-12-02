package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.Spacing

val CollectionAvatarSize = 48.dp

@Composable
fun CollectionRow(
    title: String,
    count: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: List<String> = emptyList(),
    avatar: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(start = Spacing.medium, top = Spacing.small, end = 12.dp, bottom = Spacing.small),
    ) {
        avatar()
        CollectionTexts(
            title = title,
            details = details,
            count = count,
            titleStyle = MaterialTheme.typography.titleMedium,
            titleMaxLines = 2,
            modifier = Modifier
                .weight(1f)
                .padding(start = Spacing.medium, end = Spacing.small),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun CollectionAvatar(size: Dp = CollectionAvatarSize, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
    ) {
        content()
    }
}

@Composable
fun CollectionIconAvatar(icon: ImageVector, size: Dp = CollectionAvatarSize) {
    CollectionAvatar(size) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size / 2),
        )
    }
}
