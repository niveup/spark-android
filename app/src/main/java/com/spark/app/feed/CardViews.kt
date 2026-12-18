package com.spark.app.feed

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.spark.app.BuildConfig
import com.spark.app.R
import com.spark.app.audio.AudioPlayerBox
import com.spark.app.audio.TtsHelper
import com.spark.app.audio.formatMinSec
import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.sync.InteractionSync
import com.spark.app.sync.StateEvents
import com.spark.app.ui.theme.AnimatedCheckGlyph
import com.spark.app.ui.theme.CardAtmosphere
import com.spark.app.ui.theme.CoverTier
import com.spark.app.ui.theme.EqualizerBars
import com.spark.app.ui.theme.MorphingPlayPauseGlyph
import com.spark.app.ui.theme.OrnamentalDivider
import com.spark.app.ui.theme.ProceduralBookCover
import com.spark.app.ui.theme.SparkFont
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkStarGlyph
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.atmosphere
import com.spark.app.ui.theme.cardTypeIconRes
import com.spark.app.ui.theme.editorialAtmosphere
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import com.spark.app.ui.theme.topicIconRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 51-bar waveform coordinates extracted from Main.dc.html:
 * viewBox: 0 0 308 44, each element is Triple(x, y1, y2).
 */
private val WAVEFORM_BARS = listOf(
    Triple(3f, 17f, 27f),
    Triple(9f, 16f, 28f),
    Triple(15f, 13f, 31f),
    Triple(21f, 16f, 28f),
    Triple(27f, 16f, 28f),
    Triple(33f, 16f, 28f),
    Triple(39f, 16f, 28f),
    Triple(45f, 14f, 30f),
    Triple(51f, 17f, 27f),
    Triple(57f, 15f, 29f),
    Triple(63f, 14f, 30f),
    Triple(69f, 11f, 33f),
    Triple(75f, 8f, 36f),
    Triple(81f, 5f, 39f),
    Triple(87f, 8f, 36f),
    Triple(93f, 10f, 34f),
    Triple(99f, 12f, 32f),
    Triple(105f, 15f, 29f),
    Triple(111f, 12f, 32f),
    Triple(117f, 10f, 34f),
    Triple(123f, 6f, 38f),
    Triple(129f, 9f, 35f),
    Triple(135f, 7f, 37f),
    Triple(141f, 11f, 33f),
    Triple(147f, 14f, 30f),
    Triple(153f, 17f, 27f),
    Triple(159f, 16f, 28f),
    Triple(165f, 14f, 30f),
    Triple(171f, 17f, 27f),
    Triple(177f, 15f, 29f),
    Triple(183f, 14f, 30f),
    Triple(189f, 14f, 30f),
    Triple(195f, 13f, 31f),
    Triple(201f, 16f, 28f),
    Triple(207f, 18f, 26f),
    Triple(213f, 14f, 30f),
    Triple(219f, 9f, 35f),
    Triple(225f, 8f, 36f),
    Triple(231f, 7f, 37f),
    Triple(237f, 6f, 38f),
    Triple(243f, 8f, 36f),
    Triple(249f, 11f, 33f),
    Triple(255f, 13f, 31f),
    Triple(261f, 13f, 31f),
    Triple(267f, 12f, 32f),
    Triple(273f, 8f, 36f),
    Triple(279f, 8f, 36f),
    Triple(285f, 8f, 36f),
    Triple(291f, 10f, 34f),
    Triple(297f, 14f, 30f),
    Triple(303f, 13f, 31f)
)

/**
 * Segmented progress bar across the top of the Reels deck.
 * Active segment uses [SparkPalette.Amber], completed segments use [SparkPalette.OnPage] (0.78 alpha),
 * and remaining segments use [SparkPalette.Raise3].
 */
