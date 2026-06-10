package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import javax.inject.Inject

/**
 * Cambia el estado on/off de una rutina y dispara el reprograma de todas las
 * alarmas como side effect (FR-005).
 *
 * Los dos pasos son atómicos desde la perspectiva del usuario: si toggleas
 * Mediodía ON, las alarmas quedan programadas inmediatamente; si toggleas
 * OFF, se cancelan inmediatamente.
 *
 * Razón para tener este orquestador en lugar de meter la lógica en
 * `RoutineRepository.setEnabled`: separation of concerns. El repo solo
 * persiste; este UseCase coordina el efecto secundario sobre el scheduler.
 */
class ToggleRoutineEnabledUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val reprogramAllAlarms: ReprogramAllAlarmsUseCase,
) {
    suspend fun execute(routineId: RoutineId, enabled: Boolean) {
        routineRepository.setEnabled(routineId, enabled)
        reprogramAllAlarms.execute()
    }
}
