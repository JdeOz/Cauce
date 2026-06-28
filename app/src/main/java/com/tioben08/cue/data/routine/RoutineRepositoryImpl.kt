package com.tioben08.cue.data.routine

import com.tioben08.cue.data.routine.db.RoutineDao
import com.tioben08.cue.data.routine.db.RoutineEnabledStateEntity
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.RoutineRepository
import com.tioben08.cue.domain.routine.RoutineWithEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao,
) : RoutineRepository {

    override fun observeAllRoutines(): Flow<List<RoutineWithEnabled>> {
        // `combine` lambda NO es suspending, así que apenas zipea ambos flujos.
        // El trabajo de cargar pasos (suspend) se hace en `map` posterior.
        return combine(
            routineDao.observeAllRoutines(),
            routineDao.observeEnabledState(),
        ) { routines, enabled -> routines to enabled }
            .map { (routineEntities, enabledEntities) ->
                val enabledById = enabledEntities.associate { it.routineId to it.isEnabled }
                // El conjunto es fijo (39 pasos): una sola query es suficiente.
                val allSteps = routineDao.getAllSteps().groupBy { it.routineId }
                routineEntities.map { entity ->
                    val steps = allSteps[entity.id].orEmpty()
                    RoutineWithEnabled(
                        routine = entity.toDomain(steps),
                        isEnabled = enabledById[entity.id] == true,
                    )
                }
            }
    }

    override suspend fun getRoutine(id: RoutineId): Routine? {
        val entity = routineDao.getRoutine(id.value) ?: return null
        val steps = routineDao.getStepsForRoutine(id.value)
        return entity.toDomain(steps)
    }

    override fun observeIsEnabled(id: RoutineId): Flow<Boolean> =
        routineDao.observeIsEnabled(id.value).map { it == true }

    override suspend fun isEnabled(id: RoutineId): Boolean =
        routineDao.isEnabled(id.value) == true

    override suspend fun setEnabled(id: RoutineId, enabled: Boolean) {
        routineDao.updateEnabledState(
            RoutineEnabledStateEntity(
                routineId = id.value,
                isEnabled = enabled,
                lastChangedAt = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun setQrRequirement(id: RoutineId, requiresQr: Boolean, qrPayload: String?) {
        require(requiresQr == (qrPayload != null && qrPayload.isNotEmpty())) {
            "Invariante violada: requiresQr=$requiresQr y qrPayload=${qrPayload?.let { "<${it.length} chars>" } ?: "null"} deben coincidir"
        }
        routineDao.updateQrConfig(
            routineId = id.value,
            requiresQr = if (requiresQr) 1 else 0,
            qrPayload = qrPayload,
        )
    }
}
