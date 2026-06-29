# Data Model: Wake-Up Alarm

**Phase**: 1
**Date**: 2026-06-29

## Entidades del dominio

### `WakeUpAlarm` (`domain/wakeup/`)

```kotlin
data class WakeUpAlarm(
    val id: WakeUpAlarmId = WakeUpAlarmId(1L),   // fijo en 1L: solo hay UN despertador
    val stageOneTime: TimeOfDay,                  // ej (7, 45)
    val gapMinutes: Int = 15,                     // fijo 15 en v1, configurable en v2 si hace falta
    val qrPayload: String?,                       // null si is_enabled = false
    val isEnabled: Boolean,
) {
    init {
        require(!isEnabled || !qrPayload.isNullOrEmpty()) {
            "WakeUpAlarm enabled requiere qrPayload no vacío"
        }
        require(isEnabled || qrPayload == null) {
            "WakeUpAlarm disabled debe tener qrPayload null"
        }
        require(gapMinutes in 1..60) { "gapMinutes fuera de rango [1,60]" }
    }

    val stageTwoTime: TimeOfDay
        get() {
            val totalMin = stageOneTime.hour * 60 + stageOneTime.minute + gapMinutes
            val newHour = (totalMin / 60) % 24
            val newMinute = totalMin % 60
            return TimeOfDay(newHour, newMinute)
        }
}

@JvmInline value class WakeUpAlarmId(val value: Long)
```

### `WakeUpStage` (sealed)

```kotlin
sealed interface WakeUpStage {
    data object StageOne : WakeUpStage  // suave: audio + notif visible, sin FSI
    data object StageTwo : WakeUpStage  // duro: audio fuerte + full-screen + QR
}
```

Función pura `WakeUpAlarm.dismissMethodForStage(stage: WakeUpStage): DismissMethod`:
- StageOne → `ButtonTap`
- StageTwo → `QrScan(qrPayload!!)` (require isEnabled antes)

## Tabla Room

### Migración `MIGRATION_2_3`

```sql
CREATE TABLE wake_up_alarms (
    id INTEGER NOT NULL PRIMARY KEY,
    stage_one_hour INTEGER NOT NULL,
    stage_one_minute INTEGER NOT NULL,
    gap_minutes INTEGER NOT NULL DEFAULT 15,
    qr_payload TEXT,
    is_enabled INTEGER NOT NULL DEFAULT 0
);

-- Insert default disabled row con hora 7:45 fija como placeholder
INSERT INTO wake_up_alarms (id, stage_one_hour, stage_one_minute, gap_minutes, qr_payload, is_enabled)
VALUES (1, 7, 45, 15, NULL, 0);
```

### Estructura final

| Columna | Tipo | Default | Notas |
|---|---|---|---|
| `id` | INTEGER PK | — | Siempre 1L. |
| `stage_one_hour` | INTEGER | — | 0-23 |
| `stage_one_minute` | INTEGER | — | 0-59 |
| `gap_minutes` | INTEGER | 15 | Fijo en v1. |
| `qr_payload` | TEXT | NULL | NULL si is_enabled=0. |
| `is_enabled` | INTEGER | 0 | 0/1 |

## Migración de QR existente (Matutina → WakeUpAlarm)

**No es una migración Room** (no toca schema). Es un **use case de inicialización** que corre desde `CueApplication.onCreate` con guard:

```kotlin
class InitializeWakeUpAlarmFromLegacyUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val wakeUpAlarmRepository: WakeUpAlarmRepository,
    private val onboardingStateRepository: OnboardingStateRepository,
) {
    suspend fun executeIfNeeded() {
        if (onboardingStateRepository.wasWakeUpMigrationDone()) return  // guard

        val matutina = routineRepository.getRoutine(RoutineId(1L))
        if (matutina?.requiresQr == true && !matutina.qrPayload.isNullOrEmpty()) {
            // Migra: copia el QR al despertador con hora razonable, desactiva en rutina.
            wakeUpAlarmRepository.upsert(
                WakeUpAlarm(
                    stageOneTime = TimeOfDay(7, 45),  // 30 min antes de la matutina típica (8:15)
                    qrPayload = matutina.qrPayload,
                    isEnabled = true,
                )
            )
            routineRepository.setQrRequirement(matutina.id, false, null)
        }
        onboardingStateRepository.markWakeUpMigrationDone()
    }
}
```

Esto requiere flag `wake_up_migration_done` en `onboarding_state` (columna nueva, aditiva).

## Validaciones (tests obligatorios)

| Invariante | Test |
|---|---|
| `WakeUpAlarm(isEnabled=true, qrPayload=null)` lanza | Unit JVM |
| `WakeUpAlarm(isEnabled=false, qrPayload="x")` lanza | Unit JVM |
| `WakeUpAlarm.stageTwoTime` calcula bien (incluso cruzando medianoche, ej 23:55 + 15 → 00:10) | Unit JVM |
| `dismissMethodForStage(StageOne)` = ButtonTap | Unit JVM |
| `dismissMethodForStage(StageTwo)` = QrScan(payload) | Unit JVM |
| `dismissMethodForStage(StageTwo)` con isEnabled=false lanza | Unit JVM |
| MIGRATION_2_3 preserva todas las filas de v2 + crea wake_up_alarms con default row | Instrumented |
| `InitializeWakeUpAlarmFromLegacy` ejecutado dos veces no duplica | Unit JVM |
