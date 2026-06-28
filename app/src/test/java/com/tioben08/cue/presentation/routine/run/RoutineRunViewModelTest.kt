package com.tioben08.cue.presentation.routine.run

import app.cash.turbine.test
import com.tioben08.cue.core.time.ClockProvider
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.execution.ExecutionRepository
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.ringer.CueSilencer
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.routine.Step
import com.tioben08.cue.domain.routine.StepId
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.usecases.AdvanceStepUseCase
import com.tioben08.cue.domain.usecases.MarkEmergencyDismissUseCase
import com.tioben08.cue.domain.usecases.PostponeStepUseCase
import com.tioben08.cue.domain.usecases.SkipStepUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineRunViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val now: Instant = Instant.parse("2026-06-10T08:01:30Z")
    private val stepStartedAt: Instant = Instant.parse("2026-06-10T08:00:00Z")

    private lateinit var executionRepository: ExecutionRepository
    private lateinit var advanceStep: AdvanceStepUseCase
    private lateinit var skipStep: SkipStepUseCase
    private lateinit var postponeStep: PostponeStepUseCase
    private lateinit var cueSilencer: CueSilencer
    private lateinit var markEmergencyDismiss: MarkEmergencyDismissUseCase
    private val clock = object : ClockProvider {
        override fun now(): Instant = now
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
    }

    private val activeFlow = MutableStateFlow<ActiveExecutionSnapshot?>(null)

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        executionRepository = mockk(relaxed = true)
        advanceStep = mockk(relaxed = true)
        skipStep = mockk(relaxed = true)
        postponeStep = mockk(relaxed = true)
        cueSilencer = mockk(relaxed = true)
        markEmergencyDismiss = mockk(relaxed = true)
        every { executionRepository.observeActiveExecution() } returns activeFlow
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `uiState becomes Idle when no active execution`() = runTest {
        val vm = newViewModel()

        vm.uiState.test {
            // Con UnconfinedTestDispatcher, el primer collect del StateFlow puede
            // entregar Loading o saltarse directo a Idle; aceptamos ambos.
            var state = awaitItem()
            while (state !is RoutineRunUiState.Idle) state = awaitItem()
            assertEquals(RoutineRunUiState.Idle, state)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `uiState becomes Running with computed remaining when active emits`() = runTest {
        val vm = newViewModel()
        val snapshot = stubSnapshot(currentStepOrder = 1, isLastStep = false)
        activeFlow.value = snapshot

        vm.uiState.test {
            // Saltamos Loading + posible Idle inicial; esperamos a Running real.
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()
            assertEquals(snapshot, state.snapshot)
            // step duration 2min - elapsed 1min30s = 30s
            assertEquals(Duration.ofSeconds(30), state.remaining)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun `onAdvanceStep delegates to AdvanceStepUseCase`() = runTest {
        val vm = newViewModel()
        activeFlow.value = stubSnapshot(currentStepOrder = 1, isLastStep = false)

        vm.uiState.test {
            // Esperar que el uiState alcance Running antes de actuar.
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()
            vm.onAdvanceStep()
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 1) { advanceStep.execute(any()) }
    }

    @Test fun `onSkipStep delegates to SkipStepUseCase`() = runTest {
        val vm = newViewModel()
        activeFlow.value = stubSnapshot(currentStepOrder = 1, isLastStep = false)

        vm.uiState.test {
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()
            vm.onSkipStep()
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 1) { skipStep.execute(any()) }
    }

    @Test fun `onEmergencyDismiss marca emergencia, silencia cue y avanza paso`() = runTest {
        val vm = newViewModel()
        activeFlow.value = stubSnapshot(currentStepOrder = 1, isLastStep = false)

        vm.uiState.test {
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()
            vm.onEmergencyDismiss()
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 1) { markEmergencyDismiss.execute(any()) }
        coVerify(exactly = 1) { advanceStep.execute(any()) }
        io.mockk.verify(exactly = 1) { cueSilencer.silence() }
    }

    @Test fun `first user action silences the cue and subsequent ones do not re-silence`() = runTest {
        val vm = newViewModel()
        activeFlow.value = stubSnapshot(currentStepOrder = 1, isLastStep = false)

        vm.uiState.test {
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()

            vm.onAdvanceStep()
            vm.onAdvanceStep()
            vm.onSkipStep()

            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 1) { cueSilencer.silence() }
    }

    @Test fun `onPostponeStep delegates and emits Minimize event`() = runTest {
        val vm = newViewModel()
        activeFlow.value = stubSnapshot(currentStepOrder = 1, isLastStep = false)

        // Forzar suscripción a uiState para que el StateFlow esté caliente.
        vm.uiState.test {
            var state = awaitItem()
            while (state !is RoutineRunUiState.Running) state = awaitItem()

            vm.events.test {
                assertEquals(null, awaitItem()) // initial null
                vm.onPostponeStep(PostponeOption.FiveMin)
                    val ev = awaitItem()
                assertTrue(ev is RoutineRunEvent.PostponedAndShouldMinimize)
                cancelAndIgnoreRemainingEvents()
            }

            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 1) { postponeStep.execute(any(), PostponeOption.FiveMin) }
    }

    private fun newViewModel(): RoutineRunViewModel = RoutineRunViewModel(
        executionRepository = executionRepository,
        advanceStep = advanceStep,
        skipStep = skipStep,
        postponeStep = postponeStep,
        clock = clock,
        cueSilencer = cueSilencer,
        markEmergencyDismiss = markEmergencyDismiss,
    )

    private fun stubSnapshot(
        currentStepOrder: Int,
        isLastStep: Boolean,
    ): ActiveExecutionSnapshot {
        val step1 = Step(
            id = StepId(101L),
            orderInRoutine = 1,
            title = "Levantarme",
            duration = Duration.ofMinutes(2),
            isOptional = false,
            demonstrationImage = null,
        )
        val routine = Routine(
            id = RoutineId(1L),
            name = "Matutina",
            triggerTime = TimeOfDay(8, 0),
            hasPrewarning = false,
            prewarningOffset = Duration.ofMinutes(10),
            orderInDay = 1,
            steps = listOf(step1),
        )
        return ActiveExecutionSnapshot(
            executionId = ExecutionId(7L),
            routine = routine,
            currentStep = step1,
            currentStepOrder = currentStepOrder,
            totalSteps = routine.steps.size,
            stepStartedAt = stepStartedAt,
            isLastStep = isLastStep,
            pastSteps = emptyList(),
        )
    }
}
