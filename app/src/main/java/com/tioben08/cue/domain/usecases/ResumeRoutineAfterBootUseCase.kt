package com.tioben08.cue.domain.usecases

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.ExecutionState
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Recovery post-reboot (ADR-016, FR-021).
 *
 * Si quedó una ejecución `Running` cuando se reinició el dispositivo:
 *  - Si `now - triggeredAt <= 2h`: el caller debe relanzar `AlarmRingService`
 *    para reanudar la pantalla full-screen (el use case retorna `Resume`).
 *  - Si `> 2h`: marcamos como `Abandoned` y retornamos `Abandoned`.
 *
 * Las rutinas que debían disparar durante el reboot las maneja el flujo
 * normal: tras el boot llamamos también a `ReprogramAllAlarmsUseCase`, que
 * recalcula las próximas ocurrencias. Si una rutina cayó <15min antes,
 * `setAlarmClock` la dispara inmediatamente; si pasaron más, el receiver
 * la descarta con `ShouldFireRoutineNowUseCase`.
 */
class ResumeRoutineAfterBootUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val abandon: AbandonRoutineUseCase,
    private val clock: ClockProvider,
) {
    suspend fun execute(now: Instant = clock.now()): Outcome {
        val running = executionRepository.getActiveExecution() ?: return Outcome.Nothing
        val triggeredAt = running.routine.steps.firstOrNull()?.let { running.stepStartedAt } ?: now
        // Best-effort: usamos stepStartedAt como referencia temporal de cuándo arrancó
        // la rutina; para el paso 1 es ~ triggeredAt. Si la ejecución guardó triggeredAt
        // en la entidad, sería más preciso obtenerlo desde ahí — refactor en Polish.
        val age = Duration.between(triggeredAt, now)
        return if (age > Duration.ofHours(2)) {
            abandon.execute(running.executionId)
            Outcome.Abandoned
        } else {
            Outcome.Resume(running.routine.id.value)
        }
    }

    sealed interface Outcome {
        data object Nothing : Outcome
        data object Abandoned : Outcome
        data class Resume(val routineIdValue: Long) : Outcome
    }

    companion object {
        @Suppress("unused")
        private val _stateRef = ExecutionState.Running
    }
}
