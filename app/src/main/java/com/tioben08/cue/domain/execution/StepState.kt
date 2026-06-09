package com.tioben08.cue.domain.execution

/**
 * Estado de un paso dentro de una ejecución.
 *
 * - `Pending`: aún no se llegó a este paso (o es el paso actual sin acción aún).
 * - `Done`: el usuario marcó "Ya lo hice".
 * - `Skipped`: el usuario lo saltó (paso obligatorio).
 * - `NotApplicable`: el usuario saltó un paso opcional (no es un fallo — el
 *   audiolibro de la nocturna, por ejemplo).
 *
 * Done / Skipped / NotApplicable son terminales para el step. Solo se puede
 * marcar `NotApplicable` si `step.isOptional == true`.
 */
enum class StepState {
    Pending,
    Done,
    Skipped,
    NotApplicable;

    val isTerminal: Boolean get() = this != Pending
}
