package com.tioben08.cue.domain.routine

/**
 * Identificadores tipados para evitar mezclar IDs entre entidades distintas
 * (`RoutineId` vs `StepId` vs `ExecutionId`). El compilador rechaza pasar
 * un `StepId` donde se espera un `RoutineId`.
 *
 * Internamente son `Long` (PK de Room).
 */
@JvmInline value class RoutineId(val value: Long)

@JvmInline value class StepId(val value: Long)
