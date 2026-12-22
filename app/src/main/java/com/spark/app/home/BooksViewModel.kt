package com.spark.app.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.BuildConfig
import com.spark.app.data.remote.BookDto
import com.spark.app.data.remote.SparkApi
import com.spark.app.sync.TokenReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

sealed interface BooksUiState {
    data object Loading : BooksUiState
    data class Error(val message: String) : BooksUiState
    data class Content(
        val books: List<BookDto>,
        val editorsChoice: List<BookDto> = emptyList(),
        val philosophy: List<BookDto> = emptyList(),
        val growth: List<BookDto> = emptyList(),
        val stories: List<BookDto> = emptyList(),
        val audio: List<BookDto> = emptyList(),
        val isRefreshing: Boolean = false,
        val refreshError: String? = null
    ) : BooksUiState
}

internal fun categorizeBooks(books: List<BookDto>): BooksUiState.Content {
    val dynamicChoice = books.filter { it.isEditorsChoice }
    val editorsChoice = (if (dynamicChoice.isNotEmpty()) {
        dynamicChoice
    } else {
        books.filter { b ->
            val titleLower = b.title.lowercase()
            titleLower.contains("48 laws") ||
                titleLower.contains("human nature") ||
                titleLower.contains("art of war")
        }
    }).sortedBy { b ->
        val t = b.title.lowercase()
        when {
            t.contains("48") -> 0
            t.contains("human nature") -> 1
            t.contains("art of war") -> 2
            else -> 3
        }
    }

    val audio = books.filter { it.hasAudio }

    val philosophy = books.filter { b ->
        val titleLower = b.title.lowercase()
        val authorLower = b.author.lowercase()
        b.category?.equals("Philosophy", ignoreCase = true) == true ||
            titleLower.contains("what is life") ||
            titleLower.contains("prince") ||
            titleLower.contains("meditation") ||
            titleLower.contains("epictetus") ||
            titleLower.contains("enchiridion") ||
            titleLower.contains("thinketh") ||
            titleLower.contains("art of war") ||
            titleLower.contains("atheist") ||
            authorLower.contains("schrödinger") ||
            authorLower.contains("schrodinger") ||
            authorLower.contains("machiavelli") ||
            authorLower.contains("aurelius") ||
            authorLower.contains("allen") ||
            authorLower.contains("bhagat") ||
            authorLower.contains("sun tzu")
    }

    val growth = books.filter { b ->
        val titleLower = b.title.lowercase()
        val authorLower = b.author.lowercase()
        b.category?.equals("Self-Growth", ignoreCase = true) == true ||
            titleLower.contains("atomic") ||
            titleLower.contains("rich") ||
            titleLower.contains("hours") ||
            titleLower.contains("franklin") ||
            titleLower.contains("self help") ||
            titleLower.contains("diamonds") ||
            titleLower.contains("power") ||
            titleLower.contains("48") ||
            titleLower.contains("art of war") ||
            authorLower.contains("clear") ||
            authorLower.contains("wattles") ||
            authorLower.contains("bennett") ||
            authorLower.contains("smiles") ||
            authorLower.contains("greene") ||
            authorLower.contains("sun tzu")
    }

    val stories = books.filter { b ->
        val titleLower = b.title.lowercase()
        b.category?.equals("Stories", ignoreCase = true) == true ||
            b.category?.equals("Classics", ignoreCase = true) == true ||
            titleLower.contains("pride") ||
            titleLower.contains("frankenstein") ||
            titleLower.contains("jane eyre") ||
            titleLower.contains("moby")
    }

    return BooksUiState.Content(
        books = books,
        editorsChoice = editorsChoice,
        philosophy = philosophy,
        growth = growth,
        stories = stories,
        audio = audio
    )
}

private val ALLOWED_BOOK_TITLES = listOf(
    "the 48 laws of power",
    "the laws of human nature",
    "the art of war",
    "atomic habits",
    "what is life",
    "why i am an atheist"
)

private val NON_ALNUM = Regex("[^a-z0-9]")
private val MULTI_SPACE = Regex("\\s+")

private fun normalizeTitle(raw: String): String =
    raw.lowercase().replace(NON_ALNUM, " ").replace(MULTI_SPACE, " ").trim()

