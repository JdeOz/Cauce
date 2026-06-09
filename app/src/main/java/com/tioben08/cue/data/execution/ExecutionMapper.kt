package com.tioben08.cue.data.execution

import com.tioben08.cue.data.execution.db.RoutineExecutionEntity
import com.tioben08.cue.data.execution.db.StepExecutionEntity
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionState
import com.tioben08.cue.domain.execution.RoutineExecution
import com.tioben08.cue.domain.execution.StepExecution
import com.tioben08.cue.domain.execution.StepState
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.StepId
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

fun RoutineExecutionEntity.toDomain(): RoutineExecution = RoutineExecution(
    id = ExecutionId(id),
    routineId = RoutineId(routineId),
    scheduledForDay = LocalDate.parse(scheduledForDay),
    triggeredAt = triggeredAt?.let(Instant::ofEpochMilli),
    state = ExecutionState.valueOf(state),
    currentStepOrder = currentStepOrder,
    waitingSince = waitingSince?.let(Instant::ofEpochMilli),
    completedAt = completedAt?.let(Instant::ofEpochMilli),
    abandonedAt = abandonedAt?.let(Instant::ofEpochMilli),
    lostAt = lostAt?.let(Instant::ofEpochMilli),
)

fun RoutineExecution.toEntity(): RoutineExecutionEntity = RoutineExecutionEntity(
    id = id.value,
    routineId = routineId.value,
    scheduledForDay = scheduledForDay.toString(),
    triggeredAt = triggeredAt?.toEpochMilli(),
    state = state.name,
    currentStepOrder = currentStepOrder,
    waitingSince = waitingSince?.toEpochMilli(),
    completedAt = completedAt?.toEpochMilli(),
    abandonedAt = abandonedAt?.toEpochMilli(),
    lostAt = lostAt?.toEpochMilli(),
)

fun StepExecutionEntity.toDomain(): StepExecution = StepExecution(
    executionId = ExecutionId(executionId),
    stepId = StepId(stepId),
    state = StepState.valueOf(state),
    startedAt = startedAt?.let(Instant::ofEpochMilli),
    finishedAt = finishedAt?.let(Instant::ofEpochMilli),
    postponeOffset = postponeOffsetMinutes?.let(Duration::ofMinutes) ?: Duration.ZERO,
)

fun StepExecution.toEntity(rowId: Long = 0): StepExecutionEntity = StepExecutionEntity(
    id = rowId,
    executionId = executionId.value,
    stepId = stepId.value,
    state = state.name,
    startedAt = startedAt?.toEpochMilli(),
    finishedAt = finishedAt?.toEpochMilli(),
    postponeOffsetMinutes = postponeOffset.takeIf { !it.isZero }?.toMinutes(),
)
