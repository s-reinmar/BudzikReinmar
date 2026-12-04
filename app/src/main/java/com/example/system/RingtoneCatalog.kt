package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RingtoneOption(
    val title: String,
    val uriString: String?
)

/**
 * Queries real system alarm ringtones via RingtoneManager and plays live previews,
 * with a built-in DawnChimeSynthesizer fallback for devices/emulators without system tones.
 */
class RingtoneCatalog(
    private val context: Context
) {
    private var previewPlayer: MediaPlayer? = null
    private val chimeSynthesizer = DawnChimeSynthesizer()

    suspend fun loadAlarmRingtones(defaultLabel: String): List<RingtoneOption> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf(
                RingtoneOption(title = defaultLabel, uriString = null)
            )
            runCatching {
                val manager = RingtoneManager(context).apply {
                    setType(RingtoneManager.TYPE_ALARM)
                }
                val cursor = manager.cursor
                cursor?.use {
                    while (it.moveToNext()) {
                        val title = it.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                        val uri = manager.getRingtoneUri(it.position)
                        if (!title.isNullOrBlank() && uri != null) {
                            result.add(RingtoneOption(title = title, uriString = uri.toString()))
                        }
                    }
                }
            }
            result.distinctBy { it.uriString }
        }

    fun playPreview(uriString: String?) {
        stopPreview()
        if (uriString.isNullOrBlank()) {
            chimeSynthesizer.start(
                useMediaStream = true,
                initialVolume = 0.85f,
                loop = true
            )
            return
        }

        val uri = resolveRingtoneUri(uriString)
        val started = if (uri != null) {
            runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, uri)
                    isLooping = true
                    setVolume(0.85f, 0.85f)
                    prepare()
                    start()
                }
                previewPlayer = player
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!started) {
            chimeSynthesizer.start(
                useMediaStream = true,
                initialVolume = 0.85f,
                loop = true
            )
        }
    }

    fun stopPreview() {
        chimeSynthesizer.stop()
        runCatching {
            previewPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        previewPlayer = null
    }

    fun resolveRingtoneTitle(uriString: String?, fallbackTitle: String): String {
        if (uriString.isNullOrBlank()) return fallbackTitle
        return runCatching {
            val uri = Uri.parse(uriString)
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: fallbackTitle
    }

    fun resolveRingtoneUri(uriString: String?): Uri? {
        return uriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }
}