@Composable
fun TopSegmentedProgressBar(
    total: Int,
    filled: Int,
    modifier: Modifier = Modifier
) {
    if (total <= 0) return

    val segmentCount = total.coerceIn(1, 24)
    val filledCount = remember(filled, total, segmentCount) {
        if (total <= 24) {
            filled.coerceIn(1, segmentCount)
        } else {
            kotlin.math.round((filled.toFloat() / total.toFloat()) * segmentCount)
                .toInt()
                .coerceIn(1, segmentCount)
        }
    }
    val activeIndex = (filledCount - 1).coerceIn(0, segmentCount - 1)
    val completedColor = SparkPalette.OnPage.copy(alpha = 0.78f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .semantics {
                contentDescription = "Card $filled of $total"
            }
    ) {
        val gapPx = 3.dp.toPx()
        val totalGapPx = gapPx * (segmentCount - 1)
        val segmentWidth = ((size.width - totalGapPx) / segmentCount).coerceAtLeast(2f)
        val radius = CornerRadius(size.height / 2f, size.height / 2f)

        for (index in 0 until segmentCount) {
            val left = index * (segmentWidth + gapPx)
            val color = when {
                index == activeIndex -> SparkPalette.Amber
                index < activeIndex -> completedColor
                else -> SparkPalette.Raise3
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = radius
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardView(
    card: Card,
    counter: String,
    tts: TtsHelper,
    state: FeedState,
    sync: InteractionSync,
    player: AudioPlayerBox?,
    onOpenAudioPlayer: () -> Unit,
    showFinish: Boolean,
    onFinish: () -> Unit,
    offline: Boolean = false,
    onRetryOffline: (() -> Unit)? = null,
    openingLabel: String? = null,
    onZenModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showWhy by remember(card.id) { mutableStateOf(false) }
    var showFullNote by remember(card.id) { mutableStateOf(false) }
    var showSharePreview by remember(card.id) { mutableStateOf(false) }
    var hasMoreText by remember(card.id) { mutableStateOf(false) }
    var ttsStartedHere by remember(card.id) { mutableStateOf(false) }
    var ttsLoadingHint by remember(card.id) { mutableStateOf(false) }

    val haptics = rememberSparkHaptics()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Derived per-card flags so only the affected card recomposes when interactions change.
    val saved by remember(card.id) { derivedStateOf { state.saved.contains(card.id) } }
    val liked by remember(card.id) { derivedStateOf { state.liked.contains(card.id) } }
    val disliked by remember(card.id) { derivedStateOf { state.disliked.contains(card.id) } }
    val isTtsSpeaking by tts.isSpeaking.collectAsStateWithLifecycle()

    LaunchedEffect(isTtsSpeaking) {
        if (!isTtsSpeaking) ttsStartedHere = false
    }
    LaunchedEffect(ttsLoadingHint) {
        if (ttsLoadingHint) {
            delay(1_800)
            ttsLoadingHint = false
        }
    }

    val doubleTapBurst = remember { Animatable(0f) }
    var tapBurstOffset by remember { mutableStateOf(Offset.Zero) }
    // Boolean gate keeps per-frame burst animation updates out of CardView composition.
    var burstVisible by remember { mutableStateOf(false) }

    val atmosphere = remember(card.type) { card.type.atmosphere() }
    val parsedBookTitle = remember(card.bookLine, card.source, card.topic) {
        card.bookLine?.let(::parseBookTitle)?.takeIf { it.isNotBlank() }
            ?: card.source.ifBlank { card.topic }
    }
    val parsedBookAuthor = remember(card.bookLine) {
        card.bookLine?.let(::parseBookAuthor).orEmpty()
    }
    val plainBody = remember(card.body) { cleanCardMarkdown(card.body) }
    val richBody = remember(card.body, atmosphere.accent) {
        formatCardAnnotatedString(card.body, atmosphere.accent)
    }
    val isAudioCard = card.type == CardType.AUDIO || !card.audioUrl.isNullOrBlank()
    val ttsScript = remember(card.id, card.type, card.title, plainBody, card.actionLine, parsedBookTitle) {
        if (card.type == CardType.QUOTE) {
            val quoteText = plainBody.trim('"', '\u201C', '\u201D')
            val attribution = parsedBookAuthor.ifBlank { parsedBookTitle }
            if (attribution.isNotBlank()) "$quoteText. By $attribution." else quoteText
        } else {
            buildString {
                append(card.title)
                if (plainBody.isNotBlank()) {
                    append(". ")
                    append(plainBody)
                }
                if (card.actionLine.isNotBlank()) {
                    append(". Try this today: ")
                    append(card.actionLine)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .pointerInput(card.id) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        tapBurstOffset = offset
                        // Double-tap likes without accidentally un-liking an already liked card.
                        if (!state.liked.contains(card.id)) {
                            state.toggleLike(card.id)
                            sync.record(StateEvents.rating(card.id, true))
                        }
                        haptics.confirm()
                        coroutineScope.launch {
                            burstVisible = true
                            doubleTapBurst.snapTo(0f)
                            doubleTapBurst.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(520, easing = FastOutSlowInEasing)
                            )
                            burstVisible = false
                        }
                    },
                    onLongPress = {
                        haptics.tick()
                        onZenModeChange(true)
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            onZenModeChange(false)
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(SparkShapes.heroCard)
                .editorialAtmosphere(
                    atmosphere = atmosphere,
                    cornerRadius = 24.dp,
                    showHalos = true,
                    showGrain = true
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header + Optional Mandatory Provenance Tag
                CardTopHeader(
                    card = card,
                    atmosphere = atmosphere,
                    bookTitle = parsedBookTitle,
                    bookAuthor = parsedBookAuthor,
                    onProvenanceClick = {
                        haptics.tick()
                        showWhy = true
                    }
                )

                // Center Editorial Stage (distinct per card type)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    when (card.type) {
                        CardType.QUOTE -> {
                            QuoteCenterStage(
                                card = card,
                                cleanQuote = plainBody.trim('"', '\u201C', '\u201D'),
                                authorLine = parsedBookAuthor.ifBlank { parsedBookTitle },
                                atmosphere = atmosphere,
                                saved = saved,
                                onToggleSave = {
                                    haptics.tick()
                                    state.toggleSave(card.id)
                                    sync.record(StateEvents.saved(card.id, !saved))
                                },
                                onOpenShare = {
                                    haptics.tick()
                                    showSharePreview = true
                                },
                                onOverflowDetected = { hasMoreText = true }
                            )
                        }

                        CardType.QUIZ -> {
                            QuizCenterStage(
                                card = card,
                                plainQuestion = plainBody,
                                atmosphere = atmosphere,
                                onAnswered = { correct ->
                                    sync.record(StateEvents.quiz(card.id, correct))
                                },
                                onShowFullQuestion = {
                                    haptics.tick()
                                    showFullNote = true
                                }
                            )
                        }

                        CardType.CHALLENGE -> {
                            ChallengeCenterStage(
                                card = card,
                                richBody = richBody,
                                atmosphere = atmosphere,
                                onOverflowDetected = { hasMoreText = true }
                            )
                        }

                        CardType.CONCEPT -> {
                            ConceptCenterStage(
                                card = card,
                                richBody = richBody,
                                atmosphere = atmosphere,
                                onOverflowDetected = { hasMoreText = true }
                            )
                        }

                        CardType.AUDIO -> {
                            AudioCenterStage(
                                card = card,
                                richBody = richBody,
                                atmosphere = atmosphere,
                                player = player,
                                onOpenAudioPlayer = onOpenAudioPlayer,
                                onOverflowDetected = { hasMoreText = true }
                            )
                        }

                        CardType.BOOK_IDEA, CardType.SUMMARY -> {
                            BookIdeaCenterStage(
                                card = card,
                                richBody = richBody,
                                atmosphere = atmosphere,
                                onOverflowDetected = { hasMoreText = true }
                            )
                        }
                    }

                    if (hasMoreText && card.type != CardType.QUIZ) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(SparkShapes.notchedTag)
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        showFullNote = true
                                    },
                                    shape = SparkShapes.notchedTag,
                                    role = Role.Button,
                                    contentDescription = "Read full note"
                                )
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Read full note →",
                                style = SparkType.meta,
                                fontWeight = FontWeight.SemiBold,
                                color = SparkPalette.Amber
                            )
                        }
                    }
                }

                // Bottom Region: Audio Transport (for Audio cards) + Optional Finish Cue + Thumb Action Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isAudioCard) {
                        AudioPlayerSection(
                            card = card,
                            player = player,
                            atmosphere = atmosphere
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    if (showFinish) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(SparkShapes.pill)
                                    .background(SparkPalette.Amber.copy(alpha = 0.14f))
                                    .border(1.dp, SparkPalette.Amber.copy(alpha = 0.35f), SparkShapes.pill)
                                    .sparkPress(
                                        onClick = {
                                            haptics.confirm()
                                            onFinish()
                                        },
                                        shape = SparkShapes.pill,
                                        role = Role.Button,
                                        contentDescription = "Finish this session"
                                    )
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "End of deck · Finish session →",
                                    style = SparkType.compactMeta,
                                    color = SparkPalette.Amber
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = ttsLoadingHint,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(160))
                    ) {
                        Text(
                            text = "Voice loading…",
                            style = SparkType.compactMeta,
                            color = SparkPalette.Muted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    ThumbActionBar(
                        saved = saved,
                        liked = liked,
                        disliked = disliked,
                        isTtsActive = ttsStartedHere && isTtsSpeaking,
                        onSave = {
                            if (!saved) haptics.confirm() else haptics.tick()
                            state.toggleSave(card.id)
                            sync.record(StateEvents.saved(card.id, !saved))
                        },
                        onLike = {
                            if (!liked) haptics.confirm() else haptics.tick()
                            state.toggleLike(card.id)
                            sync.record(StateEvents.rating(card.id, if (liked) null else true))
                        },
                        onDislike = {
                            if (!disliked) haptics.reject() else haptics.tick()
                            state.toggleDislike(card.id)
                            sync.record(StateEvents.rating(card.id, if (disliked) null else false))
                        },
                        onListenTts = {
                            haptics.tick()
                            val started = tts.toggle(ttsScript)
                            ttsStartedHere = started
                            if (!started && !tts.isReady) {
                                ttsLoadingHint = true
                            }
                        },
                        onInfo = {
                            haptics.tick()
                            showWhy = true
                        }
                    )
                }
            }
        }

        // Localized Double-Tap Spark / Heart Bloom at exact tap Offset
        if (burstVisible) {
            DoubleTapSparkBloom(
                origin = tapBurstOffset,
                progress = { doubleTapBurst.value }
            )
        }
    }

    if (showFullNote) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                tts.stop()
                showFullNote = false
            },
            sheetState = sheetState,
            shape = SparkShapes.sheetTop,
            containerColor = SparkPalette.Raise2,
            contentColor = SparkPalette.OnPage
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (parsedBookAuthor.isNotBlank()) {
                            "$parsedBookTitle · $parsedBookAuthor".uppercase()
                        } else {
                            parsedBookTitle.uppercase()
                        },
                        style = SparkType.kicker,
                        color = SparkPalette.Amber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(SparkShapes.pill)
                            .background(SparkPalette.Raise3)
                            .border(1.dp, SparkPalette.Line, SparkShapes.pill)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    val started = tts.toggle(ttsScript)
                                    ttsStartedHere = started
                                },
                                shape = SparkShapes.pill,
                                role = Role.Button,
                                contentDescription = "Listen to full note"
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EqualizerBars(
                                isPlaying = ttsStartedHere && isTtsSpeaking,
                                color = SparkPalette.Amber,
                                modifier = Modifier.size(width = 14.dp, height = 12.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ttsStartedHere && isTtsSpeaking) "Stop" else "Listen",
                                style = SparkType.compactMeta,
                                color = SparkPalette.OnPage
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = card.title,
                    style = SparkType.cardTitle,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    color = SparkPalette.OnPage
                )

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = richBody,
                        style = SparkType.body,
                        color = SparkPalette.OnPageDim
                    )
                    if (card.actionLine.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = SparkShapes.slab,
                            color = SparkPalette.Raise3,
                            border = BorderStroke(1.dp, SparkPalette.Line)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "TRY THIS TODAY",
                                    style = SparkType.kicker,
                                    color = SparkPalette.Amber
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = card.actionLine,
                                    style = SparkType.body,
                                    color = SparkPalette.OnPage
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        tts.stop()
                        coroutineScope.launch {
                            sheetState.hide()
                            showFullNote = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = SparkShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkPalette.Raise3,
                        contentColor = SparkPalette.OnPage
                    )
                ) {
                    Text("Close", style = SparkType.meta, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showSharePreview) {
        val shareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val cleanQuote = plainBody.trim('"', '\u201C', '\u201D')
        val attribution = parsedBookAuthor.ifBlank { parsedBookTitle }
        val sharePayload = remember(cleanQuote, attribution) {
            if (attribution.isNotBlank()) "“$cleanQuote”\n— $attribution" else "“$cleanQuote”"
        }
        ModalBottomSheet(
            onDismissRequest = { showSharePreview = false },
            sheetState = shareSheetState,
            shape = SparkShapes.sheetTop,
            containerColor = SparkPalette.Raise2,
            contentColor = SparkPalette.OnPage
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, bottom = 28.dp)
            ) {
                Text(
                    text = "SHARE QUOTE CARD",
                    style = SparkType.kicker,
                    color = SparkPalette.Amber
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SparkShapes.card)
                        .editorialAtmosphere(
                            atmosphere = CardType.QUOTE.atmosphere(),
                            cornerRadius = 20.dp,
                            showHalos = true,
                            showGrain = true
                        )
                        .padding(20.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "“$cleanQuote”",
                            fontFamily = SparkFont.Display,
                            fontStyle = FontStyle.Italic,
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                            color = SparkPalette.OnPage,
                            textAlign = TextAlign.Center
                        )
                        if (attribution.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            OrnamentalDivider(starColor = SparkPalette.Amber.copy(alpha = 0.65f))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = attribution,
                                style = SparkType.meta,
                                color = SparkPalette.Sand,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptics.confirm()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, sharePayload)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share quote"))
                        coroutineScope.launch {
                            shareSheetState.hide()
                            showSharePreview = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = SparkShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkPalette.Amber,
                        contentColor = SparkPalette.OnAmber
                    )
                ) {
                    Text("Share via…", style = SparkType.meta, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showWhy) {
        val whySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWhy = false },
            sheetState = whySheetState,
            shape = SparkShapes.sheetTop,
            containerColor = SparkPalette.Raise2,
            contentColor = SparkPalette.OnPage
        ) {
            WhyThisCardSheetContent(
                card = card,
                counter = counter,
                bookTitle = parsedBookTitle,
                bookAuthor = parsedBookAuthor,
                onClose = {
                    coroutineScope.launch {
                        whySheetState.hide()
                        showWhy = false
                    }
                }
            )
        }
    }
}

