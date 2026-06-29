package com.tioben08.cue.data.execution

import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.data.execution.db.ExecutionDao
import com.tioben08.cue.data.execution.db.StepExecutionEntity
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.ExecutionState
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.execution.RoutineExecution
import com.tioben08.cue.domain.execution.StepState
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExecutionRepositoryImpl @Inject constructor(
    private val executionDao: ExecutionDao,
    private val routineRepository: RoutineRepository,
    private val clock: ClockProvider,
) : ExecutionRepository {

    @Suppress("OPT_IN_USAGE")
    override fun observeActiveExecution(): Flow<ActiveExecutionSnapshot?> {
        return executionDao.observeActiveExecution().flatMapLatest { entity ->
            if (entity == null) flowOf(null)
            else executionDao.observeStepExecutions(entity.id).map { stepRows ->
                buildSnapshot(entity.toDomain(), stepRows)
            }
        }
    }

    override suspend fun getActiveExecution(): ActiveExecutionSnapshot? {
        val entity = executionDao.getActiveExecution() ?: return null
        val stepRows = executionDao.getStepExecutions(entity.id)
        return buildSnapshot(entity.toDomain(), stepRows)
    }

    private suspend fun buildSnapshot(
        execution: RoutineExecution,
        stepRows: List<StepExecutionEntity>,
    ): ActiveExecutionSnapshot? {
        val routine = routineRepository.getRoutine(execution.routineId) ?: return null
        val currentOrder = execution.currentStepOrder ?: return null
        val currentStep = routine.steps.firstOrNull { it.orderInRoutine == currentOrder } ?: return null
        val currentStepRow = stepRows.firstOrNull { it.stepId == currentStep.id.value }
        val stepStartedAt = currentStepRow?.startedAt?.let(Instant::ofEpochMilli) ?: return null
        return ActiveExecutionSnapshot(
            executionId = execution.id,
            routine = routine,
            currentStep = currentStep,
            currentStepOrder = currentOrder,
            totalSteps = routine.steps.size,
            stepStartedAt = stepStartedAt,
            isLastStep = currentOrder == routine.steps.size,
            pastSteps = stepRows.map { it.toDomain() },
            currentStepPostponeOffset = (currentStepRow.postponeOffsetMinutes ?: 0L)
                .let { java.time.Duration.ofMinutes(it) },
        )
    }

    override suspend fun getWaitingExecution(): RoutineExecution? =
        executionDao.getWaitingExecution()?.toDomain()

    override fun observeExecutionsForToday(): Flow<List<RoutineExecution>> =
        executionDao.observeExecutionsForDay(clock.today().toString())
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun startExecution(
        routineId: RoutineId,
        triggeredAt: Instant,
    ): ExecutionId {
        require(executionDao.getActiveExecution() == null) {
            "No se puede iniciar una rutina cuando otra está Running."
        }
        val day = clock.today().toString()
        val existing = executionDao.findByRoutineAndDay(routineId.value, day)
        check(existing == null || existing.state == ExecutionState.Pending.name) {
            "Ya existe una ejecución para ${routineId.value}/$day en estado ${existing?.state}."
        }
        val routine = routineRepository.getRoutine(routineId)
            ?: error("RoutineId ${routineId.value} no existe en el catálogo.")
        val firstStep = routine.steps.first()
        val executionId = executionDao.insertExecution(
            com.tioben08.cue.data.execution.db.RoutineExecutionEntity(
                id = existing?.id ?: 0,
                routineId = routineId.value,
                scheduledForDay = day,
                triggeredAt = triggeredAt.toEpochMilli(),
                state = ExecutionState.Running.name,
                currentStepOrder = firstStep.orderInRoutine,
                waitingSince = null,
                completedAt = null,
                abandonedAt = null,
                lostAt = null,
            )
        )
        executionDao.insertStepExecution(
            StepExecutionEntity(
                executionId = executionId,
                stepId = firstStep.id.value,
                state = StepState.Pending.name,
                startedAt = triggeredAt.toEpochMilli(),
                finishedAt = null,
                postponeOffsetMinutes = null,
            )
        )
        return ExecutionId(executionId)
    }

    override suspend fun startWaitingExecution(
        routineId: RoutineId,
        requestedAt: Instant,
    ): ExecutionId {
        require(executionDao.getWaitingExecution() == null) {
            "Ya hay una ejecución en WaitingTurn."
        }
        val day = clock.today().toString()
        val newId = executionDao.insertExecution(
            com.tioben08.cue.data.execution.db.RoutineExecutionEntity(
                routineId = routineId.value,
                scheduledForDay = day,
                triggeredAt = null,
                state = ExecutionState.WaitingTurn.name,
                currentStepOrder = null,
                waitingSince = requestedAt.toEpochMilli(),
                completedAt = null,
                abandonedAt = null,
                lostAt = null,
            )
        )
        return ExecutionId(newId)
    }

    override suspend fun promoteWaitingToRunning(
        executionId: ExecutionId,
        triggeredAt: Instant,
    ) {
        val entity = executionDao.getById(executionId.value)
            ?: error("ExecutionId ${executionId.value} no existe.")
        requireValidTransition(ExecutionState.valueOf(entity.state), ExecutionState.Running)
        val routine = routineRepository.getRoutine(RoutineId(entity.routineId))
            ?: error("Routine ${entity.routineId} no existe.")
        val firstStep = routine.steps.first()
        executionDao.updateExecution(
            entity.copy(
                state = ExecutionState.Running.name,
                triggeredAt = triggeredAt.toEpochMilli(),
                currentStepOrder = firstStep.orderInRoutine,
                waitingSince = null,
            )
        )
        executionDao.insertStepExecution(
            StepExecutionEntity(
                executionId = executionId.value,
                stepId = firstStep.id.value,
                state = StepState.Pending.name,
                startedAt = triggeredAt.toEpochMilli(),
                finishedAt = null,
                postponeOffsetMinutes = null,
            )
        )
    }

    override suspend fun advanceStep(executionId: ExecutionId) {
        val (entity, routine, currentOrder) = loadRunning(executionId)
        finishCurrentStep(executionId.value, routine, currentOrder, StepState.Done)
        val nextOrder = currentOrder + 1
        if (nextOrder > routine.steps.size) {
            // Era el último: transicionar a Completed.
            executionDao.updateExecution(
                entity.copy(
                    state = ExecutionState.Completed.name,
                    currentStepOrder = null,
                    completedAt = clock.now().toEpochMilli(),
                )
            )
        } else {
            val nextStep = routine.steps.first { it.orderInRoutine == nextOrder }
            executionDao.insertStepExecution(
                StepExecutionEntity(
                    executionId = executionId.value,
                    stepId = nextStep.id.value,
                    state = StepState.Pending.name,
                    startedAt = clock.now().toEpochMilli(),
                    finishedAt = null,
                    postponeOffsetMinutes = null,
                )
            )
            executionDao.updateExecution(entity.copy(currentStepOrder = nextOrder))
        }
    }

    override suspend fun skipStep(executionId: ExecutionId) {
        val (entity, routine, currentOrder) = loadRunning(executionId)
        val currentStep = routine.steps.first { it.orderInRoutine == currentOrder }
        val skipState = if (currentStep.isOptional) StepState.NotApplicable else StepState.Skipped
        finishCurrentStep(executionId.value, routine, currentOrder, skipState)
        val nextOrder = currentOrder + 1
        if (nextOrder > routine.steps.size) {
            executionDao.updateExecution(
                entity.copy(
                    state = ExecutionState.Completed.name,
                    currentStepOrder = null,
                    completedAt = clock.now().toEpochMilli(),
                )
            )
        } else {
            val nextStep = routine.steps.first { it.orderInRoutine == nextOrder }
            executionDao.insertStepExecution(
                StepExecutionEntity(
                    executionId = executionId.value,
                    stepId = nextStep.id.value,
                    state = StepState.Pending.name,
                    startedAt = clock.now().toEpochMilli(),
                    finishedAt = null,
                    postponeOffsetMinutes = null,
                )
            )
            executionDao.updateExecution(entity.copy(currentStepOrder = nextOrder))
        }
    }

    override suspend fun postponeStep(executionId: ExecutionId, option: PostponeOption) {
        val (_, routine, currentOrder) = loadRunning(executionId)
        val currentStep = routine.steps.first { it.orderInRoutine == currentOrder }
        val stepRow = executionDao.getStepExecution(executionId.value, currentStep.id.value)
            ?: error("StepExecution para paso $currentOrder no existe.")
        val newOffset = (stepRow.postponeOffsetMinutes ?: 0L) + option.delta.toMinutes()
        val newStartedAt = clock.now().plus(option.delta)
        executionDao.updateStepExecution(
            stepRow.copy(
                postponeOffsetMinutes = newOffset,
                startedAt = newStartedAt.toEpochMilli(),
            )
        )
    }

    override suspend fun abandonExecution(executionId: ExecutionId) {
        val entity = executionDao.getById(executionId.value)
            ?: error("ExecutionId ${executionId.value} no existe.")
        requireValidTransition(ExecutionState.valueOf(entity.state), ExecutionState.Abandoned)
        executionDao.updateExecution(
            entity.copy(
                state = ExecutionState.Abandoned.name,
                currentStepOrder = null,
                abandonedAt = clock.now().toEpochMilli(),
            )
        )
    }

    override suspend fun loseExecutionByOverlap(executionId: ExecutionId) {
        val entity = executionDao.getById(executionId.value)
            ?: error("ExecutionId ${executionId.value} no existe.")
        requireValidTransition(ExecutionState.valueOf(entity.state), ExecutionState.Lost)
        executionDao.updateExecution(
            entity.copy(
                state = ExecutionState.Lost.name,
                lostAt = clock.now().toEpochMilli(),
            )
        )
    }

    override suspend fun purgeOldExecutions() {
        executionDao.deleteExecutionsOlderThan(clock.today().toString())
    }

    override suspend fun markEmergencyDismiss(executionId: ExecutionId) {
        executionDao.markEmergencyDismiss(executionId.value)
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private suspend fun loadRunning(
        executionId: ExecutionId,
    ): Triple<com.tioben08.cue.data.execution.db.RoutineExecutionEntity,
              com.tioben08.cue.domain.routine.Routine, Int> {
        val entity = executionDao.getById(executionId.value)
            ?: error("ExecutionId ${executionId.value} no existe.")
        check(entity.state == ExecutionState.Running.name) {
            "Operación inválida sobre ejecución en estado ${entity.state}."
        }
        val routine = routineRepository.getRoutine(RoutineId(entity.routineId))
            ?: error("Routine ${entity.routineId} no existe.")
        val currentOrder = entity.currentStepOrder
            ?: error("Running execution sin currentStepOrder — invariante rota.")
        return Triple(entity, routine, currentOrder)
    }

    private suspend fun finishCurrentStep(
        executionRowId: Long,
        routine: com.tioben08.cue.domain.routine.Routine,
        currentOrder: Int,
        finalState: StepState,
    ) {
        val currentStep = routine.steps.first { it.orderInRoutine == currentOrder }
        val stepRow = executionDao.getStepExecution(executionRowId, currentStep.id.value)
            ?: error("StepExecution paso $currentOrder no existe.")
        executionDao.updateStepExecution(
            stepRow.copy(
                state = finalState.name,
                finishedAt = clock.now().toEpochMilli(),
            )
        )
    }

    /**
     * State machine enforcement. Las transiciones válidas (ADR-016):
     *   Pending → Running | WaitingTurn
     *   Running → Completed | Abandoned
     *   WaitingTurn → Running | Lost
     *   Completed/Abandoned/Lost → (terminal, sin transición)
     */
    private fun requireValidTransition(from: ExecutionState, to: ExecutionState) {
        val valid = when (from) {
            ExecutionState.Pending -> to == ExecutionState.Running || to == ExecutionState.WaitingTurn
            ExecutionState.Running -> to == ExecutionState.Completed || to == ExecutionState.Abandoned
            ExecutionState.WaitingTurn -> to == ExecutionState.Running || to == ExecutionState.Lost
            ExecutionState.Completed, ExecutionState.Abandoned, ExecutionState.Lost -> false
        }
        check(valid) { "Transición inválida de ExecutionState: $from → $to" }
    }
}
