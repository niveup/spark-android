package com.spark.app.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ArtAmber = Color(0xFFFFB454)
private val ArtOnPage = Color(0xFFECE6E0)
private val ArtForest = Color(0xFF214A36)
private val ArtTeal = Color(0xFFA6D8C4)
private val ArtSand = Color(0xFFDCC7AE)
private val ArtOutlineFaint = Color(0xFF49433D)

/** Display size tier controlling detail density for [ProceduralBookCover]. */
enum class CoverTier {
    MICRO,
    SMALL,
    FULL
}

private data class ClothPalette(
    val cloth: Color,
    val clothDeep: Color,
    val foil: Color,
    val accent: Color
)

private enum class CoverMotif {
    HORIZON_SUN,
    CONCENTRIC_RINGS,
    BAUHAUS_ARCH,
    DIAGONAL_SPLIT,
    CONSTELLATION_GRID,
    DEBOSSED_MONOGRAM
}

private val ClothPalettes = listOf(
    ClothPalette(
        cloth = Color(0xFF3A1E1D),
        clothDeep = Color(0xFF241111),
        foil = ArtOnPage,
        accent = ArtAmber
    ),
    ClothPalette(
        cloth = Color(0xFF193528),
        clothDeep = Color(0xFF0F2219),
        foil = ArtTeal,
        accent = ArtSand
    ),
    ClothPalette(
        cloth = Color(0xFF1B2334),
        clothDeep = Color(0xFF101623),
        foil = ArtSand,
        accent = ArtAmber
    ),
    ClothPalette(
        cloth = Color(0xFF2F231A),
        clothDeep = Color(0xFF1E1610),
        foil = ArtAmber,
        accent = ArtOnPage
    ),
    ClothPalette(
        cloth = Color(0xFF2A1E2D),
        clothDeep = Color(0xFF19111B),
        foil = ArtSand,
        accent = ArtTeal
    ),
    ClothPalette(
        cloth = Color(0xFF292B1C),
        clothDeep = Color(0xFF191B11),
        foil = ArtAmber,
        accent = ArtOnPage
    )
)

private fun fnv1aHash(input: String): UInt {
    var hash = 0x811C9DC5u
    for (ch in input) {
        hash = hash xor ch.code.toUInt()
        hash *= 0x01000193u
    }
    return hash
}

/**
 * Deterministic cloth-bound book cover generator combining 6 cloth palettes with 6
 * geometric jacket motifs, a tactile left spine crease, and a 115-degree specular sheen.
 */
