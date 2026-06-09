# ADR-014: Rutinas hardcoded como seed de Room

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

Feature 002 introduce 5 rutinas y 41 pasos como datos fijos del producto (Matutina, Mediodía, Caminata, Cena, Nocturna). Estos datos NO son editables por el usuario en este MVP — solo activables/desactivables vía un switch por rutina. La pregunta es dónde viven: como `object` Kotlin in-memory, JSON externo, DataStore, o Room.

Restricciones:
- El estado on/off por rutina debe persistir entre sesiones (`routine_enabled_state`).
- La UI lee el catálogo + el estado via Flow (Single Source of Truth, principio II de la constitution).
- En el futuro (post-MVP) podría llegar edición de rutinas.

## Decisión

Las 5 rutinas y sus 41 pasos viven en **Room** (tablas `routines` y `steps`), seedeados una sola vez en `RoomDatabase.Callback.onCreate()`. El switch on/off vive en una tercera tabla `routine_enabled_state` con los 5 rows también seedados (Matutina ON, resto OFF). Migrations futuras NO re-seedean — el catálogo es inmutable post-seed para el MVP.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| In-memory Kotlin `object` + DataStore para on/off | Más simple, sin DB para catálogo inmutable | Dos fuentes de verdad (catálogo + on/off); refactor doloroso si llega edición; viola SSoT | Rechazada |
| JSON externo en `res/raw/` parseado al primer arranque | Editable sin recompilar; portable | Inconsistente con resto del stack; necesita parser custom; igual hay que persistir on/off por separado | Rechazada |
| Solo Room para todo (catálogo + on/off + ejecuciones) | Una sola fuente; consistente con principio II; futureproof para edición | Más boilerplate al inicio (entities, DAOs, mappers, seeder) | **Elegida** |

## Razones

1. **Single Source of Truth**. La UI lee catálogo + estado on/off + estado de ejecución con el mismo mecanismo (Flow desde Room). No hay dos paths para "qué rutinas existen y cuáles están activas".
2. **Futureproof barato**. Cuando llegue la feature de edición (post-MVP), los datos ya están en Room. No hay refactor de storage — solo UI que muta filas existentes.
3. **Consistencia arquitectónica**. Persistencia de feature 001 ya cableó Room (sin usarlo) en preparación para esta feature. Aprovecharlo cumple con el patrón establecido.
4. **El boilerplate es pequeño**. 3 entities, 1 DAO, 1 seeder. Cubierto por tests de integración. No hay deuda perpetua.

## Consecuencias

### Positivas
- Una sola consulta `RoutineRepository.observeAllRoutines()` retorna `Flow<List<RoutineWithEnabled>>` completo.
- Cambios al switch on/off reactivamente actualizan toda la UI (Lista, Día completo, Ahora).
- Tests de integración con Room in-memory son simples.

### Negativas
- Seeder tiene 5 rutinas + 41 pasos hardcoded en Kotlin (en el `RoutineSeeder.kt`). Cambios al contenido requieren bump de schema version o reinstall — esperado por design, pero hay que tenerlo presente.
- Si en el futuro queremos múltiples "presets" de rutinas, el seeder tendría que evolucionar.

### Neutrales
- La tabla `steps` se llena con 41 rows al primer arranque. Esto añade ~0.5KB al storage local.

## Implementación

```kotlin
// data/routine/db/RoutineSeeder.kt
object RoutineSeeder {
    fun seedAll(db: SupportSQLiteDatabase) {
        val matutina = seedRoutine(db, id = 1, name = "Matutina", hour = 8, minute = 0,
            hasPrewarning = false, orderInDay = 1)
        seedStep(db, routineId = 1, order = 1, title = "Levantarme", duration = 1)
        seedStep(db, routineId = 1, order = 2, title = "Lavar cara", duration = 2)
        // ... 10 más pasos para Matutina
        // ... 4 rutinas más
        seedEnabledState(db, routineId = 1, enabled = true)   // Matutina ON
        seedEnabledState(db, routineId = 2, enabled = false)  // Mediodía OFF
        // ...
    }
}

// data/db/CauceDatabase.kt
@Database(entities = [...], version = 1)
abstract class CauceDatabase : RoomDatabase() {
    companion object {
        fun build(context: Context): CauceDatabase = Room.databaseBuilder(
            context.applicationContext, CauceDatabase::class.java, "cauce.db"
        ).addCallback(object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                RoutineSeeder.seedAll(db)
            }
        }).build()
    }
}
```

## Referencias

- [Room - Pre-populate data](https://developer.android.com/training/data-storage/room/prepopulate)
- ADRs relacionadas: `@008-persistencia-room.md`, `@012-testability-without-robolectric.md`
- Spec: `specs/002-rutinas-guiadas/spec.md` sección "Las 5 rutinas"
- Research: `specs/002-rutinas-guiadas/research.md` R1
