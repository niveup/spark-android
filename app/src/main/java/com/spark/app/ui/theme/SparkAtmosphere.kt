package com.spark.app.ui.theme

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spark.app.R
import com.spark.app.data.CardType
import kotlinx.coroutines.launch

private val PaletteAmber = Color(0xFFFFB454)
private val PaletteOnPage = Color(0xFFECE6E0)
private val PaletteForest = Color(0xFF214A36)
private val PaletteTeal = Color(0xFFA6D8C4)
private val PaletteSand = Color(0xFFDCC7AE)
private val PaletteOutlineFaint = Color(0xFF49433D)

/**
 * Process-cached 128x128 monochrome paper-grain brush so cards get tactile warmth
 * in the draw phase without per-frame allocations.
 */
private val PaperGrainBrush: ShaderBrush by lazy {
    val size = 128
    val pixels = IntArray(size * size)
    var state = 0x9E3779B9.toInt()
    for (i in pixels.indices) {
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        val lum = (state ushr 24) and 0xFF
        pixels[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
    }
    val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    val shader = ImageShader(
        image = bitmap.asImageBitmap(),
        tileModeX = TileMode.Repeated,
        tileModeY = TileMode.Repeated
    )
    ShaderBrush(shader)
}

/** Atmospheric color recipe for a single editorial card surface. */
data class CardAtmosphere(
    val base: Color,
    val glow: Color,
    val border: Color,
    val pillBg: Color,
    val pillText: Color,
    val accent: Color
)

/** Distinct low-saturation dark editorial atmospheres per [CardType]. */
fun CardType.atmosphere(): CardAtmosphere = when (this) {
    CardType.BOOK_IDEA -> CardAtmosphere(
        base = Color(0xFF1A1613),
        glow = PaletteAmber.copy(alpha = 0.13f),
        border = PaletteOutlineFaint.copy(alpha = 0.85f),
        pillBg = PaletteAmber.copy(alpha = 0.14f),
        pillText = PaletteAmber,
        accent = PaletteAmber
    )

    CardType.SUMMARY -> CardAtmosphere(
        base = Color(0xFF151819),
        glow = PaletteSand.copy(alpha = 0.10f),
        border = Color(0xFF3E4244),
        pillBg = PaletteSand.copy(alpha = 0.13f),
        pillText = PaletteSand,
        accent = PaletteSand
    )

    CardType.QUOTE -> CardAtmosphere(
        base = Color(0xFF191518),
        glow = PaletteSand.copy(alpha = 0.12f),
        border = Color(0xFF473E44),
        pillBg = PaletteOnPage.copy(alpha = 0.10f),
        pillText = PaletteSand,
        accent = PaletteSand
    )

    CardType.CONCEPT -> CardAtmosphere(
        base = Color(0xFF131A17),
        glow = PaletteForest.copy(alpha = 0.42f),
        border = PaletteForest.copy(alpha = 0.85f),
        pillBg = PaletteTeal.copy(alpha = 0.14f),
        pillText = PaletteTeal,
        accent = PaletteTeal
    )

    CardType.CHALLENGE -> CardAtmosphere(
        base = Color(0xFF1C1512),
        glow = Color(0xFFE07A3C).copy(alpha = 0.15f),
        border = Color(0xFF543C2E),
        pillBg = PaletteAmber.copy(alpha = 0.16f),
        pillText = PaletteAmber,
        accent = PaletteAmber
    )

    CardType.QUIZ -> CardAtmosphere(
        base = Color(0xFF15161D),
        glow = PaletteTeal.copy(alpha = 0.11f),
        border = Color(0xFF393E4F),
        pillBg = PaletteTeal.copy(alpha = 0.14f),
        pillText = PaletteTeal,
        accent = PaletteTeal
    )

    CardType.AUDIO -> CardAtmosphere(
        base = Color(0xFF131818),
        glow = PaletteForest.copy(alpha = 0.36f),
        border = Color(0xFF314A43),
        pillBg = PaletteAmber.copy(alpha = 0.14f),
        pillText = PaletteAmber,
        accent = PaletteAmber
    )
}

/**
 * Draws the dark editorial card atmosphere: base fill, top-right radial spotlight,
 * subtle top-edge highlight sheen, optional concentric orbital halos, and process-cached
 * paper grain in the draw phase with zero per-frame allocations.
 */
fun Modifier.editorialAtmosphere(
    atmosphere: CardAtmosphere,
    cornerRadius: Dp = 24.dp,
    showHalos: Boolean = true,
    showGrain: Boolean = true
): Modifier = drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val borderStroke = Stroke(width = 1.dp.toPx())
    val haloStroke = Stroke(width = 1.dp.toPx())
    val sheenHeight = 1.5.dp.toPx()

    val spotlightCenter = Offset(size.width * 0.88f, size.height * 0.12f)
    val spotlightRadius = (maxOf(size.width, size.height) * 0.78f).coerceAtLeast(1f)
    val spotlightBrush = Brush.radialGradient(
        colors = listOf(atmosphere.glow, Color.Transparent),
        center = spotlightCenter,
        radius = spotlightRadius
    )
    val topSheenBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            PaletteOnPage.copy(alpha = 0.11f),
            Color.Transparent
        )
    )
    val clipPath = Path().apply {
        addRoundRect(RoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx))
    }
    val haloR1 = size.minDimension * 0.19f
    val haloR2 = size.minDimension * 0.32f
    val haloR3 = size.minDimension * 0.45f
    val haloColor1 = atmosphere.accent.copy(alpha = 0.085f)
    val haloColor2 = atmosphere.accent.copy(alpha = 0.055f)
    val haloColor3 = PaletteOnPage.copy(alpha = 0.03f)
    val sheenWidth = (size.width - radiusPx).coerceAtLeast(0f)

    onDrawBehind {
        clipPath(clipPath) {
            drawRect(color = atmosphere.base)
            drawRect(brush = spotlightBrush)

            if (showHalos && size.minDimension > 0f) {
                drawCircle(
                    color = haloColor1,
                    radius = haloR1,
                    center = spotlightCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = haloColor2,
                    radius = haloR2,
                    center = spotlightCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = haloColor3,
                    radius = haloR3,
                    center = spotlightCenter,
                    style = haloStroke
                )
            }

            if (showGrain) {
                drawRect(brush = PaperGrainBrush, alpha = 0.025f)
            }

            if (sheenWidth > 0f) {
                drawRect(
                    brush = topSheenBrush,
                    topLeft = Offset(radiusPx * 0.5f, 0f),
                    size = Size(sheenWidth, sheenHeight)
                )
            }
        }

        drawRoundRect(
            color = atmosphere.border,
            cornerRadius = corner,
            style = borderStroke
        )
    }
}

