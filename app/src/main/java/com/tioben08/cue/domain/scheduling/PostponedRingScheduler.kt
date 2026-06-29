package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.routine.RoutineId
import java.time.Duration

/**
 * Programa el "re-cue" después de un posponer (FR-014, feature 003 update).
 *
 * Al disparar el worker resultante, si la ejecución sigue `Running` con el
 * mismo paso, se vuelve a invocar `ACTION_RING` para hacer sonar el cue otra
 * vez. Si el usuario avanzó/skipeó/abandonó la rutina antes, el worker
 * detecta el estado nuevo y no hace nada.
 *
 * Pura interface — sin imports Android (Constitución II).
 */
interface PostponedRingScheduler {
    fun schedule(routineId: RoutineId, executionId: ExecutionId, after: Duration)
}
