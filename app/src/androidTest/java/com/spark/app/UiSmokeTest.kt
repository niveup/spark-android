package com.spark.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spark.app.audio.TtsHelper
import com.spark.app.auth.AuthStatus
import com.spark.app.auth.AuthUiState
import com.spark.app.auth.LoginScreen
import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.data.QuizData
import com.spark.app.data.SavedExportFormat
import com.spark.app.data.remote.BatchStateData
import com.spark.app.data.remote.BookChapterDto
import com.spark.app.data.remote.BookDto
import com.spark.app.data.remote.DataResponse
import com.spark.app.data.remote.FeedItemDto
import com.spark.app.data.remote.FeedPage
import com.spark.app.data.remote.HealthData
import com.spark.app.data.remote.LoginData
import com.spark.app.data.remote.LoginRequest
import com.spark.app.data.remote.Revoked
import com.spark.app.data.remote.SessionCloseData
import com.spark.app.data.remote.SessionCloseRequest
import com.spark.app.data.remote.SessionOpenData
import com.spark.app.data.remote.SessionRequest
import com.spark.app.data.remote.SparkApi
import com.spark.app.data.remote.StateUpdateBody
import com.spark.app.data.remote.StatsData
import com.spark.app.data.remote.SubtitleCueDto
import com.spark.app.feed.CardView
import com.spark.app.feed.DeckRefreshState
import com.spark.app.feed.DoneScreen
import com.spark.app.feed.FeedState
import com.spark.app.feed.FeedUiState
import com.spark.app.feed.FinishReason
import com.spark.app.home.BooksScreen
import com.spark.app.home.BooksUiState
import com.spark.app.home.HomeScreen
import com.spark.app.home.MeScreen
import com.spark.app.home.SavedScreen
import com.spark.app.home.SavedUiState
import com.spark.app.home.StatsUiState
import com.spark.app.sync.InteractionSync
import com.spark.app.sync.TokenReader
import com.spark.app.ui.theme.SparkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Phase 8 on-device Compose smoke tests. These are intentionally stateless:
 * they exercise the screens the owner touches every day without needing the
 * API, a token, or the Room cache. Run with:
 *   .\gradlew.bat :app:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class UiSmokeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun doneScreenShowsLimitAndCloseCallback() {
        var closed = false
        var deckRestarted = false
        compose.setContent {
            SparkTheme {
                DoneScreen(
                    reason = FinishReason.CARD_LIMIT,
                    seenCount = 20,
                    savedCards = emptyList(),
                    onCloseApp = { closed = true },
                    onReadAgain = { deckRestarted = true }
                )
            }
        }

        compose.onNodeWithText("You're done.").assertIsDisplayed()
        compose.onNodeWithText("You hit your planned reading limit. Clean stop.").assertIsDisplayed()
        compose.onNodeWithText("Read this deck again")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(deckRestarted)
        compose.onNodeWithText("Close app").performClick()
        assertTrue(closed)
    }

    @Test
    fun doneScreenEmptySavedStateShowsZeroCount() {
        compose.setContent {
            SparkTheme {
                DoneScreen(
                    reason = FinishReason.TIME_LIMIT,
                    seenCount = 5,
                    savedCards = emptyList(),
                    onCloseApp = {}
                )
            }
        }

        compose.onNodeWithText("0 saved").assertIsDisplayed()
        compose.onNodeWithText("Read this deck again").assertIsDisplayed()
        compose.onNodeWithText("Close app").assertIsDisplayed()
    }

    @Test
    fun loginScreenForwardsTypedPasscode() {
        var submitted: String? = null
        compose.setContent {
            SparkTheme {
                LoginScreen(
                    state = AuthUiState(AuthStatus.LOGGED_OUT),
                    onLogin = { submitted = it }
                )
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("test-passcode")
        compose.onNodeWithText("Unlock").performClick()
        assertEquals("test-passcode", submitted)
    }

    @Test
    fun loginScreenShowsServerError() {
        compose.setContent {
            SparkTheme {
                LoginScreen(
                    state = AuthUiState(AuthStatus.LOGGED_OUT, "Wrong passcode."),
                    onLogin = {}
                )
            }
        }

        compose.onNodeWithText("Wrong passcode.").assertIsDisplayed()
    }

    @Test
    fun savedScreenEmptyStateExplainsHowToSave() {
        var openedReels = false
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Content(emptyList(), ""),
                    query = "",
                    onQueryChange = {},
                    onRetry = {},
                    onExport = {},
                    onOpenReels = { openedReels = true }
                )
            }
        }

        compose.onNodeWithContentDescription("Nothing saved yet. Tap ♡ Save on any card in Reels.")
            .assertIsDisplayed()
        compose.onNodeWithText("Browse Reels").assertIsDisplayed().performClick()
        assertTrue(openedReels)
    }

    @Test
    fun savedScreenErrorStateRetries() {
        var retried = false
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Error("Could not load saved cards."),
                    query = "",
                    onQueryChange = {},
                    onRetry = { retried = true },
                    onExport = {}
                )
            }
        }

        compose.onNodeWithText("Try again").performClick()
        assertTrue(retried)
    }

    @Test
    fun savedScreenExportsVisibleCardsInBothFormats() {
        val card = Card(
            id = "card-1",
            type = CardType.CONCEPT,
            topic = "habits",
            title = "Start small",
            body = "Make the habit obvious.",
            actionLine = "Do two minutes today.",
            source = "Test source",
            grounded = true
        )
        var requested: SavedExportFormat? = null
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Content(listOf(card), ""),
                    query = "",
                    onQueryChange = {},
                    onRetry = {},
                    onExport = { requested = it }
                )
            }
        }

        compose.onNodeWithContentDescription("Export Markdown").performClick()
        assertEquals(SavedExportFormat.MARKDOWN, requested)
        compose.onNodeWithContentDescription("Export JSON").performClick()
        assertEquals(SavedExportFormat.JSON, requested)
    }

    @Test
    fun savedCardOpensInReelsAndPreviewKeepsItHere() {
        val card = Card(
            id = "card-1",
            type = CardType.CONCEPT,
            topic = "habits",
            title = "Start small",
            body = "Make the habit obvious.",
            actionLine = "Do two minutes today.",
            source = "Test source",
            grounded = true
        )
        var opened: Card? = null
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Content(listOf(card), ""),
                    query = "",
                    onQueryChange = {},
                    onRetry = {},
                    onExport = {},
                    onOpenCard = { opened = it }
                )
            }
        }

        // Tapping a saved card opens that card in Reels.
        compose.onNodeWithContentDescription("Open in Reels: Start small").performClick()
        assertEquals("card-1", opened?.id)

        // The body is only in the expanded preview, not in the collapsed row.
        compose.onNodeWithText("Make the habit obvious.", substring = true).assertDoesNotExist()

        // Preview keeps the card on this screen instead of opening Reels.
        compose.onNodeWithContentDescription("Preview this card here").performClick()
        compose.onNodeWithText("Make the habit obvious.", substring = true).assertIsDisplayed()
        assertEquals("card-1", opened?.id)
    }

    @Test
    fun savedRowKeepsItsSizeWhileTheCardIsOpening() {
        val card = Card(
            id = "card-1",
            type = CardType.CONCEPT,
            topic = "habits",
            title = "Start small",
            body = "Make the habit obvious.",
            actionLine = "Do two minutes today.",
            source = "Test source",
            grounded = true
        )
        var openingId by mutableStateOf<String?>(null)
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Content(listOf(card), ""),
                    query = "",
                    onQueryChange = {},
                    onRetry = {},
                    onExport = {},
                    openingItemId = openingId
                )
            }
        }

        val before = compose.onNodeWithContentDescription("Open in Reels: Start small")
            .getUnclippedBoundsInRoot().height

        openingId = "card-1"
        compose.waitForIdle()

        compose.onNodeWithText("Opening…").assertIsDisplayed()
        val after = compose.onNodeWithContentDescription("Open in Reels: Start small")
            .getUnclippedBoundsInRoot().height

        // The row must not shrink while the card is being opened.
        assertEquals(before.value, after.value, 1f)
    }

    @Test
    fun savedCardShowsOpeningWhileItIsBeingResolved() {
        val card = Card(
            id = "card-1",
            type = CardType.CONCEPT,
            topic = "habits",
            title = "Start small",
            body = "Make the habit obvious.",
            actionLine = "Do two minutes today.",
            source = "Test source",
            grounded = true
        )
        compose.setContent {
            SparkTheme {
                SavedScreen(
                    state = SavedUiState.Content(listOf(card), ""),
                    query = "",
                    onQueryChange = {},
                    onRetry = {},
                    onExport = {},
                    openingItemId = "card-1"
                )
            }
        }

        compose.onNodeWithText("Opening…").assertIsDisplayed()
    }

    @Test
    fun homePeekOpensAndClosesAndPrimaryActionOpensFeed() {
        val card = Card(
            id = "home-preview-card",
            type = CardType.CONCEPT,
            topic = "habits",
            title = "A small habit for tomorrow",
            body = "A small useful thought.",
            actionLine = "Try this today: prepare one thing before bed.",
            source = "OpenStax",
            grounded = true,
            bookLine = "Building better habits"
        )
        var openedFeed = false
        var connectionChecked = false
        compose.setContent {
            SparkTheme {
                HomeScreen(
                    seenCount = 2,
                    savedCount = 1,
                    cardLimit = 20,
                    minuteLimit = 15,
                    offline = true,
                    onRetryConnection = { connectionChecked = true },
                    deckSize = 20,
                    nextCard = card,
                    onOpenReels = { openedFeed = true },
                    onOpenSaved = {}
                )
            }
        }

        compose.onNodeWithText("Peek inside").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Offline. Tap to retry Home and check the connection.")
            .assertIsDisplayed()
            .performClick()
        assertTrue(connectionChecked)
        compose.onNodeWithText("Showing cards stored on this phone").assertDoesNotExist()
        compose.onNodeWithContentDescription("Your shelf").assertDoesNotExist()
        compose.onNodeWithText("Continue session").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Hide peek").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("A small useful thought.", substring = true).assertExists()
        compose.onNodeWithText("Hide peek").assertIsDisplayed().performClick()
        compose.onNodeWithText("Peek inside").assertIsDisplayed()
        compose.onNodeWithText("Continue session").performClick()
        assertTrue(openedFeed)
        compose.onNodeWithText("One minute, one idea").assertDoesNotExist()
    }

    @Test
    fun meScreenShowsStatsAccessibleSteppersAndLogout() {
        var cardLimitDelta = 0
        var deckRefreshed = false
        var connectionChecked = false
        var loggedOut = false
        compose.setContent {
            SparkTheme {
                MeScreen(
                    stats = StatsUiState.Content(
                        StatsData(
                            seenTotal = 12,
                            savedTotal = 3,
                            likedTotal = 2,
                            quizzesDue = 1,
                            sessionsTotal = 4
                        )
                    ),
                    deckRefreshState = DeckRefreshState.Refreshed(cardsReady = 20),
                    offline = true,
                    onRetryConnection = { connectionChecked = true },
                    cardLimit = 20,
                    minuteLimit = 15,
                    pendingSync = 0,
                    onCardLimitDelta = { cardLimitDelta += it },
                    onMinuteLimitDelta = {},
                    onRetryStats = {},
                    cachedCount = 7,
                    onClearCache = {},
                    deckState = FeedUiState.Content(
                        cards = emptyList(),
                        cardLimit = 20,
                        minuteLimit = 15,
                        startedAtElapsedMs = 0L
                    ),
                    onRefreshDeck = { deckRefreshed = true },
                    onLogout = { loggedOut = true }
                )
            }
        }

        compose.onNodeWithText("Your space").assertIsDisplayed()
        compose.onNodeWithContentDescription("Offline. Tap to check the connection.")
            .assertIsDisplayed()
            .performClick()
        assertTrue(connectionChecked)
        compose.onNodeWithText("Diagnostics").assertDoesNotExist()
        compose.onNodeWithText("cards read").assertIsDisplayed()
        compose.onNodeWithText("12").assertIsDisplayed()
        compose.onNodeWithText("Saved").assertIsDisplayed()
        compose.onNodeWithText("Liked").assertIsDisplayed()
        compose.onNodeWithText("Sessions").assertIsDisplayed()
        compose.onNodeWithText("Quizzes due").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        compose.onNodeWithContentDescription("Refresh your deck")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.onNodeWithText("Deck refreshed — 20 cards ready to read again").assertExists()
        assertTrue(deckRefreshed)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        compose.onNodeWithContentDescription("Increase Cards").performClick()
        assertEquals(1, cardLimitDelta)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(4)
        compose.onNodeWithText("Device & data").assertIsDisplayed()
        compose.onNodeWithText("Offline library").assertIsDisplayed()
        compose.onNodeWithText("All changes synced").assertIsDisplayed()
        compose.onNodeWithText("7 cards stored for offline reading").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(5)
        compose.onNodeWithText("Log out").performClick()
        assertTrue(loggedOut)
    }

    @Test
    fun loginScreenTogglesPasscodeVisibility() {
        compose.setContent {
            SparkTheme {
                LoginScreen(
                    state = AuthUiState(AuthStatus.LOGGED_OUT),
                    onLogin = {}
                )
            }
        }

        compose.onNodeWithContentDescription("Show passcode")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithContentDescription("Hide passcode")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithContentDescription("Show passcode").assertIsDisplayed()
    }

    @Test
    fun cardViewQuizRevealsExplanationAndChecksActionTargets() {
        val quizCard = Card(
            id = "quiz-1",
            type = CardType.QUIZ,
            topic = "Habits",
            title = "What are the four stages of a habit loop?",
            body = "What are the four stages of a habit loop?",
            actionLine = "Notice your cue today.",
            source = "Atomic Habits",
            grounded = false,
            aiGenerated = true,
            quiz = QuizData(
                options = listOf(
                    "Cue, craving, response, reward",
                    "Goal, plan, willpower, grit"
                ),
                correctIndex = 0,
                explanation = "Habits run on a four-step loop starting with a cue."
            )
        )
        val feedState = FeedState()

        compose.setContent {
            SparkTheme {
                CardViewTestHarness(card = quizCard, state = feedState)
            }
        }

        compose.onNodeWithText("AI-written · unverified").assertIsDisplayed()
        compose.onNodeWithContentDescription("Dislike card")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Listen to card")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)

        compose.onNodeWithContentDescription("Option A: Cue, craving, response, reward")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithText("Habits run on a four-step loop starting with a cue.")
            .assertIsDisplayed()
        compose.onNodeWithText("✦ Next review in 3 days").assertIsDisplayed()

        compose.onNodeWithContentDescription("Dislike card").performClick()
        assertTrue(feedState.disliked.contains(quizCard.id))
    }

    @Test
    fun cardViewChallengeCommitsAndMarksDoneToday() {
        val challengeCard = Card(
            id = "challenge-1",
            type = CardType.CHALLENGE,
            topic = "Focus",
            title = "One distraction-free block",
            body = "Work on your hardest task for 15 minutes with your phone in another room.",
            actionLine = "Leave your phone outside your desk.",
            source = "SPARK",
            grounded = true
        )

        compose.setContent {
            SparkTheme {
                CardViewTestHarness(card = challengeCard, state = FeedState())
            }
        }

        compose.onNodeWithContentDescription("Hold 1.5 seconds to commit to this challenge")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("✓ Committed · I'll try this today").assertIsDisplayed()
        compose.onNodeWithContentDescription("Committed. Tap when done.")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithText("✓ I did it").assertIsDisplayed()
    }

    @Test
    fun cardViewQuoteTapRevealsHighlightActionsAndTogglesSave() {
        val quoteCard = Card(
            id = "quote-1",
            type = CardType.QUOTE,
            topic = "Mindset",
            title = "Marcus Aurelius",
            body = "The obstacle is the way.",
            actionLine = "",
            source = "Meditations",
            grounded = true,
            bookLine = "Meditations — Marcus Aurelius"
        )
        val feedState = FeedState()

        compose.setContent {
            SparkTheme {
                CardViewTestHarness(card = quoteCard, state = feedState)
            }
        }

        compose.onNodeWithText("Share card").assertDoesNotExist()
        compose.onNodeWithContentDescription(
            "Quote: The obstacle is the way. Tap for copy and share options."
        ).performClick()

        compose.onNodeWithText("Copy").assertIsDisplayed()
        compose.onNodeWithText("Share card").assertIsDisplayed()
        compose.onNodeWithContentDescription("Save")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithText("Saved ✓").assertIsDisplayed()
        assertTrue(feedState.saved.contains(quoteCard.id))
    }

    @Test
    fun booksScreenEmptyFilterShowsResetAndDetailShowsTextOnlyAudioButton() {
        val textOnlyBook = BookDto(
            id = "book-1",
            title = "Meditations",
            author = "Marcus Aurelius",
            hasAudio = false,
            chapterCount = 1,
            chapters = listOf(
                BookChapterDto(
                    id = "ch-1",
                    title = "Book I",
                    audioUrl = null,
                    actionLine = "Reflect each morning."
                )
            )
        )

        compose.setContent {
            SparkTheme {
                BooksScreen(
                    state = BooksUiState.Content(
                        books = listOf(textOnlyBook),
                        philosophy = listOf(textOnlyBook)
                    ),
                    onRetry = {},
                    offline = false,
                    onRetryConnection = {},
                    onOpenReels = {}
                )
            }
        }

        compose.onNodeWithText("Audio").performClick()
        compose.onNodeWithText("No books in Audio yet").assertIsDisplayed()
        compose.onNodeWithText("Show all books")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithText("Meditations").assertIsDisplayed().performClick()
        compose.onNodeWithText("Book Details").assertIsDisplayed()
        compose.onNode(hasText("Text only") and isNotEnabled())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun doneScreenShowsSessionReceiptAndCommitsExperiment() {
        val savedCard = Card(
            id = "saved-1",
            type = CardType.BOOK_IDEA,
            topic = "Focus",
            title = "Single-tasking",
            body = "Do one thing at a time.",
            actionLine = "Silence phone for 20 minutes.",
            source = "Test",
            grounded = true
        )

        compose.setContent {
            SparkTheme {
                DoneScreen(
                    reason = FinishReason.STACK_DONE,
                    seenCount = 12,
                    savedCards = listOf(savedCard),
                    onCloseApp = {},
                    elapsedMinutes = 6,
                    topTopic = "Focus"
                )
            }
        }

        compose.onNodeWithText("12 read").assertIsDisplayed()
        compose.onNodeWithText("6m").assertIsDisplayed()
        compose.onNodeWithText("1 saved").assertIsDisplayed()
        compose.onNodeWithText("Focus").assertIsDisplayed()

        compose.onNodeWithContentDescription("Commit to this action today")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithContentDescription("Committed to do this today").assertIsDisplayed()

        compose.onNodeWithText("Review saved ideas (1)")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        compose.onNodeWithText("Single-tasking").assertIsDisplayed()
    }
}

