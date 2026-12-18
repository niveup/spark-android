package com.spark.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.spark.app.data.TokenStore
import com.spark.app.data.remote.buildSparkApi
import com.spark.app.feed.DoneScreen
import com.spark.app.feed.FinishReason
import com.spark.app.home.AppRoot
import com.spark.app.ui.theme.SparkTheme
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** Action sent by the "I'm bored" app shortcut (res/xml/shortcuts.xml). */
const val ACTION_OPEN_REELS = "com.spark.app.action.OPEN_REELS"

class MainActivity : ComponentActivity() {
    private var pendingOpenReels by mutableStateOf(false)

    // Cache cleanup walks the app cache directories; keep it off the main thread so
    // lifecycle callbacks (cold start, minimize, resume) never drop frames.
    private val cacheCleanupExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "spark-cache-cleanup").apply { isDaemon = true }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        pendingOpenReels = intent?.action == ACTION_OPEN_REELS
        clearTransientAudioCache()
        val api = buildSparkApi()
        val tokens = TokenStore(this)
        setContent {
            SparkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot(
                        api = api,
                        tokens = tokens,
                        onCloseApp = { finish() },
                        startOnReels = pendingOpenReels,
                        onStartOnReelsHandled = {
                            pendingOpenReels = false
                            intent?.action = null // consumed: rotation must not re-open Reels
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenReels = intent.action == ACTION_OPEN_REELS
    }

    override fun onStart() {
        super.onStart()
        clearTransientAudioCache()
    }

    override fun onStop() {
        super.onStop()
        clearTransientAudioCache()
    }

    override fun onDestroy() {
        clearTransientAudioCache()
        cacheCleanupExecutor.shutdown()
        super.onDestroy()
    }

    /**
     * Ensures zero audio cache is ever retained on the device when the phone
     * closes, screen turns off, or app is minimized/closed.
     */
    private fun clearTransientAudioCache() {
        val dirs = listOf(cacheDir, codeCacheDir, externalCacheDir).filterNotNull()
        try {
            cacheCleanupExecutor.execute {
                try {
                    dirs.forEach { dir ->
                        dir.walkTopDown().forEach { file ->
                            if (file.isFile && (
                                file.extension.lowercase() in listOf("mp3", "m4a", "webm", "ogg", "wav", "aac") ||
                                file.name.contains("media", ignoreCase = true) ||
                                file.name.contains("exoplayer", ignoreCase = true)
                            )) {
                                file.delete()
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        } catch (_: RejectedExecutionException) {
            // Executor already shut down during activity teardown.
        }
    }

}

@Preview(showBackground = true)
@Composable
fun DoneScreenPreview() {
    SparkTheme {
        DoneScreen(
            reason = FinishReason.CARD_LIMIT,
            seenCount = 20,
            savedCards = emptyList(),
            onCloseApp = {}
        )
    }
}
