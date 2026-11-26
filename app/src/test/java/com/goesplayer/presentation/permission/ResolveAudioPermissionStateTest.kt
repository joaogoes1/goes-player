package com.goesplayer.presentation.permission

import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveAudioPermissionStateTest {

    @Test
    fun granted_winsOverEverythingElse() {
        listOf(false, true).forEach { requested ->
            listOf(false, true).forEach { rationale ->
                assertEquals(
                    AudioPermissionState.Granted,
                    resolveAudioPermissionState(
                        isGranted = true,
                        requestedBefore = requested,
                        shouldShowRationale = rationale,
                    ),
                )
            }
        }
    }

    @Test
    fun neverRequested_isNotRequested() {
        assertEquals(
            AudioPermissionState.NotRequested,
            resolveAudioPermissionState(isGranted = false, requestedBefore = false, shouldShowRationale = false),
        )
    }

    @Test
    fun requested_withRationale_isDenied() {
        assertEquals(
            AudioPermissionState.Denied,
            resolveAudioPermissionState(isGranted = false, requestedBefore = true, shouldShowRationale = true),
        )
    }

    @Test
    fun requested_withoutRationale_isPermanentlyDenied() {
        assertEquals(
            AudioPermissionState.PermanentlyDenied,
            resolveAudioPermissionState(isGranted = false, requestedBefore = true, shouldShowRationale = false),
        )
    }
}
