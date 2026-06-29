package com.tioben08.cue.data.scheduler

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tioben08.cue.CueApplication
import com.tioben08.cue.MainActivity
import com.tioben08.cue.R
import com.tioben08.cue.core.PendingIntents
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.data.execution.db.ExecutionDao
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import com.tioben08.cue.domain.scheduling.AlarmKind
import com.tioben08.cue.domain.scheduling.RoutineAlarmIds
import com.tioben08.cue.domain.usecases.ShouldFireRoutineNowUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Recibe los broadcasts programados por `AndroidRoutineScheduler` (TRIGGER y
 * PREWARNING) y los de la alarma legacy de feature 001 (ACTION_TRIGGER_ALARM).
 *
 * `directBootAware=true` para que la matutina pueda disparar pre-unlock si el
 * usuario prende el dispositivo recién apenas antes de las 08:00.
 */
@AndroidEntryPoint
class AlarmTriggerReceiver : BroadcastReceiver() {

    @Inject lateinit var routineRepository: RoutineRepository
    @Inject lateinit var shouldFireRoutineNow: ShouldFireRoutineNowUseCase
    @Inject lateinit var clock: ClockProvider
    @Inject lateinit var executionDao: ExecutionDao  // solo para EXTRA_FORCE reset
    @Inject lateinit var wakeUpAlarmRepository: WakeUpAlarmRepository
    @Inject lateinit var wakeUpScheduler: WakeUpScheduler

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmActions.ACTION_ROUTINE_TRIGGER -> handleRoutineTrigger(context, intent)
            AlarmActions.ACTION_PREWARNING -> handlePrewarning(context, intent)
            AlarmActions.ACTION_TRIGGER_ALARM -> handleLegacyAlarm(context, intent)
            AlarmActions.ACTION_WAKEUP_STAGE_ONE -> handleWakeUpStage(context, AlarmActions.WAKEUP_STAGE_ONE)
            AlarmActions.ACTION_WAKEUP_STAGE_TWO -> handleWakeUpStage(context, AlarmActions.WAKEUP_STAGE_TWO)
            else -> Log.w(TAG, "Acción desconocida: ${intent.action}")
        }
    }

    // ── Feature 004: despertador en 2 etapas ────────────────────────

    private fun handleWakeUpStage(context: Context, stageMarker: String) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                val alarm = wakeUpAlarmRepository.get()
                if (!alarm.isEnabled) {
                    Log.d(TAG, "WakeUp stage $stageMarker pero despertador desactivado — ignorando")
                    return@launch
                }

                val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
                    action = AlarmActions.ACTION_RING
                    putExtra(AlarmActions.EXTRA_WAKEUP_STAGE, stageMarker)
                    putExtra(AlarmActions.EXTRA_ALARM_LABEL, "Despertador")
                }
                context.startForegroundService(serviceIntent)

                // Tras disparar Stage 2 (apagada via QR o emergencia), el
                // scheduler natural se reprograma para mañana en su ciclo
                // normal. Aquí, tras Stage 1, NO reprogramamos — Stage 2 ya
                // está programada del momento del scheduleAlarm. Tras Stage 2,
                // reprograma todo el ciclo para mañana.
                if (stageMarker == AlarmActions.WAKEUP_STAGE_TWO) {
                    wakeUpScheduler.scheduleAlarm(alarm)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    // ── Feature 002: rutina ──────────────────────────────────────────

    private fun handleRoutineTrigger(context: Context, intent: Intent) {
        val routineIdValue = intent.getLongExtra(AlarmActions.EXTRA_ROUTINE_ID, -1L)
        if (routineIdValue < 0L) {
            Log.w(TAG, "ROUTINE_TRIGGER sin EXTRA_ROUTINE_ID — ignorado")
            return
        }
        val routineId = RoutineId(routineIdValue)

        val pendingResult = goAsync()
        scope.launch {
            try {
                val routine = routineRepository.getRoutine(routineId)
                if (routine == null) {
                    Log.w(TAG, "RoutineId ${routineId.value} no existe — ignorado")
                    return@launch
                }
                if (!routineRepository.isEnabled(routineId)) {
                    Log.d(TAG, "${routine.name} deshabilitada — ignorando trigger")
                    return@launch
                }
                val scheduledFor = LocalDateTime.of(
                    LocalDate.now(clock.zoneId()),
                    LocalTime.of(routine.triggerTime.hour, routine.triggerTime.minute),
                ).atZone(clock.zoneId()).toInstant()

                val force = intent.getBooleanExtra(AlarmActions.EXTRA_FORCE, false)
                if (!force && !shouldFireRoutineNow.execute(scheduledFor, clock.now())) {
                    Log.i(TAG, "${routine.name}: fuera de ventana 15min — se considera perdida hoy")
                    // El marcado como `Lost` y reprograma se hace en Polish (T093).
                    return@launch
                }
                if (force) {
                    // Borra ejecución previa del día si existe (testing).
                    val today = LocalDate.now(clock.zoneId()).toString()
                    val deleted = executionDao.deleteByRoutineAndDay(routineId.value, today)
                    Log.w(TAG, "${routine.name}: TRIGGER FORZADO via EXTRA_FORCE (testing). Borradas $deleted ejecuciones previas de hoy.")
                }

                val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
                    action = AlarmActions.ACTION_RING
                    putExtra(AlarmActions.EXTRA_ROUTINE_ID, routineId.value)
                    putExtra(AlarmActions.EXTRA_ALARM_LABEL, routine.name)
                    putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, AlarmActions.DEFAULT_DISMISS_METHOD_KIND)
                }
                context.startForegroundService(serviceIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handlePrewarning(context: Context, intent: Intent) {
        val routineIdValue = intent.getLongExtra(AlarmActions.EXTRA_ROUTINE_ID, -1L)
        if (routineIdValue < 0L) {
            Log.w(TAG, "PREWARNING sin EXTRA_ROUTINE_ID — ignorado")
            return
        }
        val routineId = RoutineId(routineIdValue)

        val pendingResult = goAsync()
        scope.launch {
            try {
                val routine = routineRepository.getRoutine(routineId) ?: return@launch
                if (!routineRepository.isEnabled(routineId)) return@launch

                val title = context.getString(R.string.notif_prewarning_title, routine.name)
                val body = context.getString(R.string.notif_prewarning_text)
                val tapIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val tapPi = PendingIntents.activity(
                    context = context,
                    requestCode = RoutineAlarmIds.idFor(routineId, AlarmKind.PREWARNING) + 100_000,
                    intent = tapIntent,
                )
                val notif = NotificationCompat.Builder(context, CueApplication.CHANNEL_ROUTINES_PREWARNING)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(tapPi)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()

                runCatching {
                    postPrewarningNotif(context, routineId, notif)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    // ── Feature 001 legacy ───────────────────────────────────────────

    private fun handleLegacyAlarm(context: Context, intent: Intent) {
        if (AlarmRingService.isRunning) {
            Log.d(TAG, "Alarm already ringing — ignoring duplicate trigger")
            return
        }
        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_RING
            intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL)?.let {
                putExtra(AlarmActions.EXTRA_ALARM_LABEL, it)
            }
            intent.getStringExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND)?.let {
                putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, it)
            }
        }
        context.startForegroundService(serviceIntent)
    }

    @android.annotation.SuppressLint("MissingPermission")  // defendido via runCatching en el caller
    private fun postPrewarningNotif(
        context: android.content.Context,
        routineId: com.tioben08.cue.domain.routine.RoutineId,
        notif: android.app.Notification,
    ) {
        NotificationManagerCompat.from(context).notify(
            RoutineAlarmIds.idFor(routineId, AlarmKind.PREWARNING),
            notif,
        )
    }

    private companion object {
        const val TAG = "AlarmTriggerReceiver"
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        // Silencia warning sobre PendingIntent no usado en imports
        @Suppress("unused") val _pi = PendingIntent.FLAG_IMMUTABLE
    }
}
