package com.emd.crossworddaily.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Placeholder brand colours: an ink-blue primary with a warm accent. Final palette on Day 13.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1F4E8C),
    secondary = Color(0xFFC8781E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    secondary = Color(0xFFF2B872),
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
    block = Color(0xFF1B1B1F),
    cell = Color(0xFFFFFFFF),
    wordHighlight = Color(0xFFCFE2FF),
    cursor = Color(0xFFFFD54F),
    letter = Color(0xFF1B1B1F),
    number = Color(0xFF44474F),
    gridLine = Color(0xFF74777F),
    wrong = Color(0xFFC62828),
    revealed = Color(0xFF1F4E8C),
)

private val DarkGridColors = GridColors(
    block = Color(0xFF000000),
    cell = Color(0xFF2B2D31),
    wordHighlight = Color(0xFF34507A),
    cursor = Color(0xFF8A6D00),
    letter = Color(0xFFE3E2E6),
    number = Color(0xFFC4C6D0),
    gridLine = Color(0xFF8E9099),
    wrong = Color(0xFFFF8A80),
    revealed = Color(0xFFA8C7FA),
)

private val LocalGridColors = staticCompositionLocalOf { LightGridColors }

/** Access to app-specific theme values, alongside MaterialTheme. */
object CrosswordTheme {
    val gridColors: GridColors
        @Composable @ReadOnlyComposable
        get() = LocalGridColors.current
}

/**
 * App-wide theme. [darkTheme] defaults to the system setting; the app passes the
 * player's choice from Settings.
 * [dynamicColor] uses the wallpaper-based palette on Android 12+; it is off by default
 * so the game keeps a consistent brand look.
 */
@Composable
fun CrosswordDailyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    CompositionLocalProvider(LocalGridColors provides if (darkTheme) DarkGridColors else LightGridColors) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