@Composable
private fun CardViewTestHarness(
    card: Card,
    state: FeedState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tts = remember(context) { TtsHelper(context) }
    val sync = remember(scope) {
        InteractionSync(
            api = NoopSparkApi,
            tokens = TokenReader { null },
            scope = scope
        )
    }
    DisposableEffect(tts) {
        onDispose { tts.shutdown() }
    }

    CardView(
        card = card,
        counter = "1/1",
        tts = tts,
        state = state,
        sync = sync,
        player = null,
        onOpenAudioPlayer = {},
        showFinish = false,
        onFinish = {}
    )
}

private object NoopSparkApi : SparkApi {
    override suspend fun health(): DataResponse<HealthData> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun login(body: LoginRequest): DataResponse<LoginData> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun logout(auth: String): DataResponse<Revoked> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun feed(
        auth: String,
        limit: Int,
        cursor: String?,
        sessionId: String?,
        excludeSeen: Boolean
    ): FeedPage = throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun postStateBatch(
        auth: String,
        body: StateUpdateBody
    ): DataResponse<BatchStateData> = throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun openSession(
        auth: String,
        body: SessionRequest
    ): DataResponse<SessionOpenData> = throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun closeSession(
        auth: String,
        id: String,
        body: SessionCloseRequest
    ): DataResponse<SessionCloseData> = throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun savedItems(
        auth: String,
        limit: Int,
        cursor: String?,
        q: String?
    ): FeedPage = throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun item(auth: String, id: String): DataResponse<FeedItemDto> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun stats(auth: String): DataResponse<StatsData> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun books(auth: String): DataResponse<List<BookDto>> =
        throw UnsupportedOperationException("NoopSparkApi")

    override suspend fun subtitles(key: String): DataResponse<List<SubtitleCueDto>> =
        throw UnsupportedOperationException("NoopSparkApi")
}