@Composable
fun ProceduralBookCover(
    title: String,
    author: String,
    seedKey: String,
    tier: CoverTier,
    modifier: Modifier = Modifier,
    isPressed: Boolean = false
) {
    val effectiveSeed = seedKey.ifBlank { "$title|$author" }
    val hash = remember(effectiveSeed) { fnv1aHash(effectiveSeed) }
    val palette = ClothPalettes[(hash % ClothPalettes.size.toUInt()).toInt()]
    val motif = CoverMotif.entries[((hash shr 8) % CoverMotif.entries.size.toUInt()).toInt()]

    val sheenAlphaState = animateFloatAsState(
        targetValue = if (isPressed) 0.17f else 0.09f,
        animationSpec = tween(durationMillis = 160),
        label = "coverSheen"
    )
    val currentSheenAlpha = rememberUpdatedState(sheenAlphaState.value)

    val cornerRadius = when (tier) {
        CoverTier.MICRO -> 6.dp
        CoverTier.SMALL -> 10.dp
        CoverTier.FULL -> 14.dp
    }
    val defaultSizeModifier = when (tier) {
        CoverTier.MICRO -> Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 48.dp)
        CoverTier.SMALL -> Modifier.defaultMinSize(minWidth = 64.dp, minHeight = 90.dp)
        CoverTier.FULL -> Modifier.defaultMinSize(minWidth = 148.dp, minHeight = 210.dp)
    }

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val accessibilityLabel = if (author.isNotBlank()) "$title by $author" else title

    Box(
        modifier = modifier
            .then(defaultSizeModifier)
            .semantics { contentDescription = accessibilityLabel }
            .clip(shape)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val corner = CornerRadius(radiusPx, radiusPx)
                val w = size.width
                val h = size.height
                val spineRatio = if (tier == CoverTier.MICRO) 0.12f else 0.085f
                val spineX = w * spineRatio
                val contentLeft = spineX + w * 0.06f
                val contentRight = w * 0.90f
                val contentWidth = (contentRight - contentLeft).coerceAtLeast(1f)
                val motifCenterY = when (tier) {
                    CoverTier.FULL -> h * 0.36f
                    else -> h * 0.48f
                }
                val motifCenterX = contentLeft + contentWidth * 0.5f
                val motifRadius = minOf(contentWidth, h * 0.45f) * 0.42f

                val clothGrad = Brush.verticalGradient(
                    colors = listOf(palette.cloth, palette.clothDeep)
                )
                val spineShadow = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.42f),
                        Color.Black.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = spineX * 1.4f
                )
                // 115-degree diagonal sheen vector
                val angleRad = 115.0 * PI / 180.0
                val dx = cos(angleRad).toFloat()
                val dy = sin(angleRad).toFloat()
                val sheenStart = Offset(w * 0.7f, 0f)
                val sheenEnd = Offset(w * 0.7f + dx * w * 0.9f, dy * h)

                val strokeThin = Stroke(width = (w * 0.015f).coerceIn(1f, 2.2f))
                val strokeRule = (w * 0.014f).coerceIn(1f, 2f)

                val clipPath = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, w, h, corner))
                }
                val splitPath = Path().apply {
                    moveTo(spineX, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.54f)
                    lineTo(spineX, h * 0.84f)
                    close()
                }
                val archPath = Path().apply {
                    val archLeft = motifCenterX - motifRadius * 0.72f
                    val archRight = motifCenterX + motifRadius * 0.72f
                    val archTop = motifCenterY - motifRadius * 0.78f
                    val archBottom = motifCenterY + motifRadius * 0.82f
                    val archW = archRight - archLeft
                    moveTo(archLeft, archBottom)
                    lineTo(archLeft, archTop + archW * 0.5f)
                    arcTo(
                        rect = Rect(archLeft, archTop, archRight, archTop + archW),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(archRight, archBottom)
                    close()
                }
                val diamondPath = buildFourPointStarPath(
                    cx = motifCenterX,
                    cy = motifCenterY,
                    outerRadius = motifRadius * 0.55f,
                    innerRadius = motifRadius * 0.22f
                )

                val bottomScrim = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                    startY = h * 0.55f,
                    endY = h
                )

                onDrawBehind {
                    clipPath(clipPath) {
                        drawRect(brush = clothGrad)

                        drawCoverMotif(
                            motif = motif,
                            tier = tier,
                            palette = palette,
                            spineX = spineX,
                            contentLeft = contentLeft,
                            contentRight = contentRight,
                            centerX = motifCenterX,
                            centerY = motifCenterY,
                            radius = motifRadius,
                            strokeThin = strokeThin,
                            strokeRule = strokeRule,
                            splitPath = splitPath,
                            archPath = archPath,
                            diamondPath = diamondPath
                        )

                        if (tier == CoverTier.FULL) {
                            drawRect(brush = bottomScrim)
                        }

                        // Left spine crease and hinge highlight
                        drawRect(brush = spineShadow, size = Size(spineX * 1.4f, h))
                        drawLine(
                            color = Color.Black.copy(alpha = 0.55f),
                            start = Offset(spineX, 0f),
                            end = Offset(spineX, h),
                            strokeWidth = strokeRule * 1.2f
                        )
                        drawLine(
                            color = ArtOnPage.copy(alpha = 0.14f),
                            start = Offset(spineX + strokeRule * 1.4f, 0f),
                            end = Offset(spineX + strokeRule * 1.4f, h),
                            strokeWidth = strokeRule * 0.8f
                        )

                        // 115-degree specular sheen
                        val sheenAlpha = currentSheenAlpha.value
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ArtOnPage.copy(alpha = sheenAlpha),
                                    Color.Transparent
                                ),
                                start = sheenStart,
                                end = sheenEnd
                            )
                        )
                    }

                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.12f),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
    ) {
        if (tier == CoverTier.SMALL && motif == CoverMotif.DEBOSSED_MONOGRAM) {
            val monogram = title.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            if (monogram.isNotEmpty()) {
                Text(
                    text = monogram,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.foil
                    ),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 5.dp)
                )
            }
        } else if (tier == CoverTier.FULL) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 22.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    color = ArtOnPage,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (author.isNotBlank()) {
                    Text(
                        text = author,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        ),
                        color = palette.foil.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCoverMotif(
    motif: CoverMotif,
    tier: CoverTier,
    palette: ClothPalette,
    spineX: Float,
    contentLeft: Float,
    contentRight: Float,
    centerX: Float,
    centerY: Float,
    radius: Float,
    strokeThin: Stroke,
    strokeRule: Float,
    splitPath: Path,
    archPath: Path,
    diamondPath: Path
) {
    when (motif) {
        CoverMotif.HORIZON_SUN -> {
            val sunRadius = radius * 0.62f
            drawCircle(
                color = palette.accent.copy(alpha = 0.88f),
                radius = sunRadius,
                center = Offset(centerX, centerY - sunRadius * 0.15f)
            )
            if (tier != CoverTier.MICRO) {
                drawCircle(
                    color = palette.foil.copy(alpha = 0.35f),
                    radius = sunRadius * 1.38f,
                    center = Offset(centerX, centerY - sunRadius * 0.15f),
                    style = strokeThin
                )
            }
            val lineCount = when (tier) {
                CoverTier.MICRO -> 1
                CoverTier.SMALL -> 2
                CoverTier.FULL -> 3
            }
            val baseLineY = centerY + sunRadius * 0.55f
            for (i in 0 until lineCount) {
                val y = baseLineY + i * (strokeRule * 3.4f)
                drawLine(
                    color = palette.foil.copy(alpha = 0.72f - i * 0.16f),
                    start = Offset(contentLeft, y),
                    end = Offset(contentRight, y),
                    strokeWidth = strokeRule
                )
            }
        }

        CoverMotif.CONCENTRIC_RINGS -> {
            val rings = when (tier) {
                CoverTier.MICRO -> 2
                CoverTier.SMALL -> 3
                CoverTier.FULL -> 4
            }
            for (i in 1..rings) {
                val r = radius * (0.35f + i * 0.22f)
                drawCircle(
                    color = if (i == rings) palette.accent.copy(alpha = 0.75f) else palette.foil.copy(alpha = 0.45f),
                    radius = r,
                    center = Offset(centerX, centerY),
                    style = strokeThin
                )
            }
            drawCircle(
                color = palette.accent,
                radius = (radius * 0.14f).coerceAtLeast(2f),
                center = Offset(centerX, centerY)
            )
        }

        CoverMotif.BAUHAUS_ARCH -> {
            drawPath(
                path = archPath,
                color = palette.foil.copy(alpha = 0.24f)
            )
            drawPath(
                path = archPath,
                color = palette.foil.copy(alpha = 0.75f),
                style = strokeThin
            )
            drawCircle(
                color = palette.accent.copy(alpha = 0.90f),
                radius = radius * 0.26f,
                center = Offset(centerX + radius * 0.34f, centerY - radius * 0.24f)
            )
            if (tier != CoverTier.MICRO) {
                drawLine(
                    color = palette.foil.copy(alpha = 0.6f),
                    start = Offset(contentLeft, centerY + radius * 0.82f),
                    end = Offset(contentRight, centerY + radius * 0.82f),
                    strokeWidth = strokeRule
                )
            }
        }

        CoverMotif.DIAGONAL_SPLIT -> {
            drawPath(path = splitPath, color = palette.clothDeep.copy(alpha = 0.85f))
            drawLine(
                color = palette.accent.copy(alpha = 0.82f),
                start = Offset(spineX, size.height * 0.84f),
                end = Offset(size.width, size.height * 0.54f),
                strokeWidth = strokeRule * 1.15f
            )
            if (tier != CoverTier.MICRO) {
                drawCircle(
                    color = palette.foil.copy(alpha = 0.88f),
                    radius = radius * 0.30f,
                    center = Offset(centerX + radius * 0.22f, centerY - radius * 0.22f)
                )
            }
        }

        CoverMotif.CONSTELLATION_GRID -> {
            if (tier != CoverTier.MICRO) {
                val cols = if (tier == CoverTier.FULL) 3 else 2
                for (c in 0..cols) {
                    val x = contentLeft + (contentRight - contentLeft) * (c.toFloat() / cols)
                    drawLine(
                        color = palette.foil.copy(alpha = 0.14f),
                        start = Offset(x, centerY - radius),
                        end = Offset(x, centerY + radius),
                        strokeWidth = strokeRule * 0.7f
                    )
                }
            }
            val p1 = Offset(centerX - radius * 0.55f, centerY + radius * 0.28f)
            val p2 = Offset(centerX - radius * 0.08f, centerY - radius * 0.42f)
            val p3 = Offset(centerX + radius * 0.54f, centerY - radius * 0.10f)
            val p4 = Offset(centerX + radius * 0.20f, centerY + radius * 0.46f)
            drawLine(palette.foil.copy(alpha = 0.55f), p1, p2, strokeWidth = strokeRule)
            drawLine(palette.foil.copy(alpha = 0.55f), p2, p3, strokeWidth = strokeRule)
            if (tier != CoverTier.MICRO) {
                drawLine(palette.foil.copy(alpha = 0.4f), p3, p4, strokeWidth = strokeRule)
            }
            val dotR = (radius * 0.11f).coerceAtLeast(2f)
            drawCircle(palette.accent, dotR, p1)
            drawCircle(palette.foil, dotR * 1.15f, p2)
            drawCircle(palette.accent, dotR, p3)
            if (tier != CoverTier.MICRO) {
                drawCircle(palette.foil.copy(alpha = 0.8f), dotR * 0.85f, p4)
            }
        }

        CoverMotif.DEBOSSED_MONOGRAM -> {
            val insetX = contentLeft
            val insetW = contentRight - contentLeft
            val insetTop = centerY - radius * 0.95f
            val insetH = radius * 1.9f
            drawRoundRect(
                color = palette.foil.copy(alpha = 0.36f),
                topLeft = Offset(insetX, insetTop),
                size = Size(insetW, insetH),
                cornerRadius = CornerRadius(strokeRule * 2f, strokeRule * 2f),
                style = strokeThin
            )
            if (tier == CoverTier.FULL) {
                val pad = strokeRule * 3.5f
                drawRoundRect(
                    color = palette.foil.copy(alpha = 0.20f),
                    topLeft = Offset(insetX + pad, insetTop + pad),
                    size = Size((insetW - pad * 2f).coerceAtLeast(1f), (insetH - pad * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(strokeRule, strokeRule),
                    style = strokeThin
                )
            }
            if (tier != CoverTier.SMALL) {
                drawPath(
                    path = diamondPath,
                    color = palette.accent.copy(alpha = 0.85f)
                )
            }
        }
    }
}

private fun buildFourPointStarPath(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    innerRadius: Float
): Path = Path().apply {
    moveTo(cx, cy - outerRadius)
    lineTo(cx + innerRadius, cy - innerRadius)
    lineTo(cx + outerRadius, cy)
    lineTo(cx + innerRadius, cy + innerRadius)
    lineTo(cx, cy + outerRadius)
    lineTo(cx - innerRadius, cy + innerRadius)
    lineTo(cx - outerRadius, cy)
    lineTo(cx - innerRadius, cy - innerRadius)
    close()
}

private fun buildEightPointStarPath(
    cx: Float,
    cy: Float,
    primaryRadius: Float,
    secondaryRadius: Float,
    innerRadius: Float
): Path = Path().apply {
    val totalVertices = 16
    for (i in 0 until totalVertices) {
        val angleDeg = -90.0 + i * (360.0 / totalVertices)
        val angleRad = angleDeg * PI / 180.0
        val r = when {
            i % 4 == 0 -> primaryRadius
            i % 2 == 0 -> secondaryRadius
            else -> innerRadius
        }
        val x = cx + (r * cos(angleRad)).toFloat()
        val y = cy + (r * sin(angleRad)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Crisp 4-point Spark star glyph. */
@Composable
fun SparkStarGlyph(
    modifier: Modifier = Modifier,
    color: Color = ArtAmber
) {
    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
            .drawWithCache {
                val radius = size.minDimension * 0.46f
                val path = buildFourPointStarPath(
                    cx = size.width * 0.5f,
                    cy = size.height * 0.5f,
                    outerRadius = radius,
                    innerRadius = radius * 0.30f
                )
                onDrawBehind {
                    drawPath(path = path, color = color)
                }
            }
    )
}

/** 76dp spot illustration for empty Saved state: bookshelf, spines, bookmark, amber spark. */
@Composable
fun EmptySavedIllustration(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 76.dp, minHeight = 76.dp)
            .drawWithCache {
                val s = size.minDimension
                val ox = (size.width - s) * 0.5f
                val oy = (size.height - s) * 0.5f
                val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val spineRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                val shelfY = oy + s * 0.80f

                val bookmarkPath = Path().apply {
                    val bx = ox + s * 0.34f
                    val by = oy + s * 0.28f
                    moveTo(bx, by)
                    lineTo(bx, by + s * 0.20f)
                    lineTo(bx + s * 0.045f, by + s * 0.16f)
                    lineTo(bx + s * 0.09f, by + s * 0.20f)
                    lineTo(bx + s * 0.09f, by)
                    close()
                }
                val sparkPath = buildFourPointStarPath(
                    cx = ox + s * 0.72f,
                    cy = oy + s * 0.22f,
                    outerRadius = s * 0.095f,
                    innerRadius = s * 0.030f
                )
                val glowBrush = Brush.radialGradient(
                    colors = listOf(ArtAmber.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(ox + s * 0.72f, oy + s * 0.22f),
                    radius = s * 0.24f
                )

                onDrawBehind {
                    drawCircle(brush = glowBrush, radius = s * 0.24f, center = Offset(ox + s * 0.72f, oy + s * 0.22f))

                    // Book spine 1 (tall)
                    drawRoundRect(
                        color = ArtForest.copy(alpha = 0.45f),
                        topLeft = Offset(ox + s * 0.18f, oy + s * 0.24f),
                        size = Size(s * 0.14f, s * 0.54f),
                        cornerRadius = spineRadius
                    )
                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.78f),
                        topLeft = Offset(ox + s * 0.18f, oy + s * 0.24f),
                        size = Size(s * 0.14f, s * 0.54f),
                        cornerRadius = spineRadius,
                        style = stroke
                    )

                    // Book spine 2 (with bookmark ribbon)
                    drawRoundRect(
                        color = ArtSand.copy(alpha = 0.14f),
                        topLeft = Offset(ox + s * 0.35f, oy + s * 0.28f),
                        size = Size(s * 0.16f, s * 0.50f),
                        cornerRadius = spineRadius
                    )
                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.85f),
                        topLeft = Offset(ox + s * 0.35f, oy + s * 0.28f),
                        size = Size(s * 0.16f, s * 0.50f),
                        cornerRadius = spineRadius,
                        style = stroke
                    )
                    drawPath(path = bookmarkPath, color = ArtAmber)

                    // Book spine 3 (shorter)
                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.58f),
                        topLeft = Offset(ox + s * 0.54f, oy + s * 0.38f),
                        size = Size(s * 0.14f, s * 0.40f),
                        cornerRadius = spineRadius,
                        style = stroke
                    )

                    // Shelf ledger line
                    drawLine(
                        color = ArtOutlineFaint,
                        start = Offset(ox + s * 0.10f, shelfY),
                        end = Offset(ox + s * 0.90f, shelfY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawPath(path = sparkPath, color = ArtAmber)
                }
            }
    )
}

