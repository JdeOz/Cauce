package com.tioben08.cue.domain.execution

import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.Step
import java.time.Duration
import java.time.Instant

/**
 * Snapshot consolidado de la ejecución activa para la UI.
 *
 * `ExecutionRepository.observeActiveExecution()` retorna `Flow<ActiveExecutionSnapshot?>`
 * — null cuando no hay ninguna `Running`.
 *
 * Combina la rutina completa, el paso actual, su orden, y `stepStartedAt`
 * (para que la UI calcule el timer wall-time).
 *
 * @param currentStepPostponeOffset acumulado de posponer del paso actual.
 *        Si > 0, el botón "Posponer" debe estar deshabilitado (feature 003:
 *        solo se permite posponer una vez por paso).
 */
data class ActiveExecutionSnapshot(
    val executionId: ExecutionId,
    val routine: Routine,
    val currentStep: Step,
    val currentStepOrder: Int,
    val totalSteps: Int,
    val stepStartedAt: Instant,
    val isLastStep: Boolean,
    val pastSteps: List<StepExecution>,
    val currentStepPostponeOffset: Duration = Duration.ZERO,
)
