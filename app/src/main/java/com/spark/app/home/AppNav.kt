package com.spark.app.home

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spark.app.R
import com.spark.app.audio.AudioPlayerBox
import com.spark.app.audio.AudioPlayerOverlay
import com.spark.app.audio.MiniAudioPlayer
import com.spark.app.audio.TtsHelper
import com.spark.app.data.CardType
import com.spark.app.data.SavedExporter
import com.spark.app.data.SettingsStore
import com.spark.app.data.TokenStore
import com.spark.app.data.local.OfflineCache
import com.spark.app.data.remote.SparkApi
import com.spark.app.feed.FeedScreen
import com.spark.app.feed.FeedState
import com.spark.app.feed.FeedUiState
import com.spark.app.feed.FeedViewModel
import com.spark.app.feed.ItemOpenState
import com.spark.app.sync.InteractionSync
import com.spark.app.ui.EmptyState
import com.spark.app.ui.ErrorState
import com.spark.app.ui.LoadingState
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private enum class Tab(val label: String) {
    HOME("Home"),
    REELS("Reels"),
    BOOKS("Books"),
    ME("Me")
}

/**
 * Material 3 convention: the selected destination gets the solid icon, the
 * others the outline. Selection therefore reads from shape as well as colour.
 */
@Composable
private fun TabIcon(
    entry: Tab,
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (entry) {
        Tab.HOME -> Icon(
            imageVector = if (selected) Icons.Filled.Home else Icons.Outlined.Home,
            contentDescription = null,
            tint = tint,
            modifier = modifier
        )
        Tab.REELS -> Icon(
            imageVector = if (selected) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Outlined.List,
            contentDescription = null,
            tint = tint,
            modifier = modifier
        )
        Tab.BOOKS -> Icon(
            painter = painterResource(
                if (selected) R.drawable.ic_book_filled_24 else R.drawable.ic_book_outlined_24
            ),
            contentDescription = null,
            tint = tint,
            modifier = modifier
        )
        Tab.ME -> Icon(
            imageVector = if (selected) Icons.Filled.Person else Icons.Outlined.Person,
            contentDescription = null,
            tint = tint,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNav(
    api: SparkApi,
    tokens: TokenStore,
    startOnReels: Boolean,
    onStartOnReelsHandled: () -> Unit,
    onCloseApp: () -> Unit,
    onLogout: () -> Unit,
    isOffline: Boolean,
    onRetryConnection: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val settings = remember { SettingsStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    // Phase 7: Room-backed offline cache — deck/saved snapshots + pending
    // interaction events. It doubles as InteractionSync's persistent store.
    val offline = remember { OfflineCache(context.applicationContext) }
    val sync = remember(api, tokens, scope) { InteractionSync(api, tokens, scope, store = offline) }

    val feedVm: FeedViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FeedViewModel(api, tokens, settings, offline) as T
        }
    })
    val savedVm: SavedViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavedViewModel(api, tokens, offline) as T
        }
    })
    val booksVm: BooksViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BooksViewModel(api, tokens) as T
        }
    })
    val meVm: MeViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeViewModel(api, tokens) as T
        }
    })
    val state = remember { FeedState() }
    LaunchedEffect(Unit) {
        feedVm.load(onDeckReplaced = state::resetSession)
        savedVm.showCached("")
        meVm.refresh()
        booksVm.load()
    }

    // The server is the source of truth for saved/rated state — seed each fresh load.
    // Collected in a coroutine instead of composition state so deck updates never
    // recompose the app shell.
    LaunchedEffect(feedVm) {
        feedVm.state.collect { ui ->
            (ui as? FeedUiState.Content)?.let { state.seedFrom(it.cards) }
        }
    }

    var showSavedSheet by rememberSaveable { mutableStateOf(false) }
    val initialTab = remember { if (startOnReels) Tab.REELS else Tab.HOME }
    val tabBackStack = rememberSaveable(
        saver = listSaver(
            save = { it.map { t -> t.name } },
            restore = { savedNames ->
                val list = mutableStateListOf<Tab>()
                savedNames.forEach { name ->
                    try {
                        list.add(Tab.valueOf(name))
                    } catch (_: Exception) {}
                }
                if (list.isEmpty()) list.add(Tab.HOME)
                list
            }
        )
    ) {
        mutableStateListOf<Tab>().apply {
            add(Tab.HOME)
            if (initialTab != Tab.HOME) {
                add(initialTab)
            }
        }
    }
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var zenMode by remember { mutableStateOf(false) }

    fun navigateToTab(target: Tab) {
        if (tab != target) {
            if (target == Tab.HOME) {
                tabBackStack.clear()
                tabBackStack.add(Tab.HOME)
            } else {
                if (tabBackStack.isEmpty() || tabBackStack.first() != Tab.HOME) {
                    tabBackStack.clear()
                    tabBackStack.add(Tab.HOME)
                }
                if (tabBackStack.lastOrNull() != target) {
                    tabBackStack.add(target)
                }
            }
            tab = target
        }
    }

    // Multi-step tab back navigation:
    // When on Books, Reels, or Me, pressing back steps back through previous tabs until HOME.
    // When at HOME, BackHandler is disabled so pressing back exits to phone home page.
    BackHandler(enabled = (tab != Tab.HOME || tabBackStack.size > 1) && !showSavedSheet) {
        if (tabBackStack.size > 1) {
            tabBackStack.removeAt(tabBackStack.lastIndex)
            tab = tabBackStack.last()
        } else {
            tabBackStack.clear()
            tabBackStack.add(Tab.HOME)
            tab = Tab.HOME
        }
    }

    LaunchedEffect(startOnReels) {
        if (startOnReels) {
            navigateToTab(Tab.REELS)
            onStartOnReelsHandled()
        }
    }

    val tts = remember { TtsHelper(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { tts.shutdown() }
    }

    // Phase 6: one audiobook player for the whole app — audio keeps playing
    // when you leave the Reels tab or the app entirely (service + lock screen).
    val player = remember { AudioPlayerBox(context.applicationContext) }
    DisposableEffect(tts, player) {
        tts.onBeforeSpeak = { player.pause() }
        onDispose { tts.onBeforeSpeak = null }
    }

    val hasAudioFlow = remember(player) {
        player.state.map { it.url != null }.distinctUntilChanged()
    }
    val hasAudio by hasAudioFlow.collectAsStateWithLifecycle(initialValue = false)
    var showAudioPlayer by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(Unit) {
        player.start()
        onDispose { player.release() }
    }
    val currentTab by rememberUpdatedState(tab)
    val currentOffline by rememberUpdatedState(isOffline)

    fun refreshReelsFeed() {
        feedVm.load(
            forceReplace = true,
            offlineOnly = currentOffline,
            beforeFetch = {
                sync.flush()
                withTimeoutOrNull(1_000) { sync.awaitFlush() }
            },
            onDeckReplaced = state::resetSession
        )
    }

    var shouldRefreshReels by remember { mutableStateOf(false) }
    var suppressNextReelsRefresh by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    sync.flush()
                    shouldRefreshReels = true
                }
                Lifecycle.Event.ON_START -> {
                    if (currentTab == Tab.REELS && shouldRefreshReels) {
                        shouldRefreshReels = false
                        refreshReelsFeed()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var previousTab by remember { mutableStateOf(tab) }
    LaunchedEffect(tab) {
        if (tab != Tab.REELS) {
            zenMode = false
        }
        val exitedReels = previousTab == Tab.REELS && tab != Tab.REELS
        val enteredReels = previousTab != Tab.REELS && tab == Tab.REELS
        previousTab = tab
        if (exitedReels) {
            tts.stop()
            sync.flush() // leaving Reels is a natural checkpoint for seen/dwell events
            shouldRefreshReels = true
        } else if (enteredReels && shouldRefreshReels) {
            shouldRefreshReels = false
            if (suppressNextReelsRefresh) {
                suppressNextReelsRefresh = false
            } else {
                refreshReelsFeed()
            }
        }
    }

    // Session limits: local state drives the steppers, the store persists them.
    var cardLimit by remember { mutableStateOf(settings.cardLimit) }
    var minuteLimit by remember { mutableStateOf(settings.minuteLimit) }

    var savedQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(showSavedSheet, savedQuery) {
        if (showSavedSheet) {
            savedVm.showCached(savedQuery, force = sync.pending.value > 0)
            if (savedQuery.isNotBlank()) delay(300)
            withTimeoutOrNull(2_000) { sync.awaitFlush() }
            if (sync.pending.value > 0) sync.flush()
            savedVm.load(savedQuery)
        }
    }

    // Defer non-urgent tab-entry refreshes by 180ms so tab transitions hit 60/120fps cleanly.
    var cachedCount by remember { mutableIntStateOf(-1) }
    LaunchedEffect(tab) {
        when (tab) {
            Tab.BOOKS -> {
                delay(180)
                booksVm.load()
            }
            Tab.ME -> {
                delay(180)
                meVm.refresh()
                offline.observeCachedCount().collect { cachedCount = it }
            }
            else -> Unit
        }
    }

    val tabStateHolder = rememberSaveableStateHolder()

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = SparkPalette.Page
            ) {
                AnimatedContent(
                    targetState = tab,
                    contentKey = { it.name },
                    transitionSpec = {
                        val direction = targetState.ordinal.compareTo(initialState.ordinal)
                        val enterOffsetPx = with(density) { 20.dp.roundToPx() }
                        val exitOffsetPx = with(density) { 16.dp.roundToPx() }
                        val transform = when {
                            direction > 0 -> {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                    initialOffsetX = { enterOffsetPx }
                                ) + fadeIn(tween(durationMillis = 190))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                                        targetOffsetX = { -exitOffsetPx }
                                    ) + fadeOut(tween(durationMillis = 130)))
                            }
                            direction < 0 -> {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                    initialOffsetX = { -enterOffsetPx }
                                ) + fadeIn(tween(durationMillis = 190))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                                        targetOffsetX = { exitOffsetPx }
                                    ) + fadeOut(tween(durationMillis = 130)))
                            }
                            else -> fadeIn(tween(durationMillis = 190)) togetherWith fadeOut(tween(durationMillis = 130))
                        }
                        transform.using(SizeTransform(clip = false))
                    },
                    label = "tabContent"
                ) { activeTab ->
                    tabStateHolder.SaveableStateProvider(activeTab.name) {
                        when (activeTab) {
                            Tab.HOME -> {
                                val feed by feedVm.state.collectAsStateWithLifecycle()
                                val saved by savedVm.state.collectAsStateWithLifecycle()
                                val currentFeed = feed
                                val feedContent = currentFeed as? FeedUiState.Content
                                val feedCards = feedContent?.cards.orEmpty()
                                val sessionTotal = feedCards.size
                                val nextCard = feedCards.getOrNull(
                                    state.seenCount.takeIf { it < sessionTotal } ?: -1
                                )
                                val dailyQuote = feedCards.firstOrNull { card ->
                                    card.type == CardType.QUOTE &&
                                        card.grounded &&
                                        card.id != nextCard?.id
                                }
                                val savedFromLibrary = (saved as? SavedUiState.Content)?.cards.orEmpty()
                                val savedFromDeck = feedCards.filter { card ->
                                    card.saved || state.saved.contains(card.id)
                                }
                                val reviewCards = remember(savedFromLibrary, savedFromDeck, dailyQuote) {
                                    val combined = (savedFromLibrary + savedFromDeck).distinctBy { it.id }
                                    when {
                                        combined.isNotEmpty() -> combined.take(5)
                                        dailyQuote != null -> listOf(dailyQuote)
                                        else -> emptyList()
                                    }
                                }
                                HomeScreen(
                                    seenCount = state.seenCount,
                                    savedCount = state.saved.size,
                                    cardLimit = feedContent?.cards?.size ?: cardLimit,
                                    minuteLimit = feedContent?.minuteLimit ?: minuteLimit,
                                    deckSize = when (currentFeed) {
                                        is FeedUiState.Loading -> null
                                        is FeedUiState.Content -> currentFeed.cards.size
                                        is FeedUiState.Error, is FeedUiState.Empty -> 0
                                    },
                                    deckErrorMessage = (currentFeed as? FeedUiState.Error)?.message,
                                    offline = isOffline,
                                    onRetryConnection = {
                                        onRetryConnection()
                                        feedVm.load(onDeckReplaced = state::resetSession)
                                    },
                                    onRetryDeck = { feedVm.load(onDeckReplaced = state::resetSession) },
                                    nextCard = nextCard,
                                    dailyQuote = dailyQuote,
                                    reviewCards = reviewCards,
                                    onOpenReviewCard = { card ->
                                        suppressNextReelsRefresh = true
                                        navigateToTab(Tab.REELS)
                                        feedVm.openSavedItem(
                                            itemId = card.id,
                                            offlineOnly = isOffline,
                                            onDeckReplaced = state::resetSession
                                        )
                                    },
                                    onRefreshDeck = {
                                        feedVm.refreshDeck(
                                            onDeckReplaced = state::resetSession,
                                            offlineOnly = isOffline
                                        )
                                    },
                                    bottomClearance = if (activeTab != Tab.REELS && hasAudio) 180.dp else 100.dp,
                                    onOpenReels = { navigateToTab(Tab.REELS) },
                                    onOpenSaved = { showSavedSheet = true },
                                    onOpenMe = { navigateToTab(Tab.ME) }
                                )
                            }
                            Tab.REELS -> {
                                val feed by feedVm.state.collectAsStateWithLifecycle()
                                val deckRefresh by feedVm.deckRefreshState.collectAsStateWithLifecycle()
                                val itemOpen by feedVm.itemOpenState.collectAsStateWithLifecycle()
                                val openingLabel = when (itemOpen) {
                                    is ItemOpenState.Opening -> "Opening…"
                                    is ItemOpenState.Unavailable -> "Not on this phone"
                                    else -> null
                                }
                                when (val f = feed) {
                                    is FeedUiState.Loading -> CenteredFullScreen {
                                        LoadingState("Fetching today's cards…")
                                    }
                                    is FeedUiState.Empty -> CenteredFullScreen {
                                        EmptyState(
                                            text = "You've seen every card — tap below to shuffle a fresh mix.",
                                            actionLabel = "Read them again",
                                            onAction = {
                                                feedVm.load(
                                                    refill = true,
                                                    forceReplace = true,
                                                    onDeckReplaced = state::resetSession
                                                )
                                            }
                                        )
                                    }
                                    is FeedUiState.Error -> CenteredFullScreen {
                                        ErrorState(
                                            f.message,
                                            onRetry = { feedVm.load(onDeckReplaced = state::resetSession) }
                                        )
                                    }
                                    is FeedUiState.Content -> key(f.deckGeneration) {
                                        FeedScreen(
                                            state = state,
                                            cards = f.cards,
                                            cardLimit = f.cardLimit,
                                            minuteLimit = f.minuteLimit,
                                            startedAtElapsedMs = f.startedAtElapsedMs,
                                            offline = f.offline || isOffline,
                                            openingLabel = openingLabel,
                                            deckRefreshState = deckRefresh,
                                            hasMore = f.hasMore,
                                            onReadDeckAgain = {
                                                feedVm.refreshDeck(
                                                    onDeckReplaced = state::resetSession,
                                                    offlineOnly = f.offline || isOffline
                                                )
                                            },
                                            onRetry = if (f.offline || isOffline) ({
                                                onRetryConnection()
                                                feedVm.load(
                                                    refill = true,
                                                    onDeckReplaced = state::resetSession
                                                )
                                            }) else null,
                                            tts = tts,
                                            sync = sync,
                                            player = player,
                                            onOpenAudioPlayer = { showAudioPlayer = true },
                                            onSessionFinished = { reason ->
                                                feedVm.closeSession(reason, state.seenCount)
                                                sync.flush()
                                            },
                                            onCloseApp = onCloseApp,
                                            onZenModeChange = { zenMode = it },
                                            bottomNavClearance = if (zenMode) 16.dp else 84.dp
                                        )
                                    }
                                }
                            }
                            Tab.BOOKS -> {
                                val booksState by booksVm.state.collectAsStateWithLifecycle()
                                BooksScreen(
                                    state = booksState,
                                    onRetry = { booksVm.load(force = true) },
                                    offline = isOffline,
                                    onRetryConnection = {
                                        onRetryConnection()
                                        booksVm.load(force = true)
                                    },
                                    onOpenReels = { navigateToTab(Tab.REELS) },
                                    onOpenChapterInReels = { chapterId ->
                                        suppressNextReelsRefresh = true
                                        navigateToTab(Tab.REELS)
                                        feedVm.openSavedItem(
                                            itemId = chapterId,
                                            offlineOnly = isOffline,
                                            onDeckReplaced = state::resetSession
                                        )
                                    },
                                    onOpenMe = { navigateToTab(Tab.ME) },
                                    player = player,
                                    onOpenAudioPlayer = { showAudioPlayer = true },
                                    bottomClearance = if (hasAudio) 180.dp else 100.dp
                                )
                            }
                            Tab.ME -> {
                                val feed by feedVm.state.collectAsStateWithLifecycle()
                                val stats by meVm.state.collectAsStateWithLifecycle()
                                val deckRefresh by feedVm.deckRefreshState.collectAsStateWithLifecycle()
                                val pendingSync by sync.pending.collectAsStateWithLifecycle()
                                MeScreen(
                                    stats = stats,
                                    deckRefreshState = deckRefresh,
                                    offline = isOffline,
                                    onRetryConnection = onRetryConnection,
                                    cardLimit = cardLimit,
                                    minuteLimit = minuteLimit,
                                    pendingSync = pendingSync,
                                    onCardLimitDelta = { delta ->
                                        val next = SettingsStore.clampCards(cardLimit + delta)
                                        cardLimit = next
                                        settings.cardLimit = next
                                    },
                                    onMinuteLimitDelta = { delta ->
                                        val next = SettingsStore.clampMinutes(minuteLimit + delta)
                                        minuteLimit = next
                                        settings.minuteLimit = next
                                    },
                                    onRetryStats = { meVm.refresh() },
                                    deckState = feed,
                                    onRefreshDeck = {
                                        feedVm.refreshDeck(
                                            onDeckReplaced = state::resetSession,
                                            offlineOnly = isOffline
                                        )
                                    },
                                    bottomClearance = if (hasAudio) 180.dp else 96.dp,
                                    cachedCount = cachedCount,
                                    onClearCache = {
                                        scope.launch {
                                            offline.clearCachedCards()
                                        }
                                    },
                                    onLogout = onLogout
                                )
                            }
                        }
                    }
                }
            }

            // Bottom MiniAudioPlayer + SparkBottomBar (fades/slides out smoothly in Reels Zen Mode)
            val hideBottomChrome = tab == Tab.REELS && zenMode
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = tab != Tab.REELS && hasAudio && !showAudioPlayer && !hideBottomChrome,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(SparkMotion.FadeInMs)),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(SparkMotion.FadeOutMs))
                ) {
                    MiniAudioPlayer(
                        player = player,
                        onOpen = { showAudioPlayer = true },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                AnimatedVisibility(
                    visible = !hideBottomChrome,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(SparkMotion.FadeInMs)),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(SparkMotion.FadeOutMs))
                ) {
                    SparkBottomBar(
                        selectedTab = tab,
                        onTabSelected = { navigateToTab(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // In-window Saved Overlay (replaces Dialog)
            AnimatedVisibility(
                visible = showSavedSheet,
                enter = slideInVertically(
                    initialOffsetY = { it / 12 },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(SparkMotion.FadeInMs)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 12 },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(SparkMotion.FadeOutMs)),
                modifier = Modifier.zIndex(80f)
            ) {
                val saved by savedVm.state.collectAsStateWithLifecycle()
                val itemOpen by feedVm.itemOpenState.collectAsStateWithLifecycle()
                var savedBackProgress by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(showSavedSheet) {
                    if (showSavedSheet) savedBackProgress = 0f
                }

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    BackHandler(enabled = showSavedSheet) {
                        showSavedSheet = false
                    }
                } else {
                    PredictiveBackHandler(enabled = showSavedSheet) { progress ->
                        try {
                            progress.collect { event ->
                                savedBackProgress = event.progress.coerceIn(0f, 1f)
                            }
                            showSavedSheet = false
                        } catch (e: CancellationException) {
                            savedBackProgress = 0f
                            throw e
                        }
                    }
                }

                val scale = 1f - (savedBackProgress * 0.06f)
                val cornerDp = (savedBackProgress * 28f).dp
                val overlayShape = RoundedCornerShape(topStart = cornerDp, topEnd = cornerDp)

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = (0.65f * (1f - savedBackProgress * 0.7f)).coerceIn(0f, 1f)))
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationY = savedBackProgress * with(density) { 42.dp.toPx() }
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(overlayShape)
                            .imePadding()
                            .navigationBarsPadding(),
                        color = SparkPalette.Page
                    ) {
                        SavedScreen(
                            state = saved,
                            query = savedQuery,
                            onQueryChange = { savedQuery = it },
                            onRetry = { savedVm.load(savedQuery) },
                            offline = isOffline,
                            onRetryConnection = {
                                onRetryConnection()
                                savedVm.load(savedQuery)
                            },
                            onOpenReels = {
                                showSavedSheet = false
                                navigateToTab(Tab.REELS)
                            },
                            onOpenCard = { card ->
                                showSavedSheet = false
                                suppressNextReelsRefresh = true
                                navigateToTab(Tab.REELS)
                                feedVm.openSavedItem(
                                    itemId = card.id,
                                    offlineOnly = isOffline,
                                    onDeckReplaced = state::resetSession
                                )
                            },
                            openingItemId = (itemOpen as? ItemOpenState.Opening)?.itemId,
                            bottomClearance = 40.dp,
                            onClose = { showSavedSheet = false },
                            onExport = { format ->
                                val cards = (saved as? SavedUiState.Content)?.cards.orEmpty()
                                SavedExporter.share(context, cards, format)
                            }
                        )
                    }
                }
            }

            // In-window AudioPlayerOverlay inside SharedTransitionLayout.
            // Only observe whether audio is loaded here (not playback position) so
            // position ticks never recompose the app shell.
            LaunchedEffect(hasAudio) {
                if (!hasAudio) {
                    showAudioPlayer = false
                }
            }
            AnimatedVisibility(
                visible = showAudioPlayer && hasAudio,
                enter = fadeIn(tween(SparkMotion.FadeInMs)),
                exit = fadeOut(tween(SparkMotion.FadeOutMs)),
                modifier = Modifier.zIndex(90f)
            ) {
                AudioPlayerOverlay(
                    player = player,
                    onDismiss = { showAudioPlayer = false },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility
                )
            }
        }
    }
}

