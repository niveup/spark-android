package com.spark.app

import androidx.compose.ui.graphics.Color
import com.spark.app.data.CardType
import com.spark.app.ui.theme.atmosphere
import com.spark.app.ui.theme.cardTypeIconRes
import com.spark.app.ui.theme.timeOfDayIconRes
import com.spark.app.ui.theme.topicIconRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SparkAtmosphereTest {

    @Test
    fun `every CardType produces a distinct dark atmosphere`() {
        val atmospheres = CardType.entries.map { it to it.atmosphere() }
        val uniqueBases = atmospheres.map { it.second.base }.distinct()
        assertEquals(CardType.entries.size, uniqueBases.size)

        for ((_, atmo) in atmospheres) {
            assertEquals(1f, atmo.base.alpha, 0.0001f)
            assertEquals(1f, atmo.pillText.alpha, 0.0001f)
            assertEquals(1f, atmo.accent.alpha, 0.0001f)
            assertTrue(atmo.glow.alpha in 0f..1f)
            assertTrue(atmo.border.alpha in 0f..1f)
            assertTrue(atmo.pillBg.alpha in 0f..1f)
        }
    }

    @Test
    fun `specific CardType atmospheres match editorial palette tokens`() {
        val bookIdea = CardType.BOOK_IDEA.atmosphere()
        assertEquals(Color(0xFF1A1613), bookIdea.base)
        assertEquals(Color(0xFFFFB454), bookIdea.accent)

        val summary = CardType.SUMMARY.atmosphere()
        assertEquals(Color(0xFF151819), summary.base)
        assertEquals(Color(0xFFDCC7AE), summary.accent)

        val quote = CardType.QUOTE.atmosphere()
        assertEquals(Color(0xFF191518), quote.base)
        assertEquals(Color(0xFFDCC7AE), quote.pillText)

        val concept = CardType.CONCEPT.atmosphere()
        assertEquals(Color(0xFF131A17), concept.base)
        assertEquals(Color(0xFFA6D8C4), concept.accent)

        val challenge = CardType.CHALLENGE.atmosphere()
        assertEquals(Color(0xFF1C1512), challenge.base)
        assertEquals(Color(0xFFFFB454), challenge.accent)

        val quiz = CardType.QUIZ.atmosphere()
        assertEquals(Color(0xFF15161D), quiz.base)
        assertEquals(Color(0xFFA6D8C4), quiz.accent)

        val audio = CardType.AUDIO.atmosphere()
        assertEquals(Color(0xFF131818), audio.base)
        assertEquals(Color(0xFFFFB454), audio.accent)
    }

    @Test
    fun `topicIconRes maps trimmed case-insensitive topics and falls back to learning`() {
        assertEquals(R.drawable.ic_topic_habits, topicIconRes("habit"))
        assertEquals(R.drawable.ic_topic_habits, topicIconRes("  HABITS "))
        assertEquals(R.drawable.ic_topic_habits, topicIconRes("routine"))
        assertEquals(R.drawable.ic_topic_habits, topicIconRes("routines"))

        assertEquals(R.drawable.ic_topic_mindset, topicIconRes("Mindset"))
        assertEquals(R.drawable.ic_topic_mindset, topicIconRes("psychology"))
        assertEquals(R.drawable.ic_topic_mindset, topicIconRes("thinking"))
        assertEquals(R.drawable.ic_topic_mindset, topicIconRes("perspective"))

        assertEquals(R.drawable.ic_topic_focus, topicIconRes("focus"))
        assertEquals(R.drawable.ic_topic_focus, topicIconRes("attention"))
        assertEquals(R.drawable.ic_topic_focus, topicIconRes("Deep Work"))
        assertEquals(R.drawable.ic_topic_focus, topicIconRes("concentration"))

        assertEquals(R.drawable.ic_topic_money, topicIconRes("money"))
        assertEquals(R.drawable.ic_topic_money, topicIconRes("finance"))
        assertEquals(R.drawable.ic_topic_money, topicIconRes("wealth"))
        assertEquals(R.drawable.ic_topic_money, topicIconRes("investing"))
        assertEquals(R.drawable.ic_topic_money, topicIconRes("economics"))

        assertEquals(R.drawable.ic_topic_learning, topicIconRes("learning"))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes("study"))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes("reading"))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes("knowledge"))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes("general"))

        assertEquals(R.drawable.ic_topic_communication, topicIconRes("communication"))
        assertEquals(R.drawable.ic_topic_communication, topicIconRes("speaking"))
        assertEquals(R.drawable.ic_topic_communication, topicIconRes("writing"))
        assertEquals(R.drawable.ic_topic_communication, topicIconRes("relationships"))
        assertEquals(R.drawable.ic_topic_communication, topicIconRes("social"))

        assertEquals(R.drawable.ic_topic_discipline, topicIconRes("discipline"))
        assertEquals(R.drawable.ic_topic_discipline, topicIconRes("willpower"))
        assertEquals(R.drawable.ic_topic_discipline, topicIconRes("stoicism"))
        assertEquals(R.drawable.ic_topic_discipline, topicIconRes("resilience"))
        assertEquals(R.drawable.ic_topic_discipline, topicIconRes("grit"))

        assertEquals(R.drawable.ic_topic_learning, topicIconRes("unknown-topic"))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes(""))
        assertEquals(R.drawable.ic_topic_learning, topicIconRes("   "))
    }

    @Test
    fun `cardTypeIconRes maps every CardType to a distinct icon`() {
        val mapping = mapOf(
            CardType.BOOK_IDEA to R.drawable.ic_type_book_idea,
            CardType.SUMMARY to R.drawable.ic_type_summary,
            CardType.QUOTE to R.drawable.ic_type_quote,
            CardType.CONCEPT to R.drawable.ic_type_concept,
            CardType.CHALLENGE to R.drawable.ic_type_challenge,
            CardType.QUIZ to R.drawable.ic_type_quiz,
            CardType.AUDIO to R.drawable.ic_type_audio
        )
        assertEquals(CardType.entries.size, mapping.values.distinct().size)
        for ((type, expectedRes) in mapping) {
            assertEquals(expectedRes, cardTypeIconRes(type))
        }
    }

    @Test
    fun `timeOfDayIconRes maps hours and wraps out-of-range values`() {
        for (h in 5..11) {
            assertEquals(R.drawable.ic_tod_morning, timeOfDayIconRes(h))
        }
        for (h in 12..17) {
            assertEquals(R.drawable.ic_tod_afternoon, timeOfDayIconRes(h))
        }
        for (h in (0..4) + (18..23)) {
            assertEquals(R.drawable.ic_tod_evening, timeOfDayIconRes(h))
        }

        // Modulo normalization for negative and >= 24 hours
        assertEquals(R.drawable.ic_tod_evening, timeOfDayIconRes(-1))   // 23
        assertEquals(R.drawable.ic_tod_morning, timeOfDayIconRes(-19))  // 5
        assertEquals(R.drawable.ic_tod_morning, timeOfDayIconRes(29))   // 5
        assertEquals(R.drawable.ic_tod_afternoon, timeOfDayIconRes(36)) // 12
    }
}
