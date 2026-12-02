package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.R
import com.goesplayer.core.designsystem.Spacing

@Composable
fun PlayButtons(
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            Button(
                onClick = onPlayClick,
                contentPadding = ButtonPadding,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                ButtonContent(Icons.Filled.PlayArrow, stringResource(R.string.play_button_content_description))
            }
            FilledTonalButton(
                onClick = onShuffleClick,
                contentPadding = ButtonPadding,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                ButtonContent(Icons.Filled.Shuffle, stringResource(R.string.play_shuffled_button))
            }
        },
        measurePolicy = PlayButtonsMeasurePolicy,
    )
}

private object PlayButtonsMeasurePolicy : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            sideBySideWidth(measurables).coerceAtLeast(constraints.minWidth)
        }
        val sideBySide = fitsSideBySide(measurables, width)
        val buttonWidth = buttonWidth(sideBySide, width)
        val buttonHeight = measurables.maxOf { it.maxIntrinsicHeight(buttonWidth) }
        val (play, shuffle) = measurables.map {
            it.measure(Constraints(minWidth = buttonWidth, maxWidth = buttonWidth, minHeight = buttonHeight))
        }
        val height = if (sideBySide) {
            maxOf(play.height, shuffle.height)
        } else {
            play.height + STACKED_GAP.roundToPx() + shuffle.height
        }
        return layout(width, height) {
            play.placeRelative(0, 0)
            shuffle.placeRelative(width - shuffle.width, height - shuffle.height)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int = sideBySideWidth(measurables)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = intrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = intrinsicHeight(measurables, width)

    private fun IntrinsicMeasureScope.intrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val boundedWidth = if (width == Constraints.Infinity) sideBySideWidth(measurables) else width
        val sideBySide = fitsSideBySide(measurables, boundedWidth)
        val buttonWidth = buttonWidth(sideBySide, boundedWidth)
        val buttonHeight = measurables.maxOf { it.maxIntrinsicHeight(buttonWidth) }
        return if (sideBySide) buttonHeight else buttonHeight * 2 + STACKED_GAP.roundToPx()
    }

    private fun Density.sideBySideWidth(measurables: List<IntrinsicMeasurable>): Int =
        measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) } * 2 + GAP.roundToPx()

    private fun Density.fitsSideBySide(measurables: List<IntrinsicMeasurable>, width: Int): Boolean =
        sideBySideWidth(measurables) <= width

    private fun Density.buttonWidth(sideBySide: Boolean, width: Int): Int =
        if (sideBySide) (width - GAP.roundToPx()) / 2 else width
}

@Composable
private fun ButtonContent(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(text = text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
}

private val GAP = 12.dp
private val STACKED_GAP = Spacing.small
private val ButtonPadding = PaddingValues(horizontal = 12.dp, vertical = Spacing.small)
