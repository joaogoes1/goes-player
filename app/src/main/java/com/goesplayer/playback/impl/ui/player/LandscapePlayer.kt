package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.goesplayer.core.designsystem.Spacing

@Composable
internal fun isSideBySideWindow(): Boolean {
    val size = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    return isSideBySide(size.width, size.height)
}

internal fun isSideBySide(width: Dp, height: Dp): Boolean = width > height && width >= MIN_SIDE_BY_SIDE_WIDTH

@Composable
internal fun LandscapePlayer(
    cover: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            cover()
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                content = details,
            )
        },
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.large, vertical = Spacing.medium),
        measurePolicy = LandscapePlayerMeasurePolicy,
    )
}

private object LandscapePlayerMeasurePolicy : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (coverMeasurable, detailsMeasurable) = measurables
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = Spacing.large.roundToPx()
        val coverSize = minOf(height, ((width - gap) * COVER_MAX_FRACTION).toInt())
            .coerceAtLeast(MIN_COVER_SIZE.roundToPx())
            .coerceAtMost(height)
        val detailsWidth = (width - coverSize - gap)
            .coerceAtMost(MAX_DETAILS_WIDTH.roundToPx())
            .coerceAtLeast(0)
        val details = detailsMeasurable.measure(
            Constraints(
                minWidth = detailsWidth,
                maxWidth = detailsWidth,
                minHeight = coverSize,
                maxHeight = height,
            ),
        )
        val cover = coverMeasurable.measure(Constraints.fixed(coverSize, coverSize))
        val blockWidth = coverSize + gap + detailsWidth
        val blockHeight = maxOf(coverSize, details.height)
        val left = ((width - blockWidth) / 2).coerceAtLeast(0)
        val top = ((height - blockHeight) / 2).coerceAtLeast(0)
        return layout(width, height) {
            cover.placeRelative(left, top + (blockHeight - coverSize) / 2)
            details.placeRelative(left + coverSize + gap, top + (blockHeight - details.height) / 2)
        }
    }
}

private val MIN_SIDE_BY_SIDE_WIDTH = 560.dp
private val MAX_DETAILS_WIDTH = 560.dp
private val MIN_COVER_SIZE = 120.dp
private const val COVER_MAX_FRACTION = 0.5f
