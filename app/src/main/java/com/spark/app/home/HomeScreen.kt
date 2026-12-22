package com.spark.app.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.spark.app.R
import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.feed.cleanCardMarkdown
import com.spark.app.feed.parseBookAuthor
import com.spark.app.feed.parseBookTitle
import com.spark.app.ui.OfflineConnectivityButton
import com.spark.app.ui.theme.CoverTier
import com.spark.app.ui.theme.ProceduralBookCover
import com.spark.app.ui.theme.SparkFont
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkStarGlyph
import com.spark.app.ui.theme.SparkTheme
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.atmosphere
import com.spark.app.ui.theme.cardTypeIconRes
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import com.spark.app.ui.theme.timeOfDayIconRes
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private data class TimeOfDayMood(
    val band: Int,
    val greeting: String,
    val headlineTop: String,
    val headlineAccent: String,
    val accentColor: Color,
    val skyPrimary: Color,
    val skySecondary: Color
)

private fun moodForHour(hour: Int): TimeOfDayMood {
    val h = ((hour % 24) + 24) % 24
    return when (h) {
        in 5..11 -> TimeOfDayMood(
            band = 0,
            greeting = "Good morning",
            headlineTop = "Start sharp.",
            headlineAccent = "One idea today.",
            accentColor = SparkPalette.Amber,
            skyPrimary = SparkPalette.Amber.copy(alpha = 0.12f),
            skySecondary = SparkPalette.Sand.copy(alpha = 0.04f)
        )
        in 12..17 -> TimeOfDayMood(
            band = 1,
            greeting = "Good afternoon",
            headlineTop = "Take a quiet pause.",
            headlineAccent = "One idea now.",
            accentColor = SparkPalette.Amber,
            skyPrimary = SparkPalette.Sand.copy(alpha = 0.10f),
            skySecondary = SparkPalette.Amber.copy(alpha = 0.05f)
        )
        else -> TimeOfDayMood(
            band = 2,
            greeting = "Good evening",
            headlineTop = "Unwind lightly.",
            headlineAccent = "One idea tonight.",
            accentColor = SparkPalette.Teal,
            skyPrimary = SparkPalette.Forest.copy(alpha = 0.24f),
            skySecondary = SparkPalette.Amber.copy(alpha = 0.05f)
        )
    }
}