/** 72dp spot illustration for empty Search results: lens, dotted lines, sage spark. */
@Composable
fun EmptySearchIllustration(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 72.dp, minHeight = 72.dp)
            .drawWithCache {
                val s = size.minDimension
                val ox = (size.width - s) * 0.5f
                val oy = (size.height - s) * 0.5f
                val lensCenter = Offset(ox + s * 0.44f, oy + s * 0.44f)
                val lensRadius = s * 0.25f
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dashedStroke = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f)
                )
                val handleStart = Offset(
                    lensCenter.x + lensRadius * 0.72f,
                    lensCenter.y + lensRadius * 0.72f
                )
                val handleEnd = Offset(ox + s * 0.80f, oy + s * 0.80f)
                val sparkPath = buildFourPointStarPath(
                    cx = ox + s * 0.74f,
                    cy = oy + s * 0.24f,
                    outerRadius = s * 0.095f,
                    innerRadius = s * 0.030f
                )

                onDrawBehind {
                    // Dotted editorial lines behind/inside lens
                    drawLine(
                        color = ArtOutlineFaint,
                        start = Offset(ox + s * 0.28f, oy + s * 0.40f),
                        end = Offset(ox + s * 0.58f, oy + s * 0.40f),
                        strokeWidth = dashedStroke.width,
                        cap = StrokeCap.Round,
                        pathEffect = dashedStroke.pathEffect
                    )
                    drawLine(
                        color = ArtOutlineFaint,
                        start = Offset(ox + s * 0.30f, oy + s * 0.50f),
                        end = Offset(ox + s * 0.54f, oy + s * 0.50f),
                        strokeWidth = dashedStroke.width,
                        cap = StrokeCap.Round,
                        pathEffect = dashedStroke.pathEffect
                    )

                    // Magnifying glass ring + handle
                    drawCircle(
                        color = ArtTeal.copy(alpha = 0.08f),
                        radius = lensRadius,
                        center = lensCenter
                    )
                    drawCircle(
                        color = ArtOnPage.copy(alpha = 0.82f),
                        radius = lensRadius,
                        center = lensCenter,
                        style = stroke
                    )
                    drawLine(
                        color = ArtOnPage.copy(alpha = 0.82f),
                        start = handleStart,
                        end = handleEnd,
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawPath(path = sparkPath, color = ArtTeal)
                }
            }
    )
}

