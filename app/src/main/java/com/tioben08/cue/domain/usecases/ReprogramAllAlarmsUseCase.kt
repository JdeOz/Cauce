package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.scheduling.RoutineScheduler
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Cancela todas las alarmas en vuelo y reprograma solo las de las rutinas
 * actualmente activas.
 *
 * Llamado:
 *  - Al boot del dispositivo (junto a `ResumeRoutineAfterBootUseCase`).
 *  - Tras cada toggle on/off (US3).
 *  - Cuando una rutina se marca `Lost` y necesita reprogramarse para mañana
 *    (Polish T097-T100).
 *
 * La operación es declarativa: dada la lista actual del catálogo + estado on/off,
 * llama a `RoutineScheduler.scheduleAll` que internamente cancela y reprograma
 * idempotentemente.
 */
class ReprogramAllAlarmsUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val scheduler: RoutineScheduler,
) {
    suspend fun execute() {
        val all = routineRepository.observeAllRoutines().first()
        val enabled = all.filter { it.isEnabled }.map { it.routine }
        scheduler.scheduleAll(enabled)
    }
}