@Composable
private fun CardTopHeader(
    card: Card,
    atmosphere: CardAtmosphere,
    bookTitle: String,
    bookAuthor: String,
    onProvenanceClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (card.type) {
                CardType.BOOK_IDEA, CardType.SUMMARY, CardType.AUDIO -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            ProceduralBookCover(
                                title = bookTitle,
                                author = bookAuthor,
                                seedKey = card.bookLine ?: card.id,
                                tier = CoverTier.MICRO,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!card.coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(card.coverUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "$bookTitle cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bookTitle,
                                style = SparkType.meta,
                                fontWeight = FontWeight.SemiBold,
                                color = SparkPalette.OnPage,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bookAuthor.isNotBlank()) {
                                Text(
                                    text = bookAuthor,
                                    style = SparkType.compactMeta,
                                    color = SparkPalette.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = card.topic,
                                    style = SparkType.compactMeta,
                                    color = SparkPalette.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    NotchedTypeBadge(
                        label = if (card.type == CardType.AUDIO && !card.durationLabel.isNullOrBlank()) {
                            card.durationLabel
                        } else {
                            card.type.badgeLabel()
                        },
                        iconRes = cardTypeIconRes(card.type),
                        atmosphere = atmosphere
                    )
                }

                CardType.CONCEPT -> {
                    Row(
                        modifier = Modifier
                            .clip(SparkShapes.notchedTag)
                            .background(atmosphere.pillBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(topicIconRes(card.topic)),
                            contentDescription = null,
                            tint = atmosphere.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "CONCEPT · ${card.topic.uppercase()}",
                            style = SparkType.kicker,
                            color = atmosphere.pillText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                CardType.CHALLENGE -> {
                    NotchedTypeBadge(
                        label = "DAILY CHALLENGE",
                        iconRes = cardTypeIconRes(CardType.CHALLENGE),
                        atmosphere = atmosphere
                    )
                    Text(
                        text = card.topic.uppercase(),
                        style = SparkType.kicker,
                        color = SparkPalette.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                CardType.QUIZ -> {
                    NotchedTypeBadge(
                        label = "QUICK CHECK · ${card.topic.uppercase()}",
                        iconRes = cardTypeIconRes(CardType.QUIZ),
                        atmosphere = atmosphere
                    )
                    Spacer(Modifier.width(8.dp))
                }

                CardType.QUOTE -> {
                    NotchedTypeBadge(
                        label = card.topic.uppercase(),
                        iconRes = cardTypeIconRes(CardType.QUOTE),
                        atmosphere = atmosphere
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }
        }

        // Mandatory provenance tag when card is AI-written and unverified (AGENTS.md §1.7)
        if (card.aiGenerated && !card.grounded) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .sparkPress(
                        onClick = onProvenanceClick,
                        shape = SparkShapes.notchedTag,
                        role = Role.Button,
                        contentDescription = "AI-written, unverified. Tap to learn why you're seeing this card."
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .clip(SparkShapes.notchedTag)
                        .background(SparkPalette.Raise3.copy(alpha = 0.88f))
                        .border(1.dp, SparkPalette.Outline.copy(alpha = 0.45f), SparkShapes.notchedTag)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "AI-written · unverified",
                        style = SparkType.compactMeta,
                        color = SparkPalette.Sand
                    )
                }
            }
        }
    }
}

@Composable
private fun NotchedTypeBadge(
    label: String,
    iconRes: Int,
    atmosphere: CardAtmosphere
) {
    Row(
        modifier = Modifier
            .clip(SparkShapes.notchedTag)
            .background(atmosphere.pillBg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = atmosphere.pillText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = SparkType.kicker,
            color = atmosphere.pillText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BookIdeaCenterStage(
    card: Card,
    richBody: AnnotatedString,
    atmosphere: CardAtmosphere,
    onOverflowDetected: () -> Unit
) {
    Text(
        text = card.title,
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        color = SparkPalette.OnPage,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )

    Spacer(Modifier.height(10.dp))
    OrnamentalDivider(starColor = atmosphere.accent.copy(alpha = 0.65f))
    Spacer(Modifier.height(10.dp))

    Text(
        text = richBody,
        style = SparkType.body,
        color = SparkPalette.OnPageDim,
        overflow = TextOverflow.Ellipsis,
        maxLines = 9,
        onTextLayout = { if (it.hasVisualOverflow) onOverflowDetected() }
    )

    if (card.actionLine.isNotBlank()) {
        Spacer(Modifier.height(14.dp))
        TryThisTodayDrawer(
            cardId = card.id,
            actionLine = card.actionLine,
            accent = atmosphere.accent
        )
    }
}

@Composable
private fun ConceptCenterStage(
    card: Card,
    richBody: AnnotatedString,
    atmosphere: CardAtmosphere,
    onOverflowDetected: () -> Unit
) {
    Text(
        text = card.title,
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        color = SparkPalette.OnPage,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )

    Spacer(Modifier.height(14.dp))

    // Mental-model breakdown slab with left accent rule
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SparkShapes.slab)
            .background(SparkPalette.Raise1.copy(alpha = 0.72f))
            .border(1.dp, SparkPalette.Line.copy(alpha = 0.5f), SparkShapes.slab)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 36.dp)
                .clip(SparkShapes.pill)
                .background(atmosphere.accent.copy(alpha = 0.8f))
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = richBody,
            style = SparkType.body,
            color = SparkPalette.OnPageDim,
            overflow = TextOverflow.Ellipsis,
            maxLines = 8,
            onTextLayout = { if (it.hasVisualOverflow) onOverflowDetected() }
        )
    }

    if (card.actionLine.isNotBlank()) {
        Spacer(Modifier.height(14.dp))
        TryThisTodayDrawer(
            cardId = card.id,
            actionLine = card.actionLine,
            accent = atmosphere.accent
        )
    }
}

@Composable
private fun QuoteCenterStage(
    card: Card,
    cleanQuote: String,
    authorLine: String,
    atmosphere: CardAtmosphere,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onOpenShare: () -> Unit,
    onOverflowDetected: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val context = LocalContext.current
    var highlighted by remember(card.id) { mutableStateOf(false) }
    var copied by remember(card.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    val quoteHighlightBg by animateColorAsState(
        targetValue = if (highlighted) SparkPalette.Amber.copy(alpha = 0.09f) else Color.Transparent,
        animationSpec = tween(200),
        label = "quoteHighlightBg"
    )
    val quoteHighlightBorder by animateColorAsState(
        targetValue = if (highlighted) SparkPalette.Amber.copy(alpha = 0.30f) else Color.Transparent,
        animationSpec = tween(200),
        label = "quoteHighlightBorder"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "“",
            fontFamily = SparkFont.Display,
            fontSize = 54.sp,
            lineHeight = 46.sp,
            color = SparkPalette.Amber
        )

        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SparkShapes.card)
                .background(quoteHighlightBg)
                .border(1.dp, quoteHighlightBorder, SparkShapes.card)
                .sparkPress(
                    onClick = {
                        haptics.tick()
                        highlighted = !highlighted
                    },
                    shape = SparkShapes.card,
                    squishScale = 0.99f,
                    role = Role.Button,
                    contentDescription = "Quote: $cleanQuote. Tap for copy and share options."
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = cleanQuote,
                fontFamily = SparkFont.Display,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Normal,
                fontSize = 21.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.2).sp,
                color = SparkPalette.OnPage,
                textAlign = TextAlign.Center,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                onTextLayout = { if (it.hasVisualOverflow) onOverflowDetected() }
            )
        }

        AnimatedVisibility(
            visible = highlighted,
            enter = fadeIn(tween(180)) + expandVertically(),
            exit = fadeOut(tween(140)) + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                QuoteQuickChip(
                    label = if (copied) "Copied ✓" else "Copy",
                    accent = copied,
                    onClick = {
                        val copyText = if (authorLine.isNotBlank()) "“$cleanQuote” — $authorLine" else "“$cleanQuote”"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("SPARK quote", copyText))
                        copied = true
                        haptics.confirm()
                    }
                )
                QuoteQuickChip(
                    label = "Share card",
                    accent = false,
                    onClick = onOpenShare
                )
                QuoteQuickChip(
                    label = if (saved) "Saved ✓" else "Save",
                    accent = saved,
                    onClick = onToggleSave
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        OrnamentalDivider(starColor = atmosphere.accent.copy(alpha = 0.65f))
        Spacer(Modifier.height(10.dp))

        if (authorLine.isNotBlank()) {
            Text(
                text = authorLine,
                style = SparkType.meta,
                color = SparkPalette.Sand,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuoteQuickChip(
    label: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(SparkShapes.pill)
            .background(if (accent) SparkPalette.Amber.copy(alpha = 0.16f) else SparkPalette.Raise2)
            .border(
                1.dp,
                if (accent) SparkPalette.Amber.copy(alpha = 0.55f) else SparkPalette.Line,
                SparkShapes.pill
            )
            .sparkPress(
                onClick = onClick,
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = label
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = SparkType.compactMeta,
            color = if (accent) SparkPalette.Amber else SparkPalette.OnPage
        )
    }
}

@Composable
private fun ChallengeCenterStage(
    card: Card,
    richBody: AnnotatedString,
    atmosphere: CardAtmosphere,
    onOverflowDetected: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val scope = rememberCoroutineScope()
    var committed by remember(card.id) { mutableStateOf(false) }
    var doneToday by remember(card.id) { mutableStateOf(false) }
    var tapHintVisible by remember(card.id) { mutableStateOf(false) }
    val holdProgress = remember(card.id) { Animatable(0f) }

    LaunchedEffect(tapHintVisible) {
        if (tapHintVisible) {
            delay(1_800)
            tapHintVisible = false
        }
    }

    Text(
        text = card.title,
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        color = SparkPalette.OnPage,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )

    Spacer(Modifier.height(12.dp))

    Text(
        text = richBody,
        style = SparkType.body,
        color = SparkPalette.OnPageDim,
        maxLines = 7,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.hasVisualOverflow) onOverflowDetected() }
    )

    if (card.actionLine.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = card.actionLine,
            style = SparkType.meta,
            color = SparkPalette.Sand
        )
    }

    Spacer(Modifier.height(18.dp))

    if (!committed) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(SparkShapes.pill)
                .background(SparkPalette.Raise2)
                .border(1.dp, SparkPalette.Amber.copy(alpha = 0.45f), SparkShapes.pill)
                .pointerInput(card.id) {
                    detectTapGestures(
                        onPress = {
                            val holdJob = scope.launch {
                                holdProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 1_500)
                                )
                                committed = true
                                haptics.confirm()
                            }
                            val released = try {
                                tryAwaitRelease()
                            } finally {
                                if (!committed) {
                                    holdJob.cancel()
                                    scope.launch {
                                        holdProgress.animateTo(0f, animationSpec = tween(180))
                                    }
                                }
                            }
                            if (released && !committed && holdProgress.value < 0.25f) {
                                tapHintVisible = true
                            }
                        }
                    )
                }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Hold 1.5 seconds to commit to this challenge"
                    onClick {
                        committed = true
                        haptics.confirm()
                        true
                    }
                }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 2.4.dp.toPx()
                        drawCircle(
                            color = SparkPalette.Line,
                            style = Stroke(width = stroke)
                        )
                        if (holdProgress.value > 0.01f) {
                            drawArc(
                                color = SparkPalette.Amber,
                                startAngle = -90f,
                                sweepAngle = 360f * holdProgress.value.coerceIn(0f, 1f),
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    SparkStarGlyph(
                        modifier = Modifier.size(10.dp),
                        color = SparkPalette.Amber
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when {
                        holdProgress.value > 0.05f -> "Keep holding…"
                        tapHintVisible -> "Hold 1.5s to commit"
                        else -> "Hold 1.5s to commit"
                    },
                    style = SparkType.meta,
                    fontWeight = FontWeight.SemiBold,
                    color = SparkPalette.OnPage
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(SparkShapes.pill)
                .background(SparkPalette.TealContainer)
                .border(1.dp, SparkPalette.Teal.copy(alpha = 0.6f), SparkShapes.pill)
                .sparkPress(
                    onClick = {
                        doneToday = !doneToday
                        if (doneToday) haptics.confirm() else haptics.tick()
                    },
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = if (doneToday) "Marked I did it" else "Committed. Tap when done."
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                AnimatedCheckGlyph(
                    visible = true,
                    color = SparkPalette.Teal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (doneToday) "✓ I did it" else "✓ Committed · I'll try this today",
                    style = SparkType.meta,
                    fontWeight = FontWeight.SemiBold,
                    color = SparkPalette.OnTealContainer
                )
            }
        }
    }
}

