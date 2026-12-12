package com.spark.app.feed

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.data.Card
import com.spark.app.data.SettingsStore
import com.spark.app.data.local.ItemCache
import com.spark.app.data.remote.SessionCloseRequest
import com.spark.app.data.remote.SessionRequest
import com.spark.app.data.remote.SparkApi
import com.spark.app.sync.TokenReader
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID
import kotlin.random.Random

sealed interface DeckRefreshState {
    data object Idle : DeckRefreshState
    data object Refreshing : DeckRefreshState
    data class Refreshed(val cardsReady: Int, val attemptId: Long = 0L) : DeckRefreshState
    data class RestartedOffline(val cardsReady: Int, val attemptId: Long = 0L) : DeckRefreshState
    data class NoCards(val attemptId: Long = 0L) : DeckRefreshState
    data class Failed(val message: String, val attemptId: Long = 0L) : DeckRefreshState
}

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data object Empty : FeedUiState
    data class Error(val message: String) : FeedUiState
    data class Content(
        val cards: List<Card>,
        val cardLimit: Int,
        val minuteLimit: Int,
        val startedAtElapsedMs: Long,
        /** True when the deck came from the Room cache (server unreachable). */
        val offline: Boolean = false,
        /** Changes only when a new server deck replaces the current one. */
        val deckGeneration: Long = 0L,
        /** True while additional cursor pages are still being loaded. */
        val hasMore: Boolean = false
    ) : FeedUiState
}

/** What happened when the reader opened a saved card from the Saved tab. */
sealed interface ItemOpenState {
    data object Idle : ItemOpenState

    /** The card is being resolved (server first, then this device's cache). */
    data class Opening(val itemId: String) : ItemOpenState

    /** The card is ready and is now the first card of the Reels deck. */
    data class Opened(val itemId: String, val fromCache: Boolean) : ItemOpenState

    /**
     * The card is neither on the server nor on this device — the offline
     * deck is shown instead.
     */
    data class Unavailable(val itemId: String) : ItemOpenState
}

/**
 * Loads the ranked feed from the API and owns the server-side session
 * (Phase 5b): POST /sessions on load, PATCH /sessions/:id on finish.
 * Session limits come from SettingsStore (Me tab).
 */
