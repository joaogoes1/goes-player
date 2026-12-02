package com.goesplayer.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.core.designsystem.component.usesNavigationRail
import com.goesplayer.core.designsystem.component.windowSize

@Composable
internal fun AppNavigationRail(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Spacer(Modifier.weight(1f))
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = destination == selected
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onSelect(destination) },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = {
                        Text(
                            text = stringResource(destination.label),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = Spacing.extraSmall),
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
            Spacer(Modifier.weight(1f))
        }
        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
internal fun usesNavigationRailWindow(): Boolean {
    val size = windowSize()
    if (!usesNavigationRail(size.width, size.height)) return false
    val density = LocalDensity.current
    val insets = NavigationRailDefaults.windowInsets
    val labelHeight = with(density) { MaterialTheme.typography.labelMedium.lineHeight.toDp() }
    val verticalInsets = with(density) { (insets.getTop(density) + insets.getBottom(density)).toDp() }
    return size.height - verticalInsets >= navigationRailHeight(labelHeight)
}

internal fun navigationRailHeight(labelHeight: Dp, items: Int = TopLevelDestination.entries.size): Dp {
    val itemHeight = maxOf(RAIL_ITEM_MIN_HEIGHT, RAIL_ITEM_HEIGHT_WITHOUT_LABEL + labelHeight)
    return RAIL_SPACING * (items + 1) + itemHeight * items
}

private val RAIL_ITEM_MIN_HEIGHT = 56.dp
private val RAIL_ITEM_HEIGHT_WITHOUT_LABEL = 40.dp
private val RAIL_SPACING = 4.dp
