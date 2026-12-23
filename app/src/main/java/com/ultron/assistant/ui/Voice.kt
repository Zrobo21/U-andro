package com.ultron.assistant.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Phone speech-to-text and text-to-speech. Call from the main thread. */
class Voice(
    private val context: Context,
    private val onListening: (Boolean) -> Unit,
    private val onSpeaking: (Boolean) -> Unit,
    private val onHeard: (String) -> Unit,
    private val onProblem: (String) -> Unit,
    private val onFinished: () -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context) { ready = it == TextToSpeech.SUCCESS }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = onSpeaking(true)
            override fun onDone(utteranceId: String?) {
                onSpeaking(false)
                onFinished()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = onSpeaking(false)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = onSpeaking(false)
        })
    }

    fun listen(language: String) {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onProblem("Ei phone-e speech recognition nei. Google app install/update korun.")
            return
        }
        val created = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = created
        created.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                release()
                if (!text.isNullOrBlank()) onHeard(text)
            }

            override fun onError(error: Int) {
                release()
                onProblem("Shunte pari ni (code $error). Abar bolun.")
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        onListening(true)
        created.startListening(intent)
    }

    fun speak(text: String, language: String): Boolean {
        if (!ready) return false
        tts.language = Locale.forLanguageTag(language)
        return tts.speak(text.take(3000), TextToSpeech.QUEUE_FLUSH, null, "reply") == TextToSpeech.SUCCESS
    }

    fun stop() {
        release()
        tts.stop()
        onSpeaking(false)
    }

    fun shutdown() {
        release()
        tts.shutdown()
    }

    private fun release() {
        recognizer?.destroy()
        recognizer = null
        onListening(false)
    }
}
