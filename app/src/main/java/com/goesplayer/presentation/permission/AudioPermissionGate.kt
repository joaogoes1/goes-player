package com.goesplayer.presentation.permission

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

val audioPermission: String
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

sealed interface AudioPermissionState {
    data object Granted : AudioPermissionState
    data object NotRequested : AudioPermissionState
    data object Denied : AudioPermissionState
    data object PermanentlyDenied : AudioPermissionState
}

/**
 * Pure decision of the permission state. `shouldShowRationale` is only true after the user denied
 * once (and not "don't ask again"), so the persisted `requestedBefore` flag is what tells a first
 * launch apart from a permanent denial.
 */
fun resolveAudioPermissionState(
    isGranted: Boolean,
    requestedBefore: Boolean,
    shouldShowRationale: Boolean,
): AudioPermissionState = when {
    isGranted -> AudioPermissionState.Granted
    !requestedBefore -> AudioPermissionState.NotRequested
    shouldShowRationale -> AudioPermissionState.Denied
    else -> AudioPermissionState.PermanentlyDenied
}

@Composable
fun AudioPermissionGate(
    onPermissionGranted: () -> Unit,
    controller: AudioPermissionController = rememberAudioPermissionController(),
    content: @Composable () -> Unit,
) {
    var state by remember { mutableStateOf(controller.currentState()) }
    val requestPermission = {
        controller.requestPermission { state = controller.currentState() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        state = controller.currentState()
        if (state == AudioPermissionState.Granted) onPermissionGranted()
    }

    LaunchedEffect(state) {
        if (state == AudioPermissionState.NotRequested) requestPermission()
    }

    when (val currentState = state) {
        AudioPermissionState.Granted -> content()

        AudioPermissionState.NotRequested -> Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )

        AudioPermissionState.Denied,
        AudioPermissionState.PermanentlyDenied -> AudioPermissionScreen(
            state = currentState,
            onRequestPermission = requestPermission,
            onOpenSettings = controller::openAppSettings,
        )
    }
}