@Composable
fun HomeScreen(
    seenCount: Int,
    savedCount: Int,
    cardLimit: Int,
    minuteLimit: Int,
    modifier: Modifier = Modifier,
    offline: Boolean = false,
    onRetryConnection: () -> Unit = {},
    deckSize: Int? = null,
    deckErrorMessage: String? = null,
    onRetryDeck: (() -> Unit)? = null,
    nextCard: Card? = null,
    dailyQuote: Card? = null,
    bottomClearance: Dp = 100.dp,
    isActive: Boolean = true,
    onOpenReels: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenMe: () -> Unit = {},
    reviewCards: List<Card> = emptyList(),
    onOpenReviewCard: (Card) -> Unit = {},
    onRefreshDeck: (() -> Unit)? = null,
) {
    val locale = LocalLocale.current.platformLocale
    val today = remember(locale) { LocalDate.now() }
    val dateLabel = remember(today, locale) {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale))
    }
    val hour = remember(today) { LocalTime.now().hour }
    val todIconRes = remember(hour) { timeOfDayIconRes(hour) }
    val mood = remember(hour) { moodForHour(hour) }

    val sessionTotal = when {
        deckSize == null || deckSize <= 0 -> 0
        else -> deckSize.coerceAtMost(cardLimit)
    }
    val fraction = if (sessionTotal <= 0) 0f else (seenCount.toFloat() / sessionTotal).coerceIn(0f, 1f)

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { 88.dp.toPx() } }

    // Ultra-calm living breath on the ambient time-of-day sky glow (draw phase only).
    // Paused cleanly when Home is off-screen inside AppNav's warm tab host so hidden tabs
    // never keep the Choreographer awake or waste battery during Reels/Books/Me scrolling.
    val ambientBreath = remember { Animatable(0.84f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            ambientBreath.animateTo(
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            ambientBreath.stop()
        }
    }

    // Subtle choreographed entrance once on mount (pure graphicsLayer, <= 320ms total).
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.90f, stiffness = 360f, visibilityThreshold = 0.001f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .drawBehind {
                val b = ambientBreath.value
                val cx = size.width * (0.14f + 0.06f * (b - 0.8f) / 0.2f)
                val cy = size.height * 0.07f
                val radius = size.width * 0.92f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mood.skyPrimary.copy(alpha = mood.skyPrimary.alpha * b),
                            mood.skySecondary.copy(alpha = mood.skySecondary.alpha * b),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    )
                )
            }
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeHeader(
                savedCount = savedCount,
                offline = offline,
                scrollState = scrollState,
                collapseRangePx = collapseRangePx,
                onRetryConnection = onRetryConnection,
                onOpenSaved = onOpenSaved,
                modifier = Modifier.padding(horizontal = SparkSpacing.pageGutter)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .drawBehind {
                        val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                        val alpha = (progress * 2.2f).coerceIn(0f, 1f) * 0.65f
                        drawRect(color = SparkPalette.Line.copy(alpha = alpha))
                    }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = SparkSpacing.pageGutter)
            ) {
                Spacer(Modifier.height(10.dp))

                // Greeting + Sculpted Celestial Emblem + Minimal Session Progress Ring
                HomeGreetingBar(
                    greeting = mood.greeting,
                    dateLabel = dateLabel,
                    todIconRes = todIconRes,
                    todAccent = mood.accentColor,
                    breathState = ambientBreath.asState(),
                    seenCount = seenCount,
                    total = sessionTotal,
                    fraction = fraction,
                    modifier = Modifier.graphicsLayer {
                        val enter = enterProgress.value.coerceIn(0f, 1f)
                        val scrollP = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                        alpha = enter * (1f - scrollP * 0.72f)
                        translationY = (1f - enter) * 10.dp.toPx() - scrollP * 8.dp.toPx()
                    }
                )

                Spacer(Modifier.height(20.dp))

                // Editorial Fraunces Headline
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SparkPalette.OnPage)) {
                            append("${mood.headlineTop}\n")
                        }
                        withStyle(SpanStyle(color = mood.accentColor, fontStyle = FontStyle.Italic)) {
                            append(mood.headlineAccent)
                        }
                    },
                    style = SparkType.homeHeadline.copy(
                        fontSize = 31.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-1.1).sp
                    ),
                    modifier = Modifier
                        .graphicsLayer {
                            val enter = ((enterProgress.value - 0.08f) / 0.92f).coerceIn(0f, 1f)
                            val scrollP = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                            alpha = enter * (1f - scrollP * 0.55f)
                            translationY = (1f - enter) * 12.dp.toPx() - scrollP * 6.dp.toPx()
                        }
                        .semantics { heading() }
                )

                Spacer(Modifier.height(26.dp))

                // Primary Editorial Focus Area
                Column(
                    modifier = Modifier.graphicsLayer {
                        val enter = ((enterProgress.value - 0.16f) / 0.84f).coerceIn(0f, 1f)
                        alpha = enter
                        translationY = (1f - enter) * 16.dp.toPx()
                    }
                ) {
                    if (deckSize == null) {
                        CleanSectionLabel(title = "Up next")
                        Spacer(Modifier.height(10.dp))
                        PickCardSkeleton(isActive = isActive)
                    } else if (deckErrorMessage != null) {
                        HomeStateBlock(
                            title = "Your deck couldn’t load",
                            message = deckErrorMessage,
                            actionLabel = if (onRetryDeck != null) "Try again" else null,
                            onAction = onRetryDeck
                        )
                    } else if (deckSize == 0) {
                        HomeStateBlock(
                            title = "No cards in the deck",
                            message = "Refresh your deck or adjust preferences in Me when you’re ready.",
                            primaryPillLabel = if (onRefreshDeck != null) "Refresh deck" else null,
                            onPrimaryPill = onRefreshDeck,
                            actionLabel = "Open Me",
                            onAction = onOpenMe
                        )
                    } else if (nextCard != null) {
                        CleanSectionLabel(title = "Up next")
                        Spacer(Modifier.height(10.dp))
                        EditorialFocusCard(
                            card = nextCard,
                            fraction = fraction,
                            seenCount = seenCount,
                            total = sessionTotal,
                            minuteLimit = minuteLimit,
                            onClick = onOpenReels
                        )
                    } else {
                        HomeStateBlock(
                            title = "You’re done for now",
                            message = "Your session limit is reached. Save an idea to revisit, or come back later.",
                            primaryPillLabel = if (onRefreshDeck != null) "Refresh deck" else null,
                            onPrimaryPill = onRefreshDeck,
                            actionLabel = "Review saved ideas",
                            onAction = onOpenSaved
                        )
                    }
                }

                // Quiet Editorial Voice / Saved Review
                if (deckSize != null && deckErrorMessage == null) {
                    Column(
                        modifier = Modifier.graphicsLayer {
                            val enter = ((enterProgress.value - 0.28f) / 0.72f).coerceIn(0f, 1f)
                            alpha = enter
                            translationY = (1f - enter) * 18.dp.toPx()
                        }
                    ) {
                        SavedReviewSection(
                            reviewCards = reviewCards,
                            dailyQuote = dailyQuote,
                            onOpenReviewCard = onOpenReviewCard,
                            onOpenSaved = onOpenSaved
                        )
                    }
                }

                Spacer(Modifier.height(bottomClearance + 16.dp))
            }
        }

        // Soft bottom fade behind floating navigation bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomClearance)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to SparkPalette.Page.copy(alpha = 0.72f),
                        1.0f to SparkPalette.Page
                    )
                )
        )
    }
}

