package com.spark.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Thin wrapper over Android system TTS. Reports readiness, speaking state, and manages transient audio focus. */
class TtsHelper(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    var isReady by mutableStateOf(false)
        private set

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    /** Optional hook invoked immediately before speaking (e.g. to pause active audiobook playback). */
    var onBeforeSpeak: (() -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentUtteranceId: String? = null
    private var utteranceSeq: Long = 0L

    private val ttsAudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            stop()
        }
    }

    private var focusRequest: AudioFocusRequest? = null

    private val tts: TextToSpeech = TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            val res = this.tts.setLanguage(Locale.US)
            this.tts.setAudioAttributes(ttsAudioAttributes)
            isReady = res != TextToSpeech.LANG_MISSING_DATA &&
                res != TextToSpeech.LANG_NOT_SUPPORTED
            this.tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId == currentUtteranceId) {
                            _isSpeaking.value = true
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId == currentUtteranceId) {
                            _isSpeaking.value = false
                            abandonFocus()
                        }
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId == currentUtteranceId) {
                            _isSpeaking.value = false
                            abandonFocus()
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId == currentUtteranceId) {
                            _isSpeaking.value = false
                            abandonFocus()
                        }
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        if (utteranceId == null || utteranceId == currentUtteranceId) {
                            _isSpeaking.value = false
                            abandonFocus()
                        }
                    }
                }
            })
        }
    }

    /** Returns false when the engine isn't ready yet (caller shows "voice loading"). */
    fun speak(text: String): Boolean {
        if (!isReady) return false
        onBeforeSpeak?.invoke()
        requestTransientFocus()
        val id = "spark-card-${++utteranceSeq}"
        currentUtteranceId = id
        _isSpeaking.value = true
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (result == TextToSpeech.ERROR) {
            currentUtteranceId = null
            _isSpeaking.value = false
            abandonFocus()
            return false
        }
        return true
    }

    fun stop() {
        currentUtteranceId = null
        if (isReady) {
            tts.stop()
        }
        _isSpeaking.value = false
        abandonFocus()
    }

    /** Toggles speech on or off. Returns true if speaking was started. */
    fun toggle(text: String): Boolean {
        return if (_isSpeaking.value) {
            stop()
            false
        } else {
            speak(text)
        }
    }

    fun shutdown() {
        currentUtteranceId = null
        _isSpeaking.value = false
        abandonFocus()
        tts.shutdown()
    }

    private fun requestTransientFocus() {
        val am = audioManager ?: return
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ttsAudioAttributes)
            .setOnAudioFocusChangeListener(focusChangeListener, mainHandler)
            .build()
            .also { focusRequest = it }
        am.requestAudioFocus(req)
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
    }
}