/** 64dp spot illustration for offline state: broken orbital arcs around an amber anchor. */
@Composable
fun OfflineOrbitIllustration(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 64.dp)
            .drawWithCache {
                val s = size.minDimension
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = s * 0.40f
                val innerR = s * 0.26f
                val arcStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                val outerRect = Rect(
                    center.x - outerR,
                    center.y - outerR,
                    center.x + outerR,
                    center.y + outerR
                )
                val innerRect = Rect(
                    center.x - innerR,
                    center.y - innerR,
                    center.x + innerR,
                    center.y + innerR
                )
                val glowBrush = Brush.radialGradient(
                    colors = listOf(ArtAmber.copy(alpha = 0.22f), Color.Transparent),
                    center = center,
                    radius = innerR
                )

                onDrawBehind {
                    drawCircle(brush = glowBrush, radius = innerR, center = center)

                    // Broken outer orbital arcs
                    drawArc(
                        color = ArtOutlineFaint.copy(alpha = 0.9f),
                        startAngle = -55f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = outerRect.topLeft,
                        size = outerRect.size,
                        style = arcStroke
                    )
                    drawArc(
                        color = ArtOutlineFaint.copy(alpha = 0.9f),
                        startAngle = 125f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = outerRect.topLeft,
                        size = outerRect.size,
                        style = arcStroke
                    )

                    // Broken inner orbital arcs
                    drawArc(
                        color = ArtSand.copy(alpha = 0.55f),
                        startAngle = 25f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = innerRect.topLeft,
                        size = innerRect.size,
                        style = arcStroke
                    )
                    drawArc(
                        color = ArtSand.copy(alpha = 0.55f),
                        startAngle = 205f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = innerRect.topLeft,
                        size = innerRect.size,
                        style = arcStroke
                    )

                    // Central amber anchor ring + core
                    drawCircle(
                        color = ArtAmber.copy(alpha = 0.35f),
                        radius = s * 0.11f,
                        center = center,
                        style = arcStroke
                    )
                    drawCircle(
                        color = ArtAmber,
                        radius = s * 0.055f,
                        center = center
                    )
                }
            }
    )
}