private val NORMALIZED_ALLOWED = ALLOWED_BOOK_TITLES.map(::normalizeTitle)

private fun isAllowedBook(title: String): Boolean {
    val norm = normalizeTitle(title)
    return NORMALIZED_ALLOWED.any { allowed ->
        norm.contains(allowed) || allowed.contains(norm)
    }
}

private fun resolveApiUrl(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "${BuildConfig.API_BASE_URL.removeSuffix("/")}/${trimmed.removePrefix("/")}"
    }
}

private fun resolveBookUrls(books: List<BookDto>): List<BookDto> = books.map { book ->
    book.copy(
        coverUrl = resolveApiUrl(book.coverUrl),
        chapters = book.chapters.map { ch ->
            ch.copy(audioUrl = resolveApiUrl(ch.audioUrl))
        }
    )
}

private fun mapBooksError(err: Throwable): String = when (err) {
    is IOException -> "Can't reach the library right now. Check your connection."
    is HttpException -> when (err.code()) {
        401 -> "Session expired — please sign in again."
        429 -> "Too many requests. Wait a moment and retry."
        in 500..599 -> "Library server is temporarily unavailable. Tap to retry."
        else -> "Library server error (${err.code()}). Tap to retry."
    }
    is SerializationException -> "Received unexpected library data. Tap to retry."
    else -> "Couldn't load books. Tap to retry."
}

/**
 * Curated Books library ViewModel with instant cache-first startup,
 * stale-while-revalidate refresh, honest inline error surfacing, and pre-computed shelves.
 */
class BooksViewModel(
    private val api: SparkApi,
    private val tokens: TokenReader,
    private val cache: BooksCache? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _state = MutableStateFlow<BooksUiState>(BooksUiState.Loading)
    val state: StateFlow<BooksUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var lastSyncedAtMs: Long = 0L
    private var cacheHydrated: Boolean = false

    fun load(force: Boolean = false) {
        val current = _state.value
        val nowMs = System.nanoTime() / 1_000_000L
        if (!force && current is BooksUiState.Content && lastSyncedAtMs > 0L && (nowMs - lastSyncedAtMs) < STALE_MS) {
            return
        }
        if (loadJob?.isActive == true) {
            if (!force) return
            loadJob?.cancel()
        }

        if (current is BooksUiState.Content) {
            if (force) {
                _state.value = current.copy(isRefreshing = true, refreshError = null)
            }
        } else {
            _state.value = BooksUiState.Loading
        }

        loadJob = viewModelScope.launch(ioDispatcher) {
            // 1. Hydrate local cache immediately on first cold load so the shelf appears in ms.
            if (!cacheHydrated && cache != null && _state.value !is BooksUiState.Content) {
                cacheHydrated = true
                val cachedBooks = cache.load()
                if (!cachedBooks.isNullOrEmpty()) {
                    val hydrated = withContext(computeDispatcher) {
                        categorizeBooks(resolveBookUrls(cachedBooks).filter { isAllowedBook(it.title) })
                    }
                    _state.value = hydrated.copy(isRefreshing = true, refreshError = null)
                }
            }

            val token = tokens.getToken()
            if (token == null) {
                publishFailure("Session expired — please sign in again.")
                return@launch
            }

            try {
                val res = api.books("Bearer $token")
                val filteredBooks = resolveBookUrls(res.data).filter { isAllowedBook(it.title) }
                cache?.save(res.data)
                val content = withContext(computeDispatcher) {
                    categorizeBooks(filteredBooks)
                }
                lastSyncedAtMs = System.nanoTime() / 1_000_000L
                _state.value = content.copy(isRefreshing = false, refreshError = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                publishFailure(mapBooksError(e))
            }
        }
    }

    fun dismissRefreshError() {
        val current = _state.value
        if (current is BooksUiState.Content && current.refreshError != null) {
            _state.value = current.copy(refreshError = null)
        }
    }

    private fun publishFailure(message: String) {
        val current = _state.value
        _state.value = if (current is BooksUiState.Content) {
            current.copy(isRefreshing = false, refreshError = message)
        } else {
            BooksUiState.Error(message)
        }
    }

    private companion object {
        const val STALE_MS = 2 * 60 * 1000L
    }
}