class FeedViewModel(
    private val api: SparkApi,
    private val tokens: TokenReader,
    private val settings: SettingsStore,
    private val offline: ItemCache
) : ViewModel() {

    private val _state = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    private val opener = SavedItemOpener(api, tokens, offline)

    private var openedSessionId: String? = null
    private var sessionJob: Job? = null
    private var loadJob: Job? = null
    private var sessionClosed = false
    private var deckGeneration = 0L
    private var refreshAttemptId = 0L

    private val _deckRefreshState = MutableStateFlow<DeckRefreshState>(DeckRefreshState.Idle)
    val deckRefreshState: StateFlow<DeckRefreshState> = _deckRefreshState.asStateFlow()

    private val _itemOpenState = MutableStateFlow<ItemOpenState>(ItemOpenState.Idle)
    val itemOpenState: StateFlow<ItemOpenState> = _itemOpenState.asStateFlow()

    private var openJob: Job? = null
    private var noticeJob: Job? = null

    /** The card the reader opened, waiting for a deck to put it on top of. */
    private var pinnedCard: Card? = null
    private var pinnedItemId: String? = null
    private var pinnedFromCache: Boolean = false

    /**
     * Opens a saved card in the Reels deck (the Saved → Reels flow).
     *
     * The Saved tab only stores the card id, so opening it maps that id back
     * to a card: from the server when there is a connection, otherwise from
     * this device's cache. The card becomes the first card of the deck and
     * the session restarts on it. When the card is nowhere to be found, the
     * offline deck is served instead.
     */
    fun openSavedItem(
        itemId: String,
        offlineOnly: Boolean = false,
        onDeckReplaced: () -> Unit = {}
    ) {
        openJob?.cancel()
        noticeJob?.cancel()
        // A deck that is still on its way must not land on top of the card
        // the reader just opened.
        loadJob?.cancel()
        openJob = viewModelScope.launch {
            _itemOpenState.value = ItemOpenState.Opening(itemId)
            when (val result = opener.open(itemId, offlineOnly)) {
                is SavedItemResult.Found -> openCard(result.card, itemId, result.fromCache, onDeckReplaced)
                SavedItemResult.Unavailable -> showOfflineDeck(itemId, onDeckReplaced)
            }
        }
    }

    /**
     * Puts the opened card in front of the deck and restarts the session on
     * it. When there is no deck to continue with yet, the deck is fetched and
     * the opened card is pinned to the top of it.
     */
    private suspend fun openCard(
        card: Card,
        itemId: String,
        fromCache: Boolean,
        onDeckReplaced: () -> Unit
    ) {
        val base = deckToContinueWith()
        if (base.isEmpty()) {
            pinnedCard = card
            pinnedItemId = itemId
            pinnedFromCache = fromCache
            loadInternal(refill = false, isDeckRefresh = false, onDeckReplaced = onDeckReplaced)
            return
        }
        onDeckReplaced()
        _state.value = FeedUiState.Content(
            cards = listOf(card) + base.filter { it.id != card.id },
            cardLimit = settings.cardLimit,
            minuteLimit = settings.minuteLimit,
            startedAtElapsedMs = SystemClock.elapsedRealtime(),
            offline = fromCache,
            deckGeneration = ++deckGeneration
        )
        _itemOpenState.value = ItemOpenState.Opened(itemId, fromCache)
    }

    /**
     * The card is neither on the server nor on this device: the reader gets
     * the offline deck instead, with a short notice.
     */
    private fun showOfflineDeck(itemId: String, onDeckReplaced: () -> Unit) {
        _itemOpenState.value = ItemOpenState.Unavailable(itemId)
        val hasDeck = (_state.value as? FeedUiState.Content)?.cards?.isNotEmpty() == true
        if (!hasDeck) {
            loadInternal(
                refill = false,
                isDeckRefresh = false,
                onDeckReplaced = onDeckReplaced,
                offlineOnly = true
            )
        }
        // The notice clears itself; the next open replaces it anyway.
        noticeJob = viewModelScope.launch {
            delay(NOTICE_MS)
            if (_itemOpenState.value is ItemOpenState.Unavailable) {
                _itemOpenState.value = ItemOpenState.Idle
            }
        }
    }

    /**
     * The deck the opened card leads into: the one on screen, or the one
     * stored on this device when no deck has arrived yet.
     */
    private suspend fun deckToContinueWith(): List<Card> {
        val current = (_state.value as? FeedUiState.Content)?.cards.orEmpty()
        if (current.isNotEmpty()) return current
        return feedItemsToCards(offline.feedDtos())
    }

    /** Puts the card the reader opened at the top of a deck that just arrived. */
    private fun withPinnedCard(cards: List<Card>): List<Card> {
        val pinned = pinnedCard ?: return cards
        pinnedCard = null
        val itemId = pinnedItemId
        pinnedItemId = null
        val fromCache = pinnedFromCache
        _itemOpenState.value = ItemOpenState.Opened(itemId ?: pinned.id, fromCache)
        return listOf(pinned) + cards.filter { it.id != pinned.id }
    }

    /**
     * [refill] = true re-requests the deck with seen cards included (server
     * "refill mode": saved first, then previously read). Used by the empty
     * state's button when the 30-day no-repeat rule has nothing left to serve.
     */
    fun load(
        refill: Boolean = false,
        forceReplace: Boolean = false,
        offlineOnly: Boolean = false,
        beforeFetch: suspend () -> Unit = {},
        onDeckReplaced: () -> Unit = {}
    ) {
        loadInternal(
            refill = refill,
            isDeckRefresh = false,
            forceReplace = forceReplace,
            offlineOnly = offlineOnly,
            beforeFetch = beforeFetch,
            onDeckReplaced = onDeckReplaced
        )
    }

    /** Re-request the deck with seen cards eligible, then start the session from its first card. */
    fun refreshDeck(
        onDeckReplaced: () -> Unit = {},
        offlineOnly: Boolean = false,
        beforeFetch: suspend () -> Unit = {}
    ) {
        loadInternal(
            refill = true,
            isDeckRefresh = true,
            forceReplace = true,
            offlineOnly = offlineOnly,
            beforeFetch = beforeFetch,
            onDeckReplaced = onDeckReplaced
        )
    }

    private fun loadInternal(
        refill: Boolean,
        isDeckRefresh: Boolean,
        forceReplace: Boolean = false,
        onDeckReplaced: () -> Unit,
        offlineOnly: Boolean = false,
        beforeFetch: suspend () -> Unit = {}
    ) {
        loadJob?.cancel()
        val attemptId = if (isDeckRefresh) ++refreshAttemptId else 0L
        _deckRefreshState.value = if (isDeckRefresh) {
            DeckRefreshState.Refreshing
        } else {
            DeckRefreshState.Idle
        }
        loadJob = viewModelScope.launch {
            val cardLimit = settings.cardLimit
            val minuteLimit = settings.minuteLimit
            val startedAt = SystemClock.elapsedRealtime()
            val mixSeed = Random.nextLong()

            if (offlineOnly) {
                // An explicit offline refresh should use Room immediately instead
                // of waiting for the network connect timeout before falling back.
                val cachedCards = feedItemsToCards(offline.feedDtos())
                val currentCards = (_state.value as? FeedUiState.Content)?.cards.orEmpty()
                val restartCards = FeedMixer.mix(cachedCards.ifEmpty { currentCards }, mixSeed)
                if (restartCards.isEmpty()) {
                    val message = "Couldn't connect, and there isn't a saved deck to restart yet."
                    if (_state.value !is FeedUiState.Content) {
                        _state.value = FeedUiState.Error(message)
                    }
                    if (isDeckRefresh) {
                        _deckRefreshState.value = DeckRefreshState.Failed(message, attemptId)
                    }
                    return@launch
                }

                sessionJob?.cancel()
                openedSessionId = null
                sessionClosed = false
                onDeckReplaced()
                val newDeckGeneration = ++deckGeneration
                _state.value = FeedUiState.Content(
                    cards = withPinnedCard(restartCards),
                    cardLimit = restartCards.size,
                    minuteLimit = minuteLimit,
                    startedAtElapsedMs = startedAt,
                    offline = true,
                    deckGeneration = newDeckGeneration,
                    hasMore = false
                )
                if (isDeckRefresh) {
                    _deckRefreshState.value = DeckRefreshState.RestartedOffline(
                        restartCards.size,
                        attemptId
                    )
                }
                return@launch
            }

            val token = tokens.getToken()
            if (token == null) {
                val message = "Not logged in — log in again."
                _state.value = FeedUiState.Error(message)
                if (isDeckRefresh) _deckRefreshState.value = DeckRefreshState.Failed(message, attemptId)
                return@launch
            }
            // 1. Fast cache-first (stale-while-revalidate): If we have cached cards in Room
            // and we're not forcing a refill, immediately show the cached cards so the UI renders
            // instantaneously (<10ms) without blocking on network.
            if (!refill && !forceReplace && _state.value !is FeedUiState.Content) {
                val cached = offline.feedDtos()
                val cachedCards = FeedMixer.mix(feedItemsToCards(cached), mixSeed)
                if (cachedCards.isNotEmpty()) {
                    _state.value = FeedUiState.Content(
                        cards = cachedCards,
                        cardLimit = cachedCards.size,
                        minuteLimit = minuteLimit,
                        startedAtElapsedMs = startedAt,
                        offline = true,
                        hasMore = false
                    )
                } else {
                    _state.value = FeedUiState.Loading
                }
            } else if (refill && _state.value !is FeedUiState.Content) {
                _state.value = FeedUiState.Loading
            }

            // Flush pending seen/interaction updates before ranking the fresh deck.
            beforeFetch()

            // Fresh deterministic seed per load so closing/reopening Reels serves a fresh order.
            val sessionSeed = UUID.randomUUID().toString()

            // 2. Open the server session concurrently. Feed fetching never waits for this.
            openedSessionId = null
            sessionClosed = false
            sessionJob = launch {
                openedSessionId = openSession(token, PAGE_SIZE, minuteLimit)
            }

            // 3. Fetch unseen cards first AND full library concurrently so unseen cards
            // always lead, followed by a fresh mix of seen cards when unseen runs out.
            try {
                val (unseenPage1, allPage1) = coroutineScope {
                    val unseenDeferred = async {
                        api.feed(
                            "Bearer $token",
                            limit = PAGE_SIZE,
                            sessionId = sessionSeed,
                            excludeSeen = true
                        )
                    }
                    val allDeferred = async {
                        api.feed(
                            "Bearer $token",
                            limit = PAGE_SIZE,
                            sessionId = sessionSeed,
                            excludeSeen = false
                        )
                    }
                    unseenDeferred.await() to allDeferred.await()
                }

                val allDtos = (unseenPage1.data + allPage1.data)
                    .distinctBy { it.id }
                    .toMutableList()
                val unseenCards = FeedMixer.mix(feedItemsToCards(unseenPage1.data), mixSeed)
                val unseenIds = unseenCards.mapTo(HashSet()) { it.id }
                val seenFallbackCards = FeedMixer.mix(
                    feedItemsToCards(allPage1.data).filterNot { it.id in unseenIds },
                    mixSeed xor 0x9E3779B9L
                )
                val firstPageCards = if (unseenPage1.nextCursor == null) {
                    unseenCards + seenFallbackCards
                } else {
                    unseenCards
                }
                var bufferedSeenCards = if (unseenPage1.nextCursor != null) seenFallbackCards else emptyList()

                onDeckReplaced()
                val newDeckGeneration = ++deckGeneration
                var unseenCursor = unseenPage1.nextCursor
                var allCursor = allPage1.nextCursor

                // 4. Update the UI state immediately with page 1.
                _state.value = if (firstPageCards.isEmpty()) {
                    FeedUiState.Empty
                } else {
                    FeedUiState.Content(
                        cards = withPinnedCard(firstPageCards),
                        cardLimit = firstPageCards.size,
                        minuteLimit = minuteLimit,
                        startedAtElapsedMs = startedAt,
                        offline = false,
                        deckGeneration = newDeckGeneration,
                        hasMore = unseenCursor != null || allCursor != null || bufferedSeenCards.isNotEmpty()
                    )
                }
                if (isDeckRefresh && unseenCursor == null && allCursor == null) {
                    _deckRefreshState.value = if (firstPageCards.isEmpty()) {
                        DeckRefreshState.NoCards(attemptId)
                    } else {
                        DeckRefreshState.Refreshed(firstPageCards.size, attemptId)
                    }
                }

                // 5. Load any remaining cursor pages seamlessly (all unseen pages before any seen cards).
                while (unseenCursor != null || bufferedSeenCards.isNotEmpty() || allCursor != null) {
                    val moreUnseen = if (unseenCursor != null) {
                        api.feed(
                            "Bearer $token",
                            limit = PAGE_SIZE,
                            cursor = unseenCursor,
                            sessionId = sessionSeed,
                            excludeSeen = true
                        )
                    } else null
                    val moreAll = if (unseenCursor == null && allCursor != null) {
                        api.feed(
                            "Bearer $token",
                            limit = PAGE_SIZE,
                            cursor = allCursor,
                            sessionId = sessionSeed,
                            excludeSeen = false
                        )
                    } else null

                    if (moreUnseen != null) {
                        unseenCursor = moreUnseen.nextCursor
                        val extraUnseenDtos = moreUnseen.data
                        if (extraUnseenDtos.isEmpty() && unseenCursor == null && bufferedSeenCards.isEmpty() && allCursor == null) break
                        allDtos.addAll(extraUnseenDtos)
                        val extraUnseenCards = FeedMixer.mix(feedItemsToCards(extraUnseenDtos), Random.nextLong())
                        val cur = _state.value as? FeedUiState.Content
                        if (cur != null && cur.deckGeneration == newDeckGeneration) {
                            val existingIds = cur.cards.mapTo(HashSet()) { it.id }
                            val toAppend = extraUnseenCards.filter { it.id !in existingIds }
                            val flushedSeen = if (unseenCursor == null && bufferedSeenCards.isNotEmpty()) {
                                val buf = bufferedSeenCards.filter { it.id !in existingIds && toAppend.none { u -> u.id == it.id } }
                                bufferedSeenCards = emptyList()
                                buf
                            } else emptyList()
                            val merged = cur.cards + toAppend + flushedSeen
                            _state.value = cur.copy(
                                cards = merged,
                                cardLimit = merged.size,
                                hasMore = unseenCursor != null || allCursor != null || bufferedSeenCards.isNotEmpty()
                            )
                        }
                    } else {
                        allCursor = moreAll?.nextCursor
                        val extraAllDtos = moreAll?.data.orEmpty()
                        allDtos.addAll(extraAllDtos)
                        val extraSeenCards = FeedMixer.mix(feedItemsToCards(extraAllDtos), Random.nextLong())
                        val cur = _state.value as? FeedUiState.Content
                        if (cur != null && cur.deckGeneration == newDeckGeneration) {
                            val existingIds = cur.cards.mapTo(HashSet()) { it.id }
                            val combined = (bufferedSeenCards + extraSeenCards).filter { it.id !in existingIds }
                            bufferedSeenCards = emptyList()
                            val merged = cur.cards + combined
                            _state.value = cur.copy(
                                cards = merged,
                                cardLimit = merged.size,
                                hasMore = allCursor != null
                            )
                        }
                        if (extraAllDtos.isEmpty() && bufferedSeenCards.isEmpty()) break
                    }
                }
                if (isDeckRefresh) {
                    val finalCount = (_state.value as? FeedUiState.Content)?.cards?.size ?: 0
                    _deckRefreshState.value = if (finalCount == 0) {
                        DeckRefreshState.NoCards(attemptId)
                    } else {
                        DeckRefreshState.Refreshed(finalCount, attemptId)
                    }
                }

                // 6. Asynchronously refresh the Room offline cache with the full deck.
                launch {
                    offline.saveFeed(allDtos.distinctBy { it.id })
                }
            } catch (e: HttpException) {
                val message = if (e.code() == 401) {
                    "Session expired — log out from Me and log back in."
                } else {
                    "Server error (${e.code()})."
                }
                if (_state.value !is FeedUiState.Content) {
                    _state.value = FeedUiState.Error(message)
                }
                if (isDeckRefresh) _deckRefreshState.value = DeckRefreshState.Failed(message, attemptId)
            } catch (_: IOException) {
                if (isDeckRefresh || forceReplace) {
                    // An offline refresh / re-open still serves a freshly mixed local deck.
                    val cachedCards = feedItemsToCards(offline.feedDtos())
                    val currentCards = (_state.value as? FeedUiState.Content)?.cards.orEmpty()
                    val restartCards = FeedMixer.mix(cachedCards.ifEmpty { currentCards }, mixSeed)
                    if (restartCards.isNotEmpty()) {
                        val newDeckGeneration = ++deckGeneration
                        onDeckReplaced()
                        _state.value = FeedUiState.Content(
                            cards = withPinnedCard(restartCards),
                            cardLimit = restartCards.size,
                            minuteLimit = minuteLimit,
                            startedAtElapsedMs = startedAt,
                            offline = true,
                            deckGeneration = newDeckGeneration,
                            hasMore = false
                        )
                        if (isDeckRefresh) {
                            _deckRefreshState.value = DeckRefreshState.RestartedOffline(
                                restartCards.size,
                                attemptId
                            )
                        }
                    } else {
                        val message = "Couldn't connect, and there isn't a saved deck to restart yet."
                        if (_state.value !is FeedUiState.Content) {
                            _state.value = FeedUiState.Error(message)
                        }
                        if (isDeckRefresh) _deckRefreshState.value = DeckRefreshState.Failed(message, attemptId)
                    }
                } else if (_state.value !is FeedUiState.Content) {
                    // If the server is unreachable before any content appears, fall back to Room.
                    val cached = offline.feedDtos()
                    val cards = FeedMixer.mix(feedItemsToCards(cached), mixSeed)
                    _state.value = if (cards.isEmpty()) {
                        FeedUiState.Error(
                            "Couldn't connect to SPARK. Check your internet connection and try again."
                        )
                    } else {
                        FeedUiState.Content(
                            withPinnedCard(cards),
                            cards.size,
                            minuteLimit,
                            startedAt,
                            offline = true,
                            hasMore = false
                        )
                    }
                }
            }
        }
    }

    /** Close the server session once (best-effort — the phone may be offline). */
    fun closeSession(reason: FinishReason, itemsSeen: Int) {
        if (sessionClosed) return
        sessionClosed = true
        viewModelScope.launch {
            val token = tokens.getToken() ?: return@launch
            sessionJob?.join()
            val sessionId = openedSessionId ?: return@launch
            try {
                api.closeSession(
                    "Bearer $token",
                    sessionId,
                    SessionCloseRequest(itemsSeen, limitReached = reason != FinishReason.STACK_DONE)
                )
            } catch (_: HttpException) {
                // Best-effort: the session row just stays open server-side.
            } catch (_: IOException) {
            }
        }
    }

    private suspend fun openSession(token: String, cardLimit: Int, minuteLimit: Int): String? =
        try {
            api.openSession(
                "Bearer $token",
                SessionRequest(settings.deviceId, cardLimit, minuteLimit)
            ).data.sessionId
        } catch (_: HttpException) {
            null // feed still works without a server session
        } catch (_: IOException) {
            null
        }

    private companion object {
        /** Max page size accepted by GET /api/mobile/v1/feed. */
        const val PAGE_SIZE = 50
        /** How long the "offline deck instead" notice stays on screen. */
        const val NOTICE_MS = 5_000L
    }
}
