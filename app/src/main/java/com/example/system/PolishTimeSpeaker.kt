package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
 * Supports one-shot voice preview in Settings, adjustable speech rate (0.75x–1.25x),
 * personalized label/greeting announcements, and utterance progress callbacks for audio ducking.
 */
class PolishTimeSpeaker(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isPolishSupported = false
    private var repeatJob: Job? = null
    private var duckSafetyJob: Job? = null
    private var pendingAction: (() -> Unit)? = null

    @Volatile
    private var currentVolume: Float = 1.0f

    @Volatile
    private var currentSpeechRate: Float = 1.0f

    @Volatile
    private var speechActiveCallback: ((Boolean) -> Unit)? = null

    fun speakPreviewCurrentTime(
        speechRate: Float = 1.0f,
        includeLabel: Boolean = true,
        includeGreeting: Boolean = true,
        sampleLabel: String = "",
        onFallbackNeeded: (() -> Unit)? = null
    ) {
        val cal = Calendar.getInstance()
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            label = sampleLabel,
            includeGreeting = includeGreeting,
            includeLabel = includeLabel
        )
        currentVolume = 1.0f
        currentSpeechRate = speechRate.coerceIn(0.75f, 1.25f)
        speechActiveCallback = null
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
        speechRate: Float = 1.0f,
        includeLabel: Boolean = true,
        includeGreeting: Boolean = true,
        repeatIntervalMs: Long = 7_000L,
        initialDelayMs: Long = 0L,
        onSpeechActiveChanged: ((Boolean) -> Unit)? = null,
        onStatusResolved: (ttsAvailable: Boolean) -> Unit
    ) {
        stop()
        currentVolume = initialVolume.coerceIn(0f, 1f)
        currentSpeechRate = speechRate.coerceIn(0.75f, 1.25f)
        speechActiveCallback = onSpeechActiveChanged

        ensureInitialized { ready ->
            onStatusResolved(ready)
            if (!ready) return@ensureInitialized

            repeatJob?.cancel()
            repeatJob = scope.launch {
                if (initialDelayMs > 0L) {
                    delay(initialDelayMs)
                }
                while (isActive) {
                    val cal = Calendar.getInstance()
                    val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE),
                        label = label,
                        includeGreeting = includeGreeting,
                        includeLabel = includeLabel
                    )
                    onSpeechActiveChanged?.invoke(true)
                    scheduleDuckingSafetyTimeout()
                    speakOnce(phrase = phrase, useMediaStream = useMediaStream)
                    delay(repeatIntervalMs.coerceAtLeast(3_000L))
                }
            }
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate.coerceIn(0.75f, 1.25f)
        runCatching { tts?.setSpeechRate(currentSpeechRate) }
    }

    fun stop() {
        repeatJob?.cancel()
        repeatJob = null
        duckSafetyJob?.cancel()
        duckSafetyJob = null
        pendingAction = null
        val cb = speechActiveCallback
        speechActiveCallback = null
        cb?.invoke(false)
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        isPolishSupported = false
    }

    private fun scheduleDuckingSafetyTimeout() {
        duckSafetyJob?.cancel()
        duckSafetyJob = scope.launch {
            delay(8_000L)
            speechActiveCallback?.invoke(false)
        }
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
                engine?.setSpeechRate(currentSpeechRate)
                engine?.setPitch(1.0f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        scope.launch {
                            speechActiveCallback?.invoke(true)
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        scope.launch {
                            duckSafetyJob?.cancel()
                            speechActiveCallback?.invoke(false)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        scope.launch {
                            duckSafetyJob?.cancel()
                            speechActiveCallback?.invoke(false)
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        scope.launch {
                            duckSafetyJob?.cancel()
                            speechActiveCallback?.invoke(false)
                        }
                    }
                })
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
            engine.setSpeechRate(currentSpeechRate)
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
