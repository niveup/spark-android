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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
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
import com.spark.app.ui.theme.SparkFont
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
import kotlin.math.exp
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

    // Single outer AnimatedVisibility lives in AppNav; avoid nested double transitions.
    if (state.url == null) return

    val cardShape = RoundedCornerShape(18.dp)
    Box(modifier = modifier) {
        Surface(
            shape = cardShape,
            color = SparkPalette.Raise3,
            border = BorderStroke(1.dp, SparkPalette.Line),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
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
                                    animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing)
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
    val animatedProgressState = animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 280, easing = LinearEasing),
        label = "mini audio progress"
    )
    val fillColor = if (failed) SparkPalette.Clay else SparkPalette.Amber
    val trackColor = SparkPalette.Raise1
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .drawBehind {
                drawRect(color = trackColor)
                val f = animatedProgressState.value.coerceIn(0f, 1f)
                if (f > 0f) {
                    drawRect(
                        color = fillColor,
                        size = Size(size.width * f, size.height)
                    )
                }
            }
    )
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

    val playlist = remember(state.url, state.bookTitle) { player.getPlaylist() }
    val currentChapterIndex = remember(playlist, state.url) {
        val raw = player.getCurrentPlaylistIndex()
        when {
            raw in playlist.indices -> raw
            else -> playlist.indexOfFirst { isSameAudioUrl(it.url, state.url) }
        }
    }
    val hasNextChapter = playlist.isNotEmpty() && currentChapterIndex in 0 until playlist.lastIndex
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

    // Read dominantColorState.value ONLY inside drawBehind/graphicsLayer so the 480ms bloom
    // triggers zero recompositions across AudioPlayerOverlay.
    val dominantColorState = animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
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

    // Swipe-down-to-dismiss + Predictive Back physics (read in drawBehind/graphicsLayer only)
    val dragOffsetY = remember { Animatable(0f) }
    val backProgress = remember { mutableFloatStateOf(0f) }
    val dismissThresholdPx = with(density) { 100.dp.toPx() }

    LaunchedEffect(state.url) {
        dragOffsetY.snapTo(0f)
        backProgress.floatValue = 0f
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        BackHandler(enabled = !showChaptersSheet) {
            onDismiss()
        }
    } else {
        PredictiveBackHandler(enabled = !showChaptersSheet) { progress ->
            try {
                progress.collect { event ->
                    backProgress.floatValue = event.progress.coerceIn(0f, 1f)
                }
                haptics.tick()
                onDismiss()
            } catch (e: CancellationException) {
                backProgress.floatValue = 0f
                throw e
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Fading backdrop scrim (reads drag/back progress in the draw phase only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFraction = (dragOffsetY.value / dismissThresholdPx).coerceIn(0f, 1f)
                    val dismissFraction = max(dragFraction, backProgress.floatValue).coerceIn(0f, 1f)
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
                .graphicsLayer {
                    val dragFraction = (dragOffsetY.value / dismissThresholdPx).coerceIn(0f, 1f)
                    val dismissFraction = max(dragFraction, backProgress.floatValue).coerceIn(0f, 1f)
                    val sheetScale = 1f - (dismissFraction * 0.06f)
                    translationY = dragOffsetY.value + backProgress.floatValue * 42.dp.toPx()
                    scaleX = sheetScale
                    scaleY = sheetScale
                    val topCornerDp = (dismissFraction * 28f).dp
                    shape = RoundedCornerShape(topStart = topCornerDp, topEnd = topCornerDp)
                    clip = dismissFraction > 0.001f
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
                        val shouldDismiss = (dragOffsetY.value > dismissThresholdPx) ||
                            (velocity > 850f && dragOffsetY.value > 24f)
                        if (shouldDismiss) {
                            haptics.tick()
                            // Hand off directly to AppNav's slide-out transition (no double exit motion).
                            onDismiss()
                        } else {
                            coroutineScope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = SparkMotion.spatialEnter
                                )
                            }
                        }
                    }
                )
        ) {
            val coverGlowCenter = remember(screenWidth, screenHeight, density) {
                Offset(
                    with(density) { (screenWidth / 2).toPx() },
                    with(density) { (screenHeight * 0.27f).toPx() }
                )
            }
            val coverGlowRadius = remember(screenWidth, density) {
                with(density) { (screenWidth * 1.1f).toPx() }
            }

            // Luminance-clamped dominant radial glow + refined orbital halos (draw phase only)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glow = dominantColorState.value
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.56f),
                            glow.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = coverGlowCenter,
                        radius = coverGlowRadius
                    )
                )

                val haloStroke = Stroke(width = 1.dp.toPx())
                drawCircle(
                    color = SparkPalette.Amber.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.30f,
                    center = coverGlowCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = glow.copy(alpha = 0.13f),
                    radius = size.minDimension * 0.44f,
                    center = coverGlowCenter,
                    style = haloStroke
                )
                drawCircle(
                    color = SparkPalette.OnPage.copy(alpha = 0.035f),
                    radius = size.minDimension * 0.58f,
                    center = coverGlowCenter,
                    style = haloStroke
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to glow.copy(alpha = 0.20f),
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

                // --- Central Stage: Book Cover OR Continuous Streaming Transcript ---
                val coverHeight = (screenHeight * 0.34f).coerceIn(224.dp, 310.dp)
                val coverWidth = (coverHeight * (2f / 3f)).coerceIn(150.dp, 206.dp)

                AnimatedContent(
                    targetState = showTranscript,
                    transitionSpec = {
                        (fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(dampingRatio = 0.90f, stiffness = 460f)
                            )) togetherWith
                            (fadeOut(tween(durationMillis = 140, easing = FastOutLinearInEasing)) +
                                scaleOut(
                                    targetScale = 0.97f,
                                    animationSpec = tween(durationMillis = 140, easing = FastOutLinearInEasing)
                                ))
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
                            Box(
                                modifier = Modifier
                                    .height(coverHeight)
                                    .width(coverWidth)
                                    .graphicsLayer {
                                        shadowElevation = 24.dp.toPx()
                                        shape = coverShape
                                        clip = false
                                        val glow = dominantColorState.value
                                        spotShadowColor = glow.copy(alpha = 0.72f)
                                        ambientShadowColor = glow.copy(alpha = 0.35f)
                                    }
                                    .clip(coverShape)
                                    .background(SparkPalette.Raise1)
                                    .sparkPress(
                                        onClick = {
                                            haptics.tick()
                                            if (state.failed) {
                                                retryPlaybackPreservingMetadata(player, state)
                                            } else {
                                                player.toggle()
                                            }
                                        },
                                        squishScale = 0.97f,
                                        shape = coverShape,
                                        role = Role.Button,
                                        contentDescription = if (state.playing) "Pause $title" else "Play $title"
                                    )
                                    .border(1.dp, SparkPalette.OnPage.copy(alpha = 0.16f), coverShape)
                            ) {
                                if (!state.coverUrl.isNullOrBlank() && !coverLoadFailed) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(state.coverUrl)
                                            .crossfade(180)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .build(),
                                        contentDescription = null,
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

                // --- Pill Action Row: Chapters + Transcript Toggle (48dp touch targets) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (playlist.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .sparkPress(
                                    onClick = {
                                        haptics.press()
                                        showChaptersSheet = true
                                    },
                                    squishScale = 0.94f,
                                    shape = SparkShapes.pill,
                                    role = Role.Button,
                                    contentDescription = "Open chapters list, ${playlist.size} chapters"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(SparkShapes.pill)
                                    .background(SparkPalette.Raise2.copy(alpha = 0.85f))
                                    .border(1.dp, SparkPalette.Line, SparkShapes.pill)
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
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
                                    text = "Chapters",
                                    color = SparkPalette.OnPage,
                                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }

                    val transcriptProgress = animateFloatAsState(
                        targetValue = if (showTranscript) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f),
                        label = "transcriptPillProgress"
                    )
                    val inactivePillBg = SparkPalette.Raise2.copy(alpha = 0.85f)
                    val activePillBg = SparkPalette.Amber.copy(alpha = 0.16f)
                    val activePillBorder = SparkPalette.Amber.copy(alpha = 0.65f)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .sparkPress(
                                onClick = {
                                    haptics.press()
                                    showTranscript = !showTranscript
                                },
                                squishScale = 0.94f,
                                shape = SparkShapes.pill,
                                role = Role.Button,
                                stateDescription = if (showTranscript) "Transcript open" else "Cover open"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(SparkShapes.pill)
                                .drawBehind {
                                    val p = transcriptProgress.value.coerceIn(0f, 1f)
                                    val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                                    drawRoundRect(
                                        color = lerp(inactivePillBg, activePillBg, p),
                                        cornerRadius = r
                                    )
                                    drawRoundRect(
                                        color = lerp(SparkPalette.Line, activePillBorder, p),
                                        cornerRadius = r,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TranscriptLinesIcon(
                                color = if (showTranscript) SparkPalette.Amber else SparkPalette.OnPage,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicText(
                                text = if (showTranscript) "Cover" else "Transcript",
                                style = remember { SparkType.meta.copy(fontWeight = FontWeight.SemiBold) },
                                color = {
                                    lerp(
                                        SparkPalette.OnPage,
                                        SparkPalette.Amber,
                                        transcriptProgress.value.coerceIn(0f, 1f)
                                    )
                                }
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

                // --- Book Chapter Completion Bar ---
                if (playlist.size > 1 && currentChapterIndex >= 0) {
                    BookChapterProgressBar(
                        chapterIndex = currentChapterIndex,
                        totalChapters = playlist.size,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )
                }

                // --- 120fps Canvas Scrubber & Tabular Time Row ---
                OverlayScrubberSection(
                    player = player,
                    durationMs = duration,
                    failed = state.failed,
                    buffering = state.buffering,
                    playing = state.playing,
                    playbackSpeed = state.playbackSpeed,
                    scrubbing = scrubbing,
                    scrubPosition = scrubPosition
                )

                Spacer(Modifier.weight(0.08f))

                // --- Playback Controls Row (5-Button Cluster with kinetic animations) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Previous Chapter / Restart Chapter
                    ChapterSkipButton(
                        isNext = false,
                        enabled = true,
                        onClick = {
                            if (player.snapshot().positionMs > 3000L) {
                                player.seekTo(0L)
                            } else {
                                val didSkip = player.playPreviousChapter()
                                if (!didSkip) player.seekTo(0L)
                            }
                        }
                    )

                    // 2. Rewind 15s (whip rotation + amber ring pulse + number kick)
                    CircularSeekButton(
                        seconds = AudioPlayerBox.SEEK_STEP_SECONDS,
                        isForward = false,
                        onClick = { player.skipBack15() }
                    )

                    // 3. Central Luminous Play/Pause/Retry Button
                    val playBtnColor = if (state.failed) SparkPalette.Clay else SparkPalette.Amber
                    val playGlowColor = playBtnColor.copy(alpha = 0.45f)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                shadowElevation = 18.dp.toPx()
                                shape = CircleShape
                                clip = false
                                spotShadowColor = playGlowColor
                                ambientShadowColor = playGlowColor
                            }
                            .clip(CircleShape)
                            .background(
                                if (state.failed) {
                                    Brush.verticalGradient(listOf(SparkPalette.Clay, Color(0xFFD18270)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFFFFC570), SparkPalette.Amber))
                                }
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
                                squishScale = 0.90f,
                                shape = CircleShape,
                                role = Role.Button,
                                contentDescription = if (state.failed) "Retry playback" else if (state.playing) "Pause" else "Play"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.buffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(30.dp),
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

                    // 4. Fast Forward 15s (whip rotation + amber ring pulse + number kick)
                    CircularSeekButton(
                        seconds = AudioPlayerBox.SEEK_STEP_SECONDS,
                        isForward = true,
                        onClick = { player.skipForward15() }
                    )

                    // 5. Next Chapter (kinetic kick + accurate boundary dimming)
                    ChapterSkipButton(
                        isNext = true,
                        enabled = hasNextChapter || playlist.isEmpty(),
                        onClick = {
                            val skipped = player.playNextChapter()
                            if (!skipped) haptics.reject()
                        }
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
                        val sheetScrollState = rememberLazyListState(
                            initialFirstVisibleItemIndex = (currentChapterIndex - 2).coerceAtLeast(0)
                        )
                        LazyColumn(
                            state = sheetScrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(
                                items = playlist,
                                key = { index, item -> "${item.url}#$index" }
                            ) { index, item ->
                                val isCurrent = isSameAudioUrl(item.url, state.url)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isCurrent) SparkPalette.Amber.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .sparkPress(
                                            onClick = {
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
                                            },
                                            squishScale = 0.98f,
                                            shape = RoundedCornerShape(12.dp),
                                            role = Role.Button
                                        )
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
private fun BookChapterProgressBar(
    chapterIndex: Int,
    totalChapters: Int,
    modifier: Modifier = Modifier
) {
    val fraction = if (totalChapters > 0) {
        ((chapterIndex + 1).toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedFraction = animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 420f),
        label = "chapterCompletionFraction"
    )
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Chapter ${chapterIndex + 1} of $totalChapters"
            progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Ch ${chapterIndex + 1} / $totalChapters",
            color = SparkPalette.OnPageDim,
            style = SparkType.compactMeta.tabular().copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .drawBehind {
                    val corner = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                    drawRoundRect(
                        color = SparkPalette.Line.copy(alpha = 0.65f),
                        cornerRadius = corner
                    )
                    val f = animatedFraction.value.coerceIn(0f, 1f)
                    if (f > 0f) {
                        drawRoundRect(
                            color = SparkPalette.Amber.copy(alpha = 0.85f),
                            size = Size(size.width * f, size.height),
                            cornerRadius = corner
                        )
                    }
                }
        )
    }
}

@Composable
private fun OverlayScrubberSection(
    player: AudioPlayerBox,
    durationMs: Long,
    failed: Boolean,
    buffering: Boolean,
    playing: Boolean,
    playbackSpeed: Float,
    scrubbing: MutableState<Boolean>,
    scrubPosition: MutableFloatState
) {
    val haptics = rememberSparkHaptics()
    val initialPosition = remember(player) { player.snapshot().positionMs }
    val positionMs by remember(player) {
        player.state.map { it.positionMs }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialPosition)

    // Real-time continuous clock between 250ms player ticks so the scrubber glides at 120fps.
    val livePosMs = remember { mutableFloatStateOf(positionMs.toFloat()) }
    var anchorPosMs by remember { mutableLongStateOf(positionMs) }
    var anchorFrameNs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(positionMs) {
        anchorPosMs = positionMs
        anchorFrameNs = System.nanoTime()
        if (!scrubbing.value) {
            livePosMs.floatValue = positionMs.toFloat()
        }
    }
    LaunchedEffect(playing, buffering, playbackSpeed, durationMs) {
        if (!playing || buffering) return@LaunchedEffect
        val maxMs = durationMs.toFloat().coerceAtLeast(1f)
        while (true) {
            withFrameNanos {
                if (!scrubbing.value && anchorFrameNs > 0L) {
                    val elapsedMs = ((System.nanoTime() - anchorFrameNs) / 1_000_000f).coerceIn(0f, 550f)
                    livePosMs.floatValue = (anchorPosMs + elapsedMs * playbackSpeed).coerceIn(0f, maxMs)
                }
            }
        }
    }

    val grabProgress = animateFloatAsState(
        targetValue = if (scrubbing.value) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f),
        label = "scrubberGrab"
    )
    val safeDuration = durationMs.toFloat().coerceAtLeast(1f)
    val isScrubbing = scrubbing.value
    val displayedSecMs = if (isScrubbing) scrubPosition.floatValue.toLong() else positionMs
    val remainingMs = (durationMs - displayedSecMs).coerceAtLeast(0L)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .semantics {
                    contentDescription = "Playback position"
                    stateDescription = "${formatMinSec(displayedSecMs)} of ${formatMinSec(durationMs)}"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = (displayedSecMs.toFloat() / safeDuration).coerceIn(0f, 1f),
                        range = 0f..1f
                    )
                    if (durationMs > 0L) {
                        setProgress { target ->
                            player.seekTo((target.coerceIn(0f, 1f) * durationMs).toLong())
                            true
                        }
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val targetMs = (frac * durationMs).toLong()
                        haptics.tick()
                        livePosMs.floatValue = targetMs.toFloat()
                        player.seekTo(targetMs)
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            haptics.press()
                            scrubbing.value = true
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubPosition.floatValue = frac * durationMs
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubPosition.floatValue = frac * durationMs
                        },
                        onDragEnd = {
                            val target = scrubPosition.floatValue.toLong()
                            livePosMs.floatValue = target.toFloat()
                            haptics.tick()
                            player.seekTo(target)
                            scrubbing.value = false
                        },
                        onDragCancel = {
                            scrubbing.value = false
                        }
                    )
                }
                .drawBehind {
                    val g = grabProgress.value.coerceIn(0f, 1f)
                    val trackH = (4.dp.toPx() + 2.5.dp.toPx() * g)
                    val centerY = size.height * 0.5f
                    val thumbR = (6.dp.toPx() + 2.5.dp.toPx() * g)
                    val padX = 8.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val currentVal = if (scrubbing.value) scrubPosition.floatValue else livePosMs.floatValue
                    val frac = if (durationMs > 0L) (currentVal / safeDuration).coerceIn(0f, 1f) else 0f
                    val activeX = padX + frac * usableW
                    val corner = CornerRadius(trackH * 0.5f, trackH * 0.5f)
                    val activeColor = if (failed) SparkPalette.Clay else SparkPalette.Amber

                    drawRoundRect(
                        color = SparkPalette.Line.copy(alpha = 0.65f),
                        topLeft = Offset(padX, centerY - trackH * 0.5f),
                        size = Size(usableW, trackH),
                        cornerRadius = corner
                    )
                    if (frac > 0f) {
                        drawRoundRect(
                            color = activeColor,
                            topLeft = Offset(padX, centerY - trackH * 0.5f),
                            size = Size(usableW * frac, trackH),
                            cornerRadius = corner
                        )
                    }
                    if (g > 0.01f) {
                        drawCircle(
                            color = activeColor.copy(alpha = 0.22f * g),
                            radius = thumbR * 1.9f,
                            center = Offset(activeX, centerY)
                        )
                    }
                    drawCircle(
                        color = activeColor,
                        radius = thumbR,
                        center = Offset(activeX, centerY)
                    )
                }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMinSec(displayedSecMs),
                color = SparkPalette.OnPageDim,
                style = SparkType.compactMeta.tabular()
            )
            if (failed || buffering || durationMs <= 0L) {
                Text(
                    text = when {
                        failed -> "Stream error"
                        buffering -> "Connecting…"
                        else -> "Streaming"
                    },
                    color = if (failed) SparkPalette.Clay else SparkPalette.Muted,
                    style = SparkType.compactMeta
                )
            }
            Text(
                text = if (durationMs > 0) "-${formatMinSec(remainingMs)}" else "--:--",
                color = SparkPalette.Muted,
                style = SparkType.compactMeta.tabular()
            )
        }
    }
}

