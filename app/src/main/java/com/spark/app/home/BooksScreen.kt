package com.spark.app.home

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.spark.app.ui.LoadingState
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val BookFilters = listOf("All", "Editor's Choice", "Audio", "Philosophy", "Self-Growth", "Stories")

@Composable
fun BooksScreen(
    state: BooksUiState,
    onRetry: () -> Unit,
    offline: Boolean,
    onRetryConnection: () -> Unit,
    onOpenReels: () -> Unit,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .onGloballyPositioned { coords ->
                rootBounds = coords.boundsInRoot()
            }
    ) {
        when (state) {
            is BooksUiState.Loading -> {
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
                        LoadingState("Loading curated library…")
                    }
                }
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
                        offline = offline,
                        onRetryConnection = onRetryConnection,
                        bottomClearance = bottomClearance,
                        onOpenMe = onOpenMe
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = selectedBook != null,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
            enter = fadeIn(animationSpec = tween(SparkMotion.FadeInMs)) +
                scaleIn(
                    initialScale = 0.86f,
                    transformOrigin = morphOrigin,
                    animationSpec = SparkMotion.spatialEnter
                ),
            exit = fadeOut(animationSpec = tween(SparkMotion.FadeOutMs)) +
                scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = morphOrigin,
                    animationSpec = tween(SparkMotion.FadeOutMs)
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

@Composable
private fun BooksContent(
    content: BooksUiState.Content,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    onSelectBook: (BookDto, Rect?) -> Unit,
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
            Spacer(Modifier.height(SparkSpacing.sectionGap))
        }

        if (selectedFilter != "All") {
            item(key = "category_header", contentType = "category_header") {
                Column(modifier = Modifier.padding(horizontal = SparkSpacing.pageGutter)) {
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
                    onShowAll = { onSelectFilter("All") }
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
            text = "Public domain book summaries and chapter audio.",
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
    LazyRow(
        contentPadding = PaddingValues(horizontal = SparkSpacing.pageGutter),
        horizontalArrangement = Arrangement.spacedBy(SparkSpacing.contentGap)
    ) {
        items(
            items = filters,
            key = { it },
            contentType = { "filter_chip" }
        ) { filter ->
            val isSelected = filter == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) SparkPalette.Forest else SparkPalette.Raise1,
                animationSpec = tween(durationMillis = SparkMotion.FadeInMs),
                label = "filterChipBg_$filter"
            )
            val borderCol by animateColorAsState(
                targetValue = if (isSelected) SparkPalette.Teal.copy(alpha = 0.55f) else SparkPalette.Line,
                animationSpec = tween(durationMillis = SparkMotion.FadeInMs),
                label = "filterChipBorder_$filter"
            )
            val textCol by animateColorAsState(
                targetValue = if (isSelected) SparkPalette.OnPage else SparkPalette.OnPageDim,
                animationSpec = tween(durationMillis = SparkMotion.FadeInMs),
                label = "filterChipText_$filter"
            )

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(SparkShapes.pill)
                    .background(bg)
                    .border(1.dp, borderCol, SparkShapes.pill)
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
                        shape = SparkShapes.pill,
                        role = Role.Tab
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = filter,
                    style = SparkType.meta.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textCol
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterShelf(
    filterName: String,
    onShowAll: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    Surface(
        modifier = Modifier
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
            Button(
                onClick = {
                    haptics.tick()
                    onShowAll()
                },
                shape = SparkShapes.pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SparkPalette.Amber,
                    contentColor = SparkPalette.OnAmber
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Show all books",
                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun BookCard(
    book: BookDto,
    onClick: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    val context = LocalContext.current
    var coverBounds by remember { mutableStateOf<Rect?>(null) }

    val imageRequest = remember(book.coverUrl) {
        if (book.coverUrl.isNullOrBlank()) null
        else {
            ImageRequest.Builder(context)
                .data(book.coverUrl)
                .crossfade(false)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    }

    Column(
        modifier = modifier
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onClick(coverBounds)
                },
                shape = SparkShapes.slab,
                squishScale = 0.97f,
                role = Role.Button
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
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "${book.title} cover",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ProceduralBookCover(
                    title = book.title,
                    author = book.author,
                    seedKey = book.id,
                    tier = CoverTier.FULL,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (book.hasAudio) {
                Box(
                    modifier = Modifier
                        .padding(SparkSpacing.contentGap)
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clip(SparkShapes.pill)
                        .background(SparkPalette.Ink.copy(alpha = 0.82f))
                        .border(0.75.dp, SparkPalette.OnPage.copy(alpha = 0.35f), SparkShapes.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_headphones_16),
                        contentDescription = "Audiobook available",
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
            val chapterLabel = when (book.chapterCount) {
                0 -> "0 chapters"
                1 -> "1 chapter"
                else -> "${book.chapterCount} chapters"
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

/**
 * In-screen Book Detail overlay with predictive-back + swipe-down-to-dismiss,
 * clamped warm ambient backdrop, orbital halos, and chapter audio/reading actions.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    var backProgress by remember(book.id) { mutableFloatStateOf(0f) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PredictiveBackHandler(enabled = visible) { progress ->
            try {
                progress.collect { backEvent ->
                    backProgress = backEvent.progress.coerceIn(0f, 1f)
                }
                backProgress = 0f
                onDismiss()
            } catch (_: CancellationException) {
                backProgress = 0f
            }
        }
    } else {
        BackHandler(enabled = visible, onBack = onDismiss)
    }

    val scrollState = rememberScrollState()
    val nestedScrollConnection = remember(book.id, dismissThresholdPx) {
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
                if (source == NestedScrollSource.UserInput && scrollState.value == 0 && available.y > 0f) {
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

    val dragFraction = (dragOffset.value / dismissThresholdPx).coerceIn(0f, 1f)
    val dismissProgress = maxOf(dragFraction, backProgress)
    val overlayScale = 1f - (0.06f * dismissProgress)
    val overlayCornerDp = (28f * dismissProgress).dp
    val overlayShape = RoundedCornerShape(overlayCornerDp)

    val audioUi by player?.state?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val hasActiveMiniPlayer = audioUi?.url?.isNotBlank() == true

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

    val isCurrentBookPlaying = remember(audioUi, book) {
        val currentUrl = audioUi?.url.orEmpty()
        val currentTitle = audioUi?.title.orEmpty()
        if (currentUrl.isBlank()) {
            false
        } else {
            currentTitle.contains(book.title, ignoreCase = true) ||
                book.chapters.any { ch ->
                    val chUrl = ch.audioUrl.orEmpty()
                    chUrl.isNotBlank() && (
                        currentUrl == chUrl ||
                            currentUrl.endsWith(chUrl) ||
                            currentUrl.substringAfterLast("/").substringBefore("?") ==
                            chUrl.substringAfterLast("/").substringBefore("?")
                        )
                }
        }
    }
    val isAudioPlayingNow = isCurrentBookPlaying && (audioUi?.playing == true)
    val isAudioBufferingNow = isCurrentBookPlaying && (audioUi?.buffering == true)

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

    val animatedDominantColor by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(durationMillis = 650),
        label = "bookAmbientGlow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * (1f - dismissProgress * 0.65f)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = overlayScale
                    scaleY = overlayScale
                    translationY = dragOffset.value
                }
                .clip(overlayShape)
                .background(SparkPalette.Ink)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* Consume background taps while overlay is open. */ }
                )
        ) {
            // Warm clamped ambient radial glow + orbital halos + vertical falloff
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width * 0.5f, size.height * 0.22f)
                        val radialRadius = (size.width * 1.15f).coerceAtLeast(1f)
                        val radialBrush = Brush.radialGradient(
                            colors = listOf(
                                animatedDominantColor.copy(alpha = 0.65f),
                                animatedDominantColor.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radialRadius
                        )
                        val falloffBrush = Brush.verticalGradient(
                            0.0f to animatedDominantColor.copy(alpha = 0.28f),
                            0.36f to animatedDominantColor.copy(alpha = 0.14f),
                            0.68f to SparkPalette.Page.copy(alpha = 0.94f),
                            1.0f to SparkPalette.Ink
                        )
                        val haloStroke = Stroke(width = 1.dp.toPx())
                        val r1 = size.minDimension * 0.26f
                        val r2 = size.minDimension * 0.42f
                        val r3 = size.minDimension * 0.58f
                        onDrawBehind {
                            drawRect(brush = radialBrush)
                            drawRect(brush = falloffBrush)
                            drawCircle(
                                color = animatedDominantColor.copy(alpha = 0.16f),
                                radius = r1,
                                center = center,
                                style = haloStroke
                            )
                            drawCircle(
                                color = SparkPalette.OnPage.copy(alpha = 0.06f),
                                radius = r2,
                                center = center,
                                style = haloStroke
                            )
                            drawCircle(
                                color = SparkPalette.OnPage.copy(alpha = 0.035f),
                                radius = r3,
                                center = center,
                                style = haloStroke
                            )
                        }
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

                    Text(
                        text = "Book Details",
                        style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.OnPage
                    )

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

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection)
                        .verticalScroll(scrollState)
                        .padding(horizontal = SparkSpacing.pageGutter, vertical = SparkSpacing.contentGap)
                        .padding(bottom = if (hasActiveMiniPlayer) 96.dp else 28.dp)
                ) {
                    if (isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SparkSpacing.sectionGap)
                        ) {
                            DetailCoverArtwork(
                                book = book,
                                ambientColor = animatedDominantColor,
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
                                ambientColor = animatedDominantColor,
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

                    Spacer(Modifier.height(20.dp))

                    // Action Buttons (stacked at >= 1.5x fontScale to prevent clipping)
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
                                        isPaused = audioUi?.playing == false,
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
                                        isPaused = audioUi?.playing == false,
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

                    Spacer(Modifier.height(22.dp))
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
                        text = "Listen to narration or read card summaries",
                        style = SparkType.meta,
                        color = SparkPalette.OnPageDim
                    )

                    Spacer(Modifier.height(14.dp))

                    if (book.chapters.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = SparkShapes.slab,
                            color = SparkPalette.Raise1.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "Full chapter summaries and audio being formatted.",
                                style = SparkType.meta,
                                color = SparkPalette.OnPageDim,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        book.chapters.forEachIndexed { index, chapter ->
                            ChapterRowItem(
                                index = index + 1,
                                chapter = chapter,
                                bookTitle = book.title,
                                author = book.author,
                                coverUrl = book.coverUrl,
                                player = player,
                                playlist = audioPlaylist,
                                onDismiss = onDismiss,
                                onOpenAudioPlayer = onOpenAudioPlayer,
                                onOpenChapterInReels = onOpenChapterInReels
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }

            if (hasActiveMiniPlayer && player != null) {
                MiniAudioPlayer(
                    player = player,
                    onOpen = {
                        onDismiss()
                        onOpenAudioPlayer()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = SparkSpacing.cardInset, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailCoverArtwork(
    book: BookDto,
    ambientColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = SparkShapes.slab,
                spotColor = ambientColor.copy(alpha = 0.8f)
            )
            .clip(SparkShapes.slab)
            .background(SparkPalette.Raise1)
            .border(1.dp, SparkPalette.OnPage.copy(alpha = 0.16f), SparkShapes.slab)
    ) {
        if (!book.coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(book.coverUrl)
                    .crossfade(true)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = book.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ProceduralBookCover(
                title = book.title,
                author = book.author,
                seedKey = book.id,
                tier = CoverTier.FULL,
                modifier = Modifier.fillMaxSize()
            )
        }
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
            text = "By ${book.author}",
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
            BadgePill(text = "Public Domain")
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

    Button(
        onClick = onClick,
        enabled = hasPlayableAudio,
        modifier = modifier.heightIn(min = 48.dp),
        shape = SparkShapes.slab,
        colors = ButtonDefaults.buttonColors(
            containerColor = SparkPalette.Amber,
            contentColor = SparkPalette.OnAmber,
            disabledContainerColor = SparkPalette.Raise2,
            disabledContentColor = SparkPalette.Muted
        )
    ) {
        when {
            !hasPlayableAudio -> {
                Icon(
                    painter = painterResource(R.drawable.ic_book_outlined_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            isAudioBufferingNow -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = SparkPalette.OnAmber,
                    strokeWidth = 2.dp
                )
            }
            else -> {
                MorphingPlayPauseGlyph(
                    isPlaying = isAudioPlayingNow,
                    color = SparkPalette.OnAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun DetailReadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = SparkShapes.slab,
        border = BorderStroke(1.dp, SparkPalette.Outline.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = SparkPalette.OnPage)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_book_filled_24),
            contentDescription = null,
            tint = SparkPalette.OnPage,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Read in Reels",
            style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = SparkPalette.OnPage
        )
    }
}

@Composable
private fun ChapterRowItem(
    index: Int,
    chapter: BookChapterDto,
    bookTitle: String,
    author: String,
    coverUrl: String?,
    player: AudioPlayerBox?,
    playlist: List<PlaylistItem>,
    onDismiss: () -> Unit,
    onOpenAudioPlayer: () -> Unit,
    onOpenChapterInReels: (String) -> Unit
) {
    val haptics = rememberSparkHaptics()
    val audioUi by player?.state?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val hasChapterAudio = !chapter.audioUrl.isNullOrBlank() && player != null

    val isThisChapter = remember(audioUi, chapter) {
        val currentUrl = audioUi?.url.orEmpty()
        val chUrl = chapter.audioUrl.orEmpty()
        if (currentUrl.isBlank() || chUrl.isBlank()) {
            false
        } else {
            currentUrl == chUrl ||
                currentUrl.endsWith(chUrl) ||
                currentUrl.substringAfterLast("/").substringBefore("?") ==
                chUrl.substringAfterLast("/").substringBefore("?")
        }
    }
    val isThisChapterPlaying = isThisChapter && (audioUi?.playing == true)
    val isThisChapterBuffering = isThisChapter && (audioUi?.buffering == true)

    val rowBorder = if (isThisChapter) {
        SparkPalette.Amber.copy(alpha = 0.55f)
    } else {
        SparkPalette.Line.copy(alpha = 0.75f)
    }
    val rowBg = if (isThisChapter) {
        SparkPalette.Raise2
    } else {
        SparkPalette.Raise1.copy(alpha = 0.85f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SparkShapes.slab,
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(SparkShapes.pill)
                    .background(SparkPalette.Ink.copy(alpha = 0.55f))
                    .border(
                        1.dp,
                        if (isThisChapter) SparkPalette.Amber.copy(alpha = 0.5f) else SparkPalette.Line,
                        SparkShapes.pill
                    ),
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
                                        queue = playlist,
                                        isBookPlayback = true,
                                        coverUrl = coverUrl,
                                        author = author,
                                        bookTitle = bookTitle
                                    )
                                    onDismiss()
                                    onOpenAudioPlayer()
                                }
                            },
                            enabled = hasChapterAudio,
                            shape = SparkShapes.pill,
                            role = Role.Button,
                            contentDescription = when {
                                !hasChapterAudio -> "Text only chapter"
                                isThisChapterPlaying -> "Pause chapter"
                                else -> "Play chapter"
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(SparkShapes.pill)
                            .background(
                                when {
                                    isThisChapterPlaying || isThisChapterBuffering -> SparkPalette.Amber
                                    hasChapterAudio -> SparkPalette.Raise3
                                    else -> SparkPalette.Raise2.copy(alpha = 0.5f)
                                }
                            )
                            .border(
                                1.dp,
                                if (isThisChapterPlaying || isThisChapterBuffering) {
                                    SparkPalette.Amber
                                } else {
                                    SparkPalette.Line.copy(alpha = if (hasChapterAudio) 0.9f else 0.45f)
                                },
                                SparkShapes.pill
                            ),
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
                                onOpenChapterInReels(chapter.id)
                            },
                            shape = SparkShapes.pill,
                            role = Role.Button,
                            contentDescription = "Read chapter"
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
