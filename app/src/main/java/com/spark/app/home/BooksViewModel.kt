package com.spark.app.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.BuildConfig
import com.spark.app.data.remote.BookDto
import com.spark.app.data.remote.SparkApi
import com.spark.app.sync.TokenReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
        val audio: List<BookDto> = emptyList()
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

private fun isAllowedBook(title: String): Boolean {
    val norm = title.lowercase().replace(Regex("[^a-z0-9]"), " ").replace(Regex("\\s+"), " ").trim()
    return ALLOWED_BOOK_TITLES.any { allowed ->
        val normAllowed = allowed.lowercase().replace(Regex("[^a-z0-9]"), " ").replace(Regex("\\s+"), " ").trim()
        norm.contains(normAllowed) || normAllowed.contains(norm)
    }
}

/**
 * Storytel-inspired Books library viewmodel.
 * Loads curated classics and audiobooks from /api/mobile/v1/books,
 * resolves cover URLs to the local or cloud backend proxy.
 */
class BooksViewModel(
    private val api: SparkApi,
    private val tokens: TokenReader
) : ViewModel() {

    private val _state = MutableStateFlow<BooksUiState>(BooksUiState.Loading)
    val state: StateFlow<BooksUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load(force: Boolean = false) {
        if (_state.value is BooksUiState.Content && !force) {
            return
        }
        if (loadJob?.isActive == true) {
            if (!force) return
            loadJob?.cancel()
        }
        // Only show full-screen loading spinner on the very first load
        if (_state.value !is BooksUiState.Content) {
            _state.value = BooksUiState.Loading
        }
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            val token = tokens.getToken()
            if (token == null) {
                if (_state.value !is BooksUiState.Content) {
                    _state.value = BooksUiState.Error("Not logged in — log in again.")
                }
                return@launch
            }
            try {
                val res = api.books("Bearer $token")
                val resolvedBooks = res.data.map { book ->
                    val resolvedCover = book.coverUrl?.let { url ->
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            url
                        } else {
                            "${BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
                        }
                    }
                    val resolvedChapters = book.chapters.map { ch ->
                        val resolvedAudio = ch.audioUrl?.let { url ->
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                url
                            } else {
                                "${BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
                            }
                        }
                        ch.copy(audioUrl = resolvedAudio)
                    }
                    book.copy(coverUrl = resolvedCover, chapters = resolvedChapters)
                }
                val filteredBooks = resolvedBooks.filter { isAllowedBook(it.title) }
                val content = withContext(Dispatchers.Default) {
                    categorizeBooks(filteredBooks)
                }
                _state.value = content
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (_state.value !is BooksUiState.Content) {
                    _state.value = BooksUiState.Error("Could not connect to library. Tap to retry.")
                }
            } catch (e: HttpException) {
                if (_state.value !is BooksUiState.Content) {
                    _state.value = BooksUiState.Error("Library server error (${e.code()}).")
                }
            } catch (e: Exception) {
                if (_state.value !is BooksUiState.Content) {
                    _state.value = BooksUiState.Error("Failed to load books. Tap to retry.")
                }
            }
        }
    }
}
