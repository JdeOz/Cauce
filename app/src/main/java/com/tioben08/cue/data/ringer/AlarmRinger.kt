package com.tioben08.cue.data.ringer

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRinger @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private var player: MediaPlayer? = null

    private val audioAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun start(toneUri: Uri? = null) {
        stop()
        val url = toneUri ?: defaultToneUri() ?: run {
            Log.w(TAG, "No tone URI available — alarm will play silent")
            return
        }
        player = try {
            MediaPlayer().apply {
                setAudioAttributes(audioAttrs)
                setDataSource(context, url)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio at $url", e)
            null
        }
    }

    fun stop() {
        player?.runCatching {
            if (isPlaying) stop()
            release()
        }
        player = null
    }

    private fun defaultToneUri(): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI

    private companion object {
        const val TAG = "AlarmRinger"
    }
}
