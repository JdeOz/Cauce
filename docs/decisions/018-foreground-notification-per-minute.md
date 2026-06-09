# ADR-018: Notificación persistente del foreground service actualiza cada 60s

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

Mientras una rutina está `Running`, el `AlarmRingService` mantiene una notificación persistente que muestra: nombre de la rutina, paso actual ("Paso 6 de 12: Lavar dientes"), y tiempo restante del paso. La pregunta es con qué frecuencia actualizar el contenido de la notif.

Trade-off: granularidad fina (cada segundo) vs consumo de batería + posible throttling del sistema. Una rutina larga (Caminata, 2h 30min) podría hacer ~9000 updates si fuera por segundo.

## Decisión

La notificación persistente se actualiza **cada 60 segundos** durante la rutina activa, salvo cuando el usuario realiza una acción (advance step, skip step, postpone step), en cuyo caso la notif se actualiza inmediatamente. El loop de actualización corre en un coroutine en el scope del service (`serviceScope.launch { while (isActive) { updateNotif(); delay(60_000) } }`).

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Update cada 1 segundo | Granularidad máxima | Drena batería, throttling potencial, sin valor perceptible en una notif | Rechazada |
| Update cada 1 minuto | Balance razonable; reduce drain ~60x; perceptible al usuario | El reloj de la notif "atrasa" hasta 59s | **Elegida** |
| Update cada 5 minutos | Drain mínimo | "Cuánto falta" se vuelve impreciso en pasos cortos (ej. 1 min) | Rechazada |
| No actualizar el timer en la notif (solo en pantalla) | Drain cero | Pierde feedback de progreso para el usuario que no está mirando la pantalla | Rechazada |
| `NotificationCompat.setUsesChronometer(true)` que cuenta automáticamente | Cero coroutine custom | Chronometer cuenta hacia arriba (transcurrido), no abajo (restante); invertir el visual es más confuso que implementarlo manual | Rechazada |

## Razones

1. **Perceptual JND** (just-noticeable difference) en un timer de minutos. Si quedan 4 minutos, ver "4 min", "3 min", "2 min", "1 min" en secuencia es suficiente. Ver "3:59", "3:58", "3:57"... no aporta valor en una notif de barra de notificaciones.
2. **Battery friendly**. ~150 updates en una Caminata de 2.5h vs ~9000 si fuera por segundo. Diferencia de orden de magnitud.
3. **Compatible con Doze**. Update cada 60s respeta los maintenance windows del sistema mientras la rutina activa mantiene `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` sosteniendo wakelock.
4. **Cuando el usuario interactúa, update inmediato**. La latencia de la notif no afecta UX en el momento crítico (tap "Ya lo hice").

## Consecuencias

### Positivas
- Battery drain reducido vs implementación naïve.
- Service simple: 1 coroutine, 1 delay, sin work batching complejo.
- Inmediato feedback en advance step (notif se actualiza tan pronto el repo emite).

### Negativas
- En la primera vista de la notif, el tiempo restante puede estar hasta 59s atrasado vs el reloj real. Mitigación: el tap actualiza inmediato; la pantalla principal muestra el real-time.
- Si Android decide throttling cuando la pantalla está apagada por mucho tiempo, el update de 60s puede deslizarse a 90-120s. No bloquea funcionalidad.

### Neutrales
- El usuario podría notar la discrepancia si compara pantalla vs notif al mismo tiempo. Resuelto con un tap rápido a la notif → la pantalla "Ahora" siempre es la fuente de verdad granular.

## Implementación

```kotlin
// data/ringer/AlarmRingService.kt
private fun startNotificationUpdater() {
    serviceScope.launch {
        executionRepository.observeActiveExecution()
            .collectLatest { snapshot ->
                if (snapshot == null) return@collectLatest
                while (isActive) {
                    val notification = buildRunningNotification(snapshot, clock.now())
                    notificationManager.notify(NOTIF_ID_RUNNING, notification)
                    delay(60_000L)  // 60s
                }
            }
    }
}

private fun buildRunningNotification(
    snapshot: ActiveExecutionSnapshot,
    now: Instant,
): Notification {
    val remaining = computeStepTimer(
        stepDuration = snapshot.currentStep.duration,
        startedAt = snapshot.stepStartedAt,
        now = now,
    ).remaining
    val remainingFmt = formatRemainingMmSs(remaining)  // "01:23" o "—" si expired
    return NotificationCompat.Builder(this, "routines_running")
        .setContentTitle(snapshot.routine.name)
        .setContentText("Paso ${snapshot.currentStepOrder} de ${snapshot.totalSteps}: ${snapshot.currentStep.title}")
        .setStyle(NotificationCompat.BigTextStyle().bigText(
            "${snapshot.currentStep.title}\n$remainingFmt restante"
        ))
        .setSmallIcon(R.drawable.ic_routine_running)
        .setOngoing(true)  // persistente, no swipeable
        .setContentIntent(pendingIntentToRoutineRun(snapshot.executionId))
        .build()
}
```

## Referencias

- [Foreground services - Android Developers](https://developer.android.com/guide/components/foreground-services)
- [Doze and App Standby](https://developer.android.com/training/monitoring-device-state/doze-standby)
- Spec: FR-025, FR-026
- Research: `research.md` R6
