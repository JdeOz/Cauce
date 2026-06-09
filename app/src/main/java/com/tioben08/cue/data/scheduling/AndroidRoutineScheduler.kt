package com.tioben08.cue.data.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.data.scheduler.AlarmTriggerReceiver
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.scheduling.AlarmKind
import com.tioben08.cue.domain.scheduling.RoutineAlarmIds
import com.tioben08.cue.domain.scheduling.RoutineScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidRoutineScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val clock: ClockProvider,
) : RoutineScheduler {

    override fun scheduleAll(routines: List<Routine>) {
        // Cancelamos todas las posibles alarmas (activas + inactivas) antes
        // de reprogramar las activas, para que toggles tarde no dejen alarmas
        // huérfanas de rutinas recién desactivadas.
        cancelAll(routines)
        routines.forEach { routine ->
            scheduleTrigger(routine)
            if (routine.hasPrewarning) scheduleWPrewarning(routine)
        }
    }

    override fun cancelAll(routines: List<Routine>) {
        routines.forEach { routine ->
            alarmManager.cancel(buildPendingIntent(routine, AlarmKind.TRIGGER))
            if (routine.hasPrewarning) {
                alarmManager.cancel(buildPendingIntent(routine, AlarmKind.PREWARNING))
            }
        }
    }

    // ── Internos ──────────────────────────────────────────────────────

    private fun scheduleTrigger(routine: Routine) {
        val pi = buildPendingIntent(routine, AlarmKind.TRIGGER)
        val nextAt = nextOccurrenceMillis(routine, offsetMinutes = 0)
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(nextAt, pi),
            pi,
        )
    }

    private fun scheduleWPrewarning(routine: Routine) {
        val pi = buildPendingIntent(routine, AlarmKind.PREWARNING)
        val offsetMin = -routine.prewarningOffset.toMinutes().toInt()
        val nextAt = nextOccurrenceMillis(routine, offsetMinutes = offsetMin)
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(nextAt, pi),
            pi,
        )
    }

    private fun buildPendingIntent(routine: Routine, kind: AlarmKind): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = when (kind) {
                AlarmKind.TRIGGER -> AlarmActions.ACTION_ROUTINE_TRIGGER
                AlarmKind.PREWARNING -> AlarmActions.ACTION_PREWARNING
            }
            putExtra(AlarmActions.EXTRA_ROUTINE_ID, routine.id.value)
        }
        // BAL opt-in (ADR-005) para Android 15+ — solo aplica al TRIGGER que
        // posteriormente lanza la pantalla full-screen; el prewarning no
        // necesita BAL porque es solo notif normal.
        return when (kind) {
            AlarmKind.TRIGGER -> PendingIntents.broadcast(
                context = context,
                requestCode = RoutineAlarmIds.idFor(routine.id, kind),
                intent = intent,
            )
            AlarmKind.PREWARNING -> PendingIntent.getBroadcast(
                context,
                RoutineAlarmIds.idFor(routine.id, kind),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }

    /**
     * Próximo timestamp en millis donde la rutina debe disparar. Si la hora
     * de hoy ya pasó, programa para mañana.
     *
     * `offsetMinutes` permite restar minutos para el prewarning (offset
     * negativo) sin duplicar la lógica de cálculo.
     */
    private fun nextOccurrenceMillis(routine: Routine, offsetMinutes: Int): Long {
        val zone: ZoneId = clock.zoneId()
        val now = clock.now().atZone(zone)
        val today = LocalDate.now(clock.zoneId())
        val triggerToday = LocalDateTime.of(today, java.time.LocalTime.of(routine.triggerTime.hour, routine.triggerTime.minute))
            .atZone(zone)
            .plusMinutes(offsetMinutes.toLong())
        val target = if (triggerToday.isAfter(now)) triggerToday else triggerToday.plusDays(1)
        return target.toInstant().toEpochMilli()
    }
}
