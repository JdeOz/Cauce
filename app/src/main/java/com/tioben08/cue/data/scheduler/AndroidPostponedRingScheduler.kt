package com.tioben08.cue.data.scheduler

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.tioben08.cue.domain.execution.ExecutionId
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.scheduling.PostponedRingScheduler
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidPostponedRingScheduler @Inject constructor(
    private val workManager: WorkManager,
) : PostponedRingScheduler {

    override fun schedule(routineId: RoutineId, executionId: ExecutionId, after: Duration) {
        val work = OneTimeWorkRequestBuilder<PostponedRingWorker>()
            .setInputData(
                workDataOf(
                    PostponedRingWorker.KEY_ROUTINE_ID to routineId.value,
                    PostponedRingWorker.KEY_EXECUTION_ID to executionId.value,
                )
            )
            .setInitialDelay(after.toMillis(), TimeUnit.MILLISECONDS)
            .addTag("${PostponedRingWorker.TAG_PREFIX}${executionId.value}")
            .build()
        workManager.enqueue(work)
    }
}
