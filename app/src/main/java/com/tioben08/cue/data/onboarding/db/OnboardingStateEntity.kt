package com.tioben08.cue.data.onboarding.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Estado del onboarding. Single row (id=1).
 *
 * `is_completed=false` por default; al completar el flujo de onboarding,
 * el usecase `CompleteOnboardingUseCase` lo pone a true. No vuelve a false.
 */
@Entity(tableName = "onboarding_state")
data class OnboardingStateEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
    @ColumnInfo(name = "completed_at") val completedAt: Long?,
    @ColumnInfo(name = "wake_up_migration_done", defaultValue = "0")
    val wakeUpMigrationDone: Boolean = false,
)
