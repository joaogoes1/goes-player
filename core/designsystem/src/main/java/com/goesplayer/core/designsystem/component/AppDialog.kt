package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.goesplayer.core.designsystem.Spacing

private val MaxWidth = 342.dp

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectStillTap { currentOnDismissRequest() } }
            .safeDrawingPadding()
            .padding(horizontal = Spacing.large)
            .wrapContentSize(),
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = MaxWidth)
                .pointerInput(Unit) { detectTapGestures {} },
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

internal suspend fun PointerInputScope.detectStillTap(onTap: () -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        var isTap = true
        do {
            val changes = awaitPointerEvent().changes
            val moved = changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }
            if (moved || changes.size > 1 || changes.any { it.isConsumed }) isTap = false
        } while (changes.any { it.pressed })
        if (isTap) onTap()
    }
}