@Composable
private fun HomeHeader(
    savedCount: Int,
    offline: Boolean,
    scrollState: ScrollState,
    collapseRangePx: Float,
    onRetryConnection: () -> Unit,
    onOpenSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                val top = (8f - 4f * progress).dp.roundToPx()
                val bottom = (6f - 3f * progress).dp.roundToPx()
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height + top + bottom) {
                    placeable.place(0, top)
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painter = painterResource(R.drawable.ic_spark_wordmark),
            contentDescription = "SPARK",
            colorFilter = ColorFilter.tint(SparkPalette.OnPage),
            modifier = Modifier
                .height(19.dp)
                .graphicsLayer {
                    val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                    val scale = 1f - progress * 0.05f
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - progress * 0.14f
                }
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (offline) {
                OfflineConnectivityButton(
                    onRetry = onRetryConnection,
                    modifier = Modifier.size(48.dp),
                    description = "Offline. Tap to retry Home and check the connection."
                )
            }

            // Single quiet Saved shortcut (redundant Profile "S" avatar removed — Me is in bottom bar).
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onOpenSaved()
                        },
                        squishScale = 0.92f,
                        shape = SparkShapes.pill,
                        role = Role.Button,
                        contentDescription = if (savedCount > 0) {
                            "Open saved library, $savedCount saved items"
                        } else {
                            "Open saved library"
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SparkPalette.Raise1.copy(alpha = 0.72f))
                        .border(0.75.dp, SparkPalette.Line.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = SparkPalette.OnPageDim,
                        modifier = Modifier.size(18.dp)
                    )
                    if (savedCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(SparkPalette.Amber)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Living greeting bar: sculpted breathing celestial emblem (day/night icon placed
 * intentionally as the warm visual anchor) + greeting/date + minimal session ring.
 */
@Composable
private fun HomeGreetingBar(
    greeting: String,
    dateLabel: String,
    todIconRes: Int,
    todAccent: Color,
    breathState: androidx.compose.runtime.State<Float>,
    seenCount: Int,
    total: Int,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val ringProgress = animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "homeGreetingRing"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Sculpted celestial emblem with gentle breathing halo (draw phase only)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .drawBehind {
                        val b = breathState.value
                        val r = size.minDimension * 0.5f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    todAccent.copy(alpha = 0.22f * b),
                                    todAccent.copy(alpha = 0.06f * b),
                                    Color.Transparent
                                ),
                                radius = r * 1.18f
                            ),
                            radius = r * 1.18f
                        )
                        drawCircle(
                            color = SparkPalette.Raise2.copy(alpha = 0.85f),
                            radius = r
                        )
                        drawCircle(
                            color = todAccent.copy(alpha = 0.26f + 0.14f * (b - 0.8f) / 0.2f),
                            radius = r,
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(todIconRes),
                    contentDescription = null,
                    tint = todAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = greeting,
                    style = SparkType.body.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = SparkPalette.OnPage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = SparkType.compactMeta.tabular().copy(fontSize = 11.5.sp),
                    color = SparkPalette.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (total > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .clip(SparkShapes.pill)
                    .background(SparkPalette.Raise1.copy(alpha = 0.65f))
                    .border(0.75.dp, SparkPalette.Line.copy(alpha = 0.5f), SparkShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$seenCount of $total cards read today"
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .drawBehind {
                            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(color = SparkPalette.Line.copy(alpha = 0.65f), style = stroke)
                            val sweep = 360f * ringProgress.value.coerceIn(0f, 1f)
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = SparkPalette.Amber,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                        }
                )
                Text(
                    text = "$seenCount/$total",
                    style = SparkType.compactMeta.tabular().copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = SparkPalette.OnPageDim
                )
            }
        }
    }
}

