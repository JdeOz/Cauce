package com.tioben08.cue.domain.execution

/**
 * Estado de una ejecución de rutina dentro de un día.
 *
 * **Transiciones válidas** (enforced en `ExecutionRepository`):
 *
 * ```
 *   Pending ──► Running ──► Completed
 *           │           └► Abandoned (timeout 2h)
 *           │
 *           └► WaitingTurn ──► Running (handover al cerrar la previa)
 *                          └► Lost (timeout 30min sin que la previa cierre)
 * ```
 *
 * Los estados terminales son `Completed`, `Abandoned`, `Lost`. Cualquier
 * intento de transicionar desde un terminal lanza `IllegalStateException`.
 *
 * Ver ADR-016 y `data-model.md` para el detalle completo.
 */
enum class ExecutionState {
    Pending,
    Running,
    WaitingTurn,
    Completed,
    Abandoned,
    Lost;

    val isTerminal: Boolean get() = this == Completed || this == Abandoned || this == Lost
    val isActive: Boolean get() = this == Running
}
