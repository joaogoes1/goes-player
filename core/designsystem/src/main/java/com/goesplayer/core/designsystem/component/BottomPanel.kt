package com.goesplayer.core.designsystem.component

import android.app.Dialog
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

val BottomPanelDialogProperties = DialogProperties(
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)

@Composable
fun BottomPanel(
    title: String,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    BackHandler { currentOnDismissRequest() }
    EscapeHandler { currentOnDismissRequest() }
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectStillTap { currentOnDismissRequest() } }
            .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(top = OutsideHeight),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .widthIn(max = MaxWidth)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = title },
        ) {
            Column(
                modifier = Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Bottom)),
                content = content,
            )
        }
    }
}

@Composable
private fun EscapeHandler(onEscape: () -> Unit) {
    val dialog = LocalOnBackPressedDispatcherOwner.current as? Dialog
    val currentOnEscape by rememberUpdatedState(onEscape)
    DisposableEffect(dialog) {
        dialog?.setOnKeyListener { _, keyCode, event ->
            val isEscape = keyCode == KeyEvent.KEYCODE_ESCAPE
            if (isEscape && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) currentOnEscape()
            isEscape
        }
        onDispose { dialog?.setOnKeyListener(null) }
    }
}

private val OutsideHeight = 48.dp
private val MaxWidth = 640.dp
