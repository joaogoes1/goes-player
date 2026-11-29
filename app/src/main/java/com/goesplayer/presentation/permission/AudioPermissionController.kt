package com.goesplayer.presentation.permission

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.goesplayer.library.impl.data.audioPermission

/** Everything [AudioPermissionGate] needs from the platform, so tests can swap it for a fake. */
interface AudioPermissionController {
    fun currentState(): AudioPermissionState

    /** Shows the system permission dialog and calls [onResult] once the user answers it. */
    fun requestPermission(onResult: () -> Unit)

    fun openAppSettings()
}

@Composable
fun rememberAudioPermissionController(): AudioPermissionController {
    val activity = checkNotNull(LocalActivity.current) {
        "AudioPermissionGate must be hosted in an Activity"
    }
    val controller = remember(activity) { ActivityAudioPermissionController(activity) }
    controller.launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        controller.onResult()
    }
    return controller
}

private class ActivityAudioPermissionController(
    private val activity: Activity,
) : AudioPermissionController {

    lateinit var launcher: ActivityResultLauncher<String>
    var onResult: () -> Unit = {}

    private val preferences
        get() = activity.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun currentState(): AudioPermissionState = resolveAudioPermissionState(
        isGranted = ContextCompat.checkSelfPermission(activity, audioPermission) ==
            PackageManager.PERMISSION_GRANTED,
        requestedBefore = preferences.getBoolean(KEY_REQUESTED, false),
        shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission),
    )

    override fun requestPermission(onResult: () -> Unit) {
        this.onResult = onResult
        preferences.edit { putBoolean(KEY_REQUESTED, true) }
        launcher.launch(audioPermission)
    }

    override fun openAppSettings() {
        activity.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", activity.packageName, null),
            )
        )
    }

    private companion object {
        const val PREFERENCES_NAME = "audio_permission"
        const val KEY_REQUESTED = "requested"
    }
}
