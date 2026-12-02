package com.goesplayer.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

private val Background = Color(0xFF0F0F0D)
private val Surface = Color(0xFF1A1A17)
private val SurfaceElevated = Color(0xFF24241F)
private val SurfaceVariant = Color(0xFF2A2A25)
private val SurfaceHighest = Color(0xFF32322C)
private val Content = Color(0xFFF4F2EA)
private val ContentSecondary = Color(0xFFB9B6AA)
private val Accent = Color(0xFFF7C948)
private val OnAccent = Color(0xFF1A1600)
private val AccentSoft = Color(0xFF3A3318)
private val AccentDark = Color(0xFF6B5200)
private val Outline = Color(0xFF8A877C)
private val Divider = Color(0xFF3A3A33)
private val Danger = Color(0xFFFF8A7A)
private val OnDanger = Color(0xFF2A0500)
private val DangerSoft = Color(0xFF4A1F18)

val AppColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Accent,
    inversePrimary = AccentDark,
    secondary = Accent,
    onSecondary = OnAccent,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = Accent,
    tertiary = Accent,
    onTertiary = OnAccent,
    tertiaryContainer = AccentSoft,
    onTertiaryContainer = Accent,
    background = Background,
    onBackground = Content,
    surface = Background,
    onSurface = Content,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = ContentSecondary,
    surfaceTint = SurfaceElevated,
    inverseSurface = Content,
    inverseOnSurface = Surface,
    error = Danger,
    onError = OnDanger,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
    outline = Outline,
    outlineVariant = Divider,
    surfaceBright = SurfaceHighest,
    surfaceDim = Background,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
)
