package com.tioben08.cue.data.onboarding.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OnboardingStateDao {

    @Query("SELECT * FROM onboarding_state WHERE id = 1")
    fun observeState(): Flow<OnboardingStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: OnboardingStateEntity)
}
