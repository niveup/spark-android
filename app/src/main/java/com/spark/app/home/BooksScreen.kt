package com.spark.app.home

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.spark.app.R
import com.spark.app.audio.AudioPlayerBox
import com.spark.app.audio.MiniAudioPlayer
import com.spark.app.audio.PlaylistItem
import com.spark.app.audio.extractDominantColor
import com.spark.app.audio.generateFallbackColor
import com.spark.app.data.remote.BookChapterDto
import com.spark.app.data.remote.BookDto
import com.spark.app.ui.EmptyState
import com.spark.app.ui.ErrorState
import com.spark.app.ui.OfflineConnectivityButton
import com.spark.app.ui.theme.CoverTier
import com.spark.app.ui.theme.EmptyDeckIllustration
import com.spark.app.ui.theme.EqualizerBars
import com.spark.app.ui.theme.MorphingPlayPauseGlyph
import com.spark.app.ui.theme.OrnamentalDivider
import com.spark.app.ui.theme.ProceduralBookCover
import com.spark.app.ui.theme.SparkFont
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val BookFilters = listOf("All", "Editor's Choice", "Audio", "Philosophy", "Self-Growth", "Stories")

/** Minimal playback identity observed once per BookDetailOverlay (ignores 250ms position ticks). */
private data class BookPlaybackSnapshot(
    val url: String = "",
    val playing: Boolean = false,
    val buffering: Boolean = false
)