/**
 * Floating bottom navigation bar with a comet-stretching sliding capsule,
 * tactile press squish, and gentle active icon lift.
 */
@Composable
private fun SparkBottomBar(
    selectedTab: Tab,
    onTabSelected: (Tab) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val selectedIndex = Tab.entries.indexOf(selectedTab).coerceAtLeast(0)
    val capsuleIndex = remember { Animatable(selectedIndex.toFloat()) }
    val capsuleStretch = remember { Animatable(1f) }

    LaunchedEffect(selectedIndex) {
        val distance = abs(selectedIndex.toFloat() - capsuleIndex.value)
        if (distance > 0.01f) {
            launch {
                capsuleStretch.animateTo(
                    targetValue = (1f + distance * 0.24f).coerceAtMost(1.42f),
                    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
                )
                capsuleStretch.animateTo(
                    targetValue = 1f,
                    animationSpec = SparkMotion.bouncyMicro
                )
            }
        }
        capsuleIndex.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = SparkMotion.spatialEnter
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SparkPalette.Raise1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        color = SparkPalette.Line,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .navigationBarsPadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val tabWidth = maxWidth / Tab.entries.size
                val tabWidthPx = with(density) { tabWidth.toPx() }

                // Comet-stretching sliding capsule behind active tab
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(tabWidth)
                        .height(52.dp)
                        .graphicsLayer {
                            translationX = capsuleIndex.value * tabWidthPx
                            scaleX = capsuleStretch.value
                        }
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SparkPalette.Raise4)
                        .border(
                            1.dp,
                            SparkPalette.Amber.copy(alpha = 0.22f),
                            RoundedCornerShape(18.dp)
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Tab.entries.forEach { entry ->
                        SparkBottomBarItem(
                            entry = entry,
                            selected = selectedTab == entry,
                            onClick = { onTabSelected(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.SparkBottomBarItem(
    entry: Tab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val tint by animateColorAsState(
        targetValue = if (selected) SparkPalette.Amber else SparkPalette.OnPageDim,
        animationSpec = tween(durationMillis = 180),
        label = "tabTint"
    )
    val iconLift = animateDpAsState(
        targetValue = if (selected) (-1.5).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tabIconLift"
    )
    val iconTilt = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (selected) {
            iconTilt.animateTo(-7f, animationSpec = tween(durationMillis = 80))
            iconTilt.animateTo(0f, animationSpec = SparkMotion.bouncyMicro)
        } else {
            iconTilt.snapTo(0f)
        }
    }

    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .semantics { this.selected = selected }
            .sparkPress(
                onClick = {
                    haptics.press()
                    if (!selected) {
                        onClick()
                    }
                },
                squishScale = 0.90f,
                shape = RoundedCornerShape(18.dp),
                glowAlpha = 0.05f,
                role = Role.Tab
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TabIcon(
            entry = entry,
            selected = selected,
            tint = tint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    translationY = iconLift.value.toPx()
                    rotationZ = iconTilt.value
                }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = entry.label,
            style = SparkType.compactMeta.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CenteredFullScreen(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        content()
    }
}