@Composable
private fun QuizCenterStage(
    card: Card,
    plainQuestion: String,
    atmosphere: CardAtmosphere,
    onAnswered: (Boolean) -> Unit,
    onShowFullQuestion: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val scope = rememberCoroutineScope()
    val quiz = card.quiz

    var selected by remember(card.id) { mutableStateOf<Int?>(null) }
    var questionOverflow by remember(card.id) { mutableStateOf(false) }
    val wrongShake = remember(card.id) { Animatable(0f) }

    Text(
        text = card.title,
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
        color = SparkPalette.OnPage,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )

    if (plainQuestion.isNotBlank() && plainQuestion != card.title) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = plainQuestion,
            style = SparkType.body,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = SparkPalette.OnPageDim,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (it.hasVisualOverflow) questionOverflow = true }
        )
        if (questionOverflow) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(SparkShapes.notchedTag)
                    .sparkPress(
                        onClick = onShowFullQuestion,
                        shape = SparkShapes.notchedTag,
                        role = Role.Button,
                        contentDescription = "Read full question"
                    )
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Read full question →",
                    style = SparkType.compactMeta,
                    color = SparkPalette.Amber
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    if (quiz == null) return

    quiz.options.forEachIndexed { index, option ->
        val label = ('A' + index).toString()
        val isAnswered = selected != null
        val isSelected = selected == index
        val isCorrectOption = index == quiz.correctIndex
        val isWrongSelected = isAnswered && isSelected && !isCorrectOption

        val containerColor = when {
            !isAnswered -> SparkPalette.Raise2
            isCorrectOption -> SparkPalette.TealContainer
            isWrongSelected -> SparkPalette.ClayContainer
            else -> SparkPalette.Raise1.copy(alpha = 0.65f)
        }
        val borderColor = when {
            !isAnswered -> SparkPalette.Line
            isCorrectOption -> SparkPalette.Teal.copy(alpha = 0.7f)
            isWrongSelected -> SparkPalette.Clay.copy(alpha = 0.75f)
            else -> SparkPalette.Line.copy(alpha = 0.45f)
        }
        val textColor = when {
            !isAnswered -> SparkPalette.OnPage
            isCorrectOption -> SparkPalette.OnTealContainer
            isWrongSelected -> SparkPalette.Clay
            else -> SparkPalette.Muted
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 7.dp)
                .graphicsLayer {
                    if (isWrongSelected) {
                        translationX = wrongShake.value.dp.toPx()
                    }
                }
                .defaultMinSize(minHeight = 48.dp)
                .clip(SparkShapes.slab)
                .background(containerColor)
                .border(1.dp, borderColor, SparkShapes.slab)
                .sparkPress(
                    enabled = !isAnswered,
                    onClick = {
                        if (selected == null) {
                            selected = index
                            val correct = index == quiz.correctIndex
                            onAnswered(correct)
                            if (correct) {
                                haptics.confirm()
                            } else {
                                haptics.reject()
                                scope.launch {
                                    wrongShake.snapTo(0f)
                                    wrongShake.animateTo(-10f, tween(45))
                                    wrongShake.animateTo(8f, tween(45))
                                    wrongShake.animateTo(-5f, tween(45))
                                    wrongShake.animateTo(3f, tween(45))
                                    wrongShake.animateTo(0f, tween(45))
                                }
                            }
                        }
                    },
                    shape = SparkShapes.slab,
                    role = Role.Button,
                    contentDescription = "Option $label: $option"
                )
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$label) $option",
                    style = SparkType.meta,
                    fontSize = 13.5.sp,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                if (isAnswered && isCorrectOption) {
                    Spacer(Modifier.width(8.dp))
                    AnimatedCheckGlyph(
                        visible = true,
                        color = SparkPalette.Teal,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (isWrongSelected) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "✗",
                        style = SparkType.meta,
                        color = SparkPalette.Clay
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = selected != null,
        enter = fadeIn(tween(SparkMotion.FadeInMs)) + expandVertically(),
        exit = fadeOut(tween(SparkMotion.FadeOutMs)) + shrinkVertically()
    ) {
        val answeredCorrectly = selected == quiz.correctIndex
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Text(
                text = quiz.explanation,
                style = SparkType.compactMeta,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = SparkPalette.OnPageDim,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(SparkShapes.notchedTag)
                    .background(
                        if (answeredCorrectly) SparkPalette.TealContainer
                        else SparkPalette.AmberContainer
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (answeredCorrectly) "✦ Next review in 3 days" else "↺ Back tomorrow",
                    style = SparkType.compactMeta,
                    color = if (answeredCorrectly) SparkPalette.OnTealContainer else SparkPalette.OnAmberContainer
                )
            }
        }
    }
}

