package com.spark.app.feed

import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.data.QuizData
import com.spark.app.data.remote.FeedItemDto

// Pure mapping from the API shape to the UI shape. Unknown card types are
// skipped, never shown (docs/API_CONTRACT.md compatibility promise).

fun cardTypeOf(raw: String): CardType? = when (raw) {
    "book_idea" -> CardType.BOOK_IDEA
    "summary" -> CardType.SUMMARY
    "quote" -> CardType.QUOTE
    "concept" -> CardType.CONCEPT
    "quiz" -> CardType.QUIZ
    "audio" -> CardType.AUDIO
    "challenge" -> CardType.CHALLENGE
    else -> null
}

/** "8:31" for audio cards; null when the server sent no duration. */
fun durationLabelOf(durationMs: Long?): String? {
    if (durationMs == null || durationMs <= 0) return null
    val totalSec = durationMs / 1000
    val min = totalSec / 60
    val sec = (totalSec % 60).toString().padStart(2, '0')
    return "$min:$sec"
}

fun feedItemToCard(item: FeedItemDto): Card? {
    val type = cardTypeOf(item.type) ?: return null
    return Card(
        id = item.id,
        type = type,
        topic = item.topicTags.firstOrNull { it.isNotBlank() } ?: "General",
        title = item.title,
        body = item.bodyMd,
        actionLine = item.actionLine,
        source = listOf(item.sourceRef, item.sourceType, item.license)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "SPARK library" },
        grounded = item.isGrounded,
        aiGenerated = item.isAiGenerated,
        bookLine = item.book?.let { b ->
            if (b.author.isBlank()) b.title else "${b.title} — ${b.author}"
        },
        coverUrl = item.book?.coverUrl?.let { url ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "${com.spark.app.BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
            }
        },
        quiz = item.quiz?.let { q ->
            QuizData(options = q.options, correctIndex = q.correctIndex, explanation = q.explanation)
        },
        durationLabel = durationLabelOf(item.durationMs),
        audioUrl = item.audioUrl?.let { url ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "${com.spark.app.BuildConfig.API_BASE_URL.removeSuffix("/")}/${url.removePrefix("/")}"
            }
        },
        saved = item.saved,
        liked = item.liked
    )
}

fun feedItemsToCards(items: List<FeedItemDto>): List<Card> = items.mapNotNull(::feedItemToCard)

/**
 * Strips common Markdown syntax from card bodies so plain text surfaces,
 * TTS speech, and previews stay clean without losing readable punctuation.
 */
fun cleanCardMarkdown(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace(Regex("^#{1,6}\\s*[^\n\r]*", RegexOption.MULTILINE), "")
        .replace(Regex("!\\[([^\\]]*)\\]\\([^)]+\\)"), "$1")
        .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
        .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        .replace(Regex("__([^_]+)__"), "$1")
        .replace(Regex("\\*([^*]+)\\*"), "$1")
        .replace(Regex("(?<!\\w)_([^_]+)_(?!\\w)"), "$1")
        .replace(Regex("`([^`]+)`"), "$1")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

/**
 * Extracts the book title from a formatted `bookLine`.
 * Preserves titles containing hyphens (e.g. `"Thinking - Fast and Slow"`)
 * by preferring `" — "` / `" · "` / `" by "` separators and falling back
 * to the last `" - "` separator.
 */
fun parseBookTitle(bookLine: String): String = splitBookLine(bookLine).first

/**
 * Extracts the book author from a formatted `bookLine`, or `""` when no
 * title/author separator is present.
 */
fun parseBookAuthor(bookLine: String): String = splitBookLine(bookLine).second

private fun splitBookLine(bookLine: String): Pair<String, String> {
    val trimmed = bookLine.trim()
    if (trimmed.isEmpty()) return "" to ""

    val emDashWithSpaces = trimmed.lastIndexOf(" — ")
    if (emDashWithSpaces > 0) {
        return trimmed.substring(0, emDashWithSpaces).trim() to
            trimmed.substring(emDashWithSpaces + 3).trim()
    }

    val emDash = trimmed.lastIndexOf('—')
    if (emDash > 0) {
        return trimmed.substring(0, emDash).trim() to
            trimmed.substring(emDash + 1).trim()
    }

    val dotWithSpaces = trimmed.lastIndexOf(" · ")
    if (dotWithSpaces > 0) {
        return trimmed.substring(0, dotWithSpaces).trim() to
            trimmed.substring(dotWithSpaces + 3).trim()
    }

    val middleDot = trimmed.lastIndexOf('·')
    if (middleDot > 0) {
        return trimmed.substring(0, middleDot).trim() to
            trimmed.substring(middleDot + 1).trim()
    }

    val byIndex = trimmed.lastIndexOf(" by ", ignoreCase = true)
    if (byIndex > 0) {
        return trimmed.substring(0, byIndex).trim() to
            trimmed.substring(byIndex + 4).trim()
    }

    val hyphenSep = trimmed.lastIndexOf(" - ")
    if (hyphenSep > 0) {
        return trimmed.substring(0, hyphenSep).trim() to
            trimmed.substring(hyphenSep + 3).trim()
    }

    return trimmed to ""
}
