// Phase 6: pure audio-time formatting used by the audiobook player UI.
package com.spark.app

import com.spark.app.audio.AudioPlayerBox
import com.spark.app.audio.AudioUi
import com.spark.app.audio.PlaylistItem
import com.spark.app.audio.formatMinSec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTimeTest {

    @Test
    fun `formats minutes and seconds`() {
        assertEquals("0:00", formatMinSec(0))
        assertEquals("0:00", formatMinSec(499)) // below half-second rounds down
        assertEquals("0:01", formatMinSec(500)) // half-second rounds up
        assertEquals("0:04", formatMinSec(4000)) // rounds 3.5s up
        assertEquals("2:05", formatMinSec(125_000))
        assertEquals("19:54", formatMinSec(1_194_000))
    }

    @Test
    fun `formats hours when over one hour`() {
        assertEquals("1:00:00", formatMinSec(3_599_500)) // rounds 59:59.5 up to 1:00:00
        assertEquals("1:00:00", formatMinSec(3_600_000))
        assertEquals("1:31:09", formatMinSec(5_469_000))
    }

    @Test
    fun `negative values clamp to zero`() {
        assertEquals("0:00", formatMinSec(-1))
        assertEquals("0:00", formatMinSec(-60_000))
    }

    @Test
    fun `AudioUi and PlaylistItem have expected defaults`() {
        val ui = AudioUi()
        assertNull(ui.url)
        assertNull(ui.title)
        assertFalse(ui.playing)
        assertFalse(ui.buffering)
        assertEquals(0L, ui.positionMs)
        assertEquals(0L, ui.durationMs)
        assertEquals(1f, ui.playbackSpeed, 0.0001f)
        assertEquals(0L, ui.sleepTimerRemainingMs)
        assertFalse(ui.failed)
        assertTrue(ui.autoplay)
        assertFalse(ui.isBookPlayback)
        assertEquals(AudioPlayerBox.SEEK_STEP_SECONDS, ui.seekStepSeconds)

        val item = PlaylistItem(url = "https://example.com/ch1.mp3", title = "Chapter 1")
        assertEquals("https://example.com/ch1.mp3", item.url)
        assertEquals("Chapter 1", item.title)
        assertNull(item.coverUrl)
        assertNull(item.author)
        assertNull(item.bookTitle)
        assertEquals(AudioPlayerBox.SEEK_STEP_SECONDS, item.seekStepSeconds)
    }
}