/** 72dp spot illustration for empty feed deck: 2 solid spines and 1 dashed empty slot. */
@Composable
fun EmptyDeckIllustration(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 72.dp, minHeight = 72.dp)
            .drawWithCache {
                val s = size.minDimension
                val ox = (size.width - s) * 0.5f
                val oy = (size.height - s) * 0.5f
                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val solidStroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dashedStroke = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
                )
                val spineW = s * 0.18f
                val spineH = s * 0.58f
                val topY = oy + s * 0.21f
                val x1 = ox + s * 0.16f
                val x2 = ox + s * 0.41f
                val x3 = ox + s * 0.66f

                onDrawBehind {
                    // Solid spine 1
                    drawRoundRect(
                        color = ArtForest.copy(alpha = 0.4f),
                        topLeft = Offset(x1, topY),
                        size = Size(spineW, spineH),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.80f),
                        topLeft = Offset(x1, topY),
                        size = Size(spineW, spineH),
                        cornerRadius = radius,
                        style = solidStroke
                    )

                    // Solid spine 2
                    drawRoundRect(
                        color = ArtSand.copy(alpha = 0.14f),
                        topLeft = Offset(x2, topY - s * 0.04f),
                        size = Size(spineW, spineH + s * 0.04f),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = ArtOnPage.copy(alpha = 0.84f),
                        topLeft = Offset(x2, topY - s * 0.04f),
                        size = Size(spineW, spineH + s * 0.04f),
                        cornerRadius = radius,
                        style = solidStroke
                    )

                    // Dashed missing spine 3
                    drawRoundRect(
                        color = ArtAmber.copy(alpha = 0.72f),
                        topLeft = Offset(x3, topY + s * 0.04f),
                        size = Size(spineW, spineH - s * 0.04f),
                        cornerRadius = radius,
                        style = dashedStroke
                    )
                }
            }
    )
}

