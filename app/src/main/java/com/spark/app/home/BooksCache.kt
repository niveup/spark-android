package com.spark.app.home

import android.content.Context
import com.spark.app.data.remote.BookDto
import com.spark.app.data.remote.sparkJson
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * Lightweight atomic disk cache for the curated Books catalog.
 * Stored in `filesDir` (untouched by transient audio cache cleanup) with zero
 * Room schema changes so Books renders instantaneously on cold starts and offline.
 */
class BooksCache(context: Context) {

    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
    private val tmpFile = File(context.applicationContext.filesDir, "$CACHE_FILE_NAME.tmp")
    private val serializer = ListSerializer(BookDto.serializer())

    fun load(): List<BookDto>? = try {
        if (!cacheFile.exists()) {
            null
        } else {
            val raw = cacheFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) null else sparkJson.decodeFromString(serializer, raw)
        }
    } catch (_: Exception) {
        null
    }

    fun save(books: List<BookDto>) {
        try {
            val encoded = sparkJson.encodeToString(serializer, books)
            tmpFile.writeText(encoded, Charsets.UTF_8)
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(encoded, Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            tmpFile.delete()
        }
    }

    private companion object {
        const val CACHE_FILE_NAME = "books-cache-v1.json"
    }
}
