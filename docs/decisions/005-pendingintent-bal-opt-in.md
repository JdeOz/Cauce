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

El opt-in BAL se aplica **al ENVIAR**, no al crear el `PendingIntent`. Dos puntos del código:

### 1. Al lanzar Activity desde el ForegroundService — `AlarmRingService.handleRing`

```kotlin
val activityIntent = Intent(this, AlarmRingActivity::class.java).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    // ... extras
}
val balBundle = ActivityOptions.makeBasic()
    .setPendingIntentBackgroundActivityStartMode(
        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
    )
    .toBundle()
startActivity(activityIntent, balBundle)
```

Este es el camino principal — el FGS lanza la Activity directamente con `Context.startActivity(intent, bundle)`, que **sí** acepta el modo BAL en el bundle.

### 2. Al construir PendingIntents para notification — `core/PendingIntents.kt`

```kotlin
object PendingIntents {
    fun activity(
        context: Context,
        requestCode: Int,
        intent: Intent,
        flags: Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    ): PendingIntent = PendingIntent.getActivity(context, requestCode, intent, flags)
}
```

**Sin bundle BAL al crear el PendingIntent.** Esto se documenta abajo en la Actualización 2026-05-26.

## Actualización 2026-05-26

La versión original de este ADR (escrita 2026-05-25) decía:

> Toda creación de `PendingIntent` que pueda lanzar una Activity desde background incluye `ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` como `Bundle` de opciones.

**Esto resultó incorrecto para Android 15+.** Durante la validación manual en el POCO F5, el FGS crasheaba con:

```
java.lang.IllegalArgumentException: pendingIntentBackgroundActivityStartMode must not be set when creating a PendingIntent
   at AlarmRingService.handleServiceArgs (ACTION_RING)
```

**Causa raíz**: desde Android 14+, `setPendingIntentBackgroundActivityStartMode` solo es válido **al ENVIAR** (`PendingIntent.send(context, code, intent, listener, handler, options)`) o **al lanzar Activity directo** (`Context.startActivity(intent, options)`). Pasarlo como `options` al **crear** un PendingIntent con `PendingIntent.getActivity(ctx, code, intent, flags, options)` está prohibido y lanza `IllegalArgumentException` en API 35+.

**Resolución**: el helper `PendingIntents.activity()` ya no aplica el bundle BAL al crear el PendingIntent. La garantía de BAL para Cue depende exclusivamente del path #1 (`AlarmRingService.handleRing` lanza la Activity directamente con `startActivity(intent, balBundle)`).

**Consecuencia funcional**: el `setFullScreenIntent` de la notificación ya no puede inyectar BAL en el PendingIntent. Pero esto se mitigó con el comportamiento "no-escape" de `AlarmRingActivity` (ver ADR-011) — la Activity se relanza al perder foco, así que el fullScreenIntent dejó de ser el fallback principal y se removió por completo de la notificación reducida (ver tasks.md changelog).

## Referencias

- [developer.android.com/guide/components/activities/background-starts](https://developer.android.com/guide/components/activities/background-starts)
- [developer.android.com/reference/android/app/ActivityOptions#setPendingIntentBackgroundActivityStartMode](https://developer.android.com/reference/android/app/ActivityOptions#setPendingIntentBackgroundActivityStartMode%28int%29)
- ADR-001 (scheduling), ADR-003 (AlarmRingActivity), ADR-011 (no-escape behavior).
