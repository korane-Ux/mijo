package com.mijo.recipebox.ui.cook

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.mijo.recipebox.domain.voice.CookCommand
import com.mijo.recipebox.domain.voice.VoiceCommandParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class VoiceState(
    val available: Boolean = true,
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val lastHeard: String? = null,
    val error: String? = null
)

/**
 * Mijo's voice and ears in cook mode.
 *  - TextToSpeech reads the steps.
 *  - SpeechRecognizer listens continuously for short commands.
 * Key detail (found while debugging): the microphone must be paused while Mijo speaks,
 * otherwise the recognizer hears Mijo reading "next step" and skips steps by itself.
 * Must be used from the main thread (Android requirement for SpeechRecognizer).
 */
class CookVoiceController(
    context: Context,
    private val languageTag: String,
    private val onCommand: (CookCommand, String) -> Unit
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(VoiceState(available = SpeechRecognizer.isRecognitionAvailable(appContext)))
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ttsReady = false
    private var pendingSpeech: String? = null
    private var recognizer: SpeechRecognizer? = null
    private var wantListening = false
    private var recognizerActive = false
    private var released = false

    // ---------- Text to speech -------------------------------------------------------------

    override fun onInit(status: Int) {
        if (released) return
        if (status != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TTS init failed: $status")
            return
        }
        val engine = tts ?: return
        val result = engine.setLanguage(Locale.forLanguageTag(languageTag))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TTS language $languageTag not available, falling back to English")
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(0.95f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { _state.update { it.copy(speaking = true) } }
            }

            override fun onDone(utteranceId: String?) {
                main.post { afterSpeech() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { afterSpeech() }
            }
        })
        ttsReady = true
        pendingSpeech?.let { speak(it) }
    }

    fun speak(text: String) {
        if (released || text.isBlank()) return
        if (!ttsReady) {
            pendingSpeech = text
            return
        }
        pendingSpeech = null
        stopRecognizer() // never listen to ourselves
        _state.update { it.copy(speaking = true) }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mijo-${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
        afterSpeech()
    }

    private fun afterSpeech() {
        if (released) return
        _state.update { it.copy(speaking = false) }
        if (wantListening) main.postDelayed({ startRecognizer() }, 250)
    }

    fun beep() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
            main.postDelayed({ tone.release() }, 900)
        }.onFailure { Log.w(TAG, "Beep failed", it) }
    }

    // ---------- Speech recognition ---------------------------------------------------------

    fun startListening() {
        if (released) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.update { it.copy(available = false, error = "Voice recognition is not available on this device") }
            return
        }
        wantListening = true
        _state.update { it.copy(listening = true, error = null) }
        if (!_state.value.speaking) startRecognizer()
    }

    fun stopListening() {
        wantListening = false
        stopRecognizer()
        _state.update { it.copy(listening = false) }
    }

    private fun startRecognizer() {
        if (released || !wantListening || recognizerActive || _state.value.speaking) return
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
        }
        try {
            r.startListening(intent)
            recognizerActive = true
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed", e)
            recognizerActive = false
        }
    }

    private fun stopRecognizer() {
        if (recognizerActive) {
            runCatching { recognizer?.cancel() }
            recognizerActive = false
        }
    }

    private fun restartSoon(delayMs: Long = 300) {
        if (wantListening && !_state.value.speaking) main.postDelayed({ startRecognizer() }, delayMs)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onResults(results: Bundle?) {
            recognizerActive = false
            val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            Log.d(TAG, "Heard: $heard")
            val match = VoiceCommandParser.parseBest(heard)
            _state.update { it.copy(lastHeard = heard.firstOrNull()) }
            if (match != null) onCommand(match.first, match.second)
            restartSoon()
        }

        override fun onError(error: Int) {
            recognizerActive = false
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> restartSoon(150)
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    wantListening = false
                    _state.update { it.copy(listening = false, error = "Microphone permission is needed") }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> {
                    // Restarting too fast makes the recognizer "busy": recreate it after a short pause.
                    runCatching { recognizer?.destroy() }
                    recognizer = null
                    restartSoon(600)
                }
                else -> {
                    Log.w(TAG, "Recognizer error $error")
                    restartSoon(800)
                }
            }
        }
    }

    fun release() {
        released = true
        wantListening = false
        main.removeCallbacksAndMessages(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private companion object {
        const val TAG = "CookVoice"
    }
}
