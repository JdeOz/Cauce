package com.tioben08.cue.data.wakeup.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WakeUpAlarmDao {

    @Query("SELECT * FROM wake_up_alarms WHERE id = 1 LIMIT 1")
    fun observe(): Flow<WakeUpAlarmEntity?>

    @Query("SELECT * FROM wake_up_alarms WHERE id = 1 LIMIT 1")
    suspend fun get(): WakeUpAlarmEntity?

    @Upsert
    suspend fun upsert(entity: WakeUpAlarmEntity)
}