@Composable
private fun AudioCenterStage(
    card: Card,
    richBody: AnnotatedString,
    atmosphere: CardAtmosphere,
    player: AudioPlayerBox?,
    onOpenAudioPlayer: () -> Unit,
    onOverflowDetected: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val url = card.audioUrl
    val resolvedUrl = remember(url) {
        if (url == null) null
        else if (url.startsWith("http://") || url.startsWith("https://")) url
        else "${BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
    }
    val playing by remember(player, url, resolvedUrl) {
        (player?.state ?: kotlinx.coroutines.flow.flowOf(com.spark.app.audio.AudioUi()))
            .map { ui -> (ui.url == url || ui.url == resolvedUrl) && ui.playing && !ui.failed }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        EqualizerBars(
            isPlaying = playing,
            color = SparkPalette.Amber,
            modifier = Modifier.size(width = 18.dp, height = 14.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (playing) "NOW PLAYING" else "AUDIO CHAPTER",
            style = SparkType.kicker,
            color = atmosphere.accent
        )
    }

    Text(
        text = card.title,
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp,
        color = SparkPalette.OnPage,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )

    Spacer(Modifier.height(10.dp))

    Text(
        text = richBody,
        style = SparkType.body,
        color = SparkPalette.OnPageDim,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.hasVisualOverflow) onOverflowDetected() }
    )

    Spacer(Modifier.height(12.dp))

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(SparkShapes.pill)
            .background(SparkPalette.Raise2)
            .border(1.dp, SparkPalette.Line, SparkShapes.pill)
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onOpenAudioPlayer()
                },
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = "Open full player"
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Open full player →",
            style = SparkType.meta,
            color = SparkPalette.Amber
        )
    }
}

