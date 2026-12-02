package com.goesplayer.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.goesplayer.core.designsystem.R

private val SpaceGrotesk = FontFamily(
    spaceGrotesk(FontWeight.SemiBold),
    spaceGrotesk(FontWeight.Bold),
)

private val Default = Typography()

val AppTypography = Typography(
    displayLarge = Default.displayLarge.asTitle(),
    displayMedium = Default.displayMedium.asTitle(),
    displaySmall = Default.displaySmall.asTitle(),
    headlineLarge = Default.headlineLarge.asTitle(),
    headlineMedium = Default.headlineMedium.asTitle(),
    headlineSmall = Default.headlineSmall.asTitle(),
    titleLarge = Default.titleLarge.asTitle(FontWeight.SemiBold).copy(fontSize = 20.sp),
    titleMedium = Default.titleMedium.copy(letterSpacing = 0.sp),
    bodyLarge = Default.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = Default.bodyMedium.copy(letterSpacing = 0.sp),
    labelLarge = Default.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    labelMedium = Default.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    labelSmall = Default.labelSmall.copy(fontSize = 12.sp),
)

private fun TextStyle.asTitle(weight: FontWeight = FontWeight.Bold) =
    copy(fontFamily = SpaceGrotesk, fontWeight = weight)

private fun spaceGrotesk(weight: FontWeight) = Font(
    resId = R.font.space_grotesk,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)
