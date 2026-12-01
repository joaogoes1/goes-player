package com.goesplayer.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import kotlin.time.Duration.Companion.milliseconds

data class DurationParts(val hours: Int, val minutes: Int, val seconds: Int)

fun durationParts(durationMs: Long): DurationParts =
    durationMs.coerceAtLeast(0).milliseconds.toComponents { hours, minutes, seconds, _ ->
        DurationParts(hours.toInt(), minutes, seconds)
    }

fun formatDuration(durationMs: Long): String {
    val (hours, minutes, seconds) = durationParts(durationMs)
    return if (hours > 0) {
        "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
    } else {
        "$minutes:${seconds.twoDigits()}"
    }
}

@Composable
fun spokenDuration(durationMs: Long): String {
    val (hours, minutes, seconds) = durationParts(durationMs)
    val parts = buildList {
        if (hours > 0) add(pluralStringResource(R.plurals.duration_hours, hours, hours))
        if (minutes > 0) add(pluralStringResource(R.plurals.duration_minutes, minutes, minutes))
        if (seconds > 0 || isEmpty()) add(pluralStringResource(R.plurals.duration_seconds, seconds, seconds))
    }
    return when (parts.size) {
        3 -> stringResource(R.string.duration_three_parts, parts[0], parts[1], parts[2])
        2 -> stringResource(R.string.duration_two_parts, parts[0], parts[1])
        else -> parts.single()
    }
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')
