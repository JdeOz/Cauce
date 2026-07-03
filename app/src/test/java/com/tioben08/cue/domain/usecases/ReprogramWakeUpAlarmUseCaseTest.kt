package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.domain.scheduling.WakeUpScheduler
import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReprogramWakeUpAlarmUseCaseTest {

    @Test fun `programa lo que dice el repo cuando esta enabled`() = runTest {
        val alarm = WakeUpAlarm(
            stageOneTime = TimeOfDay(6, 30),
            gapMinutes = 15,
            qrPayload = "test-qr",
            isEnabled = true,
        )
        val scheduler = RecordingScheduler()
        val useCase = ReprogramWakeUpAlarmUseCase(
            repository = FixedRepository(alarm),
            scheduler = scheduler,
        )

        useCase.execute()

        assertEquals(listOf(alarm), scheduler.programmed)
        assertEquals(0, scheduler.cancels)
    }

    @Test fun `programa el default disabled cuando el repo lo dice`() = runTest {
        // scheduleAlarm con isEnabled=false internamente solo cancela — el use case
        // no diferencia, solo pasa lo que hay. La responsabilidad de cancelar es
        // del scheduler implementation.
        val disabled = WakeUpAlarm(stageOneTime = TimeOfDay(6, 30))
        val scheduler = RecordingScheduler()
        val useCase = ReprogramWakeUpAlarmUseCase(
            repository = FixedRepository(disabled),
            scheduler = scheduler,
        )

        useCase.execute()

        assertEquals(listOf(disabled), scheduler.programmed)
        assertEquals(false, scheduler.programmed.first().isEnabled)
    }

    private class FixedRepository(private val alarm: WakeUpAlarm) : WakeUpAlarmRepository {
        override fun observe(): Flow<WakeUpAlarm> = flowOf(alarm)
        override suspend fun get(): WakeUpAlarm = alarm
        override suspend fun upsert(alarm: WakeUpAlarm) = Unit
        override suspend fun disable() = Unit
    }

    private class RecordingScheduler : WakeUpScheduler {
        val programmed = mutableListOf<WakeUpAlarm>()
        var cancels: Int = 0

        override fun scheduleAlarm(alarm: WakeUpAlarm) {
            programmed += alarm
        }

        override fun cancelAlarm() {
            cancels++
        }
    }
}
