package com.emd.crossworddaily.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private class Piece(
    val x: Float, // start, as a fraction of the width
    val drift: Float, // sideways travel, fraction of width
    val speed: Float, // how far it falls, in heights
    val delay: Float, // fraction of the animation before it appears
    val spin: Float, // full turns
    val wobble: Float,
    val width: Float, // dp
    val height: Float,
    val color: Color,
)

/**
 * A one-shot burst of paper confetti falling from the top, for solving a puzzle.
 * Draws on a single Canvas (cheap), plays once and then draws nothing.
 */
@Composable
fun Confetti(colors: List<Color>, modifier: Modifier = Modifier, pieces: Int = 110, durationMillis: Int = 3200) {
    val confetti = remember {
        val random = Random(42)
        List(pieces) {
            Piece(
                x = random.nextFloat(),
                drift = (random.nextFloat() - 0.5f) * 0.4f,
                speed = 0.9f + random.nextFloat() * 0.6f,
                delay = random.nextFloat() * 0.35f,
                spin = 1f + random.nextFloat() * 3f,
                wobble = random.nextFloat() * 6.28f,
                width = 6f + random.nextFloat() * 6f,
                height = 10f + random.nextFloat() * 8f,
                color = colors[random.nextInt(colors.size)],
            )
        }
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(durationMillis, easing = LinearEasing)) }

    Canvas(modifier) {
        val t = time.value
        if (t >= 1f) return@Canvas
        for (piece in confetti) {
            val local = ((t - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (local <= 0f) continue
            // Eased fall (quick start, gentle float) with a sideways flutter.
            val fall = 1f - (1f - local) * (1f - local)
            val y = -40f + fall * piece.speed * size.height
            val x = (piece.x + piece.drift * local) * size.width + sin(piece.wobble + local * 12f) * 18f
            val alpha = if (local > 0.8f) (1f - local) / 0.2f else 1f
            val w = piece.width * density
            val h = piece.height * density * (0.4f + 0.6f * kotlin.math.abs(sin(piece.wobble + local * 9f)))
            rotate(piece.spin * 360f * local, pivot = Offset(x, y)) {
                drawRect(piece.color.copy(alpha = alpha), topLeft = Offset(x - w / 2, y - h / 2), size = Size(w, h))
            }
        }
    }
}
