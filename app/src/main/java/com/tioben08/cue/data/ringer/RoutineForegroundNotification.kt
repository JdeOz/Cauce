package com.tioben08.cue.data.ringer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.tioben08.cue.CueApplication
import com.tioben08.cue.R
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.execution.computeStepTimer
import com.tioben08.cue.presentation.routine.run.RoutineRunActivity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builder de la notificación persistente del foreground service mientras hay
 * una rutina activa.
 *
 * - Canal: `routines_running` (IMPORTANCE_LOW, sin sonido, ADR-018).
 * - Update period: cada 60s (no por segundo). Más granularidad no aporta
 *   valor perceptible al usuario y drena batería.
 * - Tap → relanza `RoutineRunActivity` para volver al paso actual.
 *
 * El composable que la pantalla muestra y esta notif consumen ambos el mismo
 * `ActiveExecutionSnapshot` + `computeStepTimer`, garantizando consistencia
 * de "tiempo restante" entre ambos canales (ADR-015).
 */
@Singleton
class RoutineForegroundNotification @Inject constructor(
    private val clock: ClockProvider,
) {

    /**
     * @param withFullScreenIntent si true, usa canal HIGH + setFullScreenIntent
     *        para que Android 15+ lance la activity sobre el lock screen
     *        bypaseando BAL_BLOCK. Solo usar durante el cue ringing inicial.
     *        Para updates de paso posteriores → false (canal LOW silencioso).
     */
    fun build(
        context: Context,
        snapshot: ActiveExecutionSnapshot,
        withFullScreenIntent: Boolean = false,
    ): Notification {
        val timer = computeStepTimer(
            stepDuration = snapshot.currentStep.duration,
            startedAt = snapshot.stepStartedAt,
            now = clock.now(),
        )
        val tapIntent = Intent(context, RoutineRunActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPi = PendingIntents.activity(
            context = context,
            requestCode = NOTIF_TAP_REQUEST_CODE,
            intent = tapIntent,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = snapshot.routine.name
        val text = context.getString(
            R.string.notif_running_text,
            snapshot.currentStepOrder,
            snapshot.totalSteps,
            snapshot.currentStep.title,
        )
        val bigText = context.getString(
            R.string.notif_running_big_text,
            snapshot.currentStep.title,
            formatMmSs(timer.remaining),
        )

        val channel = if (withFullScreenIntent) {
            CueApplication.CHANNEL_ROUTINES_CUE_RINGING
        } else {
            CueApplication.CHANNEL_ROUTINES_RUNNING
        }

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(tapPi)

        if (withFullScreenIntent) {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                .setFullScreenIntent(tapPi, true)
        }

        return builder.build()
    }

    private fun formatMmSs(d: java.time.Duration): String {
        val total = maxOf(0L, d.seconds)
        val minutes = total / 60
        val seconds = total % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    companion object {
        const val NOTIFICATION_ID = 1002
        private const val NOTIF_TAP_REQUEST_CODE = 1002
    }
}