@Composable
private fun TryThisTodayDrawer(
    cardId: String,
    actionLine: String,
    accent: Color
) {
    val haptics = rememberSparkHaptics()
    var expanded by remember(cardId) { mutableStateOf(true) }
    var tried by remember(cardId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SparkShapes.slab)
            .background(if (tried) SparkPalette.TealContainer.copy(alpha = 0.7f) else SparkPalette.Raise2)
            .border(
                1.dp,
                if (tried) SparkPalette.Teal.copy(alpha = 0.55f) else SparkPalette.Line,
                SparkShapes.slab
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp)
                .sparkPress(
                    onClick = {
                        haptics.tick()
                        expanded = !expanded
                    },
                    shape = SparkShapes.slab,
                    role = Role.Button,
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TRY THIS TODAY",
                style = SparkType.kicker,
                color = if (tried) SparkPalette.Teal else accent
            )
            Text(
                text = if (expanded) "Hide" else "Show",
                style = SparkType.compactMeta,
                color = SparkPalette.Muted
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(SparkMotion.FadeInMs)) + expandVertically(),
            exit = fadeOut(tween(SparkMotion.FadeOutMs)) + shrinkVertically()
        ) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = actionLine,
                    style = SparkType.body,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SparkPalette.OnPage,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(SparkShapes.pill)
                        .background(if (tried) SparkPalette.TealContainer else SparkPalette.Raise3)
                        .border(
                            1.dp,
                            if (tried) SparkPalette.Teal else SparkPalette.Line,
                            SparkShapes.pill
                        )
                        .sparkPress(
                            onClick = {
                                tried = !tried
                                if (tried) haptics.confirm() else haptics.tick()
                            },
                            shape = SparkShapes.pill,
                            role = Role.Checkbox,
                            stateDescription = if (tried) "Tried" else "Not tried",
                            contentDescription = if (tried) "Tried" else "Try this"
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (tried) {
                            AnimatedCheckGlyph(
                                visible = true,
                                color = SparkPalette.Teal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = if (tried) "Tried ✓" else "Try this",
                            style = SparkType.compactMeta,
                            color = if (tried) SparkPalette.OnTealContainer else SparkPalette.OnPage
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThumbActionBar(
    saved: Boolean,
    liked: Boolean,
    disliked: Boolean,
    isTtsActive: Boolean,
    onSave: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onListenTts: () -> Unit,
    onInfo: () -> Unit
) {
    val saveSweepAlpha by animateFloatAsState(
        targetValue = if (saved) 0.16f else 0f,
        animationSpec = tween(220),
        label = "saveSweepAlpha"
    )
    val savePopScale by animateFloatAsState(
        targetValue = if (saved) 1.08f else 1f,
        animationSpec = SparkMotion.bouncyMicro,
        label = "savePopScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Save with amber sweep & bouncy pop
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(SparkShapes.pill)
                .background(SparkPalette.Amber.copy(alpha = saveSweepAlpha))
                .graphicsLayer {
                    scaleX = savePopScale
                    scaleY = savePopScale
                }
                .sparkPress(
                    onClick = onSave,
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = "Save card",
                    stateDescription = if (saved) "Saved" else "Not saved"
                )
        ) {
            BookmarkGlyph(
                filled = saved,
                tint = if (saved) SparkPalette.Amber else SparkPalette.OnPageDim
            )
        }

        // Like
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(SparkShapes.pill)
                .sparkPress(
                    onClick = onLike,
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = "Like card",
                    stateDescription = if (liked) "Liked" else "Not liked"
                )
        ) {
            HeartGlyph(
                filled = liked,
                tint = if (liked) SparkPalette.Amber else SparkPalette.OnPageDim
            )
        }

        // Dislike
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(SparkShapes.pill)
                .sparkPress(
                    onClick = onDislike,
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = "Dislike card",
                    stateDescription = if (disliked) "Disliked" else "Not disliked"
                )
        ) {
            Icon(
                painter = painterResource(
                    if (disliked) R.drawable.ic_thumb_down_filled_24 else R.drawable.ic_thumb_down_24
                ),
                contentDescription = null,
                tint = if (disliked) SparkPalette.Clay else SparkPalette.Muted,
                modifier = Modifier.size(20.dp)
            )
        }

        // Listen (TTS) with live EqualizerBars while speaking
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(SparkShapes.pill)
                .background(if (isTtsActive) SparkPalette.Amber.copy(alpha = 0.14f) else Color.Transparent)
                .sparkPress(
                    onClick = onListenTts,
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = if (isTtsActive) "Stop listening" else "Listen to card",
                    stateDescription = if (isTtsActive) "Speaking" else "Off"
                )
        ) {
            if (isTtsActive) {
                EqualizerBars(
                    isPlaying = true,
                    color = SparkPalette.Amber,
                    modifier = Modifier.size(width = 18.dp, height = 14.dp)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_headphones_16),
                    contentDescription = null,
                    tint = SparkPalette.OnPageDim,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Why this? (Info)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(SparkShapes.pill)
                .sparkPress(
                    onClick = onInfo,
                    shape = SparkShapes.pill,
                    role = Role.Button,
                    contentDescription = "About this card"
                )
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = SparkPalette.Muted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DoubleTapSparkBloom(
    origin: Offset,
    progress: () -> Float
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress().coerceIn(0f, 1f)
            val alpha = 1f - p
            val ringScale = 0.4f + p * 1.4f
            val center = origin
            val ringRadius = 34.dp.toPx() * ringScale
            drawCircle(
                color = SparkPalette.Amber.copy(alpha = alpha * 0.75f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            // 4 tiny sparks radiating outward on diagonals
            val sparkDistance = 24.dp.toPx() + 30.dp.toPx() * p
            val sparkRadius = 2.6.dp.toPx() * (1f - p * 0.5f)
            for (i in 0 until 4) {
                val angle = (Math.PI / 4.0) + i * (Math.PI / 2.0)
                val sx = center.x + (sparkDistance * cos(angle)).toFloat()
                val sy = center.y + (sparkDistance * sin(angle)).toFloat()
                drawCircle(
                    color = SparkPalette.Amber.copy(alpha = alpha),
                    radius = sparkRadius,
                    center = Offset(sx, sy)
                )
            }
        }

        SparkStarGlyph(
            color = SparkPalette.Amber,
            modifier = Modifier
                .offset {
                    val p = progress().coerceIn(0f, 1f)
                    val halfPx = 24.dp.roundToPx()
                    IntOffset(
                        x = (origin.x.roundToInt() - halfPx),
                        y = (origin.y.roundToInt() - halfPx - (p * 26.dp.toPx()).roundToInt())
                    )
                }
                .size(48.dp)
                .graphicsLayer {
                    val p = progress().coerceIn(0f, 1f)
                    val starScale = 0.7f + p * 0.75f
                    alpha = 1f - p
                    scaleX = starScale
                    scaleY = starScale
                }
        )
    }
}

@Composable
private fun WhyThisCardSheetContent(
    card: Card,
    counter: String,
    bookTitle: String,
    bookAuthor: String,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, bottom = 28.dp)
    ) {
        Text(
            text = "WHY YOU'RE SEEING THIS",
            style = SparkType.kicker,
            color = SparkPalette.Amber
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "About this card",
            style = SparkType.cardTitle,
            color = SparkPalette.OnPage
        )
        Spacer(Modifier.height(12.dp))

        // Grounded vs AI chip
        Box(
            modifier = Modifier
                .clip(SparkShapes.notchedTag)
                .background(
                    if (card.grounded) SparkPalette.TealContainer
                    else SparkPalette.AmberContainer
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (card.grounded) {
                    "Grounded in source text ✓"
                } else {
                    "AI-written, unverified — treat as a lead, not a fact"
                },
                style = SparkType.compactMeta,
                color = if (card.grounded) SparkPalette.OnTealContainer else SparkPalette.OnAmberContainer
            )
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SparkShapes.slab,
            color = SparkPalette.Raise1,
            border = BorderStroke(1.dp, SparkPalette.Line)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Card $counter · ${card.type.badgeLabel()} · ${card.topic}",
                    style = SparkType.meta,
                    color = SparkPalette.OnPage
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (bookAuthor.isNotBlank()) "Book: $bookTitle — $bookAuthor" else "Source: ${card.source}",
                    style = SparkType.meta,
                    color = SparkPalette.OnPageDim
                )
                if (bookAuthor.isNotBlank() && card.source.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Origin: ${card.source}",
                        style = SparkType.compactMeta,
                        color = SparkPalette.Muted
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Picked for this finite deck because ${card.topic.lowercase()} matches your mix of spaced-repetition reminders, topic interests, and unseen cards.",
            style = SparkType.body,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = SparkPalette.OnPageDim
        )

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = SparkShapes.pill,
            colors = ButtonDefaults.buttonColors(
                containerColor = SparkPalette.Raise3,
                contentColor = SparkPalette.OnPage
            )
        ) {
            Text("Close", style = SparkType.meta, fontWeight = FontWeight.SemiBold)
        }
    }
}