/** Hairline editorial rule bisected by a delicate 4-point Spark star. */
@Composable
fun OrnamentalDivider(
    modifier: Modifier = Modifier,
    starColor: Color = PaletteAmber.copy(alpha = 0.65f)
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .drawWithCache {
                val midY = size.height * 0.5f
                val midX = size.width * 0.5f
                val starRadius = (size.height * 0.36f).coerceAtMost(5.dp.toPx())
                val gap = starRadius + 8.dp.toPx()
                val lineColor = PaletteOutlineFaint.copy(alpha = 0.7f)
                val strokePx = 1.dp.toPx()
                val inner = starRadius * 0.32f
                val starPath = Path().apply {
                    moveTo(midX, midY - starRadius)
                    lineTo(midX + inner, midY - inner)
                    lineTo(midX + starRadius, midY)
                    lineTo(midX + inner, midY + inner)
                    lineTo(midX, midY + starRadius)
                    lineTo(midX - inner, midY + inner)
                    lineTo(midX - starRadius, midY)
                    lineTo(midX - inner, midY - inner)
                    close()
                }
                val hasLines = midX - gap > 0f
                onDrawBehind {
                    if (hasLines) {
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, midY),
                            end = Offset(midX - gap, midY),
                            strokeWidth = strokePx
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(midX + gap, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = strokePx
                        )
                    }
                    drawPath(path = starPath, color = starColor)
                }
            }
    )
}

