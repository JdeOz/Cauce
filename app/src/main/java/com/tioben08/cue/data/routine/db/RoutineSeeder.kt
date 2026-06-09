package com.tioben08.cue.data.routine.db

import android.content.ContentValues
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Seedea las 5 rutinas y 39 pasos efectivos al primer arranque (ADR-014).
 *
 * Datos exactos según `spec.md` sección "Las 5 rutinas". Caminata tiene
 * 11 pasos efectivos (el "Volver a casa" fusionado con "Salir a caminar").
 *
 * Versiones futuras del schema NO re-seedean — el catálogo es inmutable
 * post-seed para el MVP. Cambios al contenido requieren incrementar la
 * version y aplicar una migration explícita.
 */
internal object RoutineSeeder {

    fun seedAll(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        seedRoutines(db)
        seedSteps(db)
        seedEnabledState(db, now)
    }

    private fun seedRoutines(db: SupportSQLiteDatabase) {
        // (id, name, hour, minute, hasPrewarning, prewarningOffsetMinutes, orderInDay)
        listOf(
            RoutineRow(1, "Matutina",  8, 0,  hasPrewarning = false, 10, 1),
            RoutineRow(2, "Mediodía", 13, 0,  hasPrewarning = true,  10, 2),
            RoutineRow(3, "Caminata", 17, 30, hasPrewarning = true,  10, 3),
            RoutineRow(4, "Cena",     21, 0,  hasPrewarning = true,  10, 4),
            RoutineRow(5, "Nocturna", 23, 30, hasPrewarning = true,  10, 5),
        ).forEach { row ->
            db.insert("routines", android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                put("id", row.id)
                put("name", row.name)
                put("trigger_hour", row.hour)
                put("trigger_minute", row.minute)
                put("has_prewarning", row.hasPrewarning)
                put("prewarning_offset_minutes", row.prewarningOffsetMinutes)
                put("order_in_day", row.orderInDay)
            })
        }
    }

    private fun seedSteps(db: SupportSQLiteDatabase) {
        // (routineId, order, title, duration, isOptional, demoImageKey?)
        val rows = buildList {
            // Matutina — 12 pasos
            add(StepRow(1,  1, "Levantarme",                       1,  false, null))
            add(StepRow(1,  2, "Lavar cara",                       2,  false, null))
            add(StepRow(1,  3, "Lavar dientes",                    2,  false, null))
            add(StepRow(1,  4, "Desodorante",                      1,  false, null))
            add(StepRow(1,  5, "Bloqueador SPF 50",                2,  false, null))
            add(StepRow(1,  6, "Cambiarme",                        3,  false, null))
            add(StepRow(1,  7, "Vaso de agua 500 ml",              1,  false, null))
            add(StepRow(1,  8, "Paseo con el perro 20–30 min",     25, false, null))
            add(StepRow(1,  9, "Comida y agua del perro",          2,  false, null))
            add(StepRow(1, 10, "Mini-estiramientos posturales 5 min", 5, false, "PectoralDoorway"))
            add(StepRow(1, 11, "Servir desayuno",                  5,  false, null))
            add(StepRow(1, 12, "Comer desayuno",                   15, false, null))

            // Mediodía — 4 pasos
            add(StepRow(2,  1, "Pausar PC",                        1,  false, null))
            add(StepRow(2,  2, "Vaso de agua 500 ml",              1,  false, null))
            add(StepRow(2,  3, "Servir/calentar almuerzo",         5,  false, null))
            add(StepRow(2,  4, "Comer almuerzo",                   20, false, null))

            // Caminata — 11 pasos (fusionado "Volver a casa" con "Salir a caminar")
            add(StepRow(3,  1, "Ropa cómoda / zapatillas",         3,  false, null))
            add(StepRow(3,  2, "Sacar al perro a paseo corto",     15, false, null))
            add(StepRow(3,  3, "Volver, agua para el perro",       2,  false, null))
            add(StepRow(3,  4, "Audífonos y celular cargado",      2,  false, null))
            add(StepRow(3,  5, "Vaso de agua 300 ml",              1,  false, null))
            add(StepRow(3,  6, "Salir a caminar",                  90, false, null))
            add(StepRow(3,  7, "Vaso de agua 300 ml",              1,  false, null))
            add(StepRow(3,  8, "Estiramientos de piernas 5 min",   5,  false, "Hamstrings"))
            add(StepRow(3,  9, "Ducha tibia",                      10, false, null))
            add(StepRow(3, 10, "Ropa cómoda",                      3,  false, null))
            add(StepRow(3, 11, "Desodorante",                      1,  false, null))

            // Cena — 4 pasos
            add(StepRow(4,  1, "Comida del perro",                 2,  false, null))
            add(StepRow(4,  2, "Vaso de agua 500 ml",              1,  false, null))
            add(StepRow(4,  3, "Preparar cena",                    10, false, null))
            add(StepRow(4,  4, "Comer cena",                       15, false, null))

            // Nocturna — 8 pasos (el #7 audiolibro es opcional)
            add(StepRow(5,  1, "Paseo nocturno del perro",         10, false, null))
            add(StepRow(5,  2, "Mini-estiramientos posturales",    5,  false, "PectoralDoorway"))
            add(StepRow(5,  3, "Hilo dental",                      2,  false, null))
            add(StepRow(5,  4, "Lavar dientes",                    2,  false, null))
            add(StepRow(5,  5, "Lavar cara",                       2,  false, null))
            add(StepRow(5,  6, "Celular fuera del cuarto",         1,  false, null))
            add(StepRow(5,  7, "Audiolibro o podcast",             10, true,  null))
            add(StepRow(5,  8, "Dormir",                           0,  false, null))
        }

        rows.forEach { row ->
            db.insert("steps", android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                put("routine_id", row.routineId)
                put("order_in_routine", row.orderInRoutine)
                put("title", row.title)
                put("duration_minutes", row.durationMinutes)
                put("is_optional", row.isOptional)
                put("demonstration_image_key", row.demoImageKey)
            })
        }

        check(rows.size == 39) {
            "Seeder corrupto: se esperaban 39 pasos efectivos, se cargaron ${rows.size}."
        }
    }

    private fun seedEnabledState(db: SupportSQLiteDatabase, now: Long) {
        // Solo Matutina ON por default (FR-004).
        listOf(1L to true, 2L to false, 3L to false, 4L to false, 5L to false).forEach { (id, enabled) ->
            db.insert("routine_enabled_state", android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                put("routine_id", id)
                put("is_enabled", enabled)
                put("last_changed_at", now)
            })
        }
    }

    private data class RoutineRow(
        val id: Long,
        val name: String,
        val hour: Int,
        val minute: Int,
        val hasPrewarning: Boolean,
        val prewarningOffsetMinutes: Int,
        val orderInDay: Int,
    )

    private data class StepRow(
        val routineId: Long,
        val orderInRoutine: Int,
        val title: String,
        val durationMinutes: Long,
        val isOptional: Boolean,
        val demoImageKey: String?,
    )
}
