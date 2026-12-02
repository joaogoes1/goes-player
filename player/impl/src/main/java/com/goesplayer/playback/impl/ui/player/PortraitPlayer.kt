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
import com.goesplayer.core.designsystem.Spacing

@Composable
internal fun PortraitPlayer(
    cover: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            cover()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
                content = details,
            )
        },
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding(), vertical = Spacing.medium),
        measurePolicy = PortraitPlayerMeasurePolicy,
    )
}

@Composable
private fun horizontalPadding(): Dp {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return if (width < NARROW_WIDTH) Spacing.medium else Spacing.large
}

private object PortraitPlayerMeasurePolicy : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (coverMeasurable, detailsMeasurable) = measurables
        val width = constraints.maxWidth.coerceAtMost(MAX_WIDTH.roundToPx())
        val left = (constraints.maxWidth - width) / 2
        val details = detailsMeasurable.measure(Constraints.fixedWidth(width))
        val gap = Spacing.large.roundToPx()
        val coverSize = (constraints.minHeight - details.height - gap)
            .coerceAtLeast(MIN_COVER_SIZE.roundToPx())
            .coerceAtMost(width)
        val cover = coverMeasurable.measure(Constraints.fixed(coverSize, coverSize))
        val contentHeight = coverSize + gap + details.height
        val height = maxOf(contentHeight, constraints.minHeight)
        val top = (height - contentHeight) / 2
        return layout(constraints.maxWidth, height) {
            cover.placeRelative(left + (width - coverSize) / 2, top)
            details.placeRelative(left, top + coverSize + gap)
        }
    }
}

private val NARROW_WIDTH = 360.dp
private val MIN_COVER_SIZE = 72.dp
private val MAX_WIDTH = 560.dp
