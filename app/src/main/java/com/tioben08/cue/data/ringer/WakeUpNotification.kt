package com.tioben08.cue.data.ringer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.tioben08.cue.CueApplication
import com.tioben08.cue.R
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.presentation.wakeup.WakeUpStageOneActivity
import com.tioben08.cue.presentation.wakeup.WakeUpStageTwoActivity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Feature 004 — Builder de la notificación del despertador.
 *
 * StageOne usa canal `wake_up_stage_one` (HIGH sin FSI). Action button
 * "Apagar" que envía ACTION_DISMISS al service.
 *
 * StageTwo usa canal `routines_cue_ringing` (HIGH con FSI). Sin botón de
 * apagar — el único modo de cerrar es escanear QR vía la activity
 * full-screen que el FSI lanza.
 */
@Singleton
class WakeUpNotification @Inject constructor() {

    fun build(context: Context, stage: String): Notification = when (stage) {
        AlarmActions.WAKEUP_STAGE_ONE -> buildStageOne(context)
        AlarmActions.WAKEUP_STAGE_TWO -> buildStageTwo(context)
        else -> error("Stage desconocido: $stage")
    }

    private fun buildStageOne(context: Context): Notification {
        // Etapa 1 ahora también es full-screen (con botón "Apagar" gigante en
        // la activity). La notif sirve solo de FSI + ancla de FGS — sin
        // action button (la acción va en la activity).
        val activityIntent = Intent(context, WakeUpStageOneActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val activityPi = PendingIntents.activity(
            context = context,
            requestCode = STAGE_ONE_TAP_REQUEST_CODE,
            intent = activityIntent,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CueApplication.CHANNEL_WAKE_UP_STAGE_ONE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notif_wake_up_stage_one_title))
            .setContentText(context.getString(R.string.notif_wake_up_stage_one_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(activityPi)
            .setFullScreenIntent(activityPi, true)
            .build()
    }

    private fun buildStageTwo(context: Context): Notification {
        val activityIntent = Intent(context, WakeUpStageTwoActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val activityPi = PendingIntents.activity(
            context = context,
            requestCode = STAGE_TWO_TAP_REQUEST_CODE,
            intent = activityIntent,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CueApplication.CHANNEL_ROUTINES_CUE_RINGING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Despertador")
            .setContentText("Escanea el QR para apagar")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(activityPi)
            .setFullScreenIntent(activityPi, true)
            .build()
    }

    private companion object {
        const val STAGE_ONE_TAP_REQUEST_CODE = 9100
        const val STAGE_TWO_TAP_REQUEST_CODE = 9102
    }
}
