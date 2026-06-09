# Contract — Pre-aviso (notificación 10 min antes)

**Layer**: data/scheduler

**Trigger**: `AlarmTriggerReceiver` con `ACTION_PREWARNING` (ver `routine-trigger-broadcast.md`)

**Aplica a**: 4 de las 5 rutinas (Mediodía, Caminata, Cena, Nocturna). La Matutina NO tiene pre-aviso (no aporta — está dormido).

## Comportamiento

10 minutos antes de la hora de disparo de cada rutina activada (excepto Matutina), `AlarmTriggerReceiver` recibe `ACTION_PREWARNING` y delega a `NotifyPrewarningUseCase.execute(routineId)` que:

1. Verifica que la rutina sigue activada (defensive — el switch puede haber cambiado entre programación y disparo del pre-aviso).
2. Verifica que no haya una rutina en estado `Running` o `WaitingTurn` (defensive — si el usuario está aún en la rutina anterior, el pre-aviso es ruido).
3. Emite la notificación al canal `routines_prewarning`.

## Notification channel

```kotlin
NotificationChannel(
    "routines_prewarning",
    "Pre-avisos de rutinas",
    IMPORTANCE_DEFAULT
).apply {
    description = "Aviso 10 min antes de cada rutina del día"
    enableVibration(false)
    setSound(null, null)  // sin sonido extra; respeta el ringtone default del usuario para IMPORTANCE_DEFAULT
}
```

> **Nota técnica**: `IMPORTANCE_DEFAULT` permite que el usuario configure si la notif suena (via Android Settings del canal). El usuario puede silenciarlas si las encuentra molestas — coherente con filosofía "sin culpa".

## Notification content

```kotlin
NotificationCompat.Builder(context, "routines_prewarning")
    .setContentTitle("En 10 min empieza ${routine.name}")
    .setContentText("Toca para abrir Cauce.")
    .setSmallIcon(R.drawable.ic_routine_prewarning)  // ícono custom (vector simple)
    .setContentIntent(pendingIntentToNowScreen)
    .setAutoCancel(true)
    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    .build()
```

## PendingIntent target

Tap en la notif → abre la app en la pantalla "Ahora" (no full-screen):

```kotlin
val intent = Intent(context, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    putExtra(MainActivity.EXTRA_DESTINATION, "now")
}
PendingIntent.getActivity(
    context,
    RoutineAlarmIds.idFor(routine.id, AlarmKind.PREWARNING) + 100_000,  // offset para no colisionar con la PI del broadcast
    intent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
```

## Texto exacto

| Rutina | Texto del pre-aviso |
|---|---|
| Mediodía | "En 10 min empieza Mediodía" |
| Caminata | "En 10 min empieza Caminata" |
| Cena | "En 10 min empieza Cena" |
| Nocturna | "En 10 min empieza Nocturna" |

(Matutina: no aplica)

## Edge cases

- **Rutina desactivada entre programación y disparo del pre-aviso**: `NotifyPrewarningUseCase` verifica `routineRepository.isEnabled(id)` → si false, no emite la notif.
- **Hay rutina Running cuando dispara el pre-aviso**: no se emite. La notif "esperando" (de la superposición) tomará protagonismo cuando llegue la hora real.
- **Doble disparo** (dispositivo arrancó en la ventana del pre-aviso después de un reboot): el sistema de canales hace dedup automático si el `notification.id` es el mismo — usamos `RoutineAlarmIds.idFor(routine.id, AlarmKind.PREWARNING)` como notification id, garantizando dedup.

## Cancelación

Cuando el usuario desactiva una rutina desde la Lista:

1. `ToggleRoutineEnabledUseCase.execute(routineId, enabled=false)` → 
2. `ReprogramAllAlarmsUseCase.execute()` → 
3. Para cada rutina inactiva: `AlarmManager.cancel(pendingIntentForTrigger(routine))` + `cancel(pendingIntentForPrewarning(routine))`.

Si ya hay un pre-aviso emitido (en la barra de notif) cuando se desactiva la rutina, se cancela también via `NotificationManagerCompat.cancel(notifId)`.
