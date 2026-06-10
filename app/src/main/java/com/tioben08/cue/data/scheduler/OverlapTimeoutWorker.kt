package com.tioben08.cue.data.scheduler

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tioben08.cue.data.notifications.OverlapNotifications
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.ExecutionState
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.usecases.LoseRoutineByOverlapUseCase
import com.tioben08.cue.domain.usecases.ReprogramAllAlarmsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Worker que cierra una rutina en `WaitingTurn` si pasaron 30 min sin que la
 * rutina bloqueante terminara (ADR-017, FR-024).
 *
 * Si para el momento de ejecución la WaitingTurn ya pasó a Running (handover
 * ocurrió antes de los 30 min), el worker es no-op.
 */
@HiltWorker
class OverlapTimeoutWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val executionRepository: ExecutionRepository,
    private val routineRepository: RoutineRepository,
    private val loseRoutineByOverlap: LoseRoutineByOverlapUseCase,
    private val reprogramAllAlarms: ReprogramAllAlarmsUseCase,
    private val notifications: OverlapNotifications,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val executionIdValue = inputData.getLong(KEY_EXECUTION_ID, -1L)
        if (executionIdValue < 0) return Result.success()

        // El repo no expone getById como interfaz pública (solo internamente).
        // Como alternativa: leemos la WaitingTurn actual. Si su id coincide, actuamos.
        val waiting = executionRepository.getWaitingExecution() ?: return Result.success()
        if (waiting.id.value != executionIdValue) return Result.success()
        if (waiting.state != ExecutionState.WaitingTurn) return Result.success()

        loseRoutineByOverlap.execute(ExecutionId(executionIdValue))

        val routine = routineRepository.getRoutine(waiting.routineId)
        if (routine != null) {
            notifications.clearWaiting(routine.id.value)
            notifications.showLost(routine)
        }
        // Reprograma para que la rutina vuelva a su hora habitual mañana.
        reprogramAllAlarms.execute()

        return Result.success()
    }

    companion object {
        const val KEY_EXECUTION_ID = "execution_id"
        const val TAG_PREFIX = "overlap_timeout_"
    }
}

// Helper para mantener consistencia entre llamadores; los Worker no se
// importan por reflexión sino por nombre, así que el alias no es necesario
// fuera del code-style.
@Suppress("unused") private val _routineIdRef = RoutineId(0L)
