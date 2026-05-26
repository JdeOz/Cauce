package com.tioben08.cue

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CueApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createAlarmRingChannel()
    }

    private fun createAlarmRingChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ALARM_RING) != null) return

        val channel = NotificationChannel(
            CHANNEL_ALARM_RING,
            "Alarmas",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notificación de alarma activa de Cue"
            setSound(null, null)
            setBypassDnd(false)
            enableLights(true)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ALARM_RING = "alarm_ring"
    }
}
