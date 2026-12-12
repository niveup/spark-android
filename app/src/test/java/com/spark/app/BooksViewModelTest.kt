package com.spark.app

import com.spark.app.data.remote.BookDto
import com.spark.app.home.categorizeBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BooksViewModelTest {

    @Test
    fun `categorizeBooks precomputes all shelf lists`() {
        val books = listOf(
            BookDto(id = "1", title = "The 48 Laws of Power", author = "Robert Greene", hasAudio = true, isEditorsChoice = true),
            BookDto(id = "2", title = "The Art of War", author = "Sun Tzu", hasAudio = false),
            BookDto(id = "3", title = "Atomic Habits", author = "James Clear", hasAudio = true),
            BookDto(id = "4", title = "Pride and Prejudice", author = "Jane Austen", category = "Stories", hasAudio = false)
        )

        val content = categorizeBooks(books)

        assertEquals(books, content.books)
        assertEquals(listOf("1"), content.editorsChoice.map { it.id })
        assertEquals(listOf("2"), content.philosophy.map { it.id })
        assertEquals(listOf("1", "2", "3"), content.growth.map { it.id })
        assertEquals(listOf("4"), content.stories.map { it.id })
        assertEquals(listOf("1", "3"), content.audio.map { it.id })
        assertTrue(content.editorsChoice.isNotEmpty())
    }
}
