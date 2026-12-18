package com.spark.app.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import coil.request.ImageRequest
import com.spark.app.R
import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.feed.cleanCardMarkdown
import com.spark.app.feed.parseBookAuthor
import com.spark.app.feed.parseBookTitle
import com.spark.app.ui.OfflineConnectivityButton
import com.spark.app.ui.theme.CardAtmosphere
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
import com.spark.app.ui.theme.editorialAtmosphere
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import com.spark.app.ui.theme.timeOfDayIconRes
import com.spark.app.ui.theme.topicIconRes
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Home uses SPARK's warm charcoal surfaces, paper ink, forest reading card,
 * and amber action color with Fraunces display typography and Inter UI text.
 */

private val QuoteCardAtmosphere = CardAtmosphere(
    base = SparkPalette.Forest,
    glow = SparkPalette.Amber.copy(alpha = 0.11f),
    border = SparkPalette.Teal.copy(alpha = 0.22f),
    pillBg = SparkPalette.OnPage.copy(alpha = 0.10f),
    pillText = SparkPalette.OnPage,
    accent = SparkPalette.Amber
)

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
        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))
    }
    val hour = remember(today) { LocalTime.now().hour }
    val todIconRes = remember(hour) { timeOfDayIconRes(hour) }
    val todBand = remember(hour) {
        val normalized = ((hour % 24) + 24) % 24
        when (normalized) {
            in 5..11 -> 0 // morning: warm amber
            in 12..17 -> 1 // afternoon: soft sand
            else -> 2 // evening: deep forest-amber
        }
    }

    val sessionTotal = when {
        deckSize == null || deckSize <= 0 -> 0
        else -> deckSize.coerceAtMost(cardLimit)
    }
    val fraction = if (sessionTotal <= 0) 0f else (seenCount.toFloat() / sessionTotal).coerceIn(0f, 1f)

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { 88.dp.toPx() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .drawBehind {
                val center = Offset(size.width * 0.16f, size.height * 0.08f)
                val radius = size.width * 0.85f
                val glowColors = when (todBand) {
                    0 -> listOf(
                        SparkPalette.Amber.copy(alpha = 0.13f),
                        Color.Transparent
                    )
                    1 -> listOf(
                        SparkPalette.Sand.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                    else -> listOf(
                        SparkPalette.Forest.copy(alpha = 0.26f),
                        SparkPalette.Amber.copy(alpha = 0.06f),
                        Color.Transparent
                    )
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = glowColors,
                        center = center,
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
                onOpenMe = onOpenMe,
                onOpenSaved = onOpenSaved,
                modifier = Modifier.padding(horizontal = SparkSpacing.pageGutter)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .drawBehind {
                        val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                        val alpha = (progress * 2.4f).coerceIn(0f, 1f) * 0.8f
                        drawRect(color = SparkPalette.Line.copy(alpha = alpha))
                    }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = SparkSpacing.pageGutter)
            ) {
                Spacer(Modifier.height(12.dp))

                Lede(
                    dateLabel = dateLabel,
                    todIconRes = todIconRes,
                    todAccent = when (todBand) {
                        0 -> SparkPalette.Amber
                        1 -> SparkPalette.Sand
                        else -> SparkPalette.Teal
                    },
                    modifier = Modifier.graphicsLayer {
                        val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                        alpha = 1f - progress * 0.72f
                        val scale = 1f - progress * 0.04f
                        scaleX = scale
                        scaleY = scale
                        translationY = -progress * 12f
                    }
                )

                Spacer(Modifier.height(20.dp))

                if (deckSize == null) {
                    SectionHead(
                        title = "Today’s pick",
                        action = null,
                        onAction = null
                    )
                    Spacer(Modifier.height(SparkSpacing.rowGap))
                    PickCardSkeleton()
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
                    SectionHead(
                        title = "Today’s pick",
                        action = null,
                        onAction = null
                    )
                    Spacer(Modifier.height(SparkSpacing.rowGap))
                    PickCard(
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

                if (deckSize != null && deckErrorMessage == null) {
                    SavedReviewSection(
                        reviewCards = reviewCards,
                        dailyQuote = dailyQuote,
                        onOpenReviewCard = onOpenReviewCard,
                        onOpenSaved = onOpenSaved
                    )
                }

                // Bottom clearance so content scrolls comfortably above the floating glass nav bar
                Spacer(Modifier.height(bottomClearance))
            }
        }

        // Soft Page vertical gradient scrim so scrolled cards fade cleanly behind the bottom nav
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
    onOpenMe: () -> Unit,
    onOpenSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                val top = (6f - 4f * progress).dp.roundToPx()
                val bottom = (8f - 4f * progress).dp.roundToPx()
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
                .height(21.dp)
                .graphicsLayer {
                    val progress = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
                    val scale = 1f - progress * 0.06f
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
                Spacer(Modifier.width(2.dp))
            }

            // 48.dp hit target wrapping the 36.dp Saved Heart shortcut
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onOpenSaved()
                        },
                        squishScale = 0.94f,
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
                        .border(1.dp, SparkPalette.Line, CircleShape)
                        .background(SparkPalette.Raise1.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = SparkPalette.OnPageDim,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(2.dp))

            // 48.dp hit target wrapping the 36.dp Profile "S" avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onOpenMe()
                        },
                        squishScale = 0.94f,
                        shape = SparkShapes.pill,
                        role = Role.Button,
                        contentDescription = "Open profile"
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SparkPalette.Forest)
                        .border(1.dp, SparkPalette.Teal.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "S",
                        style = TextStyle(
                            fontFamily = SparkFont.Display,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = SparkPalette.OnPage
                    )
                }
            }
        }
    }
}