private data class AudioPlaybackMeta(
    val url: String? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val failed: Boolean = false,
    val durationMs: Long = 0L
)

/**
 * Audio playback block with zero-recomposition position updates for the outer card.
 */
@Composable
private fun AudioPlayerSection(
    card: Card,
    player: AudioPlayerBox?,
    atmosphere: CardAtmosphere
) {
    val url = card.audioUrl ?: return
    val playerBox = player ?: return
    val haptics = rememberSparkHaptics()

    val meta by remember(playerBox) {
        playerBox.state
            .map { AudioPlaybackMeta(it.url, it.playing, it.buffering, it.failed, it.durationMs) }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = AudioPlaybackMeta())

    val resolvedUrl = remember(url) {
        if (url.startsWith("http://") || url.startsWith("https://")) url
        else "${BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
    }

    val isThis = meta.url == url || meta.url == resolvedUrl
    val isFailed = isThis && meta.failed
    val playing = isThis && meta.playing && !isFailed
    val isBuffering = isThis && meta.buffering && !isFailed
    val durationMs = if (isThis && meta.durationMs > 0) meta.durationMs
    else (card.durationLabel?.let { parseMinSecDuration(it) } ?: 46_000L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        // Leaf position collector: outer card does NOT recompose on 250ms ticks.
        AudioWaveformWithTimestamps(
            playerBox = playerBox,
            isThis = isThis,
            isPlaying = playing,
            durationMs = durationMs
        )

        Spacer(Modifier.height(6.dp))

        // Transport Controls Row: -15s | Play/Pause (48dp+) | +15s
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Seek15Button(
                forward = false,
                onClick = {
                    val cur = if (isThis) playerBox.state.value.positionMs else 0L
                    playerBox.seekTo((cur - 15_000L).coerceAtLeast(0L))
                }
            )

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .drawBehind {
                        drawCircle(
                            color = atmosphere.accent.copy(alpha = 0.4f),
                            radius = 27.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SparkPalette.Amber)
                        .sparkPress(
                            onClick = {
                                haptics.tick()
                                if (isThis && !isFailed) {
                                    playerBox.toggle()
                                } else {
                                    playerBox.playUrl(url, card.title)
                                }
                            },
                            shape = CircleShape,
                            role = Role.Button,
                            contentDescription = if (playing) "Pause audio" else "Play audio"
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = SparkPalette.OnAmber,
                            strokeWidth = 2.4.dp
                        )
                    } else {
                        MorphingPlayPauseGlyph(
                            isPlaying = playing,
                            color = SparkPalette.OnAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Seek15Button(
                forward = true,
                onClick = {
                    val cur = if (isThis) playerBox.state.value.positionMs else 0L
                    playerBox.seekTo((cur + 15_000L).coerceAtMost(durationMs))
                }
            )
        }
    }
}

@Composable
private fun AudioWaveformWithTimestamps(
    playerBox: AudioPlayerBox,
    isThis: Boolean,
    isPlaying: Boolean,
    durationMs: Long
) {
    val positionMs by remember(playerBox, isThis) {
        playerBox.state
            .map { if (isThis) it.positionMs else 0L }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0L)

    AudioWaveformScrubber(
        durationMs = durationMs,
        positionProvider = { positionMs },
        isPlaying = isPlaying,
        onSeek = { targetMs -> playerBox.seekTo(targetMs) }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatMinSec(positionMs),
            style = SparkType.compactMeta.tabular(),
            color = SparkPalette.Muted
        )
        Text(
            text = formatMinSec(durationMs),
            style = SparkType.compactMeta.tabular(),
            color = SparkPalette.Muted
        )
    }
}

