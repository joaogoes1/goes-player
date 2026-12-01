package com.goesplayer.presentation

import androidx.compose.runtime.Composable
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.presentation.permission.AudioPermissionGate

@Composable
fun GoesPlayerApp(
    onPermissionGranted: () -> Unit,
) {
    AppTheme {
        AudioPermissionGate(onPermissionGranted = onPermissionGranted) {
            GoesPlayerNavGraph()
        }
    }
}
