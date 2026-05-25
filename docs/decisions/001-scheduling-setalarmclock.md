# ADR-001: Programar alarmas con `AlarmManager.setAlarmClock`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Cue depende de que las alarmas disparen **puntualmente y de forma fiable** incluso cuando el dispositivo está en Doze (modo de bajo consumo de Android). Las APIs de `AlarmManager` tienen tradeoffs muy distintos:

- `set()` y `setInexactRepeating()` son sujetos a throttling agresivo de Doze — no aptos para alarmas.
- `setExact()` y `setExactAndAllowWhileIdle()` ofrecen mejor puntualidad, pero el sistema aplica una cuota: con uso frecuente, se traducen en `setAndAllowWhileIdle` (inexacta).
- `setAlarmClock()` es la única API documentada que **garantiza** que el sistema sale de Doze antes del trigger sin throttle, y muestra el ícono de "next alarm" en la barra de estado.

## Decisión

Toda alarma programada por Cue se programa con `AlarmManager.setAlarmClock(AlarmClockInfo, PendingIntent)`. Nunca con `set()`, `setExact()`, `setExactAndAllowWhileIdle()` ni `setRepeating()`.

Para alarmas recurrentes, **reprogramamos manualmente** la siguiente ocurrencia en el `BroadcastReceiver` que recibe el trigger.

## Razones

1. **Es la única API que el sistema trata como prioridad alta.** Doze no la throttlea — para Android, "alarm clock" es una intención del usuario que debe respetarse.
2. **Visibilidad nativa:** el icono de "next alarm" en la barra de estado da feedback al usuario sin código extra.
3. **Permisos:** desde Android 13, requiere `USE_EXACT_ALARM` (auto-concedido) o `SCHEDULE_EXACT_ALARM` (deep link a Ajustes). Cue declara ambos para máxima compatibilidad y verifica `AlarmManager.canScheduleExactAlarms()` en runtime.

## Consecuencias

### Positivas
- Alarmas puntualmente disparadas incluso en Doze.
- Feedback nativo en la barra de estado.

### Negativas
- Hay que reprogramar manualmente cada ocurrencia recurrente (no hay "setAlarmClockRepeating").
- Si el usuario revoca `SCHEDULE_EXACT_ALARM`, hay que detectar y guiar a Ajustes.

### Neutrales
- El "next alarm" mostrado en la barra es global, no por app — si hay otra app con alarmas, puede aparecer la suya.

## Implementación

```kotlin
class AlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)

    fun schedule(alarm: Alarm, triggerAtMillis: Long) {
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmTriggerReceiver::class.java).apply {
                putExtra(EXTRA_ALARM_ID, alarm.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val showIntent = PendingIntent.getActivity(
            context, alarm.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pi)
    }
}
```

## Referencias

- [developer.android.com/develop/background-work/services/alarms/schedule](https://developer.android.com/develop/background-work/services/alarms/schedule)
- ADR-002 (FGS type), ADR-005 (PendingIntent BAL) — relacionados con el trigger.
