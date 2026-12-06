package com.happyday.alarm.tts

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.happyday.alarm.data.model.NewsPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class NewsTtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSegments: List<String>? = null
    private var lastUtteranceId: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    @Synchronized
    fun speakNews(payload: NewsPayload) {
        val segments = buildList {
            if (payload.morningNote.isNotBlank()) {
                add(payload.morningNote.trim())
            }
            for (item in payload.items) {
                if (item.headline.isNotBlank()) {
                    add(item.headline.trim())
                }
                if (item.summary.isNotBlank()) {
                    add(item.summary.trim())
                }
            }
        }

        if (segments.isEmpty()) {
            _isSpeaking.value = false
            return
        }

        _isSpeaking.value = true

        if (tts == null) {
            pendingSegments = segments
            initTtsEngine()
            return
        }

        if (!isInitialized) {
            pendingSegments = segments
            return
        }

        enqueueSegments(segments)
    }

    @Synchronized
    fun stop() {
        pendingSegments = null
        lastUtteranceId = null
        _isSpeaking.value = false
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    private fun initTtsEngine() {
        tts = TextToSpeech(context.applicationContext) { status ->
            synchronized(this@NewsTtsManager) {
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        configureEngine(engine)
                        isInitialized = true
                        val queued = pendingSegments
                        pendingSegments = null
                        if (queued != null && _isSpeaking.value) {
                            enqueueSegments(queued)
                        }
                    } else {
                        _isSpeaking.value = false
                    }
                } else {
                    isInitialized = false
                    pendingSegments = null
                    _isSpeaking.value = false
                }
            }
        }
    }

    private fun configureEngine(engine: TextToSpeech) {
        val usResult = engine.setLanguage(Locale.US)
        if (usResult == TextToSpeech.LANG_MISSING_DATA ||
            usResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(Locale.ENGLISH)
        }

        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setSpeechRate(0.95f)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastUtteranceId) {
                    _isSpeaking.value = false
                    lastUtteranceId = null
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == null || utteranceId == lastUtteranceId) {
                    _isSpeaking.value = false
                    lastUtteranceId = null
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId == null || utteranceId == lastUtteranceId) {
                    _isSpeaking.value = false
                    lastUtteranceId = null
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (interrupted || utteranceId == lastUtteranceId) {
                    _isSpeaking.value = false
                    lastUtteranceId = null
                }
            }
        })
    }

    private fun enqueueSegments(segments: List<String>) {
        val engine = tts ?: run {
            _isSpeaking.value = false
            return
        }

        engine.stop()
        val finalIndex = segments.lastIndex
        lastUtteranceId = "happyday_utt_$finalIndex"

        segments.forEachIndexed { index, text ->
            val utteranceId = "happyday_utt_$index"
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle()
            engine.speak(text, queueMode, params, utteranceId)
            if (index < finalIndex) {
                engine.playSilentUtterance(450L, TextToSpeech.QUEUE_ADD, "happyday_pause_$index")
            }
        }
    }
}
