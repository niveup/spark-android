package com.spark.app.feed

import com.spark.app.data.Card
import com.spark.app.data.CardType
import kotlin.random.Random

/**
 * Balances the Reels deck across Books/Ideas, Quotes, and Audiobooks so one
 * book or card type never clumps together, using [seed] to vary each session.
 */
object FeedMixer {

    private enum class Bucket { BOOK, QUOTE, AUDIO }

    fun mix(cards: List<Card>, seed: Long): List<Card> {
        if (cards.size <= 1) return cards
        val random = Random(seed)

        val books = mutableListOf<Card>()
        val quotes = mutableListOf<Card>()
        val audio = mutableListOf<Card>()

        for (card in cards) {
            when (bucketOf(card)) {
                Bucket.QUOTE -> quotes.add(card)
                Bucket.AUDIO -> audio.add(card)
                Bucket.BOOK -> books.add(card)
            }
        }

        val orderedBuckets = listOf(books, quotes, audio)
        val start = random.nextInt(orderedBuckets.size)
        val queues = (0 until orderedBuckets.size)
            .map { offset -> orderedBuckets[(start + offset) % orderedBuckets.size] }
            .filter { it.isNotEmpty() }
            .map { spreadBooks(it.shuffled(random)).toMutableList() }

        val mixed = ArrayList<Card>(cards.size)
        var remaining = cards.size
        while (remaining > 0) {
            for (queue in queues) {
                if (queue.isNotEmpty()) {
                    mixed.add(queue.removeAt(0))
                    remaining--
                }
            }
        }
        return mixed
    }

    private fun bucketOf(card: Card): Bucket = when {
        card.type == CardType.AUDIO || !card.audioUrl.isNullOrBlank() -> Bucket.AUDIO
        card.type == CardType.QUOTE -> Bucket.QUOTE
        else -> Bucket.BOOK
    }

    /** Avoid placing two cards from the same book back-to-back when another is available. */
    private fun spreadBooks(items: List<Card>): List<Card> {
        if (items.size <= 2) return items
        val pool = items.toMutableList()
        val out = ArrayList<Card>(items.size)
        var lastBookKey: String? = null

        while (pool.isNotEmpty()) {
            val pickIndex = pool.indexOfFirst { card ->
                val key = bookKey(card)
                key.isEmpty() || key != lastBookKey
            }.let { if (it == -1) 0 else it }

            val picked = pool.removeAt(pickIndex)
            out.add(picked)
            lastBookKey = bookKey(picked)
        }
        return out
    }

    private fun bookKey(card: Card): String =
        (card.bookLine?.takeIf { it.isNotBlank() } ?: card.source).trim().lowercase()
}
