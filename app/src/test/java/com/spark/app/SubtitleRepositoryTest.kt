package com.spark.app

import com.spark.app.feed.SubtitleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleRepositoryTest {

    @Test
    fun `parseFallbackCues weights duration by sentence length with 1200ms minimum`() {
        val shortSentence = "Short."
        val longSentence = "This is a much longer sentence that should receive proportionally more time on screen so the reader can follow comfortably."
        val body = "$shortSentence $longSentence"

        val cues = SubtitleRepository.parseFallbackCues(body, "1:00")
        assertEquals(2, cues.size)

        val d0 = cues[0].endMs - cues[0].startMs
        val d1 = cues[1].endMs - cues[1].startMs
        assertTrue("Expected short cue >= 1200ms, got $d0", d0 >= 1200L)
        assertTrue("Expected long cue ($d1) > short cue ($d0)", d1 > d0 * 5)
        assertEquals(0L, cues[0].startMs)
        assertEquals(cues[0].endMs, cues[1].startMs)
        assertEquals(60_000L, cues[1].endMs)
    }

    @Test
    fun `parseFallbackCues enforces 1200ms floor even for tiny sentences`() {
        val tiny = "Ok!."
        val huge = "A".repeat(500) + "."
        val cues = SubtitleRepository.parseFallbackCues("$tiny $huge", "1:00")
        assertEquals(2, cues.size)
        assertEquals(1200L, cues[0].endMs - cues[0].startMs)
        assertEquals(60_000L, cues[1].endMs)
    }
}
