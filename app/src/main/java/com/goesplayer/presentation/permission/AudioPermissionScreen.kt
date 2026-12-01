package com.goesplayer.presentation.permission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme

const val AUDIO_PERMISSION_SCREEN_TAG = "audio_permission_screen"

@Composable
fun AudioPermissionScreen(
    state: AudioPermissionState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val isPermanentlyDenied = state == AudioPermissionState.PermanentlyDenied
    Column(
        modifier = Modifier
            .testTag(AUDIO_PERMISSION_SCREEN_TAG)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.LibraryMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.audio_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (isPermanentlyDenied) R.string.audio_permission_permanently_denied_description
                else R.string.audio_permission_description
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = if (isPermanentlyDenied) onOpenSettings else onRequestPermission) {
            Text(
                text = stringResource(
                    if (isPermanentlyDenied) R.string.audio_permission_open_settings_button
                    else R.string.audio_permission_allow_button
                ),
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Preview
@Composable
private fun AudioPermissionScreenDeniedPreview() {
    AppTheme {
        AudioPermissionScreen(AudioPermissionState.Denied, {}, {})
    }
}

@Preview
@Composable
private fun AudioPermissionScreenPermanentlyDeniedPreview() {
    AppTheme {
        AudioPermissionScreen(AudioPermissionState.PermanentlyDenied, {}, {})
    }
}
