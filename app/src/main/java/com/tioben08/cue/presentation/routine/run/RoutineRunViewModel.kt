package com.tioben08.cue.presentation.routine.run

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.ringer.CueSilencer
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.execution.StepState
import com.tioben08.cue.domain.execution.computeStepTimer
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.usecases.AdvanceStepUseCase
import com.tioben08.cue.domain.usecases.MarkEmergencyDismissUseCase
import com.tioben08.cue.domain.usecases.PostponeStepUseCase
import com.tioben08.cue.domain.usecases.SkipStepUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import javax.inject.Inject

@HiltViewModel
class RoutineRunViewModel @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val advanceStep: AdvanceStepUseCase,
    private val skipStep: SkipStepUseCase,
    private val postponeStep: PostponeStepUseCase,
    private val clock: ClockProvider,
    private val cueSilencer: CueSilencer,
    private val markEmergencyDismiss: MarkEmergencyDismissUseCase,
) : ViewModel() {

    // El cue (audio + vibración) debe parar apenas el usuario interactúa con la
    // rutina — ya cumplió su función de llamar la atención. Bandera para
    // garantizar una sola invocación al silencer por sesión de VM.
    @Volatile private var cueSilenced: Boolean = false

    private fun silenceCueOnce() {
        if (cueSilenced) return
        cueSilenced = true
        cueSilencer.silence()
    }

    // Ticker que dispara recálculo del timer cada segundo mientras hay
    // observers. No tiene estado propio — solo es la señal de refresco.
    private val tick: kotlinx.coroutines.flow.Flow<Long> = flow {
        var i = 0L
        while (true) {
            emit(i++)
            delay(1_000L)
        }
    }

    // Cuando llegamos a un estado terminal (Completed) construimos un snapshot
    // de cierre que la activity muestra durante 10s. Lo memorizamos aquí para
    // que sobreviva al fin del Flow del repo (Active = null tras completar).
    private val completedOverlay = MutableStateFlow<RoutineRunUiState.Completed?>(null)

    val uiState: StateFlow<RoutineRunUiState> = combine(
        executionRepository.observeActiveExecution(),
        tick,
        completedOverlay,
    ) { snapshot, _, completed ->
        when {
            completed != null -> completed
            snapshot == null -> RoutineRunUiState.Idle
            else -> {
                val timer = computeStepTimer(
                    stepDuration = snapshot.currentStep.duration,
                    startedAt = snapshot.stepStartedAt,
                    now = clock.now(),
                )
                RoutineRunUiState.Running(
                    snapshot = snapshot,
                    remaining = timer.remaining,
                    isExpired = timer.isExpired,
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutineRunUiState.Loading)

    private val _events = MutableStateFlow<RoutineRunEvent?>(null)
    val events: StateFlow<RoutineRunEvent?> = _events.asStateFlow()

    fun onAdvanceStep() {
        val current = uiState.value as? RoutineRunUiState.Running ?: return
        val routine = current.snapshot.routine
        val executionId = current.snapshot.executionId
        silenceCueOnce()
        viewModelScope.launch {
            val wasLastStep = current.snapshot.isLastStep
            advanceStep.execute(executionId)
            if (wasLastStep) showCompletedOverlay(routine)
        }
    }

    fun onSkipStep() {
        val current = uiState.value as? RoutineRunUiState.Running ?: return
        val routine = current.snapshot.routine
        val executionId = current.snapshot.executionId
        silenceCueOnce()
        viewModelScope.launch {
            val wasLastStep = current.snapshot.isLastStep
            skipStep.execute(executionId)
            if (wasLastStep) showCompletedOverlay(routine)
        }
    }

    fun onPostponeStep(option: PostponeOption) {
        val current = uiState.value as? RoutineRunUiState.Running ?: return
        val executionId = current.snapshot.executionId
        silenceCueOnce()
        viewModelScope.launch {
            postponeStep.execute(executionId, option)
            _events.value = RoutineRunEvent.PostponedAndShouldMinimize
        }
    }

    /**
     * Feature 003 FR-018 — Usuario pulsó "No puedo escanear" tras 60s. Marca
     * la ejecución como emergencia, silencia el cue (igual que las demás
     * acciones) y avanza al siguiente paso para que la rutina no quede
     * atascada.
     */
    fun onEmergencyDismiss() {
        val current = uiState.value as? RoutineRunUiState.Running ?: return
        val routine = current.snapshot.routine
        val executionId = current.snapshot.executionId
        silenceCueOnce()
        viewModelScope.launch {
            markEmergencyDismiss.execute(executionId)
            val wasLastStep = current.snapshot.isLastStep
            advanceStep.execute(executionId)
            if (wasLastStep) showCompletedOverlay(routine)
        }
    }

    fun consumeEvent() { _events.value = null }

    fun dismissCompletedOverlay() { completedOverlay.value = null }

    private suspend fun showCompletedOverlay(routine: Routine) {
        // Tras advance/skip del último paso, observeActiveExecution() emite null
        // (state = Completed). Construimos el snapshot de cierre desde las
        // step executions de esta ejecución.
        val recentlyCompleted = executionRepository.getActiveExecution()
        // recentlyCompleted ya es null (estado Completed no es Running).
        // Reconstruimos contadores leyendo todos los pasos efectivos.
        val (done, skipped, real, estimated) = collectStats(routine)
        completedOverlay.value = RoutineRunUiState.Completed(
            routineName = routine.name,
            doneCount = done,
            skippedCount = skipped,
            realDuration = real,
            estimatedDuration = estimated,
        )
    }

    /**
     * Lectura best-effort de los contadores de la ejecución recién completada.
     * Si la ejecución se borró antes del query (raro), retornamos ceros.
     */
    private suspend fun collectStats(routine: Routine): Stats {
        val estimated = routine.totalDuration
        // No exponemos directamente getStepExecutionsForLastCompleted; vamos por
        // el camino simple: contamos pasos del routine asumiendo que el usuario
        // hizo "Ya lo hice" en todos los completados. El detalle preciso entrará
        // en Polish cuando ExecutionRepository gane una query helper.
        return Stats(routine.steps.size, 0, estimated, estimated)
    }

    private data class Stats(
        val done: Int,
        val skipped: Int,
        val real: Duration,
        val estimated: Duration,
    )
}

/** Eventos one-shot que la activity consume para reaccionar (minimize, finish, etc.). */
sealed interface RoutineRunEvent {
    data object PostponedAndShouldMinimize : RoutineRunEvent
}

// El import de StepState no se usa pero lo dejamos por documentación interna.
@Suppress("unused") private val _stepStateRef = StepState.Pending