/**
 * 51-bar interactive waveform reading [positionProvider] inside draw scope.
 */
@Composable
private fun AudioWaveformScrubber(
    durationMs: Long,
    positionProvider: () -> Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit
) {
    val haptics = rememberSparkHaptics()
    val pulseState = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveformPulse")
        infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveformPlayheadPulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                    haptics.tick()
                    onSeek((fraction * durationMs).toLong())
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures { change, _ ->
                    val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onSeek((fraction * durationMs).toLong())
                }
            }
    ) {
        val posMs = positionProvider()
        val pulsePhase = pulseState.value
        val progressFraction = if (durationMs > 0) (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        val scaleX = size.width / 308f
        val scaleY = size.height / 44f
        val currentProgressX = progressFraction * size.width
        val strokeWidthPx = 3f * scaleX
        val unplayedColor = SparkPalette.Outline.copy(alpha = 0.55f)

        for (bar in WAVEFORM_BARS) {
            val barX = bar.first * scaleX
            val distFromHead = kotlin.math.abs(barX - currentProgressX)
            val reactiveScale = if (isPlaying && distFromHead < 16.dp.toPx()) pulsePhase else 1f
            val midY = (bar.second + bar.third) * 0.5f * scaleY
            val halfH = ((bar.third - bar.second) * 0.5f * scaleY) * reactiveScale
            val isPlayed = barX <= currentProgressX

            drawLine(
                color = if (isPlayed) SparkPalette.Amber else unplayedColor,
                start = Offset(barX, (midY - halfH).coerceAtLeast(2f)),
                end = Offset(barX, (midY + halfH).coerceAtMost(size.height - 2f)),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )
        }

        val scrubberRadius = 6.dp.toPx()
        val scrubberBorderWidth = 2.dp.toPx()
        val scrubberCenter = Offset(
            x = currentProgressX.coerceIn(scrubberRadius, size.width - scrubberRadius),
            y = size.height / 2f
        )
        drawCircle(
            color = SparkPalette.Amber,
            radius = scrubberRadius,
            center = scrubberCenter
        )
        drawCircle(
            color = SparkPalette.Page,
            radius = scrubberRadius,
            center = scrubberCenter,
            style = Stroke(width = scrubberBorderWidth)
        )
    }
}

@Composable
private fun Seek15Button(
    forward: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(SparkShapes.pill)
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick()
                },
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = if (forward) "Forward 15 seconds" else "Rewind 15 seconds"
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer { scaleX = if (forward) -1f else 1f }
        ) {
            val scale = size.width / 24f
            val path = Path().apply {
                moveTo(5.5f * scale, 3.5f * scale)
                lineTo(5.5f * scale, 8f * scale)
                lineTo(10f * scale, 8f * scale)
            }
            drawPath(
                path = path,
                color = SparkPalette.OnPage,
                style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawArc(
                color = SparkPalette.OnPage,
                startAngle = 180f,
                sweepAngle = 310f,
                useCenter = false,
                topLeft = Offset(4f * scale, 4f * scale),
                size = Size(16f * scale, 16f * scale),
                style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(
            text = "15",
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = SparkPalette.OnPage,
            modifier = Modifier.offset(y = 1.dp)
        )
    }
}

@Composable
private fun BookmarkGlyph(filled: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val scale = size.width / 24f
        val path = Path().apply {
            moveTo(7f * scale, 4f * scale)
            lineTo(17f * scale, 4f * scale)
            lineTo(17f * scale, 20f * scale)
            lineTo(12f * scale, 16.5f * scale)
            lineTo(7f * scale, 20f * scale)
            close()
        }
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun HeartGlyph(filled: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val scale = size.width / 24f
        val path = Path().apply {
            moveTo(12f * scale, 21.35f * scale)
            cubicTo(11.45f * scale, 20.85f * scale, 2f * scale, 12.28f * scale, 2f * scale, 7.5f * scale)
            cubicTo(2f * scale, 4.42f * scale, 4.42f * scale, 2f * scale, 7.5f * scale, 2f * scale)
            cubicTo(9.24f * scale, 2f * scale, 10.91f * scale, 2.81f * scale, 12f * scale, 4.09f * scale)
            cubicTo(13.09f * scale, 2.81f * scale, 14.76f * scale, 2f * scale, 16.5f * scale, 2f * scale)
            cubicTo(19.58f * scale, 2f * scale, 22f * scale, 4.42f * scale, 22f * scale, 7.5f * scale)
            cubicTo(22f * scale, 12.28f * scale, 12.55f * scale, 20.85f * scale, 12f * scale, 21.35f * scale)
            close()
        }
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun CardType.badgeLabel(): String = when (this) {
    CardType.BOOK_IDEA -> "BOOK IDEA"
    CardType.SUMMARY -> "SUMMARY"
    CardType.QUOTE -> "QUOTE"
    CardType.CONCEPT -> "CONCEPT"
    CardType.CHALLENGE -> "CHALLENGE"
    CardType.QUIZ -> "QUIZ"
    CardType.AUDIO -> "AUDIO"
}

private fun formatCardAnnotatedString(raw: String, accentColor: Color): AnnotatedString {
    val normalized = raw
        .replace(Regex("^#{1,6}\\s*[^\n\r]*", RegexOption.MULTILINE), "")
        .replace(Regex("!\\[([^\\]]*)\\]\\([^)]+\\)"), "$1")
        .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
        .replace(Regex("^[-*]\\s+", RegexOption.MULTILINE), "• ")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
    if (normalized.isEmpty()) return AnnotatedString("")

    val tokenPattern = Regex("(\\*\\*[^*]+\\*\\*|__[^_]+__|\\*[^*]+\\*|`[^`]+`)")
    return buildAnnotatedString {
        var cursor = 0
        for (match in tokenPattern.findAll(normalized)) {
            if (match.range.first > cursor) {
                append(normalized.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = SparkPalette.OnPage)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("__") && token.endsWith("__") && token.length > 4 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = SparkPalette.OnPage)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = SparkPalette.OnPage)) {
                        append(token.substring(1, token.length - 1))
                    }
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = accentColor)) {
                        append(token.substring(1, token.length - 1))
                    }
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < normalized.length) {
            append(normalized.substring(cursor))
        }
    }
}

private fun parseMinSecDuration(label: String): Long {
    val clean = label.replace(Regex("[^0-9:]"), "")
    val parts = clean.split(":")
    val minutes = parts.getOrNull(parts.lastIndex - 1)?.toLongOrNull() ?: return 46_000L
    val seconds = parts.lastOrNull()?.toLongOrNull() ?: return 46_000L
    return (minutes * 60 + seconds) * 1000L
}
