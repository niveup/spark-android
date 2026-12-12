package com.spark.app.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.data.Card
import com.spark.app.ui.theme.AnimatedCheckGlyph
import com.spark.app.ui.theme.FiniteSealEmblem
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun DoneScreen(
    reason: FinishReason?,
    seenCount: Int,
    savedCards: List<Card>,
    onCloseApp: () -> Unit,
    onReadAgain: () -> Unit = {},
    deckRefreshState: DeckRefreshState = DeckRefreshState.Idle,
    elapsedMinutes: Int = 1,
    topTopic: String? = null,
    fallbackActionLine: String? = null,
    bottomNavClearance: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    var showSaved by remember { mutableStateOf(false) }
    var actionDone by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    val haptics = rememberSparkHaptics()
    val scope = rememberCoroutineScope()

    val topAction = remember(savedCards, fallbackActionLine) {
        savedCards.firstOrNull { it.actionLine.isNotBlank() }?.actionLine
            ?: fallbackActionLine?.takeIf { it.isNotBlank() }
    }

    // 3-stage self-drawing finite seal (dial -> glow -> 8-point Spark star)
    val sealProgress = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val contentTranslateY = remember { Animatable(18f) }
    val holdStampProgress = remember { Animatable(0f) }

    val closingScale by animateFloatAsState(
        targetValue = if (isClosing) 0.95f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "doneCloseScale"
    )
    val closingAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0.25f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "doneCloseAlpha"
    )

    LaunchedEffect(Unit) {
        sealProgress.animateTo(
            targetValue = 0.38f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        sealProgress.animateTo(
            targetValue = 0.72f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
        sealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        contentTranslateY.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .statusBarsPadding()
            .navigationBarsPadding()
            .graphicsLayer {
                scaleX = closingScale
                scaleY = closingScale
                alpha = closingAlpha
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = SparkSpacing.pageGutter,
                    end = SparkSpacing.pageGutter,
                    top = 20.dp,
                    bottom = bottomNavClearance
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            FiniteSealEmblem(
                progress = sealProgress.value,
                modifier = Modifier.size(96.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = contentTranslateY.value
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "SESSION COMPLETE",
                    style = SparkType.kicker,
                    color = SparkPalette.Amber
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "You're done.",
                    style = SparkType.homeHeadline,
                    color = SparkPalette.OnPage,
                    modifier = Modifier.semantics { heading() }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when (reason) {
                        FinishReason.CARD_LIMIT -> "You hit your planned reading limit. Clean stop."
                        FinishReason.TIME_LIMIT -> "Time's up for this focus session."
                        else -> "You digested the entire stack of ideas."
                    },
                    style = SparkType.body,
                    color = SparkPalette.OnPageDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Calm Session Receipt
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = SparkShapes.card,
                    color = SparkPalette.Raise1,
                    border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReceiptStat(
                                value = "$seenCount read",
                                caption = "Cards",
                                accent = false
                            )
                            ReceiptDivider()
                            ReceiptStat(
                                value = "${elapsedMinutes.coerceAtLeast(1)}m",
                                caption = "Focus",
                                accent = false
                            )
                            ReceiptDivider()
                            ReceiptStat(
                                value = "${savedCards.size} saved",
                                caption = "Kept",
                                accent = savedCards.isNotEmpty()
                            )
                        }

                        if (!topTopic.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(SparkPalette.Line.copy(alpha = 0.55f))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "MAIN THREAD · ",
                                    style = SparkType.kicker,
                                    color = SparkPalette.Muted
                                )
                                Text(
                                    text = topTopic,
                                    style = SparkType.meta,
                                    color = SparkPalette.Sand,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Commitment Card (saved action or fallback from seen cards)
                if (topAction != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = SparkShapes.card,
                        color = SparkPalette.Raise2,
                        border = BorderStroke(
                            1.dp,
                            if (actionDone) SparkPalette.Teal.copy(alpha = 0.55f)
                            else SparkPalette.Line.copy(alpha = 0.8f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (actionDone) SparkPalette.Teal else SparkPalette.Amber)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "YOUR EXPERIMENT TODAY",
                                    style = SparkType.kicker,
                                    color = if (actionDone) SparkPalette.Teal else SparkPalette.Amber
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = topAction,
                                style = SparkType.body,
                                color = SparkPalette.OnPage
                            )
                            Spacer(Modifier.height(12.dp))

                            // Tactile hold-to-stamp or tap-accessible commitment pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(SparkShapes.slab)
                                    .background(
                                        if (actionDone) SparkPalette.TealContainer
                                        else SparkPalette.Raise3
                                    )
                                    .border(
                                        1.dp,
                                        if (actionDone) SparkPalette.Teal.copy(alpha = 0.6f)
                                        else SparkPalette.Line,
                                        SparkShapes.slab
                                    )
                                    .pointerInput(actionDone) {
                                        detectTapGestures(
                                            onTap = {
                                                val next = !actionDone
                                                actionDone = next
                                                if (next) haptics.confirm() else haptics.tick()
                                                scope.launch {
                                                    holdStampProgress.snapTo(if (next) 1f else 0f)
                                                }
                                            },
                                            onPress = {
                                                if (!actionDone) {
                                                    val fillJob = scope.launch {
                                                        holdStampProgress.animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = tween(durationMillis = 550)
                                                        )
                                                        actionDone = true
                                                        haptics.confirm()
                                                    }
                                                    try {
                                                        tryAwaitRelease()
                                                    } finally {
                                                        if (!actionDone) {
                                                            fillJob.cancel()
                                                            scope.launch {
                                                                holdStampProgress.animateTo(
                                                                    0f,
                                                                    animationSpec = tween(140)
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    tryAwaitRelease()
                                                }
                                            }
                                        )
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Checkbox
                                        stateDescription = if (actionDone) "Committed" else "Not committed"
                                        contentDescription = if (actionDone) {
                                            "Committed to do this today"
                                        } else {
                                            "Commit to this action today"
                                        }
                                        onClick {
                                            actionDone = !actionDone
                                            if (actionDone) haptics.confirm() else haptics.tick()
                                            true
                                        }
                                    }
                            ) {
                                if (!actionDone && holdStampProgress.value > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(holdStampProgress.value.coerceIn(0f, 1f))
                                            .matchParentSize()
                                            .background(SparkPalette.Amber.copy(alpha = 0.22f))
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (actionDone) {
                                        AnimatedCheckGlyph(
                                            visible = true,
                                            color = SparkPalette.Teal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (actionDone) {
                                            "Committed to do this today"
                                        } else {
                                            "Commit to this action today"
                                        },
                                        style = SparkType.meta,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (actionDone) SparkPalette.OnTealContainer else SparkPalette.OnPage
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Saved Cards Accordion
                if (savedCards.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(SparkShapes.slab)
                            .background(SparkPalette.Raise1)
                            .border(1.dp, SparkPalette.Line.copy(alpha = 0.65f), SparkShapes.slab)
                            .sparkPress(
                                onClick = {
                                    showSaved = !showSaved
                                    haptics.tick()
                                },
                                shape = SparkShapes.slab,
                                role = Role.Button,
                                stateDescription = if (showSaved) "Expanded" else "Collapsed"
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showSaved) "Hide saved ideas" else "Review saved ideas (${savedCards.size})",
                                style = SparkType.meta,
                                color = SparkPalette.OnPage
                            )
                            Text(
                                text = if (showSaved) "▲" else "▼",
                                style = SparkType.compactMeta,
                                color = SparkPalette.Muted
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSaved,
                        enter = fadeIn(tween(SparkMotion.FadeInMs)) + expandVertically(),
                        exit = fadeOut(tween(SparkMotion.FadeOutMs)) + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            savedCards.forEach { card ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "★",
                                        style = SparkType.meta,
                                        color = SparkPalette.Amber,
                                        modifier = Modifier.padding(top = 2.dp, end = 8.dp)
                                    )
                                    Column {
                                        Text(
                                            text = card.title,
                                            style = SparkType.meta,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SparkPalette.OnPage
                                        )
                                        if (card.actionLine.isNotBlank()) {
                                            Text(
                                                text = card.actionLine,
                                                style = SparkType.compactMeta,
                                                color = SparkPalette.OnPageDim
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onReadAgain()
                    },
                    enabled = deckRefreshState !is DeckRefreshState.Refreshing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = SparkShapes.pill,
                    border = BorderStroke(1.dp, SparkPalette.Line),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SparkPalette.OnPage
                    )
                ) {
                    if (deckRefreshState is DeckRefreshState.Refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = SparkPalette.Amber
                        )
                        Spacer(Modifier.width(9.dp))
                    }
                    Text(
                        text = if (deckRefreshState is DeckRefreshState.Refreshing) {
                            "Refreshing your deck…"
                        } else {
                            "Read this deck again"
                        },
                        style = SparkType.meta,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }

                when (val refresh = deckRefreshState) {
                    is DeckRefreshState.Failed -> Text(
                        text = refresh.message,
                        style = SparkType.meta,
                        color = SparkPalette.Clay,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    is DeckRefreshState.NoCards -> Text(
                        text = "No cards are available to read again right now.",
                        style = SparkType.meta,
                        color = SparkPalette.OnPageDim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        isClosing = true
                        haptics.confirm()
                        onCloseApp()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = SparkShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkPalette.Amber,
                        contentColor = SparkPalette.OnAmber
                    )
                ) {
                    Text(
                        text = "Close app",
                        style = SparkType.meta,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Finite by design · No infinite feed · You're in control",
                    style = SparkType.compactMeta,
                    color = SparkPalette.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ReceiptStat(
    value: String,
    caption: String,
    accent: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = SparkType.meta.tabular(),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = if (accent) SparkPalette.Amber else SparkPalette.OnPage
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = caption,
            style = SparkType.compactMeta,
            color = SparkPalette.Muted
        )
    }
}

@Composable
private fun ReceiptDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(SparkPalette.Line.copy(alpha = 0.65f))
    )
}
