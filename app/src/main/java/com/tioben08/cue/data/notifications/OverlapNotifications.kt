package com.tioben08.cue.data.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tioben08.cue.CueApplication
import com.tioben08.cue.R
import com.tioben08.cue.domain.routine.Routine
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notificaciones silenciosas relacionadas con superposición y pérdida de
 * rutinas. Sin sonido, sin vibración — solo aparecen en el panel.
 *
 * - "Esperando" (FR-022): rutina B disparó pero A sigue activa.
 * - "No entró hoy" (FR-024a, Clarify Q2): rutina perdida por superposición prolongada.
 */
@Singleton
class OverlapNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun showWaiting(routine: Routine) {
        val title = context.getString(R.string.notif_waiting_title, routine.name)
        val text = context.getString(R.string.notif_waiting_text)
        val notif = NotificationCompat.Builder(context, CueApplication.CHANNEL_ROUTINES_WAITING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(false)
            .build()
        runCatching { postNotification(NOTIF_WAITING_BASE + routine.id.value.toInt(), notif) }
    }

    fun clearWaiting(routineIdValue: Long) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_WAITING_BASE + routineIdValue.toInt()) }
    }

    fun showLost(routine: Routine) {
        val title = context.getString(R.string.notif_lost_title, routine.name)
        val text = context.getString(R.string.notif_lost_text)
        val notif = NotificationCompat.Builder(context, CueApplication.CHANNEL_ROUTINES_LOST)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        runCatching { postNotification(NOTIF_LOST_BASE + routine.id.value.toInt(), notif) }
    }

    @SuppressLint("MissingPermission")  // defendido via runCatching en cada caller
    private fun postNotification(id: Int, notif: Notification) {
        NotificationManagerCompat.from(context).notify(id, notif)
    }

    private companion object {
        const val NOTIF_WAITING_BASE = 3000
        const val NOTIF_LOST_BASE = 4000
    }
}
