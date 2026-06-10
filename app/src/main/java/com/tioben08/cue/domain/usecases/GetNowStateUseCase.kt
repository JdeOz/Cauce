package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.routine.RoutineWithEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Calcula el estado de la pantalla "Ahora" (FR-027/028/029/030 + edge "todas OFF").
 *
 * Cuatro outcomes posibles, derivados puramente de:
 *  - El catálogo de rutinas y su estado on/off.
 *  - La ejecución activa actual (si la hay).
 *  - El reloj (para calcular cuáles ya pasaron hoy).
 */
class GetNowStateUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val executionRepository: ExecutionRepository,
    private val clock: ClockProvider,
) {
    fun observe(): Flow<NowState> = combine(
        routineRepository.observeAllRoutines(),
        executionRepository.observeActiveExecution(),
    ) { allRoutines, active ->
        compute(allRoutines, active)
    }

    private fun compute(
        allRoutines: List<RoutineWithEnabled>,
        active: ActiveExecutionSnapshot?,
    ): NowState {
        if (active != null) return NowState.RoutineActive(active)

        val enabledRoutines = allRoutines.filter { it.isEnabled }.map { it.routine }
        if (enabledRoutines.isEmpty()) return NowState.NoEnabledRoutines

        val now = clock.now().atZone(clock.zoneId()).toLocalTime()
        val minutesNow = now.hour * 60 + now.minute

        val remainingToday = enabledRoutines
            .filter { it.triggerTime.minutesFromMidnight > minutesNow }
            .sortedBy { it.triggerTime.minutesFromMidnight }

        if (remainingToday.isNotEmpty()) {
            return NowState.FreeTime(upcomingToday = remainingToday.take(3))
        }

        // Todas pasaron hoy → próxima es la primera de mañana (ordered por order_in_day).
        val firstTomorrow = enabledRoutines.minByOrNull { it.orderInDay }!!
        return NowState.DayComplete(nextTomorrow = firstTomorrow)
    }
}

/** Estado computado de la pantalla "Ahora". */
sealed interface NowState {
    /** Hay una rutina activa (mostramos lo mismo que en la full-screen). */
    data class RoutineActive(val snapshot: ActiveExecutionSnapshot) : NowState

    /** Es tiempo libre: aún quedan rutinas activadas hoy. */
    data class FreeTime(val upcomingToday: List<Routine>) : NowState

    /** Todas las rutinas activadas del día pasaron; la próxima es mañana. */
    data class DayComplete(val nextTomorrow: Routine) : NowState

    /** Edge case: el usuario desactivó todas las rutinas. */
    data object NoEnabledRoutines : NowState
}
