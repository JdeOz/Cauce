# ADR-005: Opt-in explícito a Background Activity Launch en todos los PendingIntent

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Desde Android 15 (API 35), el privilegio del **creador del PendingIntent** no se transfiere automáticamente al **lanzador** del PendingIntent. Esto rompe escenarios donde una app crea un `PendingIntent` que lanza una Activity desde background — el sistema bloquea silenciosamente.

Cue tiene tres PendingIntents que pueden lanzar Activities desde background:

1. El `showIntent` de `setAlarmClock(AlarmClockInfo(...))` (ADR-001).
2. El `fullScreenIntent` de la notificación de alarma.
3. El `contentIntent` de la notificación (al tocar la notif).

## Decisión

Toda creación de `PendingIntent` que pueda lanzar una Activity desde background incluye `ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` como `Bundle` de opciones.

## Razones

1. **Sin esto, las alarmas no abrirían la Activity en Android 15+.** Es un cambio crítico de la plataforma.
2. **Mejor opt-in explícito que confiar en herencia implícita** — esa herencia se ha removido y depender de ella es escribir código para una API que se va.
3. **Compatibilidad con Android 14 y anteriores:** `ActivityOptions` con esta opción se ignora silenciosamente en versiones donde no aplica. Sin `if (Build.VERSION)`.

## Consecuencias

### Positivas
- Lanzamientos fiables de Activity desde alarmas en Android 15+.

### Negativas
- Tres líneas más de boilerplate por PendingIntent.

### Neutrales
- Se hace en una utilidad helper `BalAwarePendingIntent` para que sea DRY.

## Implementación

```kotlin
object PendingIntents {
    fun activity(
        context: Context,
        requestCode: Int,
        intent: Intent,
        flags: Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    ): PendingIntent {
        val options = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            .toBundle()
        return PendingIntent.getActivity(context, requestCode, intent, flags, options)
    }
}
```

Uso:
```kotlin
val showIntent = PendingIntents.activity(
    context,
    alarm.id.toInt(),
    Intent(context, MainActivity::class.java),
)
```

## Referencias

- [developer.android.com/guide/components/activities/background-starts](https://developer.android.com/guide/components/activities/background-starts)
- ADR-001 (scheduling), ADR-003 (AlarmRingActivity).
