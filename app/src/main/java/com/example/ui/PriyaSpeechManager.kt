package com.example.ui

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class PriyaSpeechManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized

    private var onStartCallback: (() -> Unit)? = null
    private var onDoneCallback: (() -> Unit)? = null

    init {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                onStartCallback?.invoke()
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                onDoneCallback?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }
            
            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                Log.e("PriyaSpeechManager", "TTS Error code: $errorCode")
            }
        })
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // Prefer Hindi (India) locale for authentic Hinglish speaking
            val result = tts?.setLanguage(Locale("hi", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            _isInitialized.value = true
        } else {
            Log.e("PriyaSpeechManager", "TTS Initialization failed")
        }
    }

    fun speak(text: String, pitch: Float = 1.2f, speed: Float = 1.0f, onStart: (() -> Unit)? = null, onDone: (() -> Unit)? = null) {
        if (_isInitialized.value) {
            this.onStartCallback = onStart
            this.onDoneCallback = onDone
            
            val cleanText = cleanEmojis(text)
            if (cleanText.isBlank()) return

            tts?.setPitch(pitch)
            tts?.setSpeechRate(speed)
            
            val params = HashMap<String, String>()
            params[TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID] = "priya_utterance_id"
            
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params)
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }

    private fun cleanEmojis(text: String): String {
        // Remove emoji characters so speech synthesizer doesn't say "red heart" or "grinning face"
        val regex = "[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+|[\\u2600-\\u27BF]+".toRegex()
        return text.replace(regex, " ").trim()
    }
}
