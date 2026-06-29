package com.tioben08.cue.data.scheduler

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Worker disparado N minutos después de que el usuario pospone el cue.
 *
 * Al ejecutar:
 * - Si la ejecución sigue `Running` con el mismo executionId, re-lanza el cue
 *   (ACTION_RING al AlarmRingService).
 * - Si el usuario completó/saltó/abandonó la rutina, no hace nada.
 */
@HiltWorker
class PostponedRingWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val executionRepository: ExecutionRepository,
    private val routineRepository: RoutineRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val routineIdValue = inputData.getLong(KEY_ROUTINE_ID, -1L)
        val executionIdValue = inputData.getLong(KEY_EXECUTION_ID, -1L)
        if (routineIdValue < 0 || executionIdValue < 0) return Result.success()

        val active = executionRepository.getActiveExecution() ?: return Result.success()
        if (active.executionId.value != executionIdValue) return Result.success()

        val routine = routineRepository.getRoutine(RoutineId(routineIdValue)) ?: return Result.success()

        // Re-lanza ACTION_RING al AlarmRingService — vuelve a sonar audio +
        // vibración + relanza activity full-screen.
        val intent = Intent(applicationContext, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_RING
            putExtra(AlarmActions.EXTRA_ROUTINE_ID, routine.id.value)
            putExtra(AlarmActions.EXTRA_ALARM_LABEL, routine.name)
            putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, AlarmActions.DEFAULT_DISMISS_METHOD_KIND)
        }
        try {
            applicationContext.startForegroundService(intent)
        } catch (_: Exception) {
            // Si el sistema bloquea el FGS por estar en background sin
            // exemption, fallamos silenciosamente. La notif persistente del
            // FGS anterior debería seguir como ancla.
        }
        return Result.success()
    }

    companion object {
        const val KEY_ROUTINE_ID = "routine_id"
        const val KEY_EXECUTION_ID = "execution_id"
        const val TAG_PREFIX = "postponed_ring_"
    }
}
