package com.tioben08.cue.presentation.routine.run

import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import java.time.Duration

/**
 * Estado UI de la pantalla "Rutina en ejecución".
 *
 * Tres variantes:
 *  - [Loading]: la activity acaba de arrancar y aún no recibió snapshot.
 *  - [Running]: hay rutina activa, mostramos el paso actual con timer.
 *  - [Completed]: el último paso se completó; mostramos pantalla de cierre.
 *  - [Idle]: no hay ejecución activa — la activity debería cerrarse.
 */
sealed interface RoutineRunUiState {
    data object Loading : RoutineRunUiState
    data object Idle : RoutineRunUiState

    data class Running(
        val snapshot: ActiveExecutionSnapshot,
        val remaining: Duration,
        val isExpired: Boolean,
    ) : RoutineRunUiState

    data class Completed(
        val routineName: String,
        val doneCount: Int,
        val skippedCount: Int,
        val realDuration: Duration,
        val estimatedDuration: Duration,
    ) : RoutineRunUiState
}
