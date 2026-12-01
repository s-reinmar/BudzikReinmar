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
 * Queries real system alarm ringtones via RingtoneManager and plays live previews.
 */
class RingtoneCatalog(
    private val context: Context
) {
    private var previewPlayer: MediaPlayer? = null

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
        val uri = resolveRingtoneUri(uriString) ?: return
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = false
                setVolume(0.75f, 0.75f)
                prepare()
                start()
            }
            previewPlayer = player
        }
    }

    fun stopPreview() {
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

    fun resolveRingtoneUri(uriString: String?): Uri? {
        return uriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }
}
