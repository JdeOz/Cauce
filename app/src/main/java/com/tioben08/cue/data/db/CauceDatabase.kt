package com.tioben08.cue.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tioben08.cue.data.execution.db.ExecutionDao
import com.tioben08.cue.data.execution.db.RoutineExecutionEntity
import com.tioben08.cue.data.execution.db.StepExecutionEntity
import com.tioben08.cue.data.onboarding.db.OnboardingStateDao
import com.tioben08.cue.data.onboarding.db.OnboardingStateEntity
import com.tioben08.cue.data.routine.db.RoutineDao
import com.tioben08.cue.data.routine.db.RoutineEnabledStateEntity
import com.tioben08.cue.data.routine.db.RoutineEntity
import com.tioben08.cue.data.routine.db.RoutineSeeder
import com.tioben08.cue.data.routine.db.StepEntity

@Database(
    entities = [
        RoutineEntity::class,
        StepEntity::class,
        RoutineEnabledStateEntity::class,
        RoutineExecutionEntity::class,
        StepExecutionEntity::class,
        OnboardingStateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CauceDatabase : RoomDatabase() {

    abstract fun routineDao(): RoutineDao
    abstract fun executionDao(): ExecutionDao
    abstract fun onboardingStateDao(): OnboardingStateDao

    companion object {
        const val NAME = "cauce.db"

        /**
         * Construye la instancia única en device-protected storage (ADR-016)
         * para que `BootCompletedReceiver` con `directBootAware=true` pueda
         * leer/escribir sin esperar al unlock del dispositivo.
         */
        fun build(context: Context): CauceDatabase {
            val deviceProtectedCtx = context.createDeviceProtectedStorageContext()
            return Room.databaseBuilder(deviceProtectedCtx, CauceDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .build()
        }
    }

    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            RoutineSeeder.seedAll(db)
        }
    }
}
