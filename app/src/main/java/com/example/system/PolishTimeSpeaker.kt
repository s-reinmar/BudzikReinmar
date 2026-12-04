package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.domain.speech.PolishTimeSpeechFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/**
 * Encapsulated Android on-device TextToSpeech helper configured for Polish (pl-PL).
 * Supports both one-shot voice preview in Settings and looping alarm announcements.
 */
class PolishTimeSpeaker(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isPolishSupported = false
    private var repeatJob: Job? = null
    private var pendingAction: (() -> Unit)? = null
    @Volatile
    private var currentVolume: Float = 1.0f

    fun speakPreviewCurrentTime(onFallbackNeeded: (() -> Unit)? = null) {
        val cal = Calendar.getInstance()
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            includeGreeting = true
        )
        ensureInitialized { ready ->
            if (!ready) {
                onFallbackNeeded?.invoke()
                return@ensureInitialized
            }
            speakOnce(phrase = phrase, useMediaStream = true)
        }
    }

    fun startLoopingTimeAnnouncement(
        label: String,
        useMediaStream: Boolean,
        initialVolume: Float = 1.0f,
        onStatusResolved: (ttsAvailable: Boolean) -> Unit
    ) {
        stop()
        currentVolume = initialVolume.coerceIn(0f, 1f)
        ensureInitialized { ready ->
            onStatusResolved(ready)
            if (!ready) return@ensureInitialized

            repeatJob?.cancel()
            repeatJob = scope.launch {
                while (isActive) {
                    val cal = Calendar.getInstance()
                    val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE),
                        label = label,
                        includeGreeting = true
                    )
                    speakOnce(phrase = phrase, useMediaStream = useMediaStream)
                    delay(7_000L)
                }
            }
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        repeatJob?.cancel()
        repeatJob = null
        pendingAction = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        isPolishSupported = false
    }

    private fun ensureInitialized(onReady: (Boolean) -> Unit) {
        if (isInitialized && tts != null) {
            onReady(isPolishSupported)
            return
        }

        pendingAction = { onReady(isPolishSupported) }
        if (tts != null) return

        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                val polishLocale = Locale("pl", "PL")
                val langResult = engine?.setLanguage(polishLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                val available = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED
                engine?.setSpeechRate(0.95f)
                engine?.setPitch(1.0f)
                isInitialized = true
                isPolishSupported = available
            } else {
                isInitialized = true
                isPolishSupported = false
            }
            val callback = pendingAction
            pendingAction = null
            callback?.invoke()
        }
    }

    private fun speakOnce(phrase: String, useMediaStream: Boolean) {
        val engine = tts ?: return
        val usage = if (useMediaStream) {
            AudioAttributes.USAGE_MEDIA
        } else {
            AudioAttributes.USAGE_ALARM
        }
        val contentType = AudioAttributes.CONTENT_TYPE_SPEECH

        runCatching {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
            )
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, currentVolume)
            }
            engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "budzik_pl_time_${System.currentTimeMillis()}")
        }
    }
}
