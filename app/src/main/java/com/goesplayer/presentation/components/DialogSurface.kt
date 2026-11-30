package com.goesplayer.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun DialogSurface(
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = AlertDialogDefaults.shape,
        color = Color(0xFF151515),
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            CompositionLocalProvider(
                LocalContentColor provides AlertDialogDefaults.titleContentColor,
                LocalTextStyle provides MaterialTheme.typography.headlineSmall,
            ) {
                Box(modifier = Modifier.padding(bottom = 16.dp)) { title() }
            }
            CompositionLocalProvider(
                LocalContentColor provides AlertDialogDefaults.textContentColor,
                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(bottom = 24.dp)
                ) { text() }
            }
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}
