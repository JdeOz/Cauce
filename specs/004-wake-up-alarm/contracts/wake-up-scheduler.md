# Contract: `WakeUpScheduler`

**Layer**: `domain/scheduling/WakeUpScheduler.kt` (interface)  
**Impl**: `data/scheduler/AndroidWakeUpScheduler.kt`

## Interface

```kotlin
interface WakeUpScheduler {
    /**
     * Programa AMBAS etapas del despertador con setAlarmClock (ADR-001).
     * Cancela cualquier programación previa antes de programar las nuevas.
     * Atómico: si una falla, ambas deben quedar canceladas.
     */
    fun scheduleAlarm(alarm: WakeUpAlarm)

    /** Cancela ambas etapas. Usado al desactivar el despertador o al cambiar config. */
    fun cancelAlarm()
}
```

## Implementación esperada

- `scheduleAlarm`:
  1. `cancelAlarm()` (limpia previo).
  2. Calcula próximo trigger de etapa 1 (hoy si aún no pasó, sino mañana).
  3. Calcula próximo trigger de etapa 2 = etapa 1 + 15 min.
  4. Programa ambas con `setAlarmClock(triggerAtMillis, showIntent)` con PendingIntents distintos.
  5. Las PendingIntents apuntan al `AlarmTriggerReceiver` con extras nuevos:
     - `ACTION_WAKEUP_STAGE_ONE` o `ACTION_WAKEUP_STAGE_TWO`
     - `EXTRA_WAKEUP_STAGE` = `STAGE_ONE` / `STAGE_TWO` (string)
- `cancelAlarm`: cancela ambos PendingIntents.

## Reglas

- Reusa `setAlarmClock` — el único API permitido por Constitución III.
- Sin imports de WakeUpAlarm domain en el receiver — el receiver lee config desde el repo via DI.
- IDs únicos para PendingIntent: `WAKE_UP_STAGE_ONE_REQUEST_CODE = 9001`, `WAKE_UP_STAGE_TWO_REQUEST_CODE = 9002`.