@Composable
private fun Lede(
    dateLabel: String,
    todIconRes: Int,
    todAccent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(todIconRes),
                contentDescription = null,
                tint = todAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = dateLabel,
                style = SparkType.kicker,
                color = SparkPalette.OnPageDim
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = SparkPalette.OnPage)) { append("Read one thing.\n") }
                withStyle(SpanStyle(color = SparkPalette.Amber, fontStyle = FontStyle.Italic)) {
                    append("Try it today.")
                }
            },
            style = SparkType.homeHeadline,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun SectionHead(
    title: String,
    action: String?,
    onAction: (() -> Unit)?,
    actionStyle: TextStyle = SparkType.compactMeta
) {
    val haptics = rememberSparkHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(Locale.ROOT),
            style = SparkType.kicker,
            color = SparkPalette.OnPageDim,
            modifier = Modifier.semantics { heading() }
        )
        if (action != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (onAction != null) {
                            Modifier.sparkPress(
                                onClick = {
                                    haptics.tick()
                                    onAction()
                                },
                                squishScale = 0.94f,
                                shape = RoundedCornerShape(8.dp),
                                role = Role.Button,
                                contentDescription = action
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = action,
                    style = actionStyle.copy(fontWeight = FontWeight.Medium),
                    color = if (onAction != null) SparkPalette.Amber else SparkPalette.OnPageDim
                )
            }
        }
    }
}

