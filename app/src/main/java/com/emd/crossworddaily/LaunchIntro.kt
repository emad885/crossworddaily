package com.emd.crossworddaily

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay

/** Where the system splash drew its logo, in window pixels (the logo's square canvas). */
data class SplashIcon(val centerX: Float, val centerY: Float, val size: Float)

/**
 * Plays straight after the system splash on a fresh launch. Android limits the splash logo to
 * a small circle, so this draws the same logo in the same place, then zooms it up to most of
 * the screen width, holds a moment and fades into the app. Tap anywhere to skip.
 *
 * The logo is re-drawn at each size (not a scaled bitmap), so it stays sharp while it grows.
 */
@Composable
fun LaunchIntro(from: SplashIcon, onShown: () -> Unit, onFinished: () -> Unit) {
    val shown by rememberUpdatedState(onShown)
    val finish by rememberUpdatedState(onFinished)
    val growth = remember { Animatable(0f) }
    val alpha = remember { Animatable(1f) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value }
            .background(colorResource(R.color.splash_background))
            .pointerInput(Unit) { detectTapGestures { finish() } },
    ) {
        // The grid is 9 tiles of 18.5 units on the logo's 288-unit canvas
        // (tools/branding/Logo.java). Grow until it spans this share of the screen.
        val targetSize = constraints.maxWidth * TARGET_GRID_WIDTH / GRID_FRACTION
        val startSize = from.size
        LaunchedEffect(Unit) {
            withFrameNanos { } // drawn at least once, so the splash above can go
            shown()
            delay(HANDOFF_MILLIS.toLong()) // the system splash fades out over us first
            growth.animateTo(1f, tween(GROW_MILLIS, easing = FastOutSlowInEasing))
            delay(HOLD_MILLIS.toLong())
            alpha.animateTo(0f, tween(FADE_MILLIS))
            finish()
        }

        val logo = painterResource(R.drawable.splash_logo)
        Canvas(Modifier.fillMaxSize()) {
            val size = startSize + (maxOf(targetSize, startSize) - startSize) * growth.value
            // Drawn as a vector at the current size every frame, centred where the splash had it.
            translate(left = from.centerX - size / 2, top = from.centerY - size / 2) {
                with(logo) { draw(Size(size, size)) }
            }
        }
    }
}

private const val GRID_FRACTION = 9 * 18.5f / 288f
private const val TARGET_GRID_WIDTH = 0.84f
private const val HANDOFF_MILLIS = 120
private const val GROW_MILLIS = 420
private const val HOLD_MILLIS = 320
private const val FADE_MILLIS = 260
