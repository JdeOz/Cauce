package com.tioben08.cue.domain.execution

import com.tioben08.cue.domain.routine.StepId
import java.time.Duration
import java.time.Instant

/**
 * Estado de un paso dentro de una ejecución concreta.
 *
 * `startedAt` es no-null cuando el paso pasó a ser "el paso actual" (su estado
 * fue `Pending` con la pantalla mostrándolo). Es la base del timer wall-time
 * (ver `StepTimer.kt` + ADR-015): la UI calcula `remaining = step.duration -
 * (now - startedAt)`.
 *
 * `postponeOffset` acumula tiempo añadido cada vez que el usuario tocó
 * "Posponer paso". Se aplica desplazando `startedAt` hacia adelante.
 */
data class StepExecution(
    val executionId: ExecutionId,
    val stepId: StepId,
    val state: StepState,
    val startedAt: Instant?,
    val finishedAt: Instant?,
    val postponeOffset: Duration = Duration.ZERO,
)
