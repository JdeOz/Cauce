package com.tioben08.cue.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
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
import com.tioben08.cue.data.wakeup.db.WakeUpAlarmDao
import com.tioben08.cue.data.wakeup.db.WakeUpAlarmEntity

@Database(
    entities = [
        RoutineEntity::class,
        StepEntity::class,
        RoutineEnabledStateEntity::class,
        RoutineExecutionEntity::class,
        StepExecutionEntity::class,
        OnboardingStateEntity::class,
        WakeUpAlarmEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CauceDatabase : RoomDatabase() {

    abstract fun routineDao(): RoutineDao
    abstract fun executionDao(): ExecutionDao
    abstract fun onboardingStateDao(): OnboardingStateDao
    abstract fun wakeUpAlarmDao(): WakeUpAlarmDao

    companion object {
        const val NAME = "cauce.db"

        /**
         * Feature 003: aditiva. Añade `requires_qr` (default 0) y `qr_payload`
         * (nullable) a `routines`, y `emergency_dismiss` (default 0) a
         * `routine_executions`. Filas existentes preservan comportamiento
         * pre-QR (FR-022).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routines ADD COLUMN requires_qr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE routines ADD COLUMN qr_payload TEXT")
                db.execSQL("ALTER TABLE routine_executions ADD COLUMN emergency_dismiss INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Feature 004: aditiva. Crea tabla wake_up_alarms (single row) +
         * añade columna wake_up_migration_done a onboarding_state.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wake_up_alarms (
                        id INTEGER NOT NULL PRIMARY KEY,
                        stage_one_hour INTEGER NOT NULL,
                        stage_one_minute INTEGER NOT NULL,
                        gap_minutes INTEGER NOT NULL DEFAULT 15,
                        qr_payload TEXT,
                        is_enabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO wake_up_alarms
                        (id, stage_one_hour, stage_one_minute, gap_minutes, qr_payload, is_enabled)
                    VALUES (1, 7, 45, 15, NULL, 0)
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE onboarding_state ADD COLUMN wake_up_migration_done INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Construye la instancia única en device-protected storage (ADR-016)
         * para que `BootCompletedReceiver` con `directBootAware=true` pueda
         * leer/escribir sin esperar al unlock del dispositivo.
         */
        fun build(context: Context): CauceDatabase {
            val deviceProtectedCtx = context.createDeviceProtectedStorageContext()
            return Room.databaseBuilder(deviceProtectedCtx, CauceDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(SeedCallback)
                .build()
        }
    }

    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            RoutineSeeder.seedAll(db)
            // Feature 004: insertar default row del despertador en fresh
            // install (la migración hace lo mismo para usuarios existentes).
            db.execSQL(
                """
                INSERT OR IGNORE INTO wake_up_alarms
                    (id, stage_one_hour, stage_one_minute, gap_minutes, qr_payload, is_enabled)
                VALUES (1, 7, 45, 15, NULL, 0)
                """.trimIndent()
            )
        }
    }
}
