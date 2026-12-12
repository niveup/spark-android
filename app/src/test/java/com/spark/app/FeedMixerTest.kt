package com.spark.app

import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.feed.FeedMixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FeedMixerTest {

    @Test
    fun `mix interleaves books, quotes, and audiobooks instead of clumping`() {
        val input = listOf(
            card("b1", CardType.BOOK_IDEA, "Atomic Habits"),
            card("b2", CardType.CONCEPT, "Atomic Habits"),
            card("b3", CardType.SUMMARY, "Deep Work"),
            card("q1", CardType.QUOTE, "Meditations"),
            card("q2", CardType.QUOTE, "Letters from a Stoic"),
            card("q3", CardType.QUOTE, "Enchiridion"),
            card("a1", CardType.AUDIO, "48 Laws", audioUrl = "https://example.com/1.mp3"),
            card("a2", CardType.AUDIO, "Art of War", audioUrl = "https://example.com/2.mp3"),
            card("a3", CardType.AUDIO, "What Is Life", audioUrl = "https://example.com/3.mp3")
        )

        val mixed = FeedMixer.mix(input, seed = 42L)
        assertEquals(input.map { it.id }.toSet(), mixed.map { it.id }.toSet())
        assertEquals(3, mixed.take(3).map { it.type }.toSet().size)
    }

    @Test
    fun `different seeds produce different session orders`() {
        val input = (1..18).map { i ->
            val type = when (i % 3) {
                0 -> CardType.QUOTE
                1 -> CardType.AUDIO
                else -> CardType.BOOK_IDEA
            }
            card("c$i", type, "Book ${i % 4}", audioUrl = if (type == CardType.AUDIO) "https://example.com/$i.mp3" else null)
        }

        val one = FeedMixer.mix(input, seed = 1001L).map { it.id }
        val two = FeedMixer.mix(input, seed = 9999L).map { it.id }
        assertNotEquals(one, two)
    }

    private fun card(
        id: String,
        type: CardType,
        book: String,
        audioUrl: String? = null
    ) = Card(
        id = id,
        type = type,
        topic = "growth",
        title = "Title $id",
        body = "Body $id",
        actionLine = "",
        source = book,
        grounded = true,
        bookLine = book,
        audioUrl = audioUrl
    )
}
