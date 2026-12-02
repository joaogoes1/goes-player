package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.Spacing

@Composable
fun DialogSurface(content: @Composable () -> Unit) {
    Surface(
        shape = AlertDialogDefaults.shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = AlertDialogDefaults.TonalElevation,
        content = content,
    )
}

@Composable
fun DialogSurface(
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    scrollable: Boolean = false,
) {
    DialogSurface {
        Column(
            modifier = Modifier
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(Spacing.large)
        ) {
            CompositionLocalProvider(
                LocalContentColor provides AlertDialogDefaults.titleContentColor,
                LocalTextStyle provides MaterialTheme.typography.headlineSmall,
            ) {
                Box(modifier = Modifier.padding(bottom = PartGap)) { title() }
            }
            CompositionLocalProvider(
                LocalContentColor provides AlertDialogDefaults.textContentColor,
                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            ) {
                Box(
                    modifier = Modifier
                        .then(if (scrollable) Modifier else Modifier.weight(1f, fill = false))
                        .padding(bottom = PartGap)
                ) { text() }
            }
            Box(modifier = Modifier.align(Alignment.End)) {
                DialogButtons {
                    confirmButton()
                    dismissButton?.invoke()
                }
            }
        }
    }
}

@Composable
private fun DialogButtons(content: @Composable () -> Unit) {
    val layoutDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection.flipped()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection, content = content)
        }
    }
}

private fun LayoutDirection.flipped(): LayoutDirection = when (this) {
    LayoutDirection.Ltr -> LayoutDirection.Rtl
    LayoutDirection.Rtl -> LayoutDirection.Ltr
}

private val PartGap = 20.dp
