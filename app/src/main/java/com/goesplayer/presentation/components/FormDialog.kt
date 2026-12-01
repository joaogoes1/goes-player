package com.goesplayer.presentation.components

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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.goesplayer.core.designsystem.Spacing

private val MAX_WIDTH = 360.dp

@Composable
fun FormDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { currentOnDismissRequest() } }
            .safeDrawingPadding()
            .padding(horizontal = Spacing.large)
            .wrapContentSize(),
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = MAX_WIDTH)
                .pointerInput(Unit) { detectTapGestures {} },
            propagateMinConstraints = true,
        ) {
            DialogSurface(
                title = title,
                text = text,
                confirmButton = confirmButton,
                dismissButton = dismissButton,
                scrollable = true,
            )
        }
    }
}
