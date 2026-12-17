package com.emd.crossworddaily.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * "Ink on paper": warm cream backgrounds, near-black ink type, ivory cards, and a single
 * gold accent (cursor, streaks, highlights). Primary is the ink colour itself, so main
 * buttons are dark pills with cream text, a quiet, premium look.
 * Text colours meet WCAG AA contrast on their backgrounds.
 */

private val Ink = Color(0xFF1E1B16)
private val Cream = Color(0xFFF6F0E4)
private val Ivory = Color(0xFFFFFDF8)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color(0xFFFBF6EC),
    primaryContainer = Color(0xFFEFE4CF),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF8F620F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF7E3B5),
    onSecondaryContainer = Color(0xFF3A2800),
    tertiary = Color(0xFF4A7350),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE8D5),
    onTertiaryContainer = Color(0xFF15301A),
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECE3D3),
    onSurfaceVariant = Color(0xFF6B6357),
    surfaceContainerLowest = Ivory,
    surfaceContainerLow = Color(0xFFFBF7EF),
    surfaceContainer = Color(0xFFF3ECDF),
    surfaceContainerHigh = Color(0xFFEDE5D6),
    surfaceContainerHighest = Color(0xFFE6DDCC),
    inverseSurface = Ink,
    inverseOnSurface = Color(0xFFF3EBDD),
    outline = Color(0xFFA39A8B),
    outlineVariant = Color(0xFFE2D8C6),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF3EBDD),
    onPrimary = Ink,
    primaryContainer = Color(0xFF3A332A),
    onPrimaryContainer = Color(0xFFF3EBDD),
    secondary = Color(0xFFE7B65A),
    onSecondary = Color(0xFF3A2800),
    secondaryContainer = Color(0xFF5A4316),
    onSecondaryContainer = Color(0xFFF8DFA8),
    tertiary = Color(0xFFA8CBA9),
    onTertiary = Color(0xFF15301A),
    tertiaryContainer = Color(0xFF2F4A33),
    onTertiaryContainer = Color(0xFFDCE8D5),
    background = Color(0xFF14120F),
    onBackground = Color(0xFFEFE8DB),
    surface = Color(0xFF14120F),
    onSurface = Color(0xFFEFE8DB),
    surfaceVariant = Color(0xFF2C2721),
    onSurfaceVariant = Color(0xFFB5AB9B),
    surfaceContainerLowest = Color(0xFF0F0D0B),
    surfaceContainerLow = Color(0xFF1A1713),
    surfaceContainer = Color(0xFF1F1B17),
    surfaceContainerHigh = Color(0xFF27221D),
    surfaceContainerHighest = Color(0xFF302A23),
    inverseSurface = Color(0xFFF3EBDD),
    inverseOnSurface = Ink,
    outline = Color(0xFF81786B),
    outlineVariant = Color(0xFF3A342C),
    error = Color(0xFFF2B8B5),
)

/** Brand colours beyond Material's roles. Read through [CrosswordTheme.colors]. */
@Immutable
data class AppColors(
    /** True for the dark palette; for the few tints that need different strengths. */
    val isDark: Boolean,
    /** Raised cards: a touch lighter than the background. */
    val card: Color,
    /** Hairline borders on cards and dividers. */
    val hairline: Color,
    /** Tint of card shadows: warm rather than grey. */
    val shadow: Color,
    /** The gold accent: streaks, highlights, the grid cursor. */
    val accent: Color,
    val accentSoft: Color,
    /** Bold "hero" surfaces (streak card, Premium card, clue bar): ink in light, cream-on-dark in dark. */
    val hero: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val easy: Color,
    val medium: Color,
    val hard: Color,
    val success: Color,
)

private val LightAppColors = AppColors(
    isDark = false,
    card = Ivory,
    hairline = Color(0xFFEADFCB),
    shadow = Color(0xFF6B4E1F),
    accent = Color(0xFFE2A93B),
    accentSoft = Color(0xFFF8E7C2),
    hero = Ink,
    onHero = Color(0xFFFBF6EC),
    onHeroMuted = Color(0xFFBDB3A3),
    easy = Color(0xFF5E8B62),
    medium = Color(0xFFC98327),
    hard = Color(0xFFBF5138),
    success = Color(0xFF4A7350),
)

private val DarkAppColors = AppColors(
    isDark = true,
    card = Color(0xFF1F1B17),
    hairline = Color(0xFF2E2822),
    shadow = Color.Black,
    accent = Color(0xFFE7B65A),
    accentSoft = Color(0xFF4A3A1A),
    hero = Color(0xFF2A241D),
    onHero = Color(0xFFF3EBDD),
    onHeroMuted = Color(0xFFA89D8B),
    easy = Color(0xFF8FBF92),
    medium = Color(0xFFE9A955),
    hard = Color(0xFFE5826B),
    success = Color(0xFF8FBF92),
)

/**
 * Colours for the crossword grid. They are separate from the Material colour scheme
 * because the grid needs a few very specific, high-contrast roles.
 */
@Immutable
data class GridColors(
    val block: Color,
    val cell: Color,
    /** Squares of the answer being solved. */
    val wordHighlight: Color,
    /** The square the next letter goes into. */
    val cursor: Color,
    val letter: Color,
    val number: Color,
    val gridLine: Color,
    /** Letters (and the slash) on squares a check found wrong. */
    val wrong: Color,
    /** Corner marker on squares filled by a reveal hint. */
    val revealed: Color,
)

private val LightGridColors = GridColors(
    block = Ink,
    cell = Ivory,
    wordHighlight = Color(0xFFF7E6BE),
    cursor = Color(0xFFEAB44A),
    letter = Ink,
    number = Color(0xFF7A7060),
    gridLine = Color(0xFFD8CCB6),
    wrong = Color(0xFFBF5138),
    revealed = Color(0xFF4A7350),
)

private val DarkGridColors = GridColors(
    block = Color(0xFF0A0907),
    cell = Color(0xFF332D26),
    wordHighlight = Color(0xFF5A4620),
    cursor = Color(0xFFC8962F),
    letter = Color(0xFFF6EFE2),
    number = Color(0xFFB5AB9B),
    gridLine = Color(0xFF4A4238),
    wrong = Color(0xFFF08A72),
    revealed = Color(0xFF8FBF92),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val LocalGridColors = staticCompositionLocalOf { LightGridColors }
private val LocalAppColors = staticCompositionLocalOf { LightAppColors }

/** Access to app-specific theme values, alongside MaterialTheme. */
object CrosswordTheme {
    val gridColors: GridColors
        @Composable @ReadOnlyComposable
        get() = LocalGridColors.current

    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current
}

/**
 * App-wide theme. [darkTheme] defaults to the system setting; the app passes the
 * player's choice from Settings. The brand palette is always used (no wallpaper colours),
 * so the game keeps its look on every phone.
 */
@Composable
fun CrosswordDailyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalGridColors provides if (darkTheme) DarkGridColors else LightGridColors,
        LocalAppColors provides if (darkTheme) DarkAppColors else LightAppColors,
    ) {
        val colorScheme = if (darkTheme) DarkColors else LightColors
        MaterialTheme(colorScheme = colorScheme, typography = AppTypography, shapes = AppShapes) {
            // Text outside a Surface would otherwise default to black, unreadable in dark mode.
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground, content = content)
        }
    }
}
