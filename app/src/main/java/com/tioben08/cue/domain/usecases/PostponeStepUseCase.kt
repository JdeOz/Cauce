package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.PostponeOption
import javax.inject.Inject

/**
 * Pospone el paso actual (+5 / +10 min).
 *
 * Desplaza `startedAt` del step hacia adelante por `option.delta` (afectando
 * el timer wall-time) y acumula el offset para diagnóstico. La rutina sigue
 * `Running` pero el botón "Ya lo hice" debería esperar a que el nuevo timer
 * arranque (la pantalla puede mostrar un estado "esperando para retomar"
 * para feedback claro).
 *
 * Programación de la notif de "Retomar [Rutina]" se delega a una capa
 * superior (notification scheduler) — no es responsabilidad del UseCase
 * de dominio.
 */
class PostponeStepUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    suspend fun execute(executionId: ExecutionId, option: PostponeOption) {
        executionRepository.postponeStep(executionId, option)
    }
}
