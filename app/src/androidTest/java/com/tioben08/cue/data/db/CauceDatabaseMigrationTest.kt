package com.tioben08.cue.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Feature 003 — Verifica migración aditiva v1 → v2 (ALTER TABLE para añadir
 * `requires_qr`, `qr_payload` y `emergency_dismiss`).
 *
 * Caso happy path: una rutina insertada en v1 debe sobrevivir la migración con
 * `requires_qr=0`, `qr_payload=null`, `emergency_dismiss=0` (FR-022).
 */
@RunWith(AndroidJUnit4::class)
class CauceDatabaseMigrationTest {

    private val testDbName = "migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CauceDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migrate1To2_addsNewColumnsWithDefaults() {
        // 1. Crear DB v=1 con una rutina e inserción manual.
        helper.createDatabase(testDbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO routines (id, name, trigger_hour, trigger_minute,
                    has_prewarning, prewarning_offset_minutes, order_in_day)
                VALUES (99, 'Test', 7, 30, 0, 5, 99)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO routine_executions (id, routine_id, scheduled_for_day,
                    triggered_at, state, current_step_order, waiting_since,
                    completed_at, abandoned_at, lost_at)
                VALUES (1, 99, '2026-06-26', NULL, 'Pending', NULL, NULL, NULL, NULL, NULL)
                """.trimIndent()
            )
        }

        // 2. Ejecutar migración 1 → 2.
        helper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            CauceDatabase.MIGRATION_1_2,
        ).use { db ->
            // 3. Verificar que la rutina sobrevivió con defaults correctos.
            db.query("SELECT requires_qr, qr_payload FROM routines WHERE id = 99").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals(0, c.getInt(0))
                assertEquals(null, c.getString(1))
            }
            db.query("SELECT emergency_dismiss FROM routine_executions WHERE id = 1").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        }
    }
}
