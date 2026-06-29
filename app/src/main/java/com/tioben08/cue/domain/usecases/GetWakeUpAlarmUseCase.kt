package com.tioben08.cue.domain.usecases

import com.tioben08.cue.domain.wakeup.WakeUpAlarm
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Lectura observable del despertador para UI. */
class GetWakeUpAlarmUseCase @Inject constructor(
    private val repository: WakeUpAlarmRepository,
) {
    fun execute(): Flow<WakeUpAlarm> = repository.observe()
}
