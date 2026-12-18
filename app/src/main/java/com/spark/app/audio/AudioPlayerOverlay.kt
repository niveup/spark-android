package com.spark.app.audio

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.spark.app.data.remote.SubtitleCueDto
import com.spark.app.feed.SubtitleRepository
import com.spark.app.ui.theme.CoverTier
import com.spark.app.ui.theme.EqualizerBars
import com.spark.app.ui.theme.MorphingPlayPauseGlyph
import com.spark.app.ui.theme.ProceduralBookCover
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val MiniPlayerTint = Color(0xFF16221D)
private val StatusGreen = Color(0xFF4EE49B)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MiniAudioPlayer(
    player: AudioPlayerBox,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = { player.stopAndClear() },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    // Ignore 250ms position ticks here; the thin progress bar observes position on its own.
    val initialUi = remember(player) { player.snapshot().copy(positionMs = 0L) }
    val state by remember(player) {
        player.state.map { it.copy(positionMs = 0L) }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialUi)
    val title = state.title ?: "Audio chapter"
    val duration = state.durationMs
    val haptics = rememberSparkHaptics()
    val density = LocalDensity.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val offsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 50.dp.toPx() }
    val dismissExitTargetPx = with(density) { 200.dp.toPx() }

    LaunchedEffect(state.url) {
        if (state.url != null) {
            offsetY.snapTo(0f)
        }
    }

    val surfaceSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "audio-surface"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 420f) },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
            )
        }
    } else {
        Modifier
    }

    val artSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "audio-art"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 420f) }
            )
        }
    } else {
        Modifier
    }

    AnimatedVisibility(
        visible = state.url != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(SparkMotion.FadeInMs)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(SparkMotion.FadeOutMs)),
        modifier = modifier
    ) {
        val cardShape = RoundedCornerShape(18.dp)
        Surface(
            shape = cardShape,
            color = SparkPalette.Raise3,
            border = BorderStroke(1.dp, SparkPalette.Line),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(surfaceSharedModifier)
                .graphicsLayer {
                    translationY = offsetY.value
                    val dragProgress = (offsetY.value / dismissThresholdPx).coerceIn(0f, 1f)
                    alpha = 1f - (dragProgress * 0.45f)
                    val s = 1f - (dragProgress * 0.03f)
                    scaleX = s
                    scaleY = s
                }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val current = offsetY.value
                            val next = if (delta > 0) {
                                current + delta
                            } else {
                                if (current > 0) {
                                    (current + delta).coerceAtLeast(0f)
                                } else {
                                    (current + delta * 0.15f).coerceAtLeast(-20f)
                                }
                            }
                            offsetY.snapTo(next)
                        }
                    },
                    onDragStopped = { velocity ->
                        coroutineScope.launch {
                            val shouldDismiss = (offsetY.value > dismissThresholdPx) ||
                                (velocity > 800f && offsetY.value > 10f)
                            if (shouldDismiss) {
                                haptics.tick()
                                offsetY.animateTo(
                                    targetValue = dismissExitTargetPx,
                                    animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
                                )
                                onDismiss()
                            } else {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
                .clip(cardShape)
                .sparkPress(
                    onClick = {
                        haptics.press()
                        onOpen()
                    },
                    squishScale = 0.985f,
                    shape = cardShape,
                    role = Role.Button
                )
                .semantics {
                    contentDescription = "Mini audio player for $title. Swipe down to close."
                    customActions = listOf(
                        CustomAccessibilityAction(label = "Close audio player") {
                            onDismiss()
                            true
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MiniPlayerTint,
                                SparkPalette.Raise3
                            )
                        )
                    )
            ) {
                // Subtle swipe handle affordance
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 3.dp)
                            .clip(CircleShape)
                            .background(SparkPalette.Amber.copy(alpha = 0.32f))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left 42dp cover badge with EqualizerBars overlay
                    var miniCoverFailed by remember(state.coverUrl) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .then(artSharedModifier)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SparkPalette.Raise2)
                            .border(1.dp, SparkPalette.Amber.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!state.coverUrl.isNullOrBlank() && !miniCoverFailed) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(state.coverUrl)
                                    .crossfade(true)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onError = { miniCoverFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            ProceduralBookCover(
                                title = state.bookTitle ?: title,
                                author = state.author.orEmpty(),
                                seedKey = "${state.bookTitle.orEmpty()}|${state.author.orEmpty()}|$title",
                                tier = CoverTier.MICRO,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SparkPalette.Ink.copy(alpha = if (state.playing) 0.45f else 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            EqualizerBars(
                                isPlaying = state.playing && !state.buffering && !state.failed,
                                color = SparkPalette.Amber,
                                modifier = Modifier.size(width = 18.dp, height = 14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(11.dp))

                    // Title & Status
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            state.failed -> SparkPalette.Clay
                                            state.buffering -> SparkPalette.Amber
                                            state.playing -> StatusGreen
                                            else -> SparkPalette.Muted
                                        }
                                    )
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = when {
                                    state.failed -> "RETRY AUDIO"
                                    state.buffering -> "CONNECTING"
                                    state.playing -> "PLAYING"
                                    else -> "PAUSED"
                                },
                                color = if (state.failed) SparkPalette.Clay else SparkPalette.Amber,
                                style = SparkType.kicker.copy(fontSize = 9.5.sp),
                                maxLines = 1
                            )
                            if (state.autoplay && state.isBookPlayback && !state.failed) {
                                Text(
                                    text = " · AUTOPLAY",
                                    color = SparkPalette.Muted,
                                    style = SparkType.compactMeta.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = title,
                            color = SparkPalette.OnPage,
                            style = SparkType.body.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // 48dp Play / Pause Action Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    if (state.failed) {
                                        retryPlaybackPreservingMetadata(player, state)
                                    } else {
                                        player.toggle()
                                    }
                                },
                                squishScale = 0.90f,
                                shape = CircleShape,
                                role = Role.Button,
                                contentDescription = if (state.failed) "Retry audio" else if (state.playing) "Pause audio" else "Play audio"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (state.failed) SparkPalette.Clay else SparkPalette.Amber),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.buffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = SparkPalette.Ink,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                MorphingPlayPauseGlyph(
                                    isPlaying = state.playing && !state.failed,
                                    color = SparkPalette.Ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Sleek integrated progress bar at the bottom edge
                if (state.buffering) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = SparkPalette.Amber,
                        trackColor = SparkPalette.Raise1
                    )
                } else {
                    MiniAudioProgressBar(
                        player = player,
                        durationMs = duration,
                        failed = state.failed
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniAudioProgressBar(
    player: AudioPlayerBox,
    durationMs: Long,
    failed: Boolean
) {
    val initialPosition = remember(player) { player.snapshot().positionMs }
    val positionMs by remember(player) {
        player.state.map { it.positionMs }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialPosition)
    val progress = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 400, easing = LinearEasing),
        label = "mini audio progress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(SparkPalette.Raise1)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(2.5.dp)
                .background(if (failed) SparkPalette.Clay else SparkPalette.Amber)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerOverlay(
    player: AudioPlayerBox,
    onDismiss: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    // Ignore 250ms position ticks here; scrubber, time row, and live transcript
    // observe playback position in their own small composables.
    val initialUi = remember(player) { player.snapshot().copy(positionMs = 0L) }
    val state by remember(player) {
        player.state.map { it.copy(positionMs = 0L) }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialUi)
    val title = state.title ?: "Audio chapter"
    val duration = state.durationMs
    val scrubbing = remember { mutableStateOf(false) }
    val scrubPosition = remember { mutableFloatStateOf(0f) }
    val haptics = rememberSparkHaptics()
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    val playlist = player.getPlaylist()
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showTranscript by remember { mutableStateOf(false) }
    var showSpeedDial by remember { mutableStateOf(false) }
    var sleepTimerTotalMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.sleepTimerRemainingMs) {
        if (state.sleepTimerRemainingMs <= 0L) {
            sleepTimerTotalMs = 0L
        } else if (state.sleepTimerRemainingMs > sleepTimerTotalMs) {
            sleepTimerTotalMs = state.sleepTimerRemainingMs
        }
    }

    // Dynamic luminance-clamped dominant color extracted from the book cover
    var dominantColor by remember { mutableStateOf(clampColorLuminance(Color(0xFF3E2D1B))) }

    LaunchedEffect(state.coverUrl, state.title) {
        val cover = state.coverUrl
        if (!cover.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(cover)
                        .allowHardware(false)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build()
                    val result = context.imageLoader.execute(request)
                    val drawable = result.drawable
                    val raw = if (drawable is BitmapDrawable) {
                        extractDominantColor(drawable.bitmap)
                    } else {
                        generateFallbackColor(state.title ?: "Audio")
                    }
                    dominantColor = clampColorLuminance(raw)
                } catch (_: Exception) {
                    dominantColor = clampColorLuminance(generateFallbackColor(state.title ?: "Audio"))
                }
            }
        } else {
            dominantColor = clampColorLuminance(generateFallbackColor(state.title ?: "Audio"))
        }
    }

    val animatedDominantColor by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(durationMillis = 650),
        label = "ambient glow color"
    )

    // Live Synced Transcript powered by SubtitleRepository
    val subtitleKey = remember(state.url) {
        state.url
            ?.substringAfterLast("/")
            ?.substringBefore("?")
            ?.removeSuffix(".mp3")
            ?.removeSuffix(".m4a")
            ?.trim()
            .orEmpty()
    }
    var transcriptCues by remember(subtitleKey) { mutableStateOf<List<SubtitleCueDto>>(emptyList()) }
    var transcriptLoading by remember(subtitleKey) { mutableStateOf(false) }

    LaunchedEffect(subtitleKey, duration) {
        if (subtitleKey.isBlank()) {
            transcriptCues = emptyList()
            transcriptLoading = false
            return@LaunchedEffect
        }
        transcriptLoading = true
        val fetched = withContext(Dispatchers.IO) {
            SubtitleRepository.getSubtitles(
                key = subtitleKey,
                bodyFallback = "",
                durationLabel = if (duration > 0L) formatMinSec(duration) else null
            )
        }
        transcriptCues = fetched
        transcriptLoading = false
    }

    // Swipe-down-to-dismiss + Predictive Back physics
    val dragOffsetY = remember { Animatable(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    val dismissExitTargetPx = with(density) { (screenHeight * 0.42f).toPx() }

    LaunchedEffect(state.url) {
        dragOffsetY.snapTo(0f)
        backProgress = 0f
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        BackHandler(enabled = !showChaptersSheet) {
            onDismiss()
        }
    } else {
        PredictiveBackHandler(enabled = !showChaptersSheet) { progress ->
            try {
                progress.collect { event ->
                    backProgress = event.progress.coerceIn(0f, 1f)
                }
                haptics.tick()
                onDismiss()
            } catch (e: CancellationException) {
                backProgress = 0f
                throw e
            }
        }
    }

    val surfaceSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "audio-surface"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 420f) },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
            )
        }
    } else {
        Modifier
    }

    val artSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "audio-art"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 420f) }
            )
        }
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Fading backdrop scrim (reads drag/back progress in the draw phase only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFraction = (dragOffsetY.value / dismissThresholdPx).coerceIn(0f, 1f)
                    val dismissFraction = max(dragFraction, backProgress).coerceIn(0f, 1f)
                    drawRect(
                        color = Color.Black.copy(
                            alpha = (0.72f * (1f - dismissFraction * 0.7f)).coerceIn(0f, 1f)
                        )
                    )
                }
        )

        // Interactive full-screen warm charcoal sheet
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(surfaceSharedModifier)
                .graphicsLayer {
                    val dragFraction = (dragOffsetY.value / dismissThresholdPx).coerceIn(0f, 1f)
                    val dismissFraction = max(dragFraction, backProgress).coerceIn(0f, 1f)
                    val sheetScale = 1f - (dismissFraction * 0.06f)
                    translationY = dragOffsetY.value + backProgress * 42.dp.toPx()
                    scaleX = sheetScale
                    scaleY = sheetScale
                    val topCornerDp = (dismissFraction * 28f).dp
                    shape = RoundedCornerShape(topStart = topCornerDp, topEnd = topCornerDp)
                    clip = true
                }
                .background(SparkPalette.Ink)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val current = dragOffsetY.value
                            val next = if (delta > 0f) {
                                current + delta
                            } else if (current > 0f) {
                                (current + delta).coerceAtLeast(0f)
                            } else {
                                (current + delta * 0.12f).coerceAtLeast(-16f)
                            }
                            dragOffsetY.snapTo(next)
                        }
                    },
                    onDragStopped = { velocity ->
                        coroutineScope.launch {
                            val shouldDismiss = (dragOffsetY.value > dismissThresholdPx) ||
                                (velocity > 900f && dragOffsetY.value > 24f)
                            if (shouldDismiss) {
                                haptics.tick()
                                dragOffsetY.animateTo(
                                    targetValue = dismissExitTargetPx,
                                    animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing)
                                )
                                onDismiss()
                            } else {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = SparkMotion.spatialEnter
                                )
                            }
                        }
                    }
                )
        ) {
            val coverGlowCenter = Offset(
                with(density) { (screenWidth / 2).toPx() },
                with(density) { (screenHeight * 0.27f).toPx() }
            )
            val coverGlowRadius = with(density) { (screenWidth * 1.1f).toPx() }

            // Luminance-clamped dominant radial glow + orbital halos behind cover
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedDominantColor.copy(alpha = 0.62f),
                            animatedDominantColor.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = coverGlowCenter,
                        radius = coverGlowRadius
                    )
                )

                val haloStroke = Stroke(width = 1.dp.toPx())
                val r1 = size.minDimension * 0.30f
                val r2 = size.minDimension * 0.44f
                val r3 = size.minDimension * 0.58f
                drawCircle(
                    color = SparkPalette.Amber.copy(alpha = 0.09f),
                    radius = r1,
                    center = coverGlowCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = animatedDominantColor.copy(alpha = 0.18f),
                    radius = r2,
                    center = coverGlowCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = SparkPalette.OnPage.copy(alpha = 0.045f),
                    radius = r3,
                    center = coverGlowCenter,
                    style = haloStroke
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to animatedDominantColor.copy(alpha = 0.22f),
                        0.42f to SparkPalette.Page.copy(alpha = 0.45f),
                        0.72f to SparkPalette.Ink.copy(alpha = 0.92f),
                        1.0f to SparkPalette.Ink
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // --- Top App Bar ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Minimize Chevron (left)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .sparkPress(
                                onClick = {
                                    haptics.press()
                                    onDismiss()
                                },
                                squishScale = 0.90f,
                                shape = CircleShape,
                                role = Role.Button,
                                contentDescription = "Minimize player"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SparkPalette.Raise1.copy(alpha = 0.72f))
                                .border(1.dp, SparkPalette.Line.copy(alpha = 0.75f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = SparkPalette.OnPage,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Sleep timer countdown arc pill in top bar when active
                    if (state.sleepTimerRemainingMs > 0L) {
                        SleepTimerCountdownPill(
                            remainingMs = state.sleepTimerRemainingMs,
                            totalMs = sleepTimerTotalMs.coerceAtLeast(state.sleepTimerRemainingMs),
                            onClick = { player.setSleepTimer(null) }
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EqualizerBars(
                                isPlaying = state.playing && !state.buffering && !state.failed,
                                color = SparkPalette.Amber,
                                modifier = Modifier.size(width = 16.dp, height = 12.dp)
                            )
                            Text(
                                text = "NOW PLAYING",
                                style = SparkType.kicker.copy(fontSize = 10.sp),
                                color = SparkPalette.OnPageDim
                            )
                        }
                    }

                    // Triple Dot Menu (right)
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .sparkPress(
                                    onClick = {
                                        haptics.press()
                                        menuExpanded = true
                                    },
                                    squishScale = 0.90f,
                                    shape = CircleShape,
                                    role = Role.Button,
                                    contentDescription = "Player options"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SparkPalette.Raise1.copy(alpha = 0.72f))
                                    .border(1.dp, SparkPalette.Line.copy(alpha = 0.75f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = null,
                                    tint = SparkPalette.OnPage,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(SparkPalette.Raise2)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Stop Audio", color = SparkPalette.OnPage) },
                                onClick = {
                                    menuExpanded = false
                                    player.stopAndClear()
                                    onDismiss()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (state.autoplay) "Disable Autoplay" else "Enable Autoplay",
                                        color = SparkPalette.OnPage
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    player.toggleAutoplay()
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(0.08f))

                // --- Central Stage: Book Cover OR Live Synced Transcript ---
                val coverHeight = (screenHeight * 0.31f).coerceIn(210.dp, 285.dp)
                val coverWidth = (coverHeight * (2f / 3f)).coerceIn(140.dp, 192.dp)

                AnimatedContent(
                    targetState = showTranscript,
                    transitionSpec = {
                        (fadeIn(tween(SparkMotion.FadeInMs)) togetherWith
                            fadeOut(tween(SparkMotion.FadeOutMs)))
                    },
                    label = "coverTranscriptSwitch",
                    modifier = Modifier.fillMaxWidth()
                ) { transcriptVisible ->
                    if (!transcriptVisible) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(coverHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            var coverLoadFailed by remember(state.coverUrl) { mutableStateOf(false) }
                            val coverShape = RoundedCornerShape(14.dp)
                            Surface(
                                shape = coverShape,
                                shadowElevation = 24.dp,
                                color = SparkPalette.Raise1,
                                border = BorderStroke(1.dp, SparkPalette.OnPage.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .height(coverHeight)
                                    .width(coverWidth)
                                    .then(artSharedModifier)
                                    .shadow(
                                        elevation = 24.dp,
                                        shape = coverShape,
                                        spotColor = animatedDominantColor.copy(alpha = 0.72f),
                                        ambientColor = animatedDominantColor.copy(alpha = 0.35f)
                                    )
                                    .clip(coverShape)
                            ) {
                                if (!state.coverUrl.isNullOrBlank() && !coverLoadFailed) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(state.coverUrl)
                                            .crossfade(true)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .build(),
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        onError = { coverLoadFailed = true },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    ProceduralBookCover(
                                        title = state.bookTitle ?: title,
                                        author = state.author.orEmpty(),
                                        seedKey = "${state.bookTitle.orEmpty()}|${state.author.orEmpty()}|$title",
                                        tier = CoverTier.FULL,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        LiveTranscriptPaneWithPosition(
                            player = player,
                            scrubbing = scrubbing,
                            scrubPosition = scrubPosition,
                            cues = transcriptCues,
                            isLoading = transcriptLoading,
                            onSeekToCue = { cue ->
                                haptics.tick()
                                player.seekTo(cue.startMs)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(coverHeight)
                        )
                    }
                }

                Spacer(Modifier.weight(0.10f))

                // --- Chapter Title & Book / Author ---
                val displayChapterTitle = remember(state.title, state.bookTitle) {
                    val raw = state.title ?: "Audio chapter"
                    val bt = state.bookTitle
                    if (!bt.isNullOrBlank() && raw.startsWith("$bt: ")) {
                        raw.removePrefix("$bt: ")
                    } else raw
                }
                val displaySubtitle = remember(state.bookTitle, state.author) {
                    listOfNotNull(state.bookTitle, state.author).joinToString(" · ")
                        .ifBlank { "Audiobook · SPARK" }
                }

                Text(
                    text = displayChapterTitle,
                    color = SparkPalette.OnPage,
                    style = SparkType.cardTitle.copy(fontSize = 20.sp, lineHeight = 25.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = displaySubtitle,
                    color = SparkPalette.OnPageDim,
                    style = SparkType.meta.copy(fontSize = 13.5.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.weight(0.06f))

                // --- Pill Action Row: Chapters + Transcript Toggle ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (playlist.isNotEmpty()) {
                        Surface(
                            shape = SparkShapes.pill,
                            color = SparkPalette.Raise2.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SparkPalette.Line),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(SparkShapes.pill)
                                .sparkPress(
                                    onClick = {
                                        haptics.press()
                                        showChaptersSheet = true
                                    },
                                    squishScale = 0.94f,
                                    shape = SparkShapes.pill,
                                    role = Role.Button
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.List,
                                    contentDescription = null,
                                    tint = SparkPalette.OnPage,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Chapters (${playlist.size})",
                                    color = SparkPalette.OnPage,
                                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }

                    val transcriptActive = showTranscript
                    Surface(
                        shape = SparkShapes.pill,
                        color = if (transcriptActive) {
                            SparkPalette.Amber.copy(alpha = 0.16f)
                        } else {
                            SparkPalette.Raise2.copy(alpha = 0.85f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (transcriptActive) SparkPalette.Amber.copy(alpha = 0.65f) else SparkPalette.Line
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(SparkShapes.pill)
                            .sparkPress(
                                onClick = {
                                    haptics.press()
                                    showTranscript = !showTranscript
                                },
                                squishScale = 0.94f,
                                shape = SparkShapes.pill,
                                role = Role.Button
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TranscriptLinesIcon(
                                color = if (transcriptActive) SparkPalette.Amber else SparkPalette.OnPage,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (transcriptActive) "Cover" else "Transcript",
                                color = if (transcriptActive) SparkPalette.Amber else SparkPalette.OnPage,
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                // --- Visible Error Retry Banner ---
                AnimatedVisibility(
                    visible = state.failed,
                    enter = expandVertically() + fadeIn(tween(SparkMotion.FadeInMs)),
                    exit = shrinkVertically() + fadeOut(tween(SparkMotion.FadeOutMs))
                ) {
                    Surface(
                        shape = SparkShapes.slab,
                        color = SparkPalette.ClayContainer,
                        border = BorderStroke(1.dp, SparkPalette.Clay.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Audio failed to load. Check connection.",
                                color = SparkPalette.OnPage,
                                style = SparkType.meta,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = SparkShapes.pill,
                                color = SparkPalette.Amber,
                                modifier = Modifier
                                    .clip(SparkShapes.pill)
                                    .sparkPress(
                                        onClick = {
                                            haptics.confirm()
                                            retryPlaybackPreservingMetadata(player, state)
                                        },
                                        squishScale = 0.92f,
                                        shape = SparkShapes.pill,
                                        role = Role.Button
                                    )
                            ) {
                                Text(
                                    text = "Retry",
                                    color = SparkPalette.Ink,
                                    style = SparkType.meta.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(0.06f))

                // --- Scrubber & 3-Column Tabular Time Row ---
                OverlayScrubberSection(
                    player = player,
                    durationMs = duration,
                    failed = state.failed,
                    buffering = state.buffering,
                    scrubbing = scrubbing,
                    scrubPosition = scrubPosition
                )

                Spacer(Modifier.weight(0.08f))

                // --- Playback Controls Row (5-Button Cluster with -15s / +15s) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Previous Chapter
                    ChapterSkipButton(
                        isNext = false,
                        onClick = {
                            if (player.snapshot().positionMs > 3000L) {
                                player.seekTo(0L)
                            } else {
                                val didSkip = player.playPreviousChapter()
                                if (!didSkip) player.seekTo(0L)
                            }
                        }
                    )

                    // 2. Rewind 15s
                    CircularSeekButton(
                        seconds = AudioPlayerBox.SEEK_STEP_SECONDS,
                        isForward = false,
                        onClick = { player.skipBack15() }
                    )

                    // 3. Central Luminous Play/Pause Button
                    val playButtonGlow = SparkPalette.Amber.copy(alpha = 0.48f)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = CircleShape,
                                spotColor = playButtonGlow,
                                ambientColor = playButtonGlow
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFFC570),
                                        SparkPalette.Amber
                                    )
                                )
                            )
                            .border(1.dp, SparkPalette.OnPage.copy(alpha = 0.30f), CircleShape)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    if (state.failed) {
                                        retryPlaybackPreservingMetadata(player, state)
                                    } else {
                                        player.toggle()
                                    }
                                },
                                squishScale = 0.92f,
                                shape = CircleShape,
                                role = Role.Button,
                                contentDescription = if (state.failed) "Retry playback" else if (state.playing) "Pause" else "Play"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.buffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = SparkPalette.Ink,
                                strokeWidth = 3.dp
                            )
                        } else {
                            MorphingPlayPauseGlyph(
                                isPlaying = state.playing && !state.failed,
                                color = SparkPalette.Ink,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    // 4. Fast Forward 15s
                    CircularSeekButton(
                        seconds = AudioPlayerBox.SEEK_STEP_SECONDS,
                        isForward = true,
                        onClick = { player.skipForward15() }
                    )

                    // 5. Next Chapter
                    ChapterSkipButton(
                        isNext = true,
                        onClick = { player.playNextChapter() }
                    )
                }

                Spacer(Modifier.weight(0.08f))

                // --- Tactile Horizontal Ruler Speed Dial (expandable) ---
                AnimatedVisibility(
                    visible = showSpeedDial,
                    enter = expandVertically() + fadeIn(tween(SparkMotion.FadeInMs)),
                    exit = shrinkVertically() + fadeOut(tween(SparkMotion.FadeOutMs))
                ) {
                    SpeedDialRuler(
                        selectedSpeed = state.playbackSpeed,
                        onSpeedChange = player::setPlaybackSpeed,
                        onClose = { showSpeedDial = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }

                // --- Bottom Utility Bar ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudibleSpeedControl(
                        selectedSpeed = state.playbackSpeed,
                        expanded = showSpeedDial,
                        onToggleDial = {
                            haptics.press()
                            showSpeedDial = !showSpeedDial
                        }
                    )
                    AudibleTimerControl(
                        remainingMs = state.sleepTimerRemainingMs,
                        onSetTimer = { minutes ->
                            sleepTimerTotalMs = minutes?.let { it * 60_000L } ?: 0L
                            player.setSleepTimer(minutes)
                        }
                    )
                    AudibleAutoplayControl(
                        autoplay = state.autoplay,
                        onToggle = player::toggleAutoplay
                    )
                }

                Spacer(Modifier.height(6.dp))
            }

            // --- Chapter Selection ModalBottomSheet (in-window/Material3 sheet, no Dialog) ---
            if (showChaptersSheet && playlist.isNotEmpty()) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showChaptersSheet = false },
                    sheetState = sheetState,
                    containerColor = SparkPalette.Raise1,
                    contentColor = SparkPalette.OnPage,
                    shape = SparkShapes.sheetTop
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Chapters (${playlist.size})",
                                color = SparkPalette.OnPage,
                                style = SparkType.cardTitle
                            )
                            IconButton(onClick = {
                                coroutineScope.launch {
                                    sheetState.hide()
                                    showChaptersSheet = false
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Close chapters",
                                    tint = SparkPalette.OnPage
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(playlist) { index, item ->
                                val isCurrent = isSameAudioUrl(item.url, state.url)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isCurrent) SparkPalette.Amber.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            haptics.tick()
                                            coroutineScope.launch {
                                                sheetState.hide()
                                                showChaptersSheet = false
                                            }
                                            player.playUrl(
                                                url = item.url,
                                                title = item.title,
                                                queue = playlist,
                                                isBookPlayback = true,
                                                coverUrl = item.coverUrl ?: state.coverUrl,
                                                author = item.author ?: state.author,
                                                bookTitle = item.bookTitle ?: state.bookTitle
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}".padStart(2, '0'),
                                        color = if (isCurrent) SparkPalette.Amber else SparkPalette.Muted,
                                        style = SparkType.meta.tabular().copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.width(30.dp)
                                    )
                                    Text(
                                        text = item.title,
                                        color = if (isCurrent) SparkPalette.Amber else SparkPalette.OnPage,
                                        style = SparkType.body.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCurrent) {
                                        Spacer(Modifier.width(8.dp))
                                        if (state.buffering) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                color = SparkPalette.Amber,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            EqualizerBars(
                                                isPlaying = state.playing,
                                                color = SparkPalette.Amber,
                                                modifier = Modifier.size(width = 16.dp, height = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun retryPlaybackPreservingMetadata(player: AudioPlayerBox, state: AudioUi) {
    val url = state.url ?: return
    val queue = player.getPlaylist().takeIf { it.isNotEmpty() }
    player.playUrl(
        url = url,
        title = state.title ?: "Audio chapter",
        queue = queue,
        isBookPlayback = state.isBookPlayback,
        coverUrl = state.coverUrl,
        author = state.author,
        bookTitle = state.bookTitle
    )
}

private fun isSameAudioUrl(a: String?, b: String?): Boolean {
    if (a.isNullOrBlank() || b.isNullOrBlank()) return false
    if (a == b) return true
    val cleanA = a.substringBefore("?").trimEnd('/')
    val cleanB = b.substringBefore("?").trimEnd('/')
    if (cleanA == cleanB || cleanA.endsWith(cleanB) || cleanB.endsWith(cleanA)) return true
    val fileA = cleanA.substringAfterLast("/")
    val fileB = cleanB.substringAfterLast("/")
    return fileA.isNotBlank() && fileA == fileB
}

@Composable
private fun OverlayScrubberSection(
    player: AudioPlayerBox,
    durationMs: Long,
    failed: Boolean,
    buffering: Boolean,
    scrubbing: MutableState<Boolean>,
    scrubPosition: MutableFloatState
) {
    val initialPosition = remember(player) { player.snapshot().positionMs }
    val positionMs by remember(player) {
        player.state.map { it.positionMs }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialPosition)
    val animatedPosition by animateFloatAsState(
        targetValue = positionMs.toFloat(),
        animationSpec = tween(durationMillis = 500, easing = LinearEasing),
        label = "audio position"
    )
    val isScrubbing = scrubbing.value
    val currentMs = if (isScrubbing) scrubPosition.floatValue.toLong() else positionMs
    val remainingMs = (durationMs - currentMs).coerceAtLeast(0L)

    Column {
        Slider(
            value = (if (isScrubbing) scrubPosition.floatValue else animatedPosition)
                .coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
            onValueChange = {
                scrubbing.value = true
                scrubPosition.floatValue = it
            },
            onValueChangeFinished = {
                player.seekTo(scrubPosition.floatValue.toLong())
                scrubbing.value = false
            },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                thumbColor = SparkPalette.Amber,
                activeTrackColor = SparkPalette.Amber,
                inactiveTrackColor = SparkPalette.Line.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMinSec(currentMs),
                color = SparkPalette.Muted,
                style = SparkType.meta.tabular()
            )
            Text(
                text = when {
                    durationMs > 0 -> "${formatMinSec(remainingMs)} left"
                    failed -> "Stream error"
                    buffering -> "Connecting"
                    else -> "Streaming"
                },
                color = if (failed) SparkPalette.Clay else SparkPalette.Muted,
                style = SparkType.meta.tabular()
            )
            Text(
                text = if (durationMs > 0) "-${formatMinSec(remainingMs)}" else "--:--",
                color = SparkPalette.Muted,
                style = SparkType.meta.tabular()
            )
        }
    }
}

@Composable
private fun LiveTranscriptPaneWithPosition(
    player: AudioPlayerBox,
    scrubbing: MutableState<Boolean>,
    scrubPosition: MutableFloatState,
    cues: List<SubtitleCueDto>,
    isLoading: Boolean,
    onSeekToCue: (SubtitleCueDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialPosition = remember(player) { player.snapshot().positionMs }
    val positionMs by remember(player) {
        player.state.map { it.positionMs }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialPosition)
    val activeIndex by remember(cues) {
        derivedStateOf {
            val pos = if (scrubbing.value) scrubPosition.floatValue.toLong() else positionMs
            val exact = cues.indexOfFirst { pos in it.startMs..it.endMs }
            if (exact >= 0) exact else cues.indexOfLast { it.startMs <= pos }
        }
    }
    LiveTranscriptPane(
        cues = cues,
        isLoading = isLoading,
        activeIndex = activeIndex,
        onSeekToCue = onSeekToCue,
        modifier = modifier
    )
}

@Composable
private fun LiveTranscriptPane(
    cues: List<SubtitleCueDto>,
    isLoading: Boolean,
    activeIndex: Int,
    onSeekToCue: (SubtitleCueDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex, cues.size) {
        if (activeIndex >= 0 && cues.isNotEmpty()) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Surface(
        shape = SparkShapes.card,
        color = SparkPalette.Raise1.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = modifier
    ) {
        when {
            isLoading && cues.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = SparkPalette.Amber,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            cues.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No synced transcript available for this chapter yet.",
                        color = SparkPalette.Muted,
                        style = SparkType.body,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(cues) { index, cue ->
                        val isActive = index == activeIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isActive) SparkPalette.Amber.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable { onSeekToCue(cue) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .width(3.dp)
                                    .height(if (isActive) 18.dp else 12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) SparkPalette.Amber
                                        else SparkPalette.Line.copy(alpha = 0.6f)
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cue.text,
                                    color = if (isActive) SparkPalette.OnPage else SparkPalette.Muted,
                                    style = SparkType.body.copy(
                                        fontSize = if (isActive) 15.5.sp else 14.sp,
                                        lineHeight = 21.sp,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatMinSec(cue.startMs),
                                color = if (isActive) SparkPalette.Amber else SparkPalette.Muted.copy(alpha = 0.7f),
                                style = SparkType.compactMeta.tabular()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepTimerCountdownPill(
    remainingMs: Long,
    totalMs: Long,
    onClick: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val fraction = if (totalMs > 0L) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 1f
    Surface(
        shape = SparkShapes.pill,
        color = SparkPalette.Raise2.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, SparkPalette.Amber.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(SparkShapes.pill)
            .sparkPress(
                onClick = {
                    haptics.press()
                    onClick()
                },
                squishScale = 0.94f,
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = "Sleep timer ${formatMinSec(remainingMs)} remaining. Tap to cancel."
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val stroke = 2.dp.toPx()
                drawCircle(
                    color = SparkPalette.Line,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = SparkPalette.Amber,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = formatMinSec(remainingMs),
                color = SparkPalette.Amber,
                style = SparkType.compactMeta.tabular().copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun SpeedDialRuler(
    selectedSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    val minSpeed = 0.75f
    val maxSpeed = 2.00f
    val step = 0.05f
    var liveSpeed by remember(selectedSpeed) { mutableFloatStateOf(selectedSpeed.coerceIn(minSpeed, maxSpeed)) }

    fun snapSpeed(raw: Float): Float {
        val steps = ((raw.coerceIn(minSpeed, maxSpeed) - minSpeed) / step).roundToInt()
        return (minSpeed + steps * step).coerceIn(minSpeed, maxSpeed)
    }

    Surface(
        shape = SparkShapes.slab,
        color = SparkPalette.Raise2.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PLAYBACK SPEED",
                    color = SparkPalette.Muted,
                    style = SparkType.kicker
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.2f×", liveSpeed),
                        color = SparkPalette.Amber,
                        style = SparkType.meta.tabular().copy(fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(SparkShapes.pill)
                            .clickable { onClose() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Done",
                            color = SparkPalette.OnPageDim,
                            style = SparkType.compactMeta
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tactile horizontal ruler canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SparkPalette.Raise1)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val snapped = snapSpeed(minSpeed + fraction * (maxSpeed - minSpeed))
                            if (abs(snapped - liveSpeed) >= 0.01f) {
                                liveSpeed = snapped
                                haptics.tick()
                                onSpeedChange(snapped)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaSpeed = (dragAmount / size.width.toFloat()) * (maxSpeed - minSpeed)
                            val snapped = snapSpeed(liveSpeed + deltaSpeed)
                            if (abs(snapped - liveSpeed) >= 0.01f) {
                                liveSpeed = snapped
                                haptics.tick()
                                onSpeedChange(snapped)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val totalTicks = 25 // 0.75 to 2.00 in 0.05 steps
                    val padX = 14.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val activeFraction = ((liveSpeed - minSpeed) / (maxSpeed - minSpeed)).coerceIn(0f, 1f)
                    val activeX = padX + activeFraction * usableW

                    for (i in 0..totalTicks) {
                        val x = padX + (i.toFloat() / totalTicks) * usableW
                        val isMajor = i % 5 == 0
                        val tickH = if (isMajor) size.height * 0.56f else size.height * 0.30f
                        val topY = (size.height - tickH) / 2f
                        val nearActive = abs(x - activeX) < 10.dp.toPx()
                        drawLine(
                            color = when {
                                nearActive -> SparkPalette.Amber
                                isMajor -> SparkPalette.OnPageDim.copy(alpha = 0.65f)
                                else -> SparkPalette.Line
                            },
                            start = Offset(x, topY),
                            end = Offset(x, topY + tickH),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Active amber needle
                    drawLine(
                        color = SparkPalette.Amber,
                        start = Offset(activeX, 4.dp.toPx()),
                        end = Offset(activeX, size.height - 4.dp.toPx()),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Quick preset chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { preset ->
                    val selected = abs(liveSpeed - preset) < 0.03f
                    val label = if (preset == 1.0f || preset == 2.0f) "${preset.toInt()}×" else "${preset}×"
                    Box(
                        modifier = Modifier
                            .clip(SparkShapes.pill)
                            .background(
                                if (selected) SparkPalette.Amber.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (selected) SparkPalette.Amber.copy(alpha = 0.6f) else SparkPalette.Line.copy(alpha = 0.5f),
                                SparkShapes.pill
                            )
                            .clickable {
                                haptics.tick()
                                liveSpeed = preset
                                onSpeedChange(preset)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) SparkPalette.Amber else SparkPalette.OnPageDim,
                            style = SparkType.compactMeta.tabular().copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularSeekButton(
    seconds: Int,
    isForward: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    Box(
        modifier = modifier
            .size(48.dp)
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick()
                },
                squishScale = 0.90f,
                shape = CircleShape,
                role = Role.Button,
                contentDescription = if (isForward) "Skip forward $seconds seconds" else "Skip back $seconds seconds"
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val strokeWidth = 2.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(diameter, diameter)

            if (isForward) {
                drawArc(
                    color = SparkPalette.OnPage,
                    startAngle = 290f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                val arrowHead = Path().apply {
                    val tipX = size.width / 2f + 4.dp.toPx()
                    val tipY = strokeWidth / 2f
                    moveTo(tipX, tipY)
                    lineTo(tipX - 4.dp.toPx(), tipY - 3.5.dp.toPx())
                    lineTo(tipX - 4.dp.toPx(), tipY + 3.5.dp.toPx())
                    close()
                }
                drawPath(arrowHead, color = SparkPalette.OnPage)
            } else {
                drawArc(
                    color = SparkPalette.OnPage,
                    startAngle = 250f,
                    sweepAngle = -290f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                val arrowHead = Path().apply {
                    val tipX = size.width / 2f - 4.dp.toPx()
                    val tipY = strokeWidth / 2f
                    moveTo(tipX, tipY)
                    lineTo(tipX + 4.dp.toPx(), tipY - 3.5.dp.toPx())
                    lineTo(tipX + 4.dp.toPx(), tipY + 3.5.dp.toPx())
                    close()
                }
                drawPath(arrowHead, color = SparkPalette.OnPage)
            }
        }

        Text(
            text = "$seconds",
            color = SparkPalette.OnPage,
            style = SparkType.compactMeta.tabular().copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun ChapterSkipButton(
    isNext: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    Box(
        modifier = modifier
            .size(48.dp)
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick()
                },
                squishScale = 0.90f,
                shape = CircleShape,
                role = Role.Button,
                contentDescription = if (isNext) "Next chapter" else "Previous chapter"
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val barWidth = 2.5.dp.toPx()
            if (isNext) {
                val triangle = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width - barWidth - 2.dp.toPx(), size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(triangle, color = SparkPalette.OnPage)
                drawRoundRect(
                    color = SparkPalette.OnPage,
                    topLeft = Offset(size.width - barWidth, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )
            } else {
                drawRoundRect(
                    color = SparkPalette.OnPage,
                    topLeft = Offset(0f, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )
                val triangle = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(barWidth + 2.dp.toPx(), size.height / 2f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(triangle, color = SparkPalette.OnPage)
            }
        }
    }
}

@Composable
private fun AudibleSpeedControl(
    selectedSpeed: Float,
    expanded: Boolean,
    onToggleDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleDial)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%.2f×", selectedSpeed).replace(".00×", ".0×"),
            color = if (expanded || abs(selectedSpeed - 1f) > 0.02f) SparkPalette.Amber else SparkPalette.OnPage,
            style = SparkType.meta.tabular().copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Speed",
            color = SparkPalette.Muted,
            style = SparkType.compactMeta
        )
    }
}

@Composable
private fun AudibleTimerControl(
    remainingMs: Long,
    onSetTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    var expanded by remember { mutableStateOf(false) }
    val active = remainingMs > 0L
    val label = if (active) formatMinSec(remainingMs) else "Timer"
    Box(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptics.press()
                    expanded = true
                }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            TimerClockGlyph(
                color = if (active) SparkPalette.Amber else SparkPalette.OnPage,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = if (active) SparkPalette.Amber else SparkPalette.Muted,
                style = SparkType.compactMeta.tabular()
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SparkPalette.Raise2)
        ) {
            listOf(
                null to "Off",
                5 to "5 minutes",
                10 to "10 minutes",
                15 to "15 minutes",
                30 to "30 minutes",
                45 to "45 minutes",
                60 to "60 minutes"
            ).forEach { (minutes, text) ->
                DropdownMenuItem(
                    text = { Text(text, color = SparkPalette.OnPage) },
                    onClick = {
                        haptics.tick()
                        onSetTimer(minutes)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun AudibleAutoplayControl(
    autoplay: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.tick()
                onToggle()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (autoplay) "Auto On" else "Auto Off",
            color = if (autoplay) SparkPalette.Amber else SparkPalette.OnPage,
            style = SparkType.meta.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Chapters",
            color = SparkPalette.Muted,
            style = SparkType.compactMeta
        )
    }
}

@Composable
private fun TimerClockGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.7.dp.toPx()
        val r = (size.minDimension - stroke * 2f) * 0.44f
        val cx = size.width * 0.5f
        val cy = size.height * 0.54f

        // Top stopwatch cap
        drawLine(
            color = color,
            start = Offset(cx - r * 0.34f, cy - r - stroke * 1.1f),
            end = Offset(cx + r * 0.34f, cy - r - stroke * 1.1f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Dial circle
        drawCircle(
            color = color,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )

        // Hands (12 o'clock and ~2 o'clock)
        drawLine(
            color = color,
            start = Offset(cx, cy),
            end = Offset(cx, cy - r * 0.54f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val angle = -Math.PI / 6.0
        drawLine(
            color = color,
            start = Offset(cx, cy),
            end = Offset(
                cx + (r * 0.44f * cos(angle)).toFloat(),
                cy + (r * 0.44f * sin(angle)).toFloat()
            ),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TranscriptLinesIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.7.dp.toPx()
        val y1 = size.height * 0.24f
        val y2 = size.height * 0.52f
        val y3 = size.height * 0.80f
        drawLine(
            color = color,
            start = Offset(size.width * 0.12f, y1),
            end = Offset(size.width * 0.88f, y1),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.12f, y2),
            end = Offset(size.width * 0.72f, y2),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.12f, y3),
            end = Offset(size.width * 0.56f, y3),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun clampColorLuminance(color: Color): Color {
    val argb = android.graphics.Color.argb(
        255,
        (color.red * 255f).roundToInt().coerceIn(0, 255),
        (color.green * 255f).roundToInt().coerceIn(0, 255),
        (color.blue * 255f).roundToInt().coerceIn(0, 255)
    )
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    hsv[1] = hsv[1].coerceAtMost(0.62f)
    hsv[2] = hsv[2].coerceIn(0.18f, 0.46f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

internal fun extractDominantColor(bitmap: Bitmap): Color {
    val scaled = Bitmap.createScaledBitmap(bitmap, 28, 28, false)
    val width = scaled.width
    val height = scaled.height
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)

    var bestPixel = 0
    var bestScore = -1f
    var totalR = 0L
    var totalG = 0L
    var totalB = 0L
    var validCount = 0

    val hsv = FloatArray(3)

    for (pixel in pixels) {
        val alpha = android.graphics.Color.alpha(pixel)
        if (alpha < 128) continue

        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)

        android.graphics.Color.RGBToHSV(r, g, b, hsv)
        val sat = hsv[1]
        val value = hsv[2]

        if (value in 0.15f..0.94f && (sat > 0.10f || value < 0.85f)) {
            totalR += r
            totalG += g
            totalB += b
            validCount++

            val score = sat * 0.7f + (1f - abs(value - 0.55f)) * 0.3f
            if (score > bestScore) {
                bestScore = score
                bestPixel = pixel
            }
        }
    }

    if (scaled != bitmap) {
        scaled.recycle()
    }

    val chosen = if (bestScore > 0f) {
        bestPixel
    } else if (validCount > 0) {
        android.graphics.Color.rgb(
            (totalR / validCount).toInt(),
            (totalG / validCount).toInt(),
            (totalB / validCount).toInt()
        )
    } else {
        android.graphics.Color.rgb(27, 59, 95)
    }

    return Color(chosen)
}

internal fun generateFallbackColor(key: String): Color {
    val palettes = listOf(
        Color(0xFF1B3B5F), // Deep cerulean / navy
        Color(0xFF1A4636), // Deep emerald
        Color(0xFF5E3018), // Warm burnt sienna / amber
        Color(0xFF4C1D38), // Deep wine / plum
        Color(0xFF2C3E50), // Slate midnight
        Color(0xFF18424B)  // Deep teal
    )
    val index = abs(key.hashCode()) % palettes.size
    return palettes[index]
}
