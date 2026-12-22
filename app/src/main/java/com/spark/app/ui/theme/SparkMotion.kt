package com.spark.app.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/** Shared motion physics and timing tokens for SPARK. */
object SparkMotion {
    val spatialEnter = spring<Float>(dampingRatio = 0.86f, stiffness = 420f)
    val spatialExit = spring<Float>(dampingRatio = 0.94f, stiffness = 580f)
    val snappySpring = spring<Float>(dampingRatio = 0.78f, stiffness = 500f)
    val bouncyMicro = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    )
    const val FadeInMs = 200
    const val FadeOutMs = 150
}

/**
 * Tactile press interaction rendered purely in the draw phase via [graphicsLayer] scale and
 * an optional surface sheen. Uses plain `clickable(interactionSource, indication = null)` with
 * explicit semantics so it never triggers the Material3 `ChildSemanticsNode` ripple crash.
 */
fun Modifier.sparkPress(
    onClick: () -> Unit,
    enabled: Boolean = true,
    squishScale: Float = 0.96f,
    shape: Shape = RoundedCornerShape(14.dp),
    glowAlpha: Float = 0.06f,
    role: Role? = null,
    onClickLabel: String? = null,
    contentDescription: String? = null,
    stateDescription: String? = null,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) squishScale else 1f,
        animationSpec = SparkMotion.snappySpring,
        label = "sparkPressScale",
    )
    val sheenAlphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled) glowAlpha else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 80 else SparkMotion.FadeOutMs),
        label = "sparkPressSheen",
    )
    val outlineCache = remember(shape) { CachedOutline(shape) }

    val semanticsModifier = if (contentDescription != null || stateDescription != null) {
        Modifier.semantics(mergeDescendants = true) {
            if (contentDescription != null) this.contentDescription = contentDescription
            if (stateDescription != null) this.stateDescription = stateDescription
        }
    } else {
        Modifier
    }

    this
        .graphicsLayer {
            val scale = scaleState.value
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            val sheenAlpha = sheenAlphaState.value
            if (sheenAlpha > 0.001f) {
                drawOutline(
                    outline = outlineCache.get(size, layoutDirection, this),
                    color = Color.White.copy(alpha = sheenAlpha),
                )
            }
        }
        .then(semanticsModifier)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
}

private class CachedOutline(private val shape: Shape) {
    private var lastSize: Size = Size.Unspecified
    private var lastDirection: LayoutDirection? = null
    private var cached: Outline? = null

    fun get(size: Size, direction: LayoutDirection, density: androidx.compose.ui.unit.Density): Outline {
        val current = cached
        if (current != null && lastSize == size && lastDirection == direction) {
            return current
        }
        return shape.createOutline(size, direction, density).also {
            lastSize = size
            lastDirection = direction
            cached = it
        }
    }
}

/** Smoothly morphs a play triangle into two vertical pause bars (and back). */
@Composable
fun MorphingPlayPauseGlyph(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = SparkMotion.snappySpring,
        label = "playPauseMorph",
    )
    val leftPath = remember { Path() }
    val rightPath = remember { Path() }

    Canvas(modifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)) {
        val w = size.width
        val h = size.height
        val t = progress.coerceIn(0f, 1f)

        // Left half: play-triangle left trapezoid -> pause left bar
        val lTopLeftX = lerp(0.24f, 0.22f, t) * w
        val lTopLeftY = lerp(0.16f, 0.18f, t) * h
        val lTopRightX = lerp(0.545f, 0.40f, t) * w
        val lTopRightY = lerp(0.333f, 0.18f, t) * h
        val lBotRightX = lerp(0.545f, 0.40f, t) * w
        val lBotRightY = lerp(0.667f, 0.82f, t) * h
        val lBotLeftX = lerp(0.24f, 0.22f, t) * w
        val lBotLeftY = lerp(0.84f, 0.82f, t) * h

        leftPath.rewind()
        leftPath.moveTo(lTopLeftX, lTopLeftY)
        leftPath.lineTo(lTopRightX, lTopRightY)
        leftPath.lineTo(lBotRightX, lBotRightY)
        leftPath.lineTo(lBotLeftX, lBotLeftY)
        leftPath.close()
        drawPath(leftPath, color = color)

        // Right half: play-triangle tip -> pause right bar
        val rTopLeftX = lerp(0.54f, 0.60f, t) * w
        val rTopLeftY = lerp(0.33f, 0.18f, t) * h
        val rTopRightX = lerp(0.84f, 0.78f, t) * w
        val rTopRightY = lerp(0.50f, 0.18f, t) * h
        val rBotRightX = lerp(0.84f, 0.78f, t) * w
        val rBotRightY = lerp(0.50f, 0.82f, t) * h
        val rBotLeftX = lerp(0.54f, 0.60f, t) * w
        val rBotLeftY = lerp(0.67f, 0.82f, t) * h

        rightPath.rewind()
        rightPath.moveTo(rTopLeftX, rTopLeftY)
        rightPath.lineTo(rTopRightX, rTopRightY)
        rightPath.lineTo(rBotRightX, rBotRightY)
        rightPath.lineTo(rBotLeftX, rBotLeftY)
        rightPath.close()
        drawPath(rightPath, color = color)
    }
}

/** Stroke-drawn checkmark animated with [PathMeasure]. */
@Composable
fun AnimatedCheckGlyph(
    visible: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) SparkMotion.spatialEnter else SparkMotion.spatialExit,
        label = "checkGlyphProgress",
    )
    val fullPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Canvas(modifier = modifier.defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)) {
        val t = progress.coerceIn(0f, 1f)
        if (t <= 0.01f) return@Canvas

        val w = size.width
        val h = size.height
        fullPath.rewind()
        fullPath.moveTo(0.20f * w, 0.53f * h)
        fullPath.lineTo(0.42f * w, 0.74f * h)
        fullPath.lineTo(0.80f * w, 0.28f * h)

        pathMeasure.setPath(fullPath, forceClosed = false)
        segmentPath.rewind()
        pathMeasure.getSegment(
            startDistance = 0f,
            stopDistance = pathMeasure.length * t,
            destination = segmentPath,
            startWithMoveTo = true,
        )

        val strokeWidth = (size.minDimension * 0.11f).coerceAtLeast(1.8.dp.toPx())
        drawPath(
            path = segmentPath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/**
 * In-window modal overlay with a scrim, spatial enter/exit (~75% exit duration), and back-press
 * handling so exit animations never clip against a closing system dialog window.
 */
@Composable
fun SparkModalDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.zIndex(100f),
        enter = fadeIn(animationSpec = tween(durationMillis = SparkMotion.FadeInMs)),
        exit = fadeOut(animationSpec = tween(durationMillis = SparkMotion.FadeOutMs)),
    ) {
        BackHandler(enabled = visible, onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .imePadding()
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = tween(durationMillis = SparkMotion.FadeInMs)) +
                            scaleIn(
                                initialScale = 0.92f,
                                animationSpec = SparkMotion.spatialEnter,
                            ),
                        exit = fadeOut(animationSpec = tween(durationMillis = SparkMotion.FadeOutMs)) +
                            scaleOut(
                                targetScale = 0.94f,
                                animationSpec = tween(durationMillis = SparkMotion.FadeOutMs),
                            ),
                    )
                    .pointerInput(Unit) {
                        detectTapGestures { /* Consume taps inside the modal card. */ }
                    },
            ) {
                content()
            }
        }
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
