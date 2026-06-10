package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Lista las rutinas **activadas** ordenadas por su hora de disparo. Para la
 * vista del día (FR-035) — las desactivadas no aparecen.
 *
 * Incluye `nowMinutesFromMidnight` calculado contra el clock injectable para
 * que la UI dibuje el marker "ahora mismo" sin acceder al reloj directamente.
 */
class GetEnabledRoutinesForTodayUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val clock: ClockProvider,
) {
    fun observe(): Flow<DaySnapshot> = routineRepository.observeAllRoutines().map { all ->
        val enabled = all.filter { it.isEnabled }
            .map { it.routine }
            .sortedBy { it.triggerTime.minutesFromMidnight }
        val nowZdt = clock.now().atZone(clock.zoneId())
        DaySnapshot(
            routines = enabled,
            nowMinutesFromMidnight = nowZdt.hour * 60 + nowZdt.minute,
        )
    }

    data class DaySnapshot(
        val routines: List<Routine>,
        val nowMinutesFromMidnight: Int,
    )
}
