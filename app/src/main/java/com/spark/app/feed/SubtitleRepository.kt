package com.spark.app.feed

import com.spark.app.data.remote.SubtitleCueDto
import com.spark.app.data.remote.buildSparkApi
import java.util.concurrent.ConcurrentHashMap

object SubtitleRepository {
    private val cache = ConcurrentHashMap<String, List<SubtitleCueDto>>()
    private val api by lazy { buildSparkApi() }

    suspend fun getSubtitles(
        key: String,
        bodyFallback: String = "",
        durationLabel: String? = null
    ): List<SubtitleCueDto> {
        if (key.isBlank()) return parseFallbackCues(bodyFallback, durationLabel)

        cache[key]?.let { return it }

        return try {
            val response = api.subtitles(key)
            val cues = response.data ?: emptyList()
            if (cues.isNotEmpty()) {
                cache[key] = cues
                cues
            } else {
                val fallback = parseFallbackCues(bodyFallback, durationLabel)
                if (fallback.isNotEmpty()) cache[key] = fallback
                fallback
            }
        } catch (_: Exception) {
            val fallback = parseFallbackCues(bodyFallback, durationLabel)
            if (fallback.isNotEmpty()) cache[key] = fallback
            fallback
        }
    }

    fun parseFallbackCues(body: String, durationLabel: String?): List<SubtitleCueDto> {
        val clean = body
            .replace(Regex("^###[^\n\r]+", RegexOption.MULTILINE), "")
            .replace(Regex("-\\s*\\*\\*Audio\\*\\*:[^\n\r]+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("-\\s*\\*\\*[^*]+:[^\n\r]+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .trim()

        val sentences = clean.split(Regex("(?<=[.!?])\\s+|\n+"))
            .map { it.trim().trimStart('-', '•', ' ').trim() }
            .filter { it.isNotBlank() && it.length > 3 }

        if (sentences.isEmpty()) return emptyList()

        val totalMs = parseMinSecPlusMs(durationLabel ?: "3:00").coerceAtLeast(60_000L)
        val durations = allocateCueDurations(sentences, totalMs, MIN_FALLBACK_CUE_MS)
        var cursorMs = 0L
        return sentences.mapIndexed { idx, text ->
            val startMs = cursorMs
            val endMs = startMs + durations[idx]
            cursorMs = endMs
            SubtitleCueDto(
                startMs = startMs,
                endMs = endMs,
                text = text
            )
        }
    }

    private const val MIN_FALLBACK_CUE_MS = 1200L

    internal fun allocateCueDurations(
        sentences: List<String>,
        totalMs: Long,
        minCueMs: Long = MIN_FALLBACK_CUE_MS
    ): List<Long> {
        if (sentences.isEmpty()) return emptyList()
        if (totalMs <= sentences.size.toLong() * minCueMs) {
            return List(sentences.size) { minCueMs }
        }

        val weights = sentences.map { it.length.toLong().coerceAtLeast(1L) }
        val durations = LongArray(sentences.size)
        val pinned = BooleanArray(sentences.size)
        var remainingMs = totalMs
        var remainingWeight = weights.sum()

        while (true) {
            var pinnedAny = false
            for (i in sentences.indices) {
                if (pinned[i]) continue
                val share = (remainingMs * weights[i]) / remainingWeight
                if (share < minCueMs) {
                    durations[i] = minCueMs
                    pinned[i] = true
                    remainingMs -= minCueMs
                    remainingWeight -= weights[i]
                    pinnedAny = true
                }
            }
            if (!pinnedAny) break
        }

        val lastUnpinned = sentences.indices.lastOrNull { !pinned[it] }
        if (lastUnpinned != null && remainingWeight > 0L) {
            var allocated = 0L
            for (i in sentences.indices) {
                if (pinned[i]) continue
                if (i == lastUnpinned) {
                    durations[i] = (remainingMs - allocated).coerceAtLeast(minCueMs)
                } else {
                    val share = ((remainingMs * weights[i]) / remainingWeight).coerceAtLeast(minCueMs)
                    durations[i] = share
                    allocated += share
                }
            }
        }
        return durations.toList()
    }

    private fun parseMinSecPlusMs(label: String): Long {
        val parts = label.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 0L
        }
    }
}