@Composable
private fun CleanSectionLabel(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    actionStyle: TextStyle = SparkType.compactMeta
) {
    val haptics = rememberSparkHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = SparkType.meta.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp
            ),
            color = SparkPalette.OnPageDim,
            modifier = Modifier.semantics { heading() }
        )
        if (action != null) {
            if (onAction != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .sparkPress(
                            onClick = {
                                haptics.tick()
                                onAction()
                            },
                            squishScale = 0.94f,
                            shape = RoundedCornerShape(8.dp),
                            role = Role.Button,
                            contentDescription = action
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = action,
                        style = actionStyle.copy(fontWeight = FontWeight.Medium),
                        color = SparkPalette.Amber
                    )
                }
            } else {
                Text(
                    text = action,
                    style = actionStyle.copy(fontWeight = FontWeight.Medium),
                    color = SparkPalette.Muted
                )
            }
        }
    }
}

/**
 * Unboxed, adaptive focus card:
 * - Real book cards show a crisp cloth/photo book cover beside clean typography.
 * - Concept / Audio / Quote / Challenge / Quiz cards use full-width editorial typography
 *   with ZERO fake portrait book box and ZERO duplicated badges.
 */
@Composable
private fun EditorialFocusCard(
    card: Card,
    fraction: Float,
    seenCount: Int,
    total: Int,
    minuteLimit: Int,
    onClick: () -> Unit
) {
    var isPeekExpanded by rememberSaveable(card.id) { mutableStateOf(false) }
    val haptics = rememberSparkHaptics()
    val largeTextLayout = LocalDensity.current.fontScale >= 1.5f
    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()
    val atmosphere = remember(card.type) { card.type.atmosphere() }

    val isBookCard = card.bookLine != null &&
        (card.type == CardType.BOOK_IDEA || card.type == CardType.SUMMARY)

    val animatedFractionState = animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "sessionProgress"
    )
    val cardScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = SparkMotion.snappySpring,
        label = "pickCardScale"
    )
    val sheenAlphaState = animateFloatAsState(
        targetValue = if (isPressed) 0.045f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 80 else SparkMotion.FadeOutMs),
        label = "pickCardSheen"
    )
    val arrowOffsetState = animateFloatAsState(
        targetValue = if (isPressed) 4f else 0f,
        animationSpec = SparkMotion.snappySpring,
        label = "arrowOffset"
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isPeekExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "peekChevronRotate"
    )

    val eyebrowLabel = remember(card.type, card.topic) {
        if (card.topic.isNotBlank()) "${card.type.label()} · ${card.topic}"
        else card.type.label()
    }
    val subtitleLabel = remember(card.grounded, card.bookLine, card.source) {
        when {
            !card.grounded -> "AI-written, unverified"
            !card.bookLine.isNullOrBlank() -> parseBookTitle(card.bookLine).ifBlank { cleanSource(card.source) }
            else -> cleanSource(card.source)
        }
    }
    val previewBody = remember(card.body) { cleanCardMarkdown(card.body) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scale = cardScaleState.value
                scaleX = scale
                scaleY = scale
            }
            .clip(SparkShapes.heroCard)
            .drawWithCache {
                val center = Offset(size.width * 0.92f, size.height * 0.08f)
                val radial = Brush.radialGradient(
                    colors = listOf(
                        atmosphere.accent.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (maxOf(size.width, size.height) * 0.82f).coerceAtLeast(1f)
                )
                val topEdge = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        SparkPalette.OnPage.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                )
                val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val stroke = Stroke(width = 0.85.dp.toPx())
                onDrawBehind {
                    drawRoundRect(color = atmosphere.base, cornerRadius = corner)
                    drawRoundRect(brush = radial, cornerRadius = corner)
                    drawRect(
                        brush = topEdge,
                        topLeft = Offset(24.dp.toPx(), 0f),
                        size = Size((size.width - 48.dp.toPx()).coerceAtLeast(0f), 1.dp.toPx())
                    )
                    drawRoundRect(
                        color = SparkPalette.Line.copy(alpha = 0.55f),
                        cornerRadius = corner,
                        style = stroke
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val sheen = sheenAlphaState.value
                if (sheen > 0.001f) {
                    drawRect(color = Color.White.copy(alpha = sheen))
                }
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Read today's pick: ${card.title}",
                onClick = {
                    haptics.tick()
                    onClick()
                }
            )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (isBookCard && !largeTextLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BookCoverThumbnail(
                        card = card,
                        isPressed = isPressed,
                        modifier = Modifier.width(78.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        CardMetaEyebrow(
                            card = card,
                            accent = atmosphere.accent,
                            label = eyebrowLabel
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = card.title,
                            style = SparkType.cardTitle.copy(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = SparkPalette.OnPage,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitleLabel,
                            style = SparkType.compactMeta,
                            color = SparkPalette.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                // Full-width unboxed editorial typography for Concept, Quote, Audio, Quiz, Challenge
                CardMetaEyebrow(
                    card = card,
                    accent = atmosphere.accent,
                    label = eyebrowLabel
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = card.title,
                    style = SparkType.cardTitle.copy(
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        letterSpacing = (-0.65).sp
                    ),
                    color = SparkPalette.OnPage,
                    maxLines = if (largeTextLayout) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (previewBody.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = previewBody,
                        style = SparkType.body.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.5.sp
                        ),
                        color = if (isPeekExpanded) SparkPalette.OnPage else SparkPalette.OnPageDim,
                        maxLines = if (isPeekExpanded) 8 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.animateContentSize(
                            animationSpec = spring(dampingRatio = 0.90f, stiffness = 440f)
                        )
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitleLabel,
                    style = SparkType.compactMeta,
                    color = SparkPalette.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(18.dp))

            // Minimal reading session progress meter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .semantics {
                        contentDescription = "Reading session progress"
                        stateDescription = "$seenCount of $total cards read"
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = fraction.coerceIn(0f, 1f),
                            range = 0f..1f
                        )
                    }
                    .drawBehind {
                        val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                        drawRoundRect(
                            color = SparkPalette.OnPage.copy(alpha = 0.09f),
                            cornerRadius = r
                        )
                        val f = animatedFractionState.value.coerceIn(0f, 1f)
                        if (f > 0f) {
                            drawRoundRect(
                                color = SparkPalette.Amber,
                                size = Size(size.width * f, size.height),
                                cornerRadius = r
                            )
                        }
                    }
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$seenCount of $total read",
                    style = SparkType.compactMeta.tabular(),
                    color = SparkPalette.Muted
                )
                Text(
                    text = "$minuteLimit min cap",
                    style = SparkType.compactMeta.tabular(),
                    color = SparkPalette.Muted
                )
            }

            Spacer(Modifier.height(8.dp))

            // Balanced action row (explicit >= 48.dp touch targets for a11y + smoke tests)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(SparkShapes.pill)
                        .sparkPress(
                            onClick = {
                                haptics.tick()
                                onClick()
                            },
                            squishScale = 0.94f,
                            shape = SparkShapes.pill,
                            role = Role.Button
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .clip(SparkShapes.pill)
                            .background(SparkPalette.Amber.copy(alpha = 0.14f))
                            .border(0.75.dp, SparkPalette.Amber.copy(alpha = 0.35f), SparkShapes.pill)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (seenCount > 0) "Continue session" else "Read it",
                            style = SparkType.meta.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = SparkPalette.Amber
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = SparkPalette.Amber,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer {
                                    translationX = arrowOffsetState.value.dp.toPx()
                                }
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .sparkPress(
                            onClick = {
                                haptics.tick()
                                isPeekExpanded = !isPeekExpanded
                            },
                            squishScale = 0.94f,
                            shape = RoundedCornerShape(10.dp),
                            role = Role.Button,
                            contentDescription = if (isPeekExpanded) "Hide peek" else "Peek inside"
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isPeekExpanded) "Hide peek" else "Peek inside",
                            style = SparkType.compactMeta.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = SparkPalette.OnPageDim
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = SparkPalette.Muted,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    rotationZ = chevronRotationState.value
                                }
                        )
                    }
                }
            }

            // Unboxed inline peek reveal separated only by a quiet hairline rule.
            // Non-book cards already expanded their body in place above (zero duplicate text).
            val showInlineBodyInPeek = (isBookCard && !largeTextLayout) && previewBody.isNotBlank()
            val showPeekBlock = isPeekExpanded && (showInlineBodyInPeek || card.actionLine.isNotBlank())
            AnimatedVisibility(
                visible = showPeekBlock,
                enter = fadeIn(tween(180)) + expandVertically(
                    spring(dampingRatio = 0.90f, stiffness = 460f)
                ),
                exit = fadeOut(tween(120, easing = FastOutLinearInEasing)) + shrinkVertically(
                    tween(160, easing = FastOutLinearInEasing)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SparkPalette.Line.copy(alpha = 0.45f))
                    )
                    Spacer(Modifier.height(14.dp))
                    if (showInlineBodyInPeek) {
                        Text(
                            text = previewBody,
                            style = SparkType.body.copy(
                                fontSize = 14.sp,
                                lineHeight = 22.sp
                            ),
                            color = SparkPalette.OnPage,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.actionLine.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    if (card.actionLine.isNotBlank()) {
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .clip(SparkShapes.pill)
                                    .background(SparkPalette.Amber.copy(alpha = 0.78f))
                            )
                            Text(
                                text = card.actionLine,
                                style = SparkType.compactMeta.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SparkPalette.Amber
                                ),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardMetaEyebrow(
    card: Card,
    accent: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(cardTypeIconRes(card.type)),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = SparkType.compactMeta.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BookCoverThumbnail(
    card: Card,
    modifier: Modifier = Modifier,
    isPressed: Boolean = false
) {
    val bookLine = card.bookLine.orEmpty()
    val context = LocalContext.current
    var coverFailed by remember(card.coverUrl) { mutableStateOf(false) }

    if (!card.coverUrl.isNullOrBlank() && !coverFailed) {
        Box(
            modifier = modifier
                .aspectRatio(2f / 2.9f)
                .clip(RoundedCornerShape(10.dp))
                .background(SparkPalette.Raise2)
                .border(0.75.dp, SparkPalette.OnPage.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(card.coverUrl)
                    .crossfade(180)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { coverFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        ProceduralBookCover(
            title = parseBookTitle(bookLine).ifBlank { card.title },
            author = parseBookAuthor(bookLine),
            seedKey = card.id.ifBlank { bookLine },
            tier = CoverTier.SMALL,
            isPressed = isPressed,
            modifier = modifier.aspectRatio(2f / 2.9f)
        )
    }
}

@Composable
private fun SavedReviewSection(
    reviewCards: List<Card>,
    dailyQuote: Card?,
    onOpenReviewCard: (Card) -> Unit,
    onOpenSaved: () -> Unit
) {
    if (reviewCards.size > 1) {
        val pagerState = rememberPagerState(pageCount = { reviewCards.size })
        Spacer(Modifier.height(30.dp))
        ReviewSectionHeader(
            pagerState = pagerState,
            total = reviewCards.size,
            onOpenSaved = onOpenSaved
        )
        Spacer(Modifier.height(10.dp))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(end = 12.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val quote = reviewCards[page]
            QuietVoiceCard(
                card = quote,
                onClick = { onOpenReviewCard(quote) },
                modifier = Modifier.graphicsLayer {
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    val distance = abs(pageOffset).coerceIn(0f, 1f)
                    val scale = 1f - distance * 0.035f
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - distance * 0.28f
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        PagerDotIndicators(
            pagerState = pagerState,
            count = reviewCards.size,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        val singleQuote = reviewCards.firstOrNull() ?: dailyQuote
        if (singleQuote != null) {
            Spacer(Modifier.height(30.dp))
            CleanSectionLabel(
                title = "Worth revisiting",
                action = "Saved →",
                onAction = onOpenSaved
            )
            Spacer(Modifier.height(10.dp))
            QuietVoiceCard(
                card = singleQuote,
                onClick = {
                    if (reviewCards.isNotEmpty()) {
                        onOpenReviewCard(singleQuote)
                    } else {
                        onOpenSaved()
                    }
                }
            )
        }
    }
}

@Composable
private fun ReviewSectionHeader(
    pagerState: PagerState,
    total: Int,
    onOpenSaved: () -> Unit
) {
    val currentPageLabel = (pagerState.currentPage + 1).toString().padStart(2, '0')
    val totalPagesLabel = total.toString().padStart(2, '0')
    CleanSectionLabel(
        title = "Worth revisiting · $currentPageLabel/$totalPagesLabel",
        action = "Saved →",
        actionStyle = SparkType.compactMeta.tabular(),
        onAction = onOpenSaved
    )
}

@Composable
private fun PagerDotIndicators(
    pagerState: PagerState,
    count: Int,
    modifier: Modifier = Modifier
) {
    val inactiveColor = SparkPalette.Line.copy(alpha = 0.7f)
    val activeColor = SparkPalette.Amber
    Spacer(
        modifier = modifier
            .height(5.dp)
            .drawBehind {
                if (count <= 0) return@drawBehind
                val dotH = size.height
                val minW = 5.dp.toPx()
                val extraW = 13.dp.toPx()
                val gap = 6.dp.toPx()
                val totalW = count * minW + extraW + (count - 1) * gap
                var x = (size.width - totalW) * 0.5f
                val corner = CornerRadius(dotH * 0.5f, dotH * 0.5f)
                val current = pagerState.currentPage + pagerState.currentPageOffsetFraction
                for (idx in 0 until count) {
                    val active = (1f - abs(current - idx)).coerceIn(0f, 1f)
                    val w = minW + extraW * active
                    drawRoundRect(
                        color = androidx.compose.ui.graphics.lerp(inactiveColor, activeColor, active),
                        topLeft = Offset(x, 0f),
                        size = Size(w, dotH),
                        cornerRadius = corner
                    )
                    x += w + gap
                }
            }
    )
}

/**
 * Quiet editorial quote/review treatment — replaces the heavy bordered green box
 * with a calm open surface, delicate opening serif glyph, and crisp em-dash attribution.
 */
@Composable
private fun QuietVoiceCard(
    card: Card,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val parsedAuthor = card.bookLine?.let(::parseBookAuthor).orEmpty()
    val author = parsedAuthor.ifBlank { cleanSource(card.source) }
    val sourceLabel = card.bookLine?.let(::parseBookTitle)?.ifBlank { null } ?: ""

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(SparkShapes.card)
            .background(SparkPalette.Raise1.copy(alpha = 0.72f))
            .drawBehind {
                // Delicate left margin forest-teal whisper instead of a loud full green box
                val barW = 2.dp.toPx()
                val padY = 20.dp.toPx()
                if (size.height > padY * 2f) {
                    drawRoundRect(
                        color = SparkPalette.Teal.copy(alpha = 0.36f),
                        topLeft = Offset(0f, padY),
                        size = Size(barW, size.height - padY * 2f),
                        cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                    )
                }
            }
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick()
                },
                squishScale = 0.98f,
                shape = SparkShapes.card,
                glowAlpha = 0.04f,
                role = Role.Button,
                onClickLabel = "Open saved review card"
            )
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column {
            Text(
                text = "“",
                style = TextStyle(
                    fontFamily = SparkFont.Display,
                    fontSize = 36.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = SparkPalette.Amber.copy(alpha = 0.55f)
            )
            Text(
                text = cleanCardMarkdown(card.body).asQuoteBody(),
                style = SparkType.quote.copy(
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = SparkPalette.OnPage,
                maxLines = if (largeText) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = buildString {
                    append("— $author")
                    if (sourceLabel.isNotBlank() && !sourceLabel.equals(author, ignoreCase = true)) {
                        append("  ·  $sourceLabel")
                    }
                },
                style = SparkType.compactMeta.copy(fontSize = 12.sp),
                color = SparkPalette.Muted,
                maxLines = if (largeText) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Calm draw-phase skeleton matching the unboxed [EditorialFocusCard] geometry. */
@Composable
private fun PickCardSkeleton(isActive: Boolean = true) {
    val shimmerProgress = remember { Animatable(-0.5f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            shimmerProgress.snapTo(-0.5f)
            shimmerProgress.animateTo(
                targetValue = 1.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            shimmerProgress.stop()
        }
    }
    val shimmerState = shimmerProgress.asState()

    Surface(
        shape = SparkShapes.heroCard,
        color = SparkPalette.Raise1,
        border = BorderStroke(0.85.dp, SparkPalette.Line.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading your reading deck" }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .width(104.dp)
                    .height(13.dp)
            )
            Spacer(Modifier.height(14.dp))
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(22.dp)
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(22.dp)
            )
            Spacer(Modifier.height(12.dp))
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 4.dp,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(14.dp)
            )
            Spacer(Modifier.height(6.dp))
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 4.dp,
                modifier = Modifier
                    .fillMaxWidth(0.70f)
                    .height(14.dp)
            )
            Spacer(Modifier.height(22.dp))
            ShimmerBone(
                progressState = shimmerState,
                cornerRadius = 100.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBone(
                    progressState = shimmerState,
                    cornerRadius = 100.dp,
                    modifier = Modifier
                        .width(136.dp)
                        .height(34.dp)
                )
                ShimmerBone(
                    progressState = shimmerState,
                    cornerRadius = 6.dp,
                    modifier = Modifier
                        .width(72.dp)
                        .height(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ShimmerBone(
    progressState: androidx.compose.runtime.State<Float>,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawBehind {
            val r = cornerRadius.toPx()
            val radius = CornerRadius(r, r)
            drawRoundRect(color = SparkPalette.Raise2, cornerRadius = radius)
            val band = size.width * 0.68f
            val startX = progressState.value * (size.width + band) - band
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, SparkPalette.Raise3.copy(alpha = 0.85f), Color.Transparent),
                    start = Offset(startX, 0f),
                    end = Offset(startX + band, size.height)
                ),
                cornerRadius = radius
            )
        }
    )
}

@Composable
private fun HomeStateBlock(
    title: String,
    message: String,
    primaryPillLabel: String? = null,
    onPrimaryPill: (() -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val haptics = rememberSparkHaptics()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SparkShapes.heroCard,
        color = SparkPalette.Raise1,
        border = BorderStroke(0.85.dp, SparkPalette.Line.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            SparkStarGlyph(modifier = Modifier.size(22.dp), color = SparkPalette.Amber)
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = SparkType.cardTitle.copy(fontSize = 20.sp),
                color = SparkPalette.OnPage
            )
            Spacer(Modifier.height(6.dp))
            Text(text = message, style = SparkType.body, color = SparkPalette.OnPageDim)

            if ((primaryPillLabel != null && onPrimaryPill != null) ||
                (actionLabel != null && onAction != null)
            ) {
                Spacer(Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (primaryPillLabel != null && onPrimaryPill != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(SparkShapes.pill)
                                .background(SparkPalette.Amber)
                                .sparkPress(
                                    onClick = {
                                        haptics.confirm()
                                        onPrimaryPill()
                                    },
                                    squishScale = 0.95f,
                                    shape = SparkShapes.pill,
                                    role = Role.Button
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = primaryPillLabel,
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                color = SparkPalette.OnAmber
                            )
                        }
                    }
                    if (actionLabel != null && onAction != null) {
                        TextButton(
                            onClick = {
                                haptics.tick()
                                onAction()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = actionLabel,
                                color = SparkPalette.Amber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun CardType.label(): String = when (this) {
    CardType.BOOK_IDEA -> "Book idea"
    CardType.SUMMARY -> "Summary"
    CardType.QUOTE -> "Quote"
    CardType.CONCEPT -> "Concept"
    CardType.QUIZ -> "Quiz"
    CardType.AUDIO -> "Audio"
    CardType.CHALLENGE -> "Challenge"
}

/** A reader-facing source name: no URLs, no "Wikipedia: …" prefixes. */
private fun cleanSource(source: String): String = when {
    source.startsWith("Wikipedia", ignoreCase = true) -> "Wikipedia"
    source.startsWith("ebook", ignoreCase = true) -> "Project Gutenberg"
    source.startsWith("Bartlett", ignoreCase = true) -> "Bartlett’s Quotations"
    source.length > 32 -> source.take(31).trimEnd() + "…"
    else -> source
}

private fun String.asQuoteBody(): String =
    trim().removePrefix("Opening lines of this public-domain classic:").trim()

@Preview(showBackground = true, widthDp = 390, heightDp = 844, backgroundColor = 0xFF121110)
@Composable
private fun HomeScreenPreview() {
    SparkTheme {
        HomeScreen(
            seenCount = 7,
            savedCount = 3,
            cardLimit = 20,
            minuteLimit = 15,
            deckSize = 20,
            nextCard = Card(
                id = "p1",
                type = CardType.CONCEPT,
                topic = "focus",
                title = "Attention residue between tasks",
                body = "Switching quickly between two tasks leaves part of your attention stuck on the first one, cutting clarity for 15–20 minutes.",
                actionLine = "Try this today: close your last tab completely before opening the next one.",
                source = "Wikipedia",
                grounded = true
            ),
            dailyQuote = Card(
                id = "p2",
                type = CardType.QUOTE,
                topic = "mindset",
                title = "Marcus Aurelius",
                body = "The happiness of your life depends upon the quality of your thoughts.",
                actionLine = "",
                source = "Meditations",
                grounded = true,
                bookLine = "Meditations — Marcus Aurelius"
            ),
            onOpenReels = {},
            onOpenSaved = {}
        )
    }
}