/** The day's card: procedural cover or type badge, editorial atmosphere, peek preview, and session CTA. */
@Composable
private fun PickCard(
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

    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "sessionProgress"
    )

    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = SparkMotion.snappySpring,
        label = "pickCardScale"
    )
    val tiltDeg by animateFloatAsState(
        targetValue = if (isPressed) 1.5f else 0f,
        animationSpec = SparkMotion.snappySpring,
        label = "pickCardTilt"
    )
    val sheenAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.055f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 80 else SparkMotion.FadeOutMs),
        label = "pickCardSheen"
    )
    val arrowOffset by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arrowOffset"
    )

    // No mergeDescendants on the outer card so "Continue session" and "Peek inside"/"Hide peek"
    // remain independently focusable by TalkBack.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                rotationY = tiltDeg
                rotationX = -tiltDeg * 0.5f
                cameraDistance = 12f * density
            }
            .clip(SparkShapes.card)
            .editorialAtmosphere(
                atmosphere = atmosphere,
                cornerRadius = 20.dp,
                showHalos = true,
                showGrain = true
            )
            .drawWithContent {
                drawContent()
                if (sheenAlpha > 0.001f) {
                    drawRect(color = Color.White.copy(alpha = sheenAlpha))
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
        Column(modifier = Modifier.padding(SparkSpacing.cardInset)) {
            Row {
                if (!largeTextLayout) {
                    PickArtwork(
                        card = card,
                        isPressed = isPressed,
                        modifier = Modifier.width(84.dp)
                    )
                    Spacer(Modifier.width(SparkSpacing.rowGap))
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (largeTextLayout) {
                        Column(verticalArrangement = Arrangement.spacedBy(SparkSpacing.labelGap)) {
                            CardTypePill(card = card, atmosphere = atmosphere)
                            if (card.topic.isNotBlank()) {
                                TopicLabel(topic = card.topic, maxLines = 2)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CardTypePill(card = card, atmosphere = atmosphere)
                            if (card.topic.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                TopicLabel(
                                    topic = card.topic,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(SparkSpacing.contentGap))

                    Text(
                        text = card.title,
                        style = SparkType.cardTitle,
                        color = SparkPalette.OnPage,
                        maxLines = if (largeTextLayout) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(SparkSpacing.labelGap))

                    Text(
                        text = if (!card.grounded) {
                            "AI-written, unverified"
                        } else {
                            card.bookLine?.let(::parseBookTitle)?.ifBlank { null }
                                ?: cleanSource(card.source)
                        },
                        style = SparkType.body,
                        color = SparkPalette.OnPageDim,
                        maxLines = if (largeTextLayout) 3 else 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(SparkSpacing.rowGap))

                    if (largeTextLayout) {
                        Column(verticalArrangement = Arrangement.spacedBy(SparkSpacing.labelGap)) {
                            Text(
                                text = "$seenCount of $total read",
                                style = SparkType.compactMeta.tabular(),
                                color = SparkPalette.OnPageDim
                            )
                            Text(
                                text = "$minuteLimit min limit",
                                style = SparkType.compactMeta.tabular(),
                                color = SparkPalette.OnPageDim
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$seenCount of $total read",
                                style = SparkType.compactMeta.tabular(),
                                color = SparkPalette.OnPageDim
                            )
                            Text(
                                text = "$minuteLimit min limit",
                                style = SparkType.compactMeta.tabular(),
                                color = SparkPalette.OnPageDim
                            )
                        }
                    }

                    Spacer(Modifier.height(SparkSpacing.contentGap))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(SparkShapes.pill)
                            .background(SparkPalette.Raise3)
                            .semantics {
                                contentDescription = "Reading session progress"
                                stateDescription = "$seenCount of $total cards read"
                                progressBarRangeInfo = ProgressBarRangeInfo(
                                    current = animatedFraction.coerceIn(0f, 1f),
                                    range = 0f..1f
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(SparkShapes.pill)
                                .background(SparkPalette.Amber)
                        )
                    }

                    Spacer(Modifier.height(SparkSpacing.contentGap))

                    // Action row: Continue session (>= 48dp) + Peek inside / Hide peek (>= 48dp), vertically aligned
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        onClick()
                                    },
                                    squishScale = 0.95f,
                                    shape = RoundedCornerShape(10.dp),
                                    role = Role.Button
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (seenCount > 0) "Continue session" else "Read it",
                                    style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                                    color = SparkPalette.Amber
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = SparkPalette.Amber,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .graphicsLayer { translationX = arrowOffset.toPx() }
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        isPeekExpanded = !isPeekExpanded
                                    },
                                    squishScale = 0.94f,
                                    shape = RoundedCornerShape(8.dp),
                                    role = Role.Button,
                                    contentDescription = if (isPeekExpanded) "Hide peek" else "Peek inside"
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isPeekExpanded) "Hide peek" else "Peek inside",
                                style = SparkType.compactMeta.copy(fontWeight = FontWeight.Medium),
                                color = SparkPalette.OnPageDim
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isPeekExpanded,
                enter = fadeIn(tween(180)) +
                    slideInVertically(
                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                        initialOffsetY = { height -> height / 8 }
                    ) + expandVertically(tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(120)) +
                    shrinkVertically(tween(180, easing = FastOutSlowInEasing)) +
                    slideOutVertically(
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        targetOffsetY = { height -> height / 8 }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SparkSpacing.contentGap)
                        .clip(SparkShapes.slab)
                        .background(SparkPalette.Raise3.copy(alpha = 0.6f))
                        .border(1.dp, SparkPalette.Line.copy(alpha = 0.7f), SparkShapes.slab)
                        .padding(SparkSpacing.cardInset)
                ) {
                    Text(
                        text = cleanCardMarkdown(card.body),
                        style = SparkType.quoteSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = SparkPalette.OnPage,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.actionLine.isNotBlank()) {
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        Text(
                            text = card.actionLine,
                            style = SparkType.compactMeta.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = SparkPalette.Amber
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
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
        Spacer(Modifier.height(SparkSpacing.sectionGap))
        ReviewSectionHeader(pagerState = pagerState, total = reviewCards.size)
        Spacer(Modifier.height(SparkSpacing.rowGap))
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val quote = reviewCards[page]
            QuoteCard(
                card = quote,
                onClick = { onOpenReviewCard(quote) }
            )
        }
    } else {
        val singleQuote = reviewCards.firstOrNull() ?: dailyQuote
        if (singleQuote != null) {
            Spacer(Modifier.height(SparkSpacing.sectionGap))
            SectionHead(
                title = "Saved review",
                action = "Saved library →",
                onAction = onOpenSaved
            )
            Spacer(Modifier.height(SparkSpacing.rowGap))
            QuoteCard(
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
    total: Int
) {
    val currentPageLabel = (pagerState.currentPage + 1).toString().padStart(2, '0')
    val totalPagesLabel = total.toString().padStart(2, '0')
    SectionHead(
        title = "Saved review",
        action = "$currentPageLabel / $totalPagesLabel",
        actionStyle = SparkType.compactMeta.tabular(),
        onAction = null
    )
}

@Composable
private fun CardTypePill(
    card: Card,
    atmosphere: CardAtmosphere,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(SparkShapes.notchedTag)
            .background(atmosphere.pillBg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            painter = painterResource(cardTypeIconRes(card.type)),
            contentDescription = null,
            tint = atmosphere.pillText,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = card.type.label().uppercase(Locale.ROOT),
            style = SparkType.compactMeta.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.0.sp
            ),
            color = atmosphere.pillText
        )
    }
}

@Composable
private fun TopicLabel(
    topic: String,
    maxLines: Int,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(topicIconRes(topic)),
            contentDescription = null,
            tint = SparkPalette.OnPageDim,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = topic,
            style = SparkType.compactMeta,
            color = SparkPalette.OnPageDim,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Draw-phase shimmer skeleton shaped like [PickCard] so loading transitions never jump. */
@Composable
private fun PickCardSkeleton() {
    val transition = rememberInfiniteTransition(label = "pickCardShimmer")
    val shimmerProgress by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    Surface(
        shape = SparkShapes.card,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading your reading deck" }
    ) {
        Row(modifier = Modifier.padding(SparkSpacing.cardInset)) {
            ShimmerBone(
                progress = shimmerProgress,
                cornerRadius = 10.dp,
                modifier = Modifier
                    .width(84.dp)
                    .aspectRatio(2f / 2.9f)
            )
            Spacer(Modifier.width(SparkSpacing.rowGap))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBone(
                        progress = shimmerProgress,
                        cornerRadius = 6.dp,
                        modifier = Modifier
                            .width(82.dp)
                            .height(20.dp)
                    )
                    ShimmerBone(
                        progress = shimmerProgress,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .width(56.dp)
                            .height(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                ShimmerBone(
                    progress = shimmerProgress,
                    cornerRadius = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(20.dp)
                )
                Spacer(Modifier.height(6.dp))
                ShimmerBone(
                    progress = shimmerProgress,
                    cornerRadius = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(20.dp)
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBone(
                    progress = shimmerProgress,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                )
                Spacer(Modifier.height(14.dp))
                ShimmerBone(
                    progress = shimmerProgress,
                    cornerRadius = 100.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBone(
                        progress = shimmerProgress,
                        cornerRadius = 6.dp,
                        modifier = Modifier
                            .width(108.dp)
                            .height(16.dp)
                    )
                    ShimmerBone(
                        progress = shimmerProgress,
                        cornerRadius = 6.dp,
                        modifier = Modifier
                            .width(64.dp)
                            .height(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerBone(
    progress: Float,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val r = cornerRadius.toPx()
            val radius = CornerRadius(r, r)
            val baseColor = SparkPalette.Raise2
            val highlight = SparkPalette.Raise3.copy(alpha = 0.92f)
            onDrawBehind {
                drawRoundRect(color = baseColor, cornerRadius = radius)
                val band = size.width * 0.7f
                val startX = progress * (size.width + band) - band
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlight, Color.Transparent),
                        start = Offset(startX, 0f),
                        end = Offset(startX + band, size.height)
                    ),
                    cornerRadius = radius
                )
            }
        }
    )
}

/** Use cloth book covers for book-based cards; otherwise render a calm card-type artwork slab. */
@Composable
private fun PickArtwork(
    card: Card,
    modifier: Modifier = Modifier,
    isPressed: Boolean = false
) {
    val bookLine = card.bookLine
    val isBookCard = bookLine != null &&
        (card.type == CardType.BOOK_IDEA || card.type == CardType.SUMMARY)

    if (!isBookCard) {
        IdeaArtwork(card = card, modifier = modifier)
        return
    }

    if (!card.coverUrl.isNullOrBlank()) {
        Box(
            modifier = modifier
                .aspectRatio(2f / 2.9f)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, SparkPalette.Line.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(card.coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = bookLine,
                contentScale = ContentScale.Crop,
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
private fun IdeaArtwork(card: Card, modifier: Modifier = Modifier) {
    val atmosphere = remember(card.type) { card.type.atmosphere() }

    Box(
        modifier = modifier
            .aspectRatio(2f / 2.9f)
            .clip(RoundedCornerShape(10.dp))
            .editorialAtmosphere(
                atmosphere = atmosphere,
                cornerRadius = 10.dp,
                showHalos = true,
                showGrain = true
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SPARK",
                style = SparkType.compactMeta.copy(fontSize = 8.sp, letterSpacing = 1.sp),
                color = SparkPalette.OnPage.copy(alpha = 0.72f)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(atmosphere.pillBg)
                    .border(1.dp, atmosphere.accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(cardTypeIconRes(card.type)),
                    contentDescription = null,
                    tint = atmosphere.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(topicIconRes(card.topic)),
                    contentDescription = null,
                    tint = SparkPalette.OnPageDim,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = card.type.label().uppercase(Locale.ROOT),
                    style = SparkType.compactMeta.copy(fontSize = 8.sp, letterSpacing = 0.65.sp),
                    color = SparkPalette.OnPage.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Forest card: the saved voice with restored concentric orbital halos, faint paper grain, and tap. */
@Composable
private fun QuoteCard(
    card: Card,
    onClick: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val parsedAuthor = card.bookLine?.let(::parseBookAuthor).orEmpty()
    val author = parsedAuthor.ifBlank { cleanSource(card.source) }
    val sourceLabel = card.bookLine?.let(::parseBookTitle)?.ifBlank { null } ?: cleanSource(card.source)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SparkShapes.card)
            .editorialAtmosphere(
                atmosphere = QuoteCardAtmosphere,
                cornerRadius = 20.dp,
                showHalos = true,
                showGrain = true
            )
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick()
                },
                squishScale = 0.98f,
                shape = SparkShapes.card,
                role = Role.Button,
                onClickLabel = "Open saved review card"
            )
    ) {
        Column(modifier = Modifier.padding(SparkSpacing.cardInset)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(cardTypeIconRes(card.type)),
                    contentDescription = null,
                    tint = SparkPalette.Amber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${card.type.label()} · ${card.topic}",
                    style = SparkType.compactMeta.copy(letterSpacing = 0.4.sp),
                    color = SparkPalette.OnPage.copy(alpha = 0.78f),
                    maxLines = if (largeText) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = SparkPalette.Amber)) { append("“") }
                    append(cleanCardMarkdown(card.body).asQuoteBody())
                    withStyle(SpanStyle(color = SparkPalette.Amber)) { append("”") }
                },
                style = SparkType.quote,
                color = SparkPalette.OnPage
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SparkPalette.OnPage.copy(alpha = 0.16f))
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = author,
                style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                color = SparkPalette.OnPage,
                maxLines = if (largeText) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sourceLabel,
                style = SparkType.compactMeta,
                color = SparkPalette.OnPage.copy(alpha = 0.76f),
                maxLines = if (largeText) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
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
        shape = SparkShapes.card,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.Start
        ) {
            SparkStarGlyph(modifier = Modifier.size(22.dp), color = SparkPalette.Amber)
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = SparkType.cardTitle.copy(fontSize = 19.sp),
                color = SparkPalette.OnPage
            )
            Spacer(Modifier.height(4.dp))
            Text(text = message, style = SparkType.body, color = SparkPalette.OnPageDim)

            if ((primaryPillLabel != null && onPrimaryPill != null) ||
                (actionLabel != null && onAction != null)
            ) {
                Spacer(Modifier.height(14.dp))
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
                                    squishScale = 0.96f,
                                    shape = SparkShapes.pill,
                                    role = Role.Button
                                )
                                .padding(horizontal = 18.dp, vertical = 10.dp)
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
    source.length > 30 -> source.take(29).trimEnd() + "…"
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
                type = CardType.BOOK_IDEA,
                topic = "mindset",
                title = "Why read As a Man Thinketh",
                body = "The aphorism, “As a man thinketh in his heart so is he,” not only embraces " +
                    "the whole of a man’s being.",
                actionLine = "Try this today: pick the one thought you will refuse to repeat this week.",
                source = "ebook #4507",
                grounded = true,
                bookLine = "As a Man Thinketh — James Allen"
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
