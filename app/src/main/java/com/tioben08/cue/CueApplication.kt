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
            "Alarma activa",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Notificación silenciosa requerida por el sistema mientras la alarma está sonando. El sonido y la pantalla full-screen los maneja la app aparte."
            setSound(null, null)
            setBypassDnd(false)
            enableLights(false)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        // ID v2 con IMPORTANCE_LOW. El canal v1 ("alarm_ring") queda en limbo si quedó creado
        // en instalaciones previas, pero la app ya no lo usa. El usuario puede desactivarlo
        // manualmente desde Ajustes si quiere — o simplemente desinstala/reinstala.
        const val CHANNEL_ALARM_RING = "alarm_ring_v2"
    }
}