/** Three-bar audio equalizer that animates smoothly while playing and settles flat when paused. */
@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    color: Color = PaletteAmber,
    modifier: Modifier = Modifier
) {
    val bar1 = remember { Animatable(0.24f) }
    val bar2 = remember { Animatable(0.24f) }
    val bar3 = remember { Animatable(0.24f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            launch {
                bar1.animateTo(
                    targetValue = 0.92f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
            launch {
                bar2.animateTo(
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 320, delayMillis = 90, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
            launch {
                bar3.animateTo(
                    targetValue = 0.85f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 480, delayMillis = 160, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
        } else {
            launch { bar1.animateTo(0.24f, animationSpec = tween(durationMillis = 180)) }
            launch { bar2.animateTo(0.24f, animationSpec = tween(durationMillis = 180)) }
            launch { bar3.animateTo(0.24f, animationSpec = tween(durationMillis = 180)) }
        }
    }

    Canvas(modifier = modifier.defaultMinSize(minWidth = 18.dp, minHeight = 14.dp)) {
        val barWidth = (size.width * 0.22f).coerceAtLeast(2f)
        val gap = (size.width - barWidth * 3f) / 2f
        val radius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
        val fullHeight = size.height

        val x0 = 0f
        val x1 = barWidth + gap
        val x2 = (barWidth + gap) * 2f

        scale(scaleX = 1f, scaleY = bar1.value, pivot = Offset(x0 + barWidth * 0.5f, fullHeight)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(x0, 0f),
                size = Size(barWidth, fullHeight),
                cornerRadius = radius
            )
        }
        scale(scaleX = 1f, scaleY = bar2.value, pivot = Offset(x1 + barWidth * 0.5f, fullHeight)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(x1, 0f),
                size = Size(barWidth, fullHeight),
                cornerRadius = radius
            )
        }
        scale(scaleX = 1f, scaleY = bar3.value, pivot = Offset(x2 + barWidth * 0.5f, fullHeight)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(x2, 0f),
                size = Size(barWidth, fullHeight),
                cornerRadius = radius
            )
        }
    }
}

/** Maps a card topic string to its bespoke vector icon, falling back to [R.drawable.ic_topic_learning]. */
@DrawableRes
fun topicIconRes(topic: String): Int = when (topic.trim().lowercase()) {
    "habit", "habits", "routine", "routines" -> R.drawable.ic_topic_habits
    "mindset", "psychology", "thinking", "perspective" -> R.drawable.ic_topic_mindset
    "focus", "attention", "deep work", "concentration" -> R.drawable.ic_topic_focus
    "money", "finance", "wealth", "investing", "economics" -> R.drawable.ic_topic_money
    "learning", "study", "reading", "knowledge", "general" -> R.drawable.ic_topic_learning
    "communication", "speaking", "writing", "relationships", "social" -> R.drawable.ic_topic_communication
    "discipline", "willpower", "stoicism", "resilience", "grit" -> R.drawable.ic_topic_discipline
    else -> R.drawable.ic_topic_learning
}

/** Maps a [CardType] to its bespoke vector icon. */
@DrawableRes
fun cardTypeIconRes(type: CardType): Int = when (type) {
    CardType.BOOK_IDEA -> R.drawable.ic_type_book_idea
    CardType.SUMMARY -> R.drawable.ic_type_summary
    CardType.QUOTE -> R.drawable.ic_type_quote
    CardType.CONCEPT -> R.drawable.ic_type_concept
    CardType.CHALLENGE -> R.drawable.ic_type_challenge
    CardType.QUIZ -> R.drawable.ic_type_quiz
    CardType.AUDIO -> R.drawable.ic_type_audio
}

/** Maps hour of day (0..23) to morning, afternoon, or evening vector icon. */
@DrawableRes
fun timeOfDayIconRes(hour: Int): Int {
    val normalized = ((hour % 24) + 24) % 24
    return when (normalized) {
        in 5..11 -> R.drawable.ic_tod_morning
        in 12..17 -> R.drawable.ic_tod_afternoon
        else -> R.drawable.ic_tod_evening
    }
}
