package com.emd.crossworddaily.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emd.crossworddaily.core.ui.R

/*
 * Two bundled variable fonts (SIL Open Font License, see docs/licenses):
 * - Fraunces: a warm editorial serif for headings, numbers and the brand voice.
 * - Manrope: a clean geometric sans for everything you read or tap, and grid letters.
 * Variable fonts hold every weight in one file; we pick weights with variation settings.
 */

private fun fraunces(weight: FontWeight) = Font(
    R.font.fraunces,
    weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", 72f), // display optical size: tighter, more elegant
        FontVariation.Setting("SOFT", 50f), // slightly softened terminals: friendlier
    ),
)

private fun manrope(weight: FontWeight) = Font(
    R.font.manrope,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val DisplayFont = FontFamily(
    fraunces(FontWeight.Normal),
    fraunces(FontWeight.Medium),
    fraunces(FontWeight.SemiBold),
    fraunces(FontWeight.Bold),
)

val BodyFont = FontFamily(
    manrope(FontWeight.Normal),
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold),
)

private fun display(size: Int, line: Int, spacing: Double = -0.02) = TextStyle(
    fontFamily = DisplayFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.em,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Medium, spacing: Double = 0.0) = TextStyle(
    fontFamily = BodyFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.em,
)

internal val AppTypography = Typography(
    displayLarge = display(56, 60, -0.03),
    displayMedium = display(44, 50, -0.03),
    displaySmall = display(36, 42),
    headlineLarge = display(32, 38),
    headlineMedium = display(28, 34),
    headlineSmall = display(24, 30),
    titleLarge = body(20, 26, FontWeight.Bold, -0.01),
    titleMedium = body(16, 22, FontWeight.Bold),
    titleSmall = body(14, 20, FontWeight.Bold),
    bodyLarge = body(16, 24),
    bodyMedium = body(14, 20),
    bodySmall = body(12, 17),
    labelLarge = body(14, 20, FontWeight.Bold, 0.01),
    labelMedium = body(12, 16, FontWeight.Bold, 0.03),
    labelSmall = body(11, 14, FontWeight.Bold, 0.06),
)
