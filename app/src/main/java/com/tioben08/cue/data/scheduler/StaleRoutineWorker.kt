package com.tioben08.cue.data.scheduler

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.tioben08.cue.CueApplication
import com.tioben08.cue.R
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.usecases.AbandonRoutineUseCase
import com.tioben08.cue.domain.usecases.ReprogramAllAlarmsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Worker auto-encadenado que vigila rutinas Running atascadas.
 *
 * Cada 15 min: si la ejecución sigue Running, hace re-cue (audio + visual)
 * y se re-programa para el siguiente tick. A los 60 min totales, auto-abandona
 * (libera las siguientes rutinas del día) y emite notif "Marcada como
 * incompleta".
 *
 * Si la ejecución completó/saltó/abandonó manualmente: detecta cambio y no
 * hace nada (no se reprograma).
 */
@HiltWorker
class StaleRoutineWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val executionRepository: ExecutionRepository,
    private val routineRepository: RoutineRepository,
    private val abandonRoutine: AbandonRoutineUseCase,
    private val reprogramAllAlarms: ReprogramAllAlarmsUseCase,
    private val workManager: WorkManager,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val executionIdValue = inputData.getLong(KEY_EXECUTION_ID, -1L)
        val triggeredAtMs = inputData.getLong(KEY_TRIGGERED_AT, -1L)
        if (executionIdValue < 0 || triggeredAtMs < 0) return Result.success()

        val active = executionRepository.getActiveExecution() ?: return Result.success()
        if (active.executionId.value != executionIdValue) return Result.success()

        val routine = routineRepository.getRoutine(active.routine.id) ?: return Result.success()
        val nowMs = active.stepStartedAt.toEpochMilli().let { stepStartMs ->
            // Usamos el tiempo del clock del executionRepository indirectamente —
            // mejor leer System.currentTimeMillis() para coherencia con triggeredAt
            // (que viene del clock al iniciar). Aceptable: ambos UTC ms.
            System.currentTimeMillis()
        }
        val elapsedMs = nowMs - triggeredAtMs

        if (elapsedMs >= ABANDON_THRESHOLD_MS) {
            // Auto-abandono.
            abandonRoutine.execute(ExecutionId(executionIdValue))
            showIncompleteNotif(routine.name)
            // Reprograma alarmas del día (handover libera la WaitingTurn si la hay).
            reprogramAllAlarms.execute()
            return Result.success()
        }

        // Re-cue: relanza ACTION_RING al AlarmRingService.
        runCatching {
            val ringIntent = Intent(appContext, AlarmRingService::class.java).apply {
                action = AlarmActions.ACTION_RING
                putExtra(AlarmActions.EXTRA_ROUTINE_ID, routine.id.value)
                putExtra(AlarmActions.EXTRA_ALARM_LABEL, routine.name)
                putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, AlarmActions.DEFAULT_DISMISS_METHOD_KIND)
            }
            appContext.startForegroundService(ringIntent)
        }

        // Reprograma el siguiente tick (auto-encadenamiento).
        scheduleNext(executionIdValue, triggeredAtMs)
        return Result.success()
    }

    private fun scheduleNext(executionIdValue: Long, triggeredAtMs: Long) {
        val work = OneTimeWorkRequestBuilder<StaleRoutineWorker>()
            .setInputData(
                workDataOf(
                    KEY_EXECUTION_ID to executionIdValue,
                    KEY_TRIGGERED_AT to triggeredAtMs,
                )
            )
            .setInitialDelay(TICK_INTERVAL_MS, TimeUnit.MILLISECONDS)
            .addTag("$TAG_PREFIX$executionIdValue")
            .build()
        workManager.enqueue(work)
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun showIncompleteNotif(routineName: String) {
        val notif = NotificationCompat.Builder(appContext, CueApplication.CHANNEL_ROUTINES_LOST)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Rutina marcada como incompleta")
            .setContentText("La rutina \"$routineName\" no se completó a tiempo.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Pasaron 60 minutos sin completar la rutina \"$routineName\". " +
                "La marcamos como incompleta para no bloquear las siguientes."
            ))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIF_INCOMPLETE_BASE, notif)
        }
    }

    companion object {
        const val KEY_EXECUTION_ID = "execution_id"
        const val KEY_TRIGGERED_AT = "triggered_at"
        const val TAG_PREFIX = "stale_routine_"
        private const val TICK_INTERVAL_MS: Long = 15 * 60 * 1000L  // 15 min
        private const val ABANDON_THRESHOLD_MS: Long = 60 * 60 * 1000L  // 60 min
        private const val NOTIF_INCOMPLETE_BASE = 5000
    }
}
