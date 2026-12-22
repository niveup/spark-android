package com.spark.app.feed

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.spark.app.audio.AudioPlayerBox
import com.spark.app.audio.TtsHelper
import com.spark.app.data.Card
import com.spark.app.sync.InteractionSync
import com.spark.app.sync.StateEvents
import com.spark.app.ui.OfflineConnectivityButton
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.tabular
import kotlinx.coroutines.delay

private const val MIN_DWELL_MS = 700L
private const val MAX_DWELL_MS = 10 * 60 * 1000L
private const val TIME_TICK_MS = 5_000L

private data class LastShown(val cardId: String, val atMs: Long)

@Composable
fun FeedScreen(
    state: FeedState,
    cards: List<Card>,
    cardLimit: Int,
    minuteLimit: Int,
    startedAtElapsedMs: Long,
    tts: TtsHelper,
    sync: InteractionSync,
    player: AudioPlayerBox?,
    onOpenAudioPlayer: () -> Unit,
    onSessionFinished: (FinishReason) -> Unit,
    onCloseApp: () -> Unit,
    /** Phase 7: deck came from the Room cache (server unreachable). */
    offline: Boolean = false,
    /** Short notice shown while a saved card is opened in this deck. */
    openingLabel: String? = null,
    /** Re-fetch from the server after an offline deck (tap on the pill). */
    onRetry: (() -> Unit)? = null,
    deckRefreshState: DeckRefreshState = DeckRefreshState.Idle,
    onReadDeckAgain: () -> Unit = {},
    hasMore: Boolean = false,
    onZenModeChange: (Boolean) -> Unit = {},
    bottomNavClearance: Dp = 84.dp,
    isActive: Boolean = true
) {
    val sparkHaptics = rememberSparkHaptics()

    // Enforce finite cardLimit and keep the session deck stable against background pagination updates.
    val effectiveCardLimit = if (cardLimit > 0) cardLimit.coerceAtLeast(1) else Int.MAX_VALUE
    val sessionCards = remember(startedAtElapsedMs) { mutableStateListOf<Card>() }
    LaunchedEffect(cards, effectiveCardLimit) {
        if (sessionCards.isEmpty()) {
            sessionCards.addAll(cards.take(effectiveCardLimit))
        } else if (sessionCards.size < effectiveCardLimit) {
            val existingIds = sessionCards.mapTo(HashSet()) { it.id }
            val remainingSlots = effectiveCardLimit - sessionCards.size
            val additions = cards.asSequence()
                .filter { it.id !in existingIds }
                .take(remainingSlots)
                .toList()
            if (additions.isNotEmpty()) {
                sessionCards.addAll(additions)
            }
        }
    }

    var elapsedMs by remember(startedAtElapsedMs) {
        mutableLongStateOf((SystemClock.elapsedRealtime() - startedAtElapsedMs).coerceAtLeast(0L))
    }
    var lastShown by remember(startedAtElapsedMs) { mutableStateOf<LastShown?>(null) }

    // Enforce finite minuteLimit while the session is active and visible.
    LaunchedEffect(startedAtElapsedMs, minuteLimit, state.done, isActive) {
        if (state.done || !isActive) return@LaunchedEffect
        while (!state.done) {
            val nowElapsed = (SystemClock.elapsedRealtime() - startedAtElapsedMs).coerceAtLeast(0L)
            elapsedMs = nowElapsed
            if (minuteLimit > 0 && nowElapsed >= minuteLimit * 60_000L) {
                recordCurrentDwell(lastShown, sync)
                state.finish(FinishReason.TIME_LIMIT)
                break
            }
            delay(TIME_TICK_MS)
        }
    }

    DisposableEffect(Unit) {
        onDispose { onZenModeChange(false) }
    }

    Crossfade(
        targetState = state.done,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "feedScreenCrossfade"
    ) { isDone ->
        if (isDone) {
            val reason = state.finishReason
            LaunchedEffect(reason) {
                onZenModeChange(false)
                if (reason != null) onSessionFinished(reason)
            }
            val seenCardsSnapshot = remember(state.maxReached, sessionCards.size) {
                if (state.maxReached < 0) emptyList()
                else sessionCards.take((state.maxReached + 1).coerceIn(0, sessionCards.size))
            }
            val elapsedMinutes = (elapsedMs / 60_000L).toInt().coerceAtLeast(1)
            val topTopic = remember(seenCardsSnapshot) {
                seenCardsSnapshot
                    .map { it.topic.trim() }
                    .filter { it.isNotBlank() }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
            }
            val fallbackActionLine = remember(seenCardsSnapshot) {
                seenCardsSnapshot.firstOrNull { it.actionLine.isNotBlank() }?.actionLine
            }

            DoneScreen(
                reason = reason,
                seenCount = state.seenCount,
                savedCards = cards.filter { state.saved.contains(it.id) },
                onCloseApp = onCloseApp,
                onReadAgain = onReadDeckAgain,
                deckRefreshState = deckRefreshState,
                elapsedMinutes = elapsedMinutes,
                topTopic = topTopic,
                fallbackActionLine = fallbackActionLine,
                bottomNavClearance = bottomNavClearance
            )
        } else if (sessionCards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SparkPalette.Page)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { sessionCards.size })
            val seenRecordedIds = remember(startedAtElapsedMs) { HashSet<String>() }
            var previousSettledPage by remember(startedAtElapsedMs) { mutableIntStateOf(0) }
            var zenMode by remember(startedAtElapsedMs) { mutableStateOf(false) }
            var hasSwipedFirstCard by remember(startedAtElapsedMs) { mutableStateOf(false) }

            val chromeAlphaState = animateFloatAsState(
                targetValue = if (zenMode) 0f else 1f,
                animationSpec = tween(
                    durationMillis = if (zenMode) SparkMotion.FadeOutMs else SparkMotion.FadeInMs
                ),
                label = "feedChromeAlpha"
            )

            // Reset Zen Mode and stop speech as soon as page changes. Observed in a
            // coroutine (snapshotFlow) so page changes never recompose FeedScreen.
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }.collect { page ->
                    tts.stop()
                    if (zenMode) {
                        zenMode = false
                        onZenModeChange(false)
                    }
                    if (page > 0) {
                        hasSwipedFirstCard = true
                    }
                }
            }

            // Record dwell, seen events, and settle haptics on settledPage (never mid-fling).
            LaunchedEffect(pagerState, sessionCards.size) {
                snapshotFlow { pagerState.settledPage }.collect { page ->
                    if (page != previousSettledPage) {
                        sparkHaptics.tick()
                        previousSettledPage = page
                    }
                    if (page > 0) {
                        hasSwipedFirstCard = true
                    }
                    state.onPageSettled(page)
                    val card = sessionCards.getOrNull(page)
                    if (card != null) {
                        val previous = lastShown
                        if (previous != null && previous.cardId != card.id) {
                            val dwellMs = (SystemClock.elapsedRealtime() - previous.atMs).coerceAtMost(MAX_DWELL_MS)
                            if (dwellMs >= MIN_DWELL_MS) sync.record(StateEvents.dwell(previous.cardId, dwellMs))
                        }
                        if (seenRecordedIds.add(card.id)) {
                            sync.record(StateEvents.seen(card.id))
                        }
                        lastShown = LastShown(card.id, SystemClock.elapsedRealtime())
                    }
                }
            }

            // Detect upward swipe/fling past the final card to finish cleanly into DoneScreen.
            var bottomPullPx by remember { mutableFloatStateOf(0f) }
            val swipeFinishThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
            val finishReasonForEnd = if (cardLimit in 1 until cards.size || (!hasMore && cardLimit > 0 && sessionCards.size >= cardLimit && cards.size > sessionCards.size)) {
                FinishReason.CARD_LIMIT
            } else {
                FinishReason.STACK_DONE
            }
            val endOfDeckNestedScroll = remember(
                pagerState,
                sessionCards.size,
                swipeFinishThresholdPx,
                finishReasonForEnd
            ) {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        val atFinalCard = sessionCards.isNotEmpty() &&
                            pagerState.settledPage == sessionCards.lastIndex &&
                            pagerState.currentPage == sessionCards.lastIndex
                        if (atFinalCard && source == NestedScrollSource.UserInput) {
                            if (available.y < 0f) {
                                bottomPullPx += -available.y
                                if (bottomPullPx >= swipeFinishThresholdPx) {
                                    bottomPullPx = 0f
                                    sparkHaptics.confirm()
                                    recordCurrentDwell(lastShown, sync)
                                    state.finish(finishReasonForEnd)
                                }
                            } else if (available.y > 0f) {
                                bottomPullPx = (bottomPullPx - available.y).coerceAtLeast(0f)
                            }
                        } else {
                            bottomPullPx = 0f
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        val atFinalCard = sessionCards.isNotEmpty() &&
                            pagerState.settledPage == sessionCards.lastIndex &&
                            pagerState.currentPage == sessionCards.lastIndex
                        if (atFinalCard && (bottomPullPx > swipeFinishThresholdPx * 0.45f || available.y < -1200f)) {
                            bottomPullPx = 0f
                            sparkHaptics.confirm()
                            recordCurrentDwell(lastShown, sync)
                            state.finish(finishReasonForEnd)
                        } else {
                            bottomPullPx = 0f
                        }
                        return Velocity.Zero
                    }
                }
            }

            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = 500f
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SparkPalette.Page)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = bottomNavClearance)
            ) {
                // Top Chrome: Segmented Progress Bar + Calm Session Pill + Opening Notice + Screen-level Offline Button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .graphicsLayer { alpha = chromeAlphaState.value }
                ) {
                    SessionProgressBar(
                        pagerState = pagerState,
                        total = sessionCards.size
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SessionPill(
                                pagerState = pagerState,
                                total = sessionCards.size,
                                minuteLimit = minuteLimit,
                                elapsedMs = { elapsedMs }
                            )

                            AnimatedVisibility(
                                visible = !openingLabel.isNullOrBlank(),
                                enter = fadeIn(tween(SparkMotion.FadeInMs)),
                                exit = fadeOut(tween(SparkMotion.FadeOutMs))
                            ) {
                                Surface(
                                    shape = SparkShapes.pill,
                                    color = SparkPalette.Amber.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SparkPalette.Amber.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = openingLabel.orEmpty(),
                                        style = SparkType.compactMeta,
                                        color = SparkPalette.Amber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (offline) {
                            Spacer(Modifier.width(8.dp))
                            OfflineConnectivityButton(
                                onRetry = onRetry ?: {},
                                modifier = Modifier.size(48.dp),
                                description = "Offline. Tap to retry."
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(endOfDeckNestedScroll)
                ) {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        flingBehavior = flingBehavior,
                        key = { index -> sessionCards[index].id },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val card = sessionCards[page]

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pageOffset =
                                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                    val scale = 1f - (absOffset * 0.015f)
                                    val isTopBound = page == 0 && pagerState.currentPage == 0 &&
                                        pagerState.currentPageOffsetFraction < 0f
                                    val isBottomBound = page == sessionCards.lastIndex &&
                                        pagerState.currentPage == sessionCards.lastIndex &&
                                        pagerState.currentPageOffsetFraction > 0f
                                    val overscrollDamping = if (isTopBound || isBottomBound) {
                                        val fraction = pagerState.currentPageOffsetFraction
                                        val sign = if (fraction > 0f) 1f else -1f
                                        sign * kotlin.math.sqrt(kotlin.math.abs(fraction)) * 0.32f
                                    } else {
                                        0f
                                    }

                                    scaleX = scale
                                    scaleY = if (isTopBound || isBottomBound) {
                                        scale * (1f - kotlin.math.abs(overscrollDamping) * 0.06f)
                                    } else {
                                        scale
                                    }
                                    alpha = 1f - (absOffset * 0.08f)
                                    translationY = if (overscrollDamping != 0f) {
                                        -overscrollDamping * size.height * 0.18f
                                    } else {
                                        pageOffset * size.height * 0.02f
                                    }
                                }
                        ) {
                            CardView(
                                card = card,
                                counter = "${page + 1}/${sessionCards.size}",
                                tts = tts,
                                state = state,
                                sync = sync,
                                player = player,
                                onOpenAudioPlayer = onOpenAudioPlayer,
                                showFinish = page == sessionCards.lastIndex,
                                onFinish = {
                                    recordCurrentDwell(lastShown, sync)
                                    state.finish(finishReasonForEnd)
                                },
                                offline = offline,
                                openingLabel = openingLabel,
                                onRetryOffline = onRetry,
                                onZenModeChange = { active ->
                                    zenMode = active
                                    onZenModeChange(active)
                                }
                            )
                        }
                    }

                    // Subtle first-card swipe hint that fades out once card 1 is swiped
                    FirstCardSwipeHint(
                        pagerState = pagerState,
                        hasSwipedFirstCard = hasSwipedFirstCard,
                        zenMode = zenMode,
                        sessionSize = sessionCards.size,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}

private fun recordCurrentDwell(lastShown: LastShown?, sync: InteractionSync) {
    if (lastShown == null) return
    val dwellMs = (SystemClock.elapsedRealtime() - lastShown.atMs).coerceAtMost(MAX_DWELL_MS)
    if (dwellMs >= MIN_DWELL_MS) sync.record(StateEvents.dwell(lastShown.cardId, dwellMs))
}

/**
 * Reads [PagerState.currentPage] in its own small composable so page swipes only
 * recompose the progress bar instead of the whole feed screen and pager pages.
 */
@Composable
private fun SessionProgressBar(
    pagerState: PagerState,
    total: Int,
    modifier: Modifier = Modifier
) {
    TopSegmentedProgressBar(
        total = total,
        filled = pagerState.currentPage + 1,
        modifier = modifier
    )
}

@Composable
private fun SessionPill(
    pagerState: PagerState,
    total: Int,
    minuteLimit: Int,
    elapsedMs: () -> Long
) {
    val remainingMin = if (minuteLimit > 0) {
        val remainingMs = (minuteLimit * 60_000L - elapsedMs()).coerceAtLeast(0L)
        ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    } else {
        0
    }
    val sessionPillText = if (minuteLimit > 0) {
        "${pagerState.currentPage + 1} / $total · ${remainingMin}m left"
    } else {
        "${pagerState.currentPage + 1} / $total"
    }
    Surface(
        shape = SparkShapes.pill,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.6f))
    ) {
        Text(
            text = sessionPillText,
            style = SparkType.compactMeta.tabular(),
            color = SparkPalette.OnPageDim,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FirstCardSwipeHint(
    pagerState: PagerState,
    hasSwipedFirstCard: Boolean,
    zenMode: Boolean,
    sessionSize: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !hasSwipedFirstCard &&
            pagerState.currentPage == 0 &&
            !zenMode &&
            sessionSize > 1,
        enter = fadeIn(tween(SparkMotion.FadeInMs)),
        exit = fadeOut(tween(SparkMotion.FadeOutMs)),
        modifier = modifier
    ) {
        Surface(
            shape = SparkShapes.pill,
            color = SparkPalette.Ink.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.45f))
        ) {
            Text(
                text = "↑ Swipe up for next",
                style = SparkType.compactMeta,
                color = SparkPalette.Muted,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