@Composable
fun BooksScreen(
    state: BooksUiState,
    onRetry: () -> Unit,
    offline: Boolean,
    onRetryConnection: () -> Unit,
    onOpenReels: () -> Unit,
    onDismissRefreshError: () -> Unit = {},
    onOpenChapterInReels: (String) -> Unit = {},
    onOpenMe: () -> Unit = {},
    player: AudioPlayerBox? = null,
    onOpenAudioPlayer: () -> Unit = {},
    bottomClearance: Dp = 100.dp
) {
    var selectedBook by remember { mutableStateOf<BookDto?>(null) }
    var lastSelectedBook by remember { mutableStateOf<BookDto?>(null) }
    if (selectedBook != null) {
        lastSelectedBook = selectedBook
    }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var rootBounds by remember { mutableStateOf<Rect?>(null) }
    var tappedCardBounds by remember { mutableStateOf<Rect?>(null) }

    val morphOrigin = remember(tappedCardBounds, rootBounds) {
        val card = tappedCardBounds
        val root = rootBounds
        if (card != null && root != null && root.width > 0f && root.height > 0f) {
            TransformOrigin(
                pivotFractionX = ((card.center.x - root.left) / root.width).coerceIn(0.12f, 0.88f),
                pivotFractionY = ((card.center.y - root.top) / root.height).coerceIn(0.12f, 0.88f),
            )
        } else {
            TransformOrigin(0.5f, 0.35f)
        }
    }

    // Subtle GPU depth push-back on the grid while BookDetailOverlay is open.
    val backdropProgress = animateFloatAsState(
        targetValue = if (selectedBook != null) 1f else 0f,
        animationSpec = if (selectedBook != null) {
            spring(dampingRatio = 0.9f, stiffness = 460f, visibilityThreshold = 0.001f)
        } else {
            tween(durationMillis = 170, easing = FastOutLinearInEasing)
        },
        label = "booksBackdropDepth"
    )

    // Pre-warm cover bitmaps into Coil memory/disk cache so cards & detail hero appear instantaneously.
    val context = LocalContext.current
    val booksList = (state as? BooksUiState.Content)?.books
    LaunchedEffect(booksList) {
        val items = booksList ?: return@LaunchedEffect
        val loader = context.imageLoader
        items.forEach { book ->
            val url = book.coverUrl?.takeIf { it.isNotBlank() } ?: return@forEach
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(url)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .onGloballyPositioned { coords ->
                rootBounds = coords.boundsInRoot()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = backdropProgress.value
                    val scale = 1f - 0.04f * p
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - 0.25f * p
                }
        ) {
            when (state) {
                is BooksUiState.Loading -> {
                    BooksLoadingSkeleton(
                        offline = offline,
                        onRetryConnection = onRetryConnection,
                        onOpenMe = onOpenMe,
                        bottomClearance = bottomClearance
                    )
                }

                is BooksUiState.Error -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        BooksHeader(
                            offline = offline,
                            onRetryConnection = onRetryConnection,
                            onOpenMe = onOpenMe
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ErrorState(
                                text = state.message,
                                onRetry = onRetry
                            )
                        }
                    }
                }

                is BooksUiState.Content -> {
                    if (state.books.isEmpty()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            BooksHeader(
                                offline = offline,
                                onRetryConnection = onRetryConnection,
                                onOpenMe = onOpenMe
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyState(
                                    text = "No books in library yet.",
                                    actionLabel = "Retry",
                                    onAction = onRetry
                                )
                            }
                        }
                    } else {
                        BooksContent(
                            content = state,
                            selectedFilter = selectedFilter,
                            onSelectFilter = { selectedFilter = it },
                            onSelectBook = { book, bounds ->
                                tappedCardBounds = bounds
                                selectedBook = book
                            },
                            onRefresh = onRetry,
                            onDismissRefreshError = onDismissRefreshError,
                            offline = offline,
                            onRetryConnection = onRetryConnection,
                            bottomClearance = bottomClearance,
                            onOpenMe = onOpenMe
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedBook != null,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
            enter = fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.90f,
                    transformOrigin = morphOrigin,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = morphOrigin,
                    animationSpec = tween(durationMillis = 165, easing = FastOutLinearInEasing)
                )
        ) {
            val book = lastSelectedBook
            if (book != null) {
                BookDetailOverlay(
                    visible = selectedBook != null,
                    book = book,
                    onDismiss = { selectedBook = null },
                    onOpenReels = {
                        selectedBook = null
                        onOpenReels()
                    },
                    onOpenChapterInReels = { chapterId ->
                        selectedBook = null
                        onOpenChapterInReels(chapterId)
                    },
                    player = player,
                    onOpenAudioPlayer = onOpenAudioPlayer
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BooksContent(
    content: BooksUiState.Content,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    onSelectBook: (BookDto, Rect?) -> Unit,
    onRefresh: () -> Unit,
    onDismissRefreshError: () -> Unit,
    offline: Boolean,
    onRetryConnection: () -> Unit,
    bottomClearance: Dp,
    onOpenMe: () -> Unit
) {
    val filteredList = remember(content, selectedFilter) {
        when (selectedFilter) {
            "Editor's Choice" -> content.editorsChoice
            "Audio" -> content.audio
            "Philosophy" -> content.philosophy
            "Self-Growth" -> content.growth
            "Stories" -> content.stories
            else -> content.books
        }
    }
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = content.isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = content.isRefreshing,
                containerColor = SparkPalette.Raise2,
                color = SparkPalette.Amber,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomClearance + 24.dp)
        ) {
            item(key = "header", contentType = "header") {
                BooksHeader(
                    offline = offline,
                    onRetryConnection = onRetryConnection,
                    onOpenMe = onOpenMe
                )
            }

            item(key = "filter_chips", contentType = "filter_chips") {
                FilterChipsRow(
                    filters = BookFilters,
                    selected = selectedFilter,
                    onSelect = onSelectFilter
                )
                Spacer(Modifier.height(SparkSpacing.rowGap))
            }

            item(key = "refresh_error", contentType = "refresh_error") {
                AnimatedVisibility(
                    visible = content.refreshError != null,
                    enter = expandVertically(spring(dampingRatio = 0.88f, stiffness = 480f)) +
                        fadeIn(tween(160)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    val errorMsg = content.refreshError.orEmpty()
                    RefreshErrorBanner(
                        message = errorMsg,
                        onRetry = onRefresh,
                        onDismiss = onDismissRefreshError,
                        modifier = Modifier.padding(
                            start = SparkSpacing.pageGutter,
                            end = SparkSpacing.pageGutter,
                            bottom = SparkSpacing.rowGap
                        )
                    )
                }
            }

            if (selectedFilter != "All") {
                item(key = "category_header", contentType = "category_header") {
                    Column(
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = tween(160),
                                fadeOutSpec = tween(120),
                                placementSpec = spring(dampingRatio = 0.9f, stiffness = 480f)
                            )
                            .padding(horizontal = SparkSpacing.pageGutter)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedFilter,
                                style = SparkType.cardTitle,
                                color = SparkPalette.OnPage,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = if (filteredList.size == 1) "1 book" else "${filteredList.size} books",
                                style = SparkType.meta.tabular(),
                                color = SparkPalette.OnPageDim
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item(key = "empty_filter", contentType = "empty_filter") {
                    EmptyFilterShelf(
                        filterName = selectedFilter,
                        onShowAll = { onSelectFilter("All") },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(180),
                            fadeOutSpec = tween(130)
                        )
                    )
                }
            } else {
                items(
                    items = filteredList.chunked(2),
                    key = { pair -> pair.joinToString("-") { it.id } },
                    contentType = { "grid_row" }
                ) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                fadeOutSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing),
                                placementSpec = spring(dampingRatio = 0.9f, stiffness = 480f)
                            )
                            .padding(horizontal = SparkSpacing.pageGutter, vertical = SparkSpacing.contentGap),
                        horizontalArrangement = Arrangement.spacedBy(SparkSpacing.sectionGap)
                    ) {
                        BookCard(
                            book = pair[0],
                            onClick = { bounds -> onSelectBook(pair[0], bounds) },
                            modifier = Modifier.weight(1f)
                        )
                        if (pair.size > 1) {
                            BookCard(
                                book = pair[1],
                                onClick = { bounds -> onSelectBook(pair[1], bounds) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RefreshErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SparkShapes.slab,
        color = SparkPalette.ClayContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SparkPalette.Clay.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = SparkType.compactMeta,
                color = SparkPalette.OnPage,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onRetry()
                        },
                        shape = SparkShapes.pill,
                        role = Role.Button
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Retry",
                    style = SparkType.compactMeta.copy(fontWeight = FontWeight.SemiBold),
                    color = SparkPalette.Amber
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = SparkShapes.pill,
                        role = Role.Button,
                        contentDescription = "Dismiss refresh error"
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = SparkPalette.OnPageDim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun BooksLoadingSkeleton(
    offline: Boolean,
    onRetryConnection: () -> Unit,
    onOpenMe: () -> Unit,
    bottomClearance: Dp
) {
    val pulseTransition = rememberInfiniteTransition(label = "booksSkeletonPulse")
    val pulseAlpha = pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "booksSkeletonAlpha"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = PaddingValues(bottom = bottomClearance + 24.dp)
    ) {
        item {
            BooksHeader(
                offline = offline,
                onRetryConnection = onRetryConnection,
                onOpenMe = onOpenMe
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SparkSpacing.pageGutter),
                horizontalArrangement = Arrangement.spacedBy(SparkSpacing.contentGap)
            ) {
                listOf(58.dp, 110.dp, 72.dp, 92.dp).forEach { w ->
                    Box(
                        modifier = Modifier
                            .width(w)
                            .height(40.dp)
                            .graphicsLayer { alpha = pulseAlpha.value }
                            .clip(SparkShapes.pill)
                            .background(SparkPalette.Raise2)
                    )
                }
            }
            Spacer(Modifier.height(SparkSpacing.sectionGap))
        }
        items(3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SparkSpacing.pageGutter, vertical = SparkSpacing.contentGap),
                horizontalArrangement = Arrangement.spacedBy(SparkSpacing.sectionGap)
            ) {
                repeat(2) {
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .graphicsLayer { alpha = pulseAlpha.value }
                                .clip(SparkShapes.slab)
                                .background(SparkPalette.Raise2)
                                .border(1.dp, SparkPalette.Line.copy(alpha = 0.4f), SparkShapes.slab)
                        )
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(14.dp)
                                .graphicsLayer { alpha = pulseAlpha.value }
                                .clip(RoundedCornerShape(4.dp))
                                .background(SparkPalette.Raise2)
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.54f)
                                .height(12.dp)
                                .graphicsLayer { alpha = pulseAlpha.value }
                                .clip(RoundedCornerShape(4.dp))
                                .background(SparkPalette.Raise2)
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .height(12.dp)
                                .graphicsLayer { alpha = pulseAlpha.value }
                                .clip(RoundedCornerShape(4.dp))
                                .background(SparkPalette.Raise3)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BooksHeader(
    offline: Boolean,
    onRetryConnection: () -> Unit,
    onOpenMe: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = SparkSpacing.pageGutter, vertical = SparkSpacing.rowGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CURATED SHELF",
                    style = SparkType.kicker,
                    color = SparkPalette.Amber
                )
                Spacer(Modifier.height(SparkSpacing.labelGap))
                Text(
                    text = "Books",
                    style = SparkType.pageTitle,
                    color = SparkPalette.OnPage,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (offline) {
                    OfflineConnectivityButton(
                        onRetry = onRetryConnection,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(SparkShapes.pill)
                        .sparkPress(
                            onClick = {
                                haptics.tick()
                                onOpenMe()
                            },
                            squishScale = 0.92f,
                            shape = SparkShapes.pill,
                            role = Role.Button,
                            contentDescription = "Open profile"
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(SparkShapes.pill)
                            .background(SparkPalette.Raise1)
                            .border(1.dp, SparkPalette.Line, SparkShapes.pill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_spark_mark),
                            contentDescription = null,
                            tint = SparkPalette.Amber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(SparkSpacing.labelGap))
        Text(
            text = "Summaries and chapter audio.",
            style = SparkType.meta,
            color = SparkPalette.OnPageDim,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FilterChipsRow(
    filters: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val haptics = rememberSparkHaptics()
    val listState = rememberLazyListState()
    LaunchedEffect(selected) {
        val index = filters.indexOf(selected)
        if (index >= 0) {
            listState.animateScrollToItem(
                index = (index - 1).coerceAtLeast(0)
            )
        }
    }

    val activeBg = SparkPalette.Forest
    val inactiveBg = SparkPalette.Raise1
    val activeBorder = SparkPalette.Teal.copy(alpha = 0.55f)
    val inactiveBorder = SparkPalette.Line
    val activeText = SparkPalette.OnPage
    val inactiveText = SparkPalette.OnPageDim
    val chipTextStyle = remember { SparkType.meta.copy(fontWeight = FontWeight.Medium) }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = SparkSpacing.pageGutter),
        horizontalArrangement = Arrangement.spacedBy(SparkSpacing.contentGap)
    ) {
        items(
            items = filters,
            key = { it },
            contentType = { "filter_chip" }
        ) { filter ->
            val isSelected = filter == selected
            // Single draw-phase animation per chip: zero recomposition & zero width jitter on tap.
            val progress = animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = 560f,
                    visibilityThreshold = 0.001f
                ),
                label = "filterChipProgress_$filter"
            )

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(SparkShapes.pill)
                    .drawBehind {
                        val p = progress.value.coerceIn(0f, 1f)
                        val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                        drawRoundRect(
                            color = lerp(inactiveBg, activeBg, p),
                            cornerRadius = radius
                        )
                        drawRoundRect(
                            color = lerp(inactiveBorder, activeBorder, p),
                            cornerRadius = radius,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    }
                    .sparkPress(
                        onClick = {
                            if (!isSelected) {
                                haptics.tick()
                                onSelect(filter)
                            }
                        },
                        squishScale = 0.94f,
                        shape = SparkShapes.pill,
                        role = Role.Tab
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = filter,
                    style = chipTextStyle,
                    color = { lerp(inactiveText, activeText, progress.value.coerceIn(0f, 1f)) },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterShelf(
    filterName: String,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SparkSpacing.pageGutter, vertical = SparkSpacing.contentGap),
        shape = SparkShapes.card,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyDeckIllustration(modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(14.dp))
            Text(
                text = "No books in $filterName yet",
                style = SparkType.cardTitle.copy(fontSize = 18.sp),
                color = SparkPalette.OnPage,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Switch back to All to browse every curated summary and audiobook.",
                style = SparkType.body,
                color = SparkPalette.OnPageDim,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(SparkShapes.pill)
                    .background(SparkPalette.Amber)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onShowAll()
                        },
                        squishScale = 0.95f,
                        shape = SparkShapes.pill,
                        role = Role.Button
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Show all books",
                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                    color = SparkPalette.OnAmber
                )
            }
        }
    }
}

@Composable
private fun BookCoverImage(
    book: BookDto,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadFailed by remember(book.coverUrl) { mutableStateOf(false) }

    val imageRequest = remember(book.coverUrl) {
        val url = book.coverUrl?.takeIf { it.isNotBlank() } ?: return@remember null
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(180)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    if (imageRequest != null && !loadFailed) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { loadFailed = true },
            modifier = modifier
        )
    } else {
        ProceduralBookCover(
            title = book.title,
            author = book.author,
            seedKey = book.id,
            tier = CoverTier.FULL,
            modifier = modifier
        )
    }
}

@Composable
private fun BookCard(
    book: BookDto,
    onClick: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    var coverBounds by remember { mutableStateOf<Rect?>(null) }
    val chapterLabel = when (book.chapterCount) {
        0 -> "0 chapters"
        1 -> "1 chapter"
        else -> "${book.chapterCount} chapters"
    }
    val cardDescription = buildString {
        append(book.title)
        if (book.author.isNotBlank()) append(" by ${book.author}")
        append(", $chapterLabel")
        if (book.hasAudio) append(", audiobook available")
    }

    Column(
        modifier = modifier
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick(coverBounds)
                },
                shape = SparkShapes.slab,
                squishScale = 0.96f,
                glowAlpha = 0.05f,
                role = Role.Button,
                contentDescription = cardDescription
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .onGloballyPositioned { coords -> coverBounds = coords.boundsInRoot() }
                .clip(SparkShapes.slab)
                .background(SparkPalette.Raise3)
                .border(1.dp, SparkPalette.Line, SparkShapes.slab)
        ) {
            BookCoverImage(
                book = book,
                modifier = Modifier.fillMaxSize()
            )

            if (book.hasAudio) {
                Box(
                    modifier = Modifier
                        .padding(SparkSpacing.contentGap)
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clip(SparkShapes.pill)
                        .background(SparkPalette.Ink.copy(alpha = 0.84f))
                        .border(0.75.dp, SparkPalette.OnPage.copy(alpha = 0.35f), SparkShapes.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_headphones_16),
                        contentDescription = null,
                        tint = SparkPalette.OnPage,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(SparkSpacing.contentGap))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = book.title,
                    style = SparkType.body.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = SparkPalette.OnPage,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = book.author.ifBlank { "Unknown" },
                    style = SparkType.compactMeta,
                    color = SparkPalette.OnPageDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = chapterLabel,
                style = SparkType.meta.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = if (book.chapterCount > 0) SparkPalette.Amber else SparkPalette.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun matchesAudioUrl(currentUrl: String, candidateUrl: String): Boolean {
    if (currentUrl.isBlank() || candidateUrl.isBlank()) return false
    if (currentUrl == candidateUrl) return true
    val cleanCurrent = currentUrl.substringBefore("?").substringAfterLast("/")
    val cleanCandidate = candidateUrl.substringBefore("?").substringAfterLast("/")
    return cleanCurrent.isNotBlank() && cleanCurrent == cleanCandidate
}

/**
 * In-screen Book Detail overlay with zero-recomposition predictive-back + swipe-down-to-dismiss,
 * single playback observer (no 250ms tick recompositions), draw-phase ambient glow, and lazy chapters.
 */
@Composable
private fun BookDetailOverlay(
    visible: Boolean,
    book: BookDto,
    onDismiss: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenChapterInReels: (String) -> Unit,
    player: AudioPlayerBox?,
    onOpenAudioPlayer: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberSparkHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isLargeFont = configuration.fontScale >= 1.5f

    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    val dragOffset = remember(book.id) { Animatable(0f) }
    val backProgress = remember(book.id) { mutableFloatStateOf(0f) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PredictiveBackHandler(enabled = visible) { progress ->
            try {
                progress.collect { backEvent ->
                    backProgress.floatValue = backEvent.progress.coerceIn(0f, 1f)
                }
                backProgress.floatValue = 0f
                onDismiss()
            } catch (_: CancellationException) {
                backProgress.floatValue = 0f
            }
        }
    } else {
        BackHandler(enabled = visible, onBack = onDismiss)
    }

    val listState = rememberLazyListState()
    val isScrolledPastHero by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280
        }
    }
    val topBarTitleProgress = animateFloatAsState(
        targetValue = if (isScrolledPastHero) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "detailTopTitleCrossfade"
    )

    val nestedScrollConnection = remember(book.id, dismissThresholdPx, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragOffset.value > 0f && available.y < 0f) {
                    val consumedY = available.y.coerceAtLeast(-dragOffset.value)
                    scope.launch {
                        dragOffset.snapTo((dragOffset.value + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    scope.launch {
                        dragOffset.snapTo((dragOffset.value + available.y).coerceAtLeast(0f))
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.value > 0f) {
                    if (dragOffset.value >= dismissThresholdPx || available.y >= 900f) {
                        haptics.tick()
                        onDismiss()
                    } else {
                        dragOffset.animateTo(0f, SparkMotion.snappySpring)
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    // Observe ONLY track identity + playing/buffering state ONCE (never 250ms position ticks,
    // never 49 separate collectors across a 48-chapter book).
    val initialPlayback = remember(player) {
        val snap = player?.snapshot()
        BookPlaybackSnapshot(
            url = snap?.url.orEmpty(),
            playing = snap?.playing == true,
            buffering = snap?.buffering == true
        )
    }
    val playback by remember(player) {
        player?.state
            ?.map { BookPlaybackSnapshot(it.url.orEmpty(), it.playing, it.buffering) }
            ?.distinctUntilChanged()
    }?.collectAsStateWithLifecycle(initialValue = initialPlayback)
        ?: remember { mutableStateOf(BookPlaybackSnapshot()) }
    val hasActiveMiniPlayer = playback.url.isNotBlank()

    val audioPlaylist = remember(book) {
        book.chapters.mapNotNull { ch ->
            val audioUrl = ch.audioUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PlaylistItem(
                url = audioUrl,
                title = ch.title,
                coverUrl = book.coverUrl,
                author = book.author,
                bookTitle = book.title
            )
        }
    }
    val hasPlayableAudio = audioPlaylist.isNotEmpty() && player != null

    val isCurrentBookPlaying = remember(playback.url, book.chapters) {
        playback.url.isNotBlank() && book.chapters.any { ch ->
            matchesAudioUrl(playback.url, ch.audioUrl.orEmpty())
        }
    }
    val isAudioPlayingNow = isCurrentBookPlaying && playback.playing
    val isAudioBufferingNow = isCurrentBookPlaying && playback.buffering

    var dominantColor by remember(book.id) {
        mutableStateOf(clampLuminance(generateFallbackColor(book.title)))
    }
    LaunchedEffect(book.coverUrl, book.title) {
        val cover = book.coverUrl
        dominantColor = if (!cover.isNullOrBlank()) {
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
                    val raw = if (drawable is android.graphics.drawable.BitmapDrawable) {
                        extractDominantColor(drawable.bitmap)
                    } else {
                        generateFallbackColor(book.title)
                    }
                    clampLuminance(raw)
                } catch (_: Exception) {
                    clampLuminance(generateFallbackColor(book.title))
                }
            }
        } else {
            clampLuminance(generateFallbackColor(book.title))
        }
    }

    // Read animatedDominantColorState.value ONLY inside drawBehind so the 450ms bloom
    // triggers zero recompositions across BookDetailOverlay.
    val dominantColorState = animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "bookAmbientGlow"
    )

    // Subtle choreographed hero entrance (pure draw-phase translationY + alpha).
    val heroReveal = remember(book.id) { Animatable(0f) }
    LaunchedEffect(book.id) {
        heroReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 440f, visibilityThreshold = 0.001f)
        )
    }

    val scrimInteractionSource = remember { MutableInteractionSource() }
    val heroCornerPx = with(density) { 28.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val dragFrac = (dragOffset.value / dismissThresholdPx).coerceIn(0f, 1f)
                val dismissProgress = maxOf(dragFrac, backProgress.floatValue)
                drawRect(Color.Black.copy(alpha = 0.56f * (1f - dismissProgress * 0.65f)))
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dragFrac = (dragOffset.value / dismissThresholdPx).coerceIn(0f, 1f)
                    val dismissProgress = maxOf(dragFrac, backProgress.floatValue)
                    val scale = 1f - (0.06f * dismissProgress)
                    scaleX = scale
                    scaleY = scale
                    translationY = dragOffset.value
                    shape = RoundedCornerShape(heroCornerPx * dismissProgress)
                    clip = dismissProgress > 0.001f
                }
                .background(SparkPalette.Ink)
                .clickable(
                    interactionSource = scrimInteractionSource,
                    indication = null,
                    onClick = { /* Consume background taps while overlay is open. */ }
                )
        ) {
            // Clamped ambient radial glow + subtle orbital halos drawn purely in draw phase.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val glow = dominantColorState.value
                        val center = Offset(size.width * 0.5f, size.height * 0.22f)
                        val radialRadius = (size.width * 1.15f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glow.copy(alpha = 0.58f),
                                    glow.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = radialRadius
                            )
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to glow.copy(alpha = 0.22f),
                                0.36f to glow.copy(alpha = 0.11f),
                                0.68f to SparkPalette.Page.copy(alpha = 0.94f),
                                1.0f to SparkPalette.Ink
                            )
                        )
                        val stroke = Stroke(width = 1.dp.toPx())
                        drawCircle(glow.copy(alpha = 0.11f), size.minDimension * 0.26f, center, style = stroke)
                        drawCircle(SparkPalette.OnPage.copy(alpha = 0.045f), size.minDimension * 0.42f, center, style = stroke)
                        drawCircle(SparkPalette.OnPage.copy(alpha = 0.025f), size.minDimension * 0.58f, center, style = stroke)
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Action Bar (supports vertical swipe-down-to-dismiss)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                if (delta > 0f || dragOffset.value > 0f) {
                                    scope.launch {
                                        dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f))
                                    }
                                }
                            },
                            onDragStopped = { velocity ->
                                if (dragOffset.value >= dismissThresholdPx ||
                                    (dragOffset.value > 0f && velocity >= 900f)
                                ) {
                                    haptics.tick()
                                    onDismiss()
                                } else {
                                    scope.launch {
                                        dragOffset.animateTo(0f, SparkMotion.snappySpring)
                                    }
                                }
                            }
                        )
                        .padding(horizontal = SparkSpacing.contentGap, vertical = SparkSpacing.labelGap),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(SparkShapes.pill)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    onDismiss()
                                },
                                squishScale = 0.90f,
                                shape = SparkShapes.pill,
                                role = Role.Button,
                                contentDescription = "Back"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = SparkPalette.OnPage
                        )
                    }

                    // Keeps "Book Details" visible at top (smoke test + clear context)
                    // and smoothly crossfades to the book title once scrolled past the hero.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Book Details",
                            style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = SparkPalette.OnPage,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                val p = topBarTitleProgress.value
                                alpha = (1f - p).coerceIn(0f, 1f)
                                translationY = -8.dp.toPx() * p
                            }
                        )
                        Text(
                            text = book.title,
                            style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = SparkPalette.OnPage,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                val p = topBarTitleProgress.value
                                alpha = p.coerceIn(0f, 1f)
                                translationY = 8.dp.toPx() * (1f - p)
                            }
                        )
                    }

                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(SparkShapes.pill)
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        menuExpanded = true
                                    },
                                    squishScale = 0.90f,
                                    shape = SparkShapes.pill,
                                    role = Role.Button,
                                    contentDescription = "More options"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = null,
                                tint = SparkPalette.OnPage
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(SparkPalette.Raise3)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Read in Reels",
                                        style = SparkType.body,
                                        color = SparkPalette.OnPage
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    val first = book.chapters.firstOrNull()
                                    if (first != null) onOpenChapterInReels(first.id) else onOpenReels()
                                }
                            )
                            if (hasPlayableAudio) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Open Player",
                                            style = SparkType.body,
                                            color = SparkPalette.OnPage
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        val firstAudio = book.chapters.firstOrNull { !it.audioUrl.isNullOrBlank() }
                                        val audioUrl = firstAudio?.audioUrl
                                        if (audioUrl != null) {
                                            player.playUrl(
                                                url = audioUrl,
                                                title = firstAudio.title,
                                                queue = audioPlaylist,
                                                isBookPlayback = true,
                                                coverUrl = book.coverUrl,
                                                author = book.author,
                                                bookTitle = book.title
                                            )
                                        }
                                        onDismiss()
                                        onOpenAudioPlayer()
                                    }
                                )
                            }
                        }
                    }
                }

                // Lazy scrollable content: instant open even on 48+ chapter books.
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = SparkSpacing.pageGutter,
                        end = SparkSpacing.pageGutter,
                        top = SparkSpacing.contentGap,
                        bottom = if (hasActiveMiniPlayer) 108.dp else 44.dp
                    )
                ) {
                    item(key = "hero", contentType = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val p = heroReveal.value
                                    alpha = p.coerceIn(0f, 1f)
                                    translationY = 14.dp.toPx() * (1f - p)
                                }
                        ) {
                            if (isLargeFont) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(SparkSpacing.sectionGap)
                                ) {
                                    DetailCoverArtwork(
                                        book = book,
                                        ambientColorState = dominantColorState,
                                        interactive = hasPlayableAudio,
                                        onClick = {
                                            haptics.tick()
                                            handleBookAudioAction(
                                                book = book,
                                                audioPlaylist = audioPlaylist,
                                                isCurrentBookPlaying = isCurrentBookPlaying,
                                                isPaused = !playback.playing,
                                                player = player,
                                                onDismiss = onDismiss,
                                                onOpenAudioPlayer = onOpenAudioPlayer
                                            )
                                        },
                                        modifier = Modifier
                                            .width(148.dp)
                                            .height(222.dp)
                                    )
                                    DetailHeroMeta(
                                        book = book,
                                        centered = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    DetailCoverArtwork(
                                        book = book,
                                        ambientColorState = dominantColorState,
                                        interactive = hasPlayableAudio,
                                        onClick = {
                                            haptics.tick()
                                            handleBookAudioAction(
                                                book = book,
                                                audioPlaylist = audioPlaylist,
                                                isCurrentBookPlaying = isCurrentBookPlaying,
                                                isPaused = !playback.playing,
                                                player = player,
                                                onDismiss = onDismiss,
                                                onOpenAudioPlayer = onOpenAudioPlayer
                                            )
                                        },
                                        modifier = Modifier
                                            .width(132.dp)
                                            .height(198.dp)
                                    )
                                    DetailHeroMeta(
                                        book = book,
                                        centered = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }

                    item(key = "actions", contentType = "actions") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val p = heroReveal.value
                                    alpha = p.coerceIn(0f, 1f)
                                    translationY = 18.dp.toPx() * (1f - p)
                                }
                        ) {
                            if (isLargeFont) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(SparkSpacing.rowGap)
                                ) {
                                    DetailAudioButton(
                                        hasPlayableAudio = hasPlayableAudio,
                                        isCurrentBookPlaying = isCurrentBookPlaying,
                                        isAudioBufferingNow = isAudioBufferingNow,
                                        isAudioPlayingNow = isAudioPlayingNow,
                                        onClick = {
                                            haptics.tick()
                                            handleBookAudioAction(
                                                book = book,
                                                audioPlaylist = audioPlaylist,
                                                isCurrentBookPlaying = isCurrentBookPlaying,
                                                isPaused = !playback.playing,
                                                player = player,
                                                onDismiss = onDismiss,
                                                onOpenAudioPlayer = onOpenAudioPlayer
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    DetailReadButton(
                                        onClick = {
                                            haptics.tick()
                                            val firstChapter = book.chapters.firstOrNull()
                                            if (firstChapter != null) {
                                                onOpenChapterInReels(firstChapter.id)
                                            } else {
                                                onOpenReels()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(SparkSpacing.rowGap)
                                ) {
                                    DetailAudioButton(
                                        hasPlayableAudio = hasPlayableAudio,
                                        isCurrentBookPlaying = isCurrentBookPlaying,
                                        isAudioBufferingNow = isAudioBufferingNow,
                                        isAudioPlayingNow = isAudioPlayingNow,
                                        onClick = {
                                            haptics.tick()
                                            handleBookAudioAction(
                                                book = book,
                                                audioPlaylist = audioPlaylist,
                                                isCurrentBookPlaying = isCurrentBookPlaying,
                                                isPaused = !playback.playing,
                                                player = player,
                                                onDismiss = onDismiss,
                                                onOpenAudioPlayer = onOpenAudioPlayer
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DetailReadButton(
                                        onClick = {
                                            haptics.tick()
                                            val firstChapter = book.chapters.firstOrNull()
                                            if (firstChapter != null) {
                                                onOpenChapterInReels(firstChapter.id)
                                            } else {
                                                onOpenReels()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                    }

                    item(key = "chapters_header", contentType = "chapters_header") {
                        OrnamentalDivider(starColor = SparkPalette.Amber.copy(alpha = 0.65f))
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Chapters & Recordings",
                            style = SparkType.cardTitle,
                            color = SparkPalette.OnPage,
                            modifier = Modifier.semantics { heading() }
                        )
                        Spacer(Modifier.height(SparkSpacing.labelGap))
                        Text(
                            text = "Tap a chapter to listen, or open its card summary.",
                            style = SparkType.meta,
                            color = SparkPalette.OnPageDim
                        )
                        Spacer(Modifier.height(14.dp))
                    }

                    if (book.chapters.isEmpty()) {
                        item(key = "empty_chapters", contentType = "empty_chapters") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = SparkShapes.slab,
                                color = SparkPalette.Raise1.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "Chapters aren't ready for this book yet.",
                                    style = SparkType.meta,
                                    color = SparkPalette.OnPageDim,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = book.chapters,
                            key = { _, chapter -> chapter.id },
                            contentType = { _, _ -> "chapter" }
                        ) { index, chapter ->
                            val hasChapterAudio = !chapter.audioUrl.isNullOrBlank() && player != null
                            val isThisChapter = playback.url.isNotBlank() &&
                                matchesAudioUrl(playback.url, chapter.audioUrl.orEmpty())
                            val isThisChapterPlaying = isThisChapter && playback.playing
                            val isThisChapterBuffering = isThisChapter && playback.buffering

                            ChapterRowItem(
                                index = index + 1,
                                chapter = chapter,
                                hasChapterAudio = hasChapterAudio,
                                isThisChapter = isThisChapter,
                                isThisChapterPlaying = isThisChapterPlaying,
                                isThisChapterBuffering = isThisChapterBuffering,
                                onPlayAudio = {
                                    if (isThisChapter && player != null) {
                                        if (!isThisChapterPlaying) {
                                            player.toggle()
                                        }
                                        onDismiss()
                                        onOpenAudioPlayer()
                                    } else if (!chapter.audioUrl.isNullOrBlank() && player != null) {
                                        player.playUrl(
                                            url = chapter.audioUrl,
                                            title = chapter.title,
                                            queue = audioPlaylist,
                                            isBookPlayback = true,
                                            coverUrl = book.coverUrl,
                                            author = book.author,
                                            bookTitle = book.title
                                        )
                                        onDismiss()
                                        onOpenAudioPlayer()
                                    }
                                },
                                onOpenChapterInReels = { onOpenChapterInReels(chapter.id) }
                            )
                            if (index < book.chapters.lastIndex) {
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = hasActiveMiniPlayer && player != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(SparkMotion.FadeInMs)),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(SparkMotion.FadeOutMs)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SparkSpacing.cardInset, vertical = 10.dp)
            ) {
                if (player != null) {
                    MiniAudioPlayer(
                        player = player,
                        onOpen = {
                            onDismiss()
                            onOpenAudioPlayer()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailCoverArtwork(
    book: BookDto,
    ambientColorState: androidx.compose.runtime.State<Color>,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                shadowElevation = 20.dp.toPx()
                shape = SparkShapes.slab
                clip = false
                spotShadowColor = ambientColorState.value.copy(alpha = 0.72f)
                ambientShadowColor = ambientColorState.value.copy(alpha = 0.35f)
            }
            .clip(SparkShapes.slab)
            .background(SparkPalette.Raise1)
            .then(
                if (interactive) {
                    Modifier.sparkPress(
                        onClick = onClick,
                        squishScale = 0.96f,
                        shape = SparkShapes.slab,
                        role = Role.Button,
                        contentDescription = "Play ${book.title}"
                    )
                } else {
                    Modifier
                }
            )
            .border(1.dp, SparkPalette.OnPage.copy(alpha = 0.16f), SparkShapes.slab)
    ) {
        BookCoverImage(
            book = book,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHeroMeta(
    book: BookDto,
    centered: Boolean,
    modifier: Modifier = Modifier
) {
    val align = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    val originBadge = when {
        book.isPublicDomain == true -> "Public Domain"
        !book.category.isNullOrBlank() -> book.category
        else -> "Curated"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = align
    ) {
        Text(
            text = book.title,
            style = SparkType.cardTitle.copy(
                fontFamily = SparkFont.Display,
                fontSize = 22.sp,
                lineHeight = 27.sp
            ),
            color = SparkPalette.OnPage,
            textAlign = textAlign
        )
        Spacer(Modifier.height(SparkSpacing.labelGap))
        Text(
            text = "By ${book.author.ifBlank { "Unknown" }}",
            style = SparkType.body.copy(fontSize = 14.sp),
            color = SparkPalette.OnPageDim,
            textAlign = textAlign
        )
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(
                space = 8.dp,
                alignment = align
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BadgePill(text = originBadge)
            if (book.hasAudio) {
                BadgePill(
                    text = "Audio",
                    iconRes = R.drawable.ic_headphones_16
                )
            } else {
                BadgePill(text = "Text only")
            }
        }
        if (book.chapterCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${book.chapterCount} chapter${if (book.chapterCount != 1) "s" else ""} available",
                style = SparkType.meta.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = SparkPalette.Amber,
                textAlign = textAlign
            )
        }
    }
}

@Composable
private fun DetailAudioButton(
    hasPlayableAudio: Boolean,
    isCurrentBookPlaying: Boolean,
    isAudioBufferingNow: Boolean,
    isAudioPlayingNow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when {
        !hasPlayableAudio -> "Text only"
        isCurrentBookPlaying && isAudioBufferingNow -> "Buffering…"
        isCurrentBookPlaying && isAudioPlayingNow -> "Playing"
        isCurrentBookPlaying -> "Resume"
        else -> "Play Audio"
    }
    val containerColor = if (hasPlayableAudio) SparkPalette.Amber else SparkPalette.Raise2
    val contentColor = if (hasPlayableAudio) SparkPalette.OnAmber else SparkPalette.Muted

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(SparkShapes.slab)
            .background(containerColor)
            .sparkPress(
                onClick = onClick,
                enabled = hasPlayableAudio,
                squishScale = 0.96f,
                shape = SparkShapes.slab,
                role = Role.Button,
                contentDescription = label
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                !hasPlayableAudio -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_book_outlined_24),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                isAudioBufferingNow -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = contentColor,
                        strokeWidth = 2.dp
                    )
                }
                else -> {
                    MorphingPlayPauseGlyph(
                        isPlaying = isAudioPlayingNow,
                        color = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = label,
                style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DetailReadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(SparkShapes.slab)
            .background(SparkPalette.Raise1.copy(alpha = 0.65f))
            .border(1.dp, SparkPalette.Outline.copy(alpha = 0.6f), SparkShapes.slab)
            .sparkPress(
                onClick = onClick,
                squishScale = 0.96f,
                shape = SparkShapes.slab,
                role = Role.Button,
                contentDescription = "Read in Reels"
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_book_filled_24),
                contentDescription = null,
                tint = SparkPalette.OnPage,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Read in Reels",
                style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = SparkPalette.OnPage,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ChapterRowItem(
    index: Int,
    chapter: BookChapterDto,
    hasChapterAudio: Boolean,
    isThisChapter: Boolean,
    isThisChapterPlaying: Boolean,
    isThisChapterBuffering: Boolean,
    onPlayAudio: () -> Unit,
    onOpenChapterInReels: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val activeProgress = animateFloatAsState(
        targetValue = if (isThisChapter) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "chapterActiveProgress"
    )
    val inactiveBg = SparkPalette.Raise1.copy(alpha = 0.85f)
    val activeBg = SparkPalette.Raise2
    val inactiveBorder = SparkPalette.Line.copy(alpha = 0.75f)
    val activeBorder = SparkPalette.Amber.copy(alpha = 0.55f)
    val radius = 14.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SparkShapes.slab)
            .drawBehind {
                val p = activeProgress.value.coerceIn(0f, 1f)
                val corner = CornerRadius(radius.toPx(), radius.toPx())
                drawRoundRect(
                    color = lerp(inactiveBg, activeBg, p),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = lerp(inactiveBorder, activeBorder, p),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .sparkPress(
                onClick = {
                    haptics.tick()
                    if (hasChapterAudio) onPlayAudio() else onOpenChapterInReels()
                },
                squishScale = 0.98f,
                shape = SparkShapes.slab,
                glowAlpha = 0.04f,
                role = Role.Button,
                stateDescription = when {
                    isThisChapterPlaying -> "Playing"
                    isThisChapterBuffering -> "Buffering"
                    isThisChapter -> "Paused"
                    else -> null
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(SparkShapes.pill)
                .background(SparkPalette.Ink.copy(alpha = 0.55f))
                .drawBehind {
                    val p = activeProgress.value.coerceIn(0f, 1f)
                    drawCircle(
                        color = lerp(SparkPalette.Line, SparkPalette.Amber.copy(alpha = 0.55f), p),
                        style = Stroke(width = 1.dp.toPx())
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (isThisChapter) {
                EqualizerBars(
                    isPlaying = isThisChapterPlaying,
                    color = SparkPalette.Amber,
                    modifier = Modifier.size(width = 18.dp, height = 14.dp)
                )
            } else {
                Text(
                    text = String.format(Locale.ROOT, "%02d", index),
                    style = SparkType.meta.tabular().copy(fontWeight = FontWeight.Bold),
                    color = SparkPalette.Amber
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chapter.title,
                style = SparkType.body.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
                color = SparkPalette.OnPage,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (chapter.actionLine.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = chapter.actionLine,
                    style = SparkType.compactMeta,
                    color = SparkPalette.OnPageDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!hasChapterAudio) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Text only",
                    style = SparkType.compactMeta,
                    color = SparkPalette.Muted
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            // 48dp Play Chapter Audio target
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onPlayAudio()
                        },
                        enabled = hasChapterAudio,
                        squishScale = 0.88f,
                        shape = SparkShapes.pill,
                        role = Role.Button,
                        contentDescription = when {
                            !hasChapterAudio -> "Text only chapter"
                            isThisChapterPlaying -> "Open playing chapter"
                            else -> "Play ${chapter.title}"
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val playFill = animateFloatAsState(
                    targetValue = if (isThisChapterPlaying || isThisChapterBuffering) 1f else 0f,
                    animationSpec = tween(durationMillis = 160),
                    label = "chapterPlayFill"
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(SparkShapes.pill)
                        .drawBehind {
                            val base = if (hasChapterAudio) SparkPalette.Raise3 else SparkPalette.Raise2.copy(alpha = 0.5f)
                            val p = playFill.value.coerceIn(0f, 1f)
                            drawCircle(color = lerp(base, SparkPalette.Amber, p))
                            val baseBorder = SparkPalette.Line.copy(alpha = if (hasChapterAudio) 0.9f else 0.45f)
                            drawCircle(
                                color = lerp(baseBorder, SparkPalette.Amber, p),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isThisChapterBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = SparkPalette.OnAmber,
                            strokeWidth = 2.dp
                        )
                    } else {
                        MorphingPlayPauseGlyph(
                            isPlaying = isThisChapterPlaying,
                            color = when {
                                isThisChapterPlaying -> SparkPalette.OnAmber
                                !hasChapterAudio -> SparkPalette.Muted.copy(alpha = 0.6f)
                                isThisChapter -> SparkPalette.Amber
                                else -> SparkPalette.OnPage
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 48dp Read Chapter in Reels target
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SparkShapes.pill)
                    .sparkPress(
                        onClick = {
                            haptics.tick()
                            onOpenChapterInReels()
                        },
                        squishScale = 0.88f,
                        shape = SparkShapes.pill,
                        role = Role.Button,
                        contentDescription = "Read ${chapter.title}"
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(SparkShapes.pill)
                        .background(SparkPalette.Raise3)
                        .border(1.dp, SparkPalette.Line, SparkShapes.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book_filled_24),
                        contentDescription = null,
                        tint = SparkPalette.OnPage,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    iconRes: Int? = null
) {
    Surface(
        shape = SparkShapes.notchedTag,
        color = SparkPalette.Raise3,
        border = BorderStroke(0.75.dp, SparkPalette.Line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = SparkPalette.Amber,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = SparkType.compactMeta,
                color = SparkPalette.OnPageDim
            )
        }
    }
}

private fun handleBookAudioAction(
    book: BookDto,
    audioPlaylist: List<PlaylistItem>,
    isCurrentBookPlaying: Boolean,
    isPaused: Boolean,
    player: AudioPlayerBox?,
    onDismiss: () -> Unit,
    onOpenAudioPlayer: () -> Unit
) {
    if (player == null) return
    if (isCurrentBookPlaying) {
        if (isPaused) {
            player.toggle()
        }
        onDismiss()
        onOpenAudioPlayer()
    } else {
        val firstAudioChapter = book.chapters.firstOrNull { !it.audioUrl.isNullOrBlank() }
        val audioUrl = firstAudioChapter?.audioUrl ?: return
        player.playUrl(
            url = audioUrl,
            title = firstAudioChapter.title,
            queue = audioPlaylist,
            isBookPlayback = true,
            coverUrl = book.coverUrl,
            author = book.author,
            bookTitle = book.title
        )
        onDismiss()
        onOpenAudioPlayer()
    }
}

private fun clampLuminance(color: Color, maxV: Float = 0.55f): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color.toArgb(), hsv)
    hsv[2] = hsv[2].coerceAtMost(maxV)
    return Color(AndroidColor.HSVToColor(hsv))
}