private const val TRANSCRIPT_INACTIVE_ALPHA = 0.26f
private const val TRANSCRIPT_LEAD_IN_MS = 200L
private const val TRANSCRIPT_TRAIL_OUT_MS = 240L
private const val TRANSCRIPT_MANUAL_PAUSE_MS = 2_400L

private data class TranscriptSpan(
    val startChar: Int,
    val endChar: Int,
    val startMs: Long,
    val endMs: Long,
    val cue: SubtitleCueDto
)

private data class TranscriptDocument(
    val text: String,
    val spans: List<TranscriptSpan>
)

private fun buildTranscriptDocument(cues: List<SubtitleCueDto>): TranscriptDocument {
    if (cues.isEmpty()) return TranscriptDocument("", emptyList())
    val ordered = cues.sortedBy { it.startMs }
    val sb = StringBuilder()
    val spans = ArrayList<TranscriptSpan>(ordered.size)
    val whitespace = Regex("\\s+")
    for (cue in ordered) {
        val cleaned = cue.text.trim().replace(whitespace, " ")
        if (cleaned.isEmpty()) continue
        if (sb.isNotEmpty()) sb.append(' ')
        val startChar = sb.length
        sb.append(cleaned)
        val endChar = sb.length
        val safeEnd = if (cue.endMs > cue.startMs) cue.endMs else cue.startMs + 1_500L
        spans.add(
            TranscriptSpan(
                startChar = startChar,
                endChar = endChar,
                startMs = cue.startMs,
                endMs = safeEnd,
                cue = cue
            )
        )
    }
    return TranscriptDocument(sb.toString(), spans)
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Optical smoothstep opacity factor [0..1] for how prominently [span] shines at [posMs]. */
private fun spanHighlightAlpha(span: TranscriptSpan, posMs: Long): Float = when {
    posMs in span.startMs..span.endMs -> 1f
    posMs < span.startMs -> smoothstep(
        edge0 = (span.startMs - TRANSCRIPT_LEAD_IN_MS).toFloat(),
        edge1 = span.startMs.toFloat(),
        x = posMs.toFloat()
    )
    else -> 1f - smoothstep(
        edge0 = span.endMs.toFloat(),
        edge1 = (span.endMs + TRANSCRIPT_TRAIL_OUT_MS).toFloat(),
        x = posMs.toFloat()
    )
}

private fun findSpanForCharOffset(spans: List<TranscriptSpan>, offset: Int): TranscriptSpan? {
    var low = 0
    var high = spans.lastIndex
    while (low <= high) {
        val mid = (low + high) ushr 1
        val span = spans[mid]
        when {
            offset < span.startChar -> high = mid - 1
            offset >= span.endChar -> low = mid + 1
            else -> return span
        }
    }
    return null
}

private fun findAnchorSpanIndex(spans: List<TranscriptSpan>, posMs: Long): Int {
    if (spans.isEmpty()) return -1
    var low = 0
    var high = spans.lastIndex
    var candidate = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        val span = spans[mid]
        if (span.startMs <= posMs) {
            candidate = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    if (candidate >= 0) return candidate
    return 0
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
    val initialSnapshot = remember(player) { player.snapshot() }
    val positionMs by remember(player) {
        player.state.map { it.positionMs }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialSnapshot.positionMs)
    val isPlaying by remember(player) {
        player.state.map { it.playing && !it.buffering }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialSnapshot.playing && !initialSnapshot.buffering)
    val playbackSpeed by remember(player) {
        player.state.map { it.playbackSpeed }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialSnapshot.playbackSpeed)

    LiveTranscriptPane(
        cues = cues,
        isLoading = isLoading,
        positionMs = positionMs,
        isPlaying = isPlaying,
        playbackSpeed = playbackSpeed,
        scrubbing = scrubbing,
        scrubPosition = scrubPosition,
        onSeekToCue = onSeekToCue,
        modifier = modifier
    )
}

@Composable
private fun LiveTranscriptPane(
    cues: List<SubtitleCueDto>,
    isLoading: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    scrubbing: MutableState<Boolean>,
    scrubPosition: MutableFloatState,
    onSeekToCue: (SubtitleCueDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val doc = remember(cues) { buildTranscriptDocument(cues) }
    val currentScrubbing by rememberUpdatedState(scrubbing.value)
    val currentScrubPos by rememberUpdatedState(scrubPosition.floatValue)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentSpeed by rememberUpdatedState(playbackSpeed.coerceIn(0.5f, 2.5f))

    // Continuous real-time clock anchored to each ExoPlayer tick so text opacity & scroll
    // advance at a rock-steady constant pace with zero 250ms stop-start surges.
    val livePosMs = remember(doc) { mutableFloatStateOf(positionMs.toFloat()) }
    var anchorPosMs by remember(doc) { mutableLongStateOf(positionMs) }
    var anchorNano by remember(doc) { mutableLongStateOf(0L) }
    LaunchedEffect(positionMs, doc) {
        anchorPosMs = positionMs
        anchorNano = System.nanoTime()
        val delta = abs(positionMs.toFloat() - livePosMs.floatValue)
        if (!currentIsPlaying || delta > 1_200f) {
            livePosMs.floatValue = positionMs.toFloat()
        }
    }

    val scrollState = rememberScrollState()
    val subPixelOffset = remember(doc) { mutableFloatStateOf(0f) }
    val isUserDragging by scrollState.interactionSource.collectIsDraggedAsState()
    var wasUserDragging by remember { mutableStateOf(false) }
    var lastManualDragEndMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isUserDragging) {
        if (wasUserDragging && !isUserDragging) {
            lastManualDragEndMs = android.os.SystemClock.uptimeMillis()
        }
        wasUserDragging = isUserDragging
    }

    var layoutResult by remember(doc) { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val topPaddingDp = 88.dp
    val bottomPaddingDp = 128.dp
    val topPaddingPx = remember(density) { with(density) { topPaddingDp.toPx() } }

    // Precompute vertical line midpoints per span once per layout so per-frame tracking is O(1).
    val spanCentersY = remember(doc, layoutResult) {
        val layout = layoutResult ?: return@remember FloatArray(0)
        FloatArray(doc.spans.size) { i ->
            val s = doc.spans[i]
            val c = s.startChar.coerceIn(0, (doc.text.length - 1).coerceAtLeast(0))
            val line = layout.getLineForOffset(c)
            (layout.getLineTop(line) + layout.getLineBottom(line)) * 0.5f
        }
    }

    // Constant-velocity sub-pixel upward scroll locked to cross-span continuous Y progression.
    LaunchedEffect(doc, layoutResult, viewportHeightPx) {
        if (doc.spans.isEmpty() || spanCentersY.isEmpty() || viewportHeightPx <= 0) return@LaunchedEffect
        var lastFrameNs = 0L
        var desiredScroll = scrollState.value.toFloat()
        while (true) {
            withFrameNanos { frameNs ->
                val dt = if (lastFrameNs == 0L) 0.016f
                else ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNs = frameNs

                // Advance continuous playback clock linearly between player ticks (never lags/surges).
                if (currentIsPlaying && !currentScrubbing && anchorNano > 0L) {
                    val elapsedMs = ((System.nanoTime() - anchorNano) / 1_000_000f).coerceIn(0f, 600f)
                    val targetClock = anchorPosMs + elapsedMs * currentSpeed
                    val gap = targetClock - livePosMs.floatValue
                    livePosMs.floatValue = when {
                        abs(gap) > 1_200f -> targetClock
                        gap > 0f -> livePosMs.floatValue + gap * (1f - exp(-dt * 14f))
                        else -> livePosMs.floatValue + gap * (1f - exp(-dt * 8f))
                    }
                } else if (currentScrubbing) {
                    livePosMs.floatValue = currentScrubPos
                }

                if (isUserDragging) {
                    desiredScroll = scrollState.value.toFloat()
                    subPixelOffset.floatValue = 0f
                    return@withFrameNanos
                }
                val sinceManualDrag = android.os.SystemClock.uptimeMillis() - lastManualDragEndMs
                if (lastManualDragEndMs > 0L && sinceManualDrag < TRANSCRIPT_MANUAL_PAUSE_MS && !currentScrubbing) {
                    desiredScroll = scrollState.value.toFloat()
                    subPixelOffset.floatValue = 0f
                    return@withFrameNanos
                }

                val pos = if (currentScrubbing) currentScrubPos else livePosMs.floatValue
                val idx = findAnchorSpanIndex(doc.spans, pos.toLong())
                if (idx >= 0) {
                    val span = doc.spans[idx]
                    val startY = spanCentersY[idx]
                    // Interpolate seamlessly across span -> next span (including silent pauses)
                    // so text drifts smoothly without stopping dead and surging on the next cue.
                    val focusY = if (idx < doc.spans.lastIndex) {
                        val nextSpan = doc.spans[idx + 1]
                        val nextY = spanCentersY[idx + 1]
                        val spanDuration = (nextSpan.startMs - span.startMs).coerceAtLeast(1L).toFloat()
                        val t = ((pos - span.startMs) / spanDuration).coerceIn(0f, 1f)
                        startY + (nextY - startY) * t
                    } else {
                        startY
                    }
                    val maxScroll = scrollState.maxValue.toFloat()
                    val target = (topPaddingPx + focusY - viewportHeightPx * 0.42f).coerceIn(0f, maxScroll)

                    val distance = target - desiredScroll
                    if (currentScrubbing || abs(distance) > 220f) {
                        // Fast smooth glide on scrub/seek jumps.
                        val k = 1f - exp(-dt * if (currentScrubbing) 20f else 9f)
                        desiredScroll += distance * k
                    } else {
                        // Constant-rate bounded velocity prevents "speed up / slow down" rubber-banding.
                        val maxSpeedPxPerSec = (viewportHeightPx * 0.42f) * currentSpeed.coerceAtLeast(0.75f)
                        val desiredStep = distance * (1f - exp(-dt * 4.5f))
                        val maxStep = maxSpeedPxPerSec * dt
                        desiredScroll += desiredStep.coerceIn(-maxStep, maxStep)
                    }
                    desiredScroll = desiredScroll.coerceIn(0f, maxScroll)

                    val coarseInt = desiredScroll.toInt()
                    if (coarseInt != scrollState.value) {
                        scrollState.dispatchRawDelta((coarseInt - scrollState.value).toFloat())
                    }
                    // Apply fractional sub-pixel remainder on the GPU for butter-smooth 120fps drift.
                    subPixelOffset.floatValue = -(desiredScroll - scrollState.value.toFloat())
                }
            }
        }
    }

    val transcriptStyle = remember {
        TextStyle(
            fontFamily = SparkFont.Display,
            fontWeight = FontWeight.Normal,
            fontSize = 19.5.sp,
            lineHeight = 31.sp,
            letterSpacing = (-0.2).sp,
            color = SparkPalette.OnPage.copy(alpha = TRANSCRIPT_INACTIVE_ALPHA)
        )
    }
    val verticalFadeMask = remember {
        Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.18f to Color.Black,
            0.80f to Color.Black,
            1.00f to Color.Transparent
        )
    }
    val spanPathCache = remember(layoutResult) { HashMap<Int, Path>(16) }

    Surface(
        shape = SparkShapes.card,
        color = SparkPalette.Raise1.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        when {
            isLoading && doc.text.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = SparkPalette.Amber,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            doc.text.isEmpty() -> {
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportHeightPx = it.height }
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = verticalFadeMask, blendMode = BlendMode.DstIn)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .graphicsLayer { translationY = subPixelOffset.floatValue }
                            .padding(
                                start = 22.dp,
                                end = 22.dp,
                                top = topPaddingDp,
                                bottom = bottomPaddingDp
                            )
                    ) {
                        BasicText(
                            text = doc.text,
                            style = transcriptStyle,
                            onTextLayout = { layoutResult = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(doc, layoutResult) {
                                    detectTapGestures { tapOffset ->
                                        val layout = layoutResult ?: return@detectTapGestures
                                        val charOffset = layout.getOffsetForPosition(tapOffset)
                                        val span = findSpanForCharOffset(doc.spans, charOffset)
                                        if (span != null) {
                                            lastManualDragEndMs = 0L
                                            onSeekToCue(span.cue)
                                        }
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    val layout = layoutResult ?: return@drawWithContent
                                    val pos = if (currentScrubbing) currentScrubPos.toLong() else livePosMs.floatValue.toLong()
                                    val anchorIdx = findAnchorSpanIndex(doc.spans, pos)
                                    if (anchorIdx < 0) return@drawWithContent
                                    val startIdx = (anchorIdx - 2).coerceAtLeast(0)
                                    val endIdx = (anchorIdx + 2).coerceAtMost(doc.spans.lastIndex)
                                    for (i in startIdx..endIdx) {
                                        val span = doc.spans[i]
                                        val alpha = spanHighlightAlpha(span, pos)
                                        if (alpha <= 0.01f) continue
                                        val safeStart = span.startChar.coerceIn(0, doc.text.length)
                                        val safeEnd = span.endChar.coerceIn(safeStart, doc.text.length)
                                        if (safeEnd <= safeStart) continue
                                        val path = spanPathCache.getOrPut(i) {
                                            layout.getPathForRange(safeStart, safeEnd)
                                        }
                                        clipPath(path) {
                                            drawText(
                                                textLayoutResult = layout,
                                                color = SparkPalette.OnPage.copy(alpha = alpha)
                                            )
                                        }
                                    }
                                }
                        )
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

    val animatedSpeed = animateFloatAsState(
        targetValue = liveSpeed,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 560f),
        label = "speedDialNeedle"
    )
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
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(SparkShapes.pill)
                            .sparkPress(
                                onClick = {
                                    haptics.press()
                                    onClose()
                                },
                                squishScale = 0.92f,
                                shape = SparkShapes.pill,
                                role = Role.Button
                            )
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Done",
                            color = SparkPalette.OnPageDim,
                            style = SparkType.compactMeta.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Tactile horizontal ruler canvas (smooth spring needle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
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
                    val totalTicks = 25
                    val padX = 14.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val activeFraction = ((animatedSpeed.value - minSpeed) / (maxSpeed - minSpeed)).coerceIn(0f, 1f)
                    val activeX = padX + activeFraction * usableW

                    for (i in 0..totalTicks) {
                        val x = padX + (i.toFloat() / totalTicks) * usableW
                        val isMajor = i % 5 == 0
                        val tickH = if (isMajor) size.height * 0.56f else size.height * 0.30f
                        val topY = (size.height - tickH) / 2f
                        val nearActive = abs(x - activeX) < 12.dp.toPx()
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

                    drawLine(
                        color = SparkPalette.Amber,
                        start = Offset(activeX, 4.dp.toPx()),
                        end = Offset(activeX, size.height - 4.dp.toPx()),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Quick preset chips (48dp touch target, smooth draw-phase selection)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { preset ->
                    val selected = abs(liveSpeed - preset) < 0.03f
                    val label = if (preset == 1.0f || preset == 2.0f) "${preset.toInt()}×" else "${preset}×"
                    val chipProgress = animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = tween(durationMillis = 160),
                        label = "speedPreset_$label"
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    liveSpeed = preset
                                    onSpeedChange(preset)
                                },
                                squishScale = 0.92f,
                                shape = SparkShapes.pill,
                                role = Role.Button
                            )
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(SparkShapes.pill)
                                .drawBehind {
                                    val p = chipProgress.value.coerceIn(0f, 1f)
                                    val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                                    drawRoundRect(
                                        color = SparkPalette.Amber.copy(alpha = 0.18f * p),
                                        cornerRadius = r
                                    )
                                    drawRoundRect(
                                        color = lerp(
                                            SparkPalette.Line.copy(alpha = 0.5f),
                                            SparkPalette.Amber.copy(alpha = 0.65f),
                                            p
                                        ),
                                        cornerRadius = r,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = label,
                                style = remember { SparkType.compactMeta.tabular().copy(fontWeight = FontWeight.SemiBold) },
                                color = { lerp(SparkPalette.OnPageDim, SparkPalette.Amber, chipProgress.value.coerceIn(0f, 1f)) }
                            )
                        }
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
    val scope = rememberCoroutineScope()
    val arcRotation = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(1f) }
    val labelKick = remember { Animatable(0f) }
    val direction = if (isForward) 1f else -1f

    Box(
        modifier = modifier
            .size(52.dp)
            .drawBehind {
                val p = pulseProgress.value
                if (p < 0.99f) {
                    drawCircle(
                        color = SparkPalette.Amber.copy(alpha = 0.28f * (1f - p)),
                        radius = (size.minDimension * 0.42f) + (size.minDimension * 0.20f * p)
                    )
                }
            }
            .sparkPress(
                onClick = {
                    haptics.tick()
                    scope.launch {
                        arcRotation.snapTo(0f)
                        arcRotation.animateTo(
                            targetValue = direction * 54f,
                            animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
                        )
                        arcRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f)
                        )
                    }
                    scope.launch {
                        pulseProgress.snapTo(0f)
                        pulseProgress.animateTo(1f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
                    }
                    scope.launch {
                        labelKick.snapTo(0f)
                        labelKick.animateTo(direction * 4f, tween(durationMillis = 70))
                        labelKick.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 500f))
                    }
                    onClick()
                },
                squishScale = 0.88f,
                shape = CircleShape,
                role = Role.Button,
                contentDescription = if (isForward) "Skip forward $seconds seconds" else "Skip back $seconds seconds"
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer { rotationZ = arcRotation.value }
        ) {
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
            style = SparkType.compactMeta.tabular().copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.graphicsLayer {
                translationX = labelKick.value.dp.toPx()
            }
        )
    }
}

@Composable
private fun ChapterSkipButton(
    isNext: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    val scope = rememberCoroutineScope()
    val kickOffset = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(1f) }
    val direction = if (isNext) 1f else -1f
    val iconColor = if (enabled) SparkPalette.OnPage else SparkPalette.Muted.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .size(48.dp)
            .drawBehind {
                val p = pulseProgress.value
                if (p < 0.99f) {
                    drawCircle(
                        color = SparkPalette.Amber.copy(alpha = 0.25f * (1f - p)),
                        radius = (size.minDimension * 0.36f) + (size.minDimension * 0.18f * p)
                    )
                }
            }
            .sparkPress(
                onClick = {
                    haptics.tick()
                    scope.launch {
                        kickOffset.snapTo(0f)
                        kickOffset.animateTo(direction * 7f, tween(durationMillis = 75, easing = FastOutSlowInEasing))
                        kickOffset.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 480f))
                    }
                    scope.launch {
                        pulseProgress.snapTo(0f)
                        pulseProgress.animateTo(1f, tween(durationMillis = 250, easing = FastOutSlowInEasing))
                    }
                    onClick()
                },
                enabled = enabled,
                squishScale = 0.88f,
                shape = CircleShape,
                role = Role.Button,
                contentDescription = if (isNext) "Next chapter" else "Previous chapter"
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { translationX = kickOffset.value.dp.toPx() }
        ) {
            val barWidth = 2.5.dp.toPx()
            if (isNext) {
                val triangle = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width - barWidth - 2.dp.toPx(), size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(triangle, color = iconColor)
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(size.width - barWidth, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )
            } else {
                drawRoundRect(
                    color = iconColor,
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
                drawPath(triangle, color = iconColor)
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
            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .sparkPress(
                onClick = onToggleDial,
                squishScale = 0.92f,
                shape = RoundedCornerShape(12.dp),
                role = Role.Button
            )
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
                .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .sparkPress(
                    onClick = {
                        haptics.press()
                        expanded = true
                    },
                    squishScale = 0.92f,
                    shape = RoundedCornerShape(12.dp),
                    role = Role.Button
                )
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
            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onToggle()
                },
                squishScale = 0.92f,
                shape = RoundedCornerShape(12.dp),
                role = Role.Button
            )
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
