package com.tioben08.cue.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.tioben08.cue.MainActivity
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Programa las dos etapas del despertador con AlarmManager.setAlarmClock
 * (ADR-001, único API permitido por Constitución III). Cada etapa es un
 * PendingIntent independiente apuntando a AlarmTriggerReceiver con su
 * action específica.
 */
@Singleton
class AndroidWakeUpScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val clock: ClockProvider,
) : WakeUpScheduler {

    override fun scheduleAlarm(alarm: WakeUpAlarm) {
        cancelAlarm()
        if (!alarm.isEnabled) {
            Log.d(TAG, "scheduleAlarm: isEnabled=false, solo cancelo.")
            return
        }

        val stageOneTrigger = nextTriggerAt(alarm.stageOneTime.hour, alarm.stageOneTime.minute)
        val stageTwoTrigger = nextTriggerAt(alarm.stageTwoTime.hour, alarm.stageTwoTime.minute, after = stageOneTrigger)

        scheduleStage(stageOneTrigger, AlarmActions.ACTION_WAKEUP_STAGE_ONE, AlarmActions.WAKEUP_STAGE_ONE, REQ_STAGE_ONE)
        scheduleStage(stageTwoTrigger, AlarmActions.ACTION_WAKEUP_STAGE_TWO, AlarmActions.WAKEUP_STAGE_TWO, REQ_STAGE_TWO)
        Log.i(TAG, "scheduleAlarm: stage1=$stageOneTrigger ms, stage2=$stageTwoTrigger ms")
    }

    override fun cancelAlarm() {
        runCatching { alarmManager.cancel(buildPendingIntent(AlarmActions.ACTION_WAKEUP_STAGE_ONE, REQ_STAGE_ONE)) }
        runCatching { alarmManager.cancel(buildPendingIntent(AlarmActions.ACTION_WAKEUP_STAGE_TWO, REQ_STAGE_TWO)) }
    }

    private fun scheduleStage(triggerAt: Long, action: String, stageMarker: String, requestCode: Int) {
        val pi = buildPendingIntent(action, requestCode, stageMarker)
        // showIntent: cuando el sistema muestra "Próxima alarma" en el lock screen,
        // tappear lleva a MainActivity (igual que el RoutineScheduler legacy).
        val showIntent = PendingIntents.activity(
            context = context,
            requestCode = requestCode + 1000,
            intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt, showIntent),
            pi,
        )
    }

    private fun buildPendingIntent(action: String, requestCode: Int, stageMarker: String? = null): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            this.action = action
            stageMarker?.let { putExtra(AlarmActions.EXTRA_WAKEUP_STAGE, it) }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun nextTriggerAt(hour: Int, minute: Int, after: Long? = null): Long {
        val now = clock.now()
        val zoneId = clock.zoneId()
        val today = LocalDate.now(zoneId)
        var candidate = LocalDateTime.of(today, LocalTime.of(hour, minute))
            .atZone(zoneId).toInstant().toEpochMilli()
        val nowMs = now.toEpochMilli()
        if (candidate <= nowMs) {
            // Hora ya pasada hoy → programar mañana
            candidate += 24L * 60L * 60L * 1000L
        }
        if (after != null && candidate <= after) {
            // Etapa 2 calculada cruza medianoche y cae antes de etapa 1; ajustar
            // al día siguiente.
            candidate += 24L * 60L * 60L * 1000L
        }
        return candidate
    }

    private companion object {
        const val TAG = "WakeUpScheduler"
        const val REQ_STAGE_ONE = 9001
        const val REQ_STAGE_TWO = 9002
    }
}