/**
 * 96dp completion emblem for the finite session finish screen: 20-tick dial ring,
 * warm ambient glow, and a [PathMeasure]-traced 8-point Spark star driven by [progress].
 */
@Composable
fun FiniteSealEmblem(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val currentProgress = rememberUpdatedState(clampedProgress)

    Spacer(
        modifier = modifier
            .defaultMinSize(minWidth = 96.dp, minHeight = 96.dp)
            .drawWithCache {
                val s = size.minDimension
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val ringOuterR = s * 0.46f
                val ringInnerR = s * 0.39f
                val tickCount = 20

                val tickStarts = Array(tickCount) { i ->
                    val angle = (-90.0 + i * (360.0 / tickCount)) * PI / 180.0
                    Offset(
                        center.x + (ringInnerR * cos(angle)).toFloat(),
                        center.y + (ringInnerR * sin(angle)).toFloat()
                    )
                }
                val tickEnds = Array(tickCount) { i ->
                    val angle = (-90.0 + i * (360.0 / tickCount)) * PI / 180.0
                    Offset(
                        center.x + (ringOuterR * cos(angle)).toFloat(),
                        center.y + (ringOuterR * sin(angle)).toFloat()
                    )
                }

                val starPath = buildEightPointStarPath(
                    cx = center.x,
                    cy = center.y,
                    primaryRadius = s * 0.25f,
                    secondaryRadius = s * 0.145f,
                    innerRadius = s * 0.065f
                )
                val pathMeasure = PathMeasure().apply {
                    setPath(starPath, forceClosed = true)
                }
                val totalLength = pathMeasure.length
                val segmentPath = Path()

                val tickWidth = 2.dp.toPx()
                val starStroke = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        ArtAmber.copy(alpha = 0.26f),
                        ArtAmber.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = s * 0.45f
                )

                onDrawBehind {
                    val p = currentProgress.value
                    drawCircle(
                        brush = glowBrush,
                        radius = s * 0.45f,
                        center = center,
                        alpha = 0.45f + 0.55f * p
                    )

                    val litTicks = (p * tickCount).roundToInt().coerceIn(0, tickCount)
                    for (i in 0 until tickCount) {
                        val isLit = i < litTicks
                        drawLine(
                            color = if (isLit) ArtAmber else ArtOutlineFaint.copy(alpha = 0.75f),
                            start = tickStarts[i],
                            end = tickEnds[i],
                            strokeWidth = tickWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    if (p > 0f && totalLength > 0f) {
                        segmentPath.reset()
                        pathMeasure.getSegment(
                            startDistance = 0f,
                            stopDistance = totalLength * p,
                            destination = segmentPath,
                            startWithMoveTo = true
                        )
                        if (p >= 0.995f) {
                            drawPath(
                                path = starPath,
                                color = ArtAmber.copy(alpha = 0.18f)
                            )
                        }
                        drawPath(
                            path = segmentPath,
                            color = ArtAmber,
                            style = starStroke
                        )
                    }
                }
            }
    )
}
