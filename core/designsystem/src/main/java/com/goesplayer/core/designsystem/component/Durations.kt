package com.goesplayer.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.goesplayer.core.designsystem.R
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

fun roundTotalDuration(totalMs: Long): Long? = when {
    totalMs < SECOND_MS -> null
    totalMs < MINUTE_MS -> totalMs
    else -> (totalMs + MINUTE_MS / 2) / MINUTE_MS * MINUTE_MS
}

@Composable
fun shortDuration(durationMs: Long): String {
    val (hours, minutes, seconds) = durationParts(durationMs)
    return when {
        hours > 0 && minutes > 0 -> stringResource(R.string.short_duration_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(R.string.short_duration_hours, hours)
        minutes > 0 -> stringResource(R.string.short_duration_minutes, minutes)
        else -> stringResource(R.string.short_duration_seconds, seconds)
    }
}

private const val SECOND_MS = 1_000L
private const val MINUTE_MS = 60_000L

private fun Int.twoDigits(): String = toString().padStart(2, '0')
