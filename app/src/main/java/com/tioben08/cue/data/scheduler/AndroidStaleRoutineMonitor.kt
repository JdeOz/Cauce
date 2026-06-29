package com.tioben08.cue.data.scheduler

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.scheduling.StaleRoutineMonitor
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidStaleRoutineMonitor @Inject constructor(
    private val workManager: WorkManager,
) : StaleRoutineMonitor {

    override fun start(executionId: ExecutionId, triggeredAt: Instant) {
        val work = OneTimeWorkRequestBuilder<StaleRoutineWorker>()
            .setInputData(
                workDataOf(
                    StaleRoutineWorker.KEY_EXECUTION_ID to executionId.value,
                    StaleRoutineWorker.KEY_TRIGGERED_AT to triggeredAt.toEpochMilli(),
                )
            )
            .setInitialDelay(15L, TimeUnit.MINUTES)
            .addTag("${StaleRoutineWorker.TAG_PREFIX}${executionId.value}")
            .build()
        workManager.enqueue(work)
    }

    override fun stop(executionId: ExecutionId) {
        workManager.cancelAllWorkByTag("${StaleRoutineWorker.TAG_PREFIX}${executionId.value}")
    }
}
