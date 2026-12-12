package com.spark.app

import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.feed.FeedState
import com.spark.app.feed.FinishReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedStateTest {
    @Test
    fun `starts at 0 seen, not done`() {
        val state = FeedState()
        assertEquals(0, state.seenCount)
        assertFalse(state.done)
        assertNull(state.finishReason)
    }

    @Test
    fun `settling pages tracks the furthest seen`() {
        val state = FeedState()
        state.onPageSettled(0)
        state.onPageSettled(4)
        state.onPageSettled(2) // scrolling back does not lower the count
        assertEquals(5, state.seenCount)
    }

    @Test
    fun `finish records the reason once and ends the session`() {
        val state = FeedState()
        state.finish(FinishReason.CARD_LIMIT)
        state.finish(FinishReason.TIME_LIMIT) // first reason wins
        assertTrue(state.done)
        assertEquals(FinishReason.CARD_LIMIT, state.finishReason)
    }

    @Test
    fun `resetSession makes a completed deck readable again`() {
        val state = FeedState()
        state.onPageSettled(19)
        state.finish(FinishReason.CARD_LIMIT)

        state.resetSession()

        assertFalse(state.done)
        assertEquals(0, state.seenCount)
        assertNull(state.finishReason)
    }

    @Test
    fun `save toggles on and off`() {
        val state = FeedState()
        state.toggleSave("cuid_3")
        assertTrue(state.saved.contains("cuid_3"))
        state.toggleSave("cuid_3")
        assertFalse(state.saved.contains("cuid_3"))
    }

    @Test
    fun `like and dislike are mutually exclusive`() {
        val state = FeedState()
        state.toggleLike("cuid_5")
        assertTrue(state.liked.contains("cuid_5"))

        state.toggleDislike("cuid_5")
        assertFalse(state.liked.contains("cuid_5"))
        assertTrue(state.disliked.contains("cuid_5"))

        state.toggleLike("cuid_5")
        assertTrue(state.liked.contains("cuid_5"))
        assertFalse(state.disliked.contains("cuid_5"))
    }

    @Test
    fun `toggleLike and toggleDislike turn off when tapped twice`() {
        val state = FeedState()
        state.toggleLike("a")
        assertTrue(state.liked.contains("a"))
        state.toggleLike("a")
        assertFalse(state.liked.contains("a"))

        state.toggleDislike("b")
        assertTrue(state.disliked.contains("b"))
        state.toggleDislike("b")
        assertFalse(state.disliked.contains("b"))
    }

    @Test
    fun `finish accepts TIME_LIMIT and STACK_DONE`() {
        val timeLimitState = FeedState()
        timeLimitState.finish(FinishReason.TIME_LIMIT)
        assertTrue(timeLimitState.done)
        assertEquals(FinishReason.TIME_LIMIT, timeLimitState.finishReason)

        val stackDoneState = FeedState()
        stackDoneState.finish(FinishReason.STACK_DONE)
        assertTrue(stackDoneState.done)
        assertEquals(FinishReason.STACK_DONE, stackDoneState.finishReason)
    }

    @Test
    fun `resetSession keeps saved and rated cards across restarts`() {
        val state = FeedState()
        state.onPageSettled(3)
        state.toggleSave("s1")
        state.toggleLike("l1")
        state.toggleDislike("d1")
        state.finish(FinishReason.TIME_LIMIT)

        state.resetSession()

        assertFalse(state.done)
        assertEquals(0, state.seenCount)
        assertNull(state.finishReason)
        assertTrue(state.saved.contains("s1"))
        assertTrue(state.liked.contains("l1"))
        assertTrue(state.disliked.contains("d1"))
    }

    @Test
    fun `seedFrom marks saved and rated cards from the server without duplicating`() {
        val state = FeedState()
        val cards = listOf(
            card("a", saved = true),
            card("b", liked = true),
            card("c", liked = false)
        )
        state.seedFrom(cards)
        state.seedFrom(cards)
        assertEquals(listOf("a"), state.saved)
        assertEquals(listOf("b"), state.liked)
        assertEquals(listOf("c"), state.disliked)
    }

    private fun card(id: String, saved: Boolean = false, liked: Boolean? = null) = Card(
        id = id,
        type = CardType.CONCEPT,
        topic = "General",
        title = "Title",
        body = "Body",
        actionLine = "",
        source = "test",
        grounded = true,
        saved = saved,
        liked = liked
    )
}
