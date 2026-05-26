# Contract: `AlarmRingService`

`ForegroundService` que ejecuta la alarma — reproduce audio, vibra, mantiene wake lock, lanza la `AlarmRingActivity`, y mantiene una notificación visible mientras la alarma esté activa.

## Tipo

`android.app.Service` con `foregroundServiceType="systemExempted"` declarado en manifest (ADR-002).

## Manifest

```xml
<service
    android:name=".data.ringer.AlarmRingService"
    android:exported="false"
    android:foregroundServiceType="systemExempted"
    android:directBootAware="true" />
```

## Intent Actions

Constantes en `data/scheduler/AlarmActions.kt`:

```kotlin
object AlarmActions {
    const val ACTION_RING = "com.tioben08.cue.action.RING"
    const val ACTION_DISMISS = "com.tioben08.cue.action.DISMISS"
}
```

| Action | Source | Comportamiento |
|---|---|---|
| `ACTION_RING` | `AlarmTriggerReceiver` tras recibir un broadcast `TRIGGER_ALARM`. | Inicia audio, vibración, wake lock, lanza Activity, muestra notificación. Si el service ya está en `RUNNING` → no-op. |
| `ACTION_DISMISS` | `AlarmRingActivity` al pulsar el botón Aceptar, o la propia Activity al destruirse anómalamente. | Detiene audio y vibración, libera wake lock, quita notificación, llama `stopSelf()`. |

## Lifecycle

### Inicio (`ACTION_RING`)

```
onStartCommand(ACTION_RING, extras):
  if isRunning: return START_NOT_STICKY  // idempotencia (FR-016)

  isRunning = true

  1. Crear canal de notificación "alarm_ring" si no existe (idempotente).
  2. Construir notificación (ver R6 en research.md).
  3. startForeground(NOTIF_ID, notification, FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
  4. Adquirir PARTIAL_WAKE_LOCK con tag "Cue:AlarmRing", sin timeout.
  5. AlarmRinger.start(toneUri = RingtoneManager.getDefaultUri(TYPE_ALARM) o fallback)
       - MediaPlayer con AudioAttributes(USAGE_ALARM, CONTENT_TYPE_SONIFICATION), isLooping = true, prepare + start
  6. Vibrator.vibrate(VibrationEffect.createWaveform([0, 800, 400], repeat = 1))
  7. context.startActivity(
        Intent(context, AlarmRingActivity::class).apply { addFlags(FLAG_ACTIVITY_NEW_TASK) }
          .putExtra("alarm.label", labelFromExtras)
          .putExtra("alarm.dismissMethod.kind", kindFromExtras),
        ActivityOptions.makeBasic()
          .setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
          .toBundle()
     )
  return START_NOT_STICKY  // si el sistema mata el service, no relanzarlo automáticamente
```

### Apagado (`ACTION_DISMISS`)

```
onStartCommand(ACTION_DISMISS, _):
  releaseResources()  // ver abajo
  stopForeground(STOP_FOREGROUND_REMOVE)
  stopSelf()
  return START_NOT_STICKY
```

### `onDestroy()`

```
onDestroy():
  releaseResources()  // safety net: si stopSelf no pasó por ACTION_DISMISS
  super.onDestroy()
```

### `releaseResources()` (método privado)

```
releaseResources():
  isRunning = false
  AlarmRinger.stop()       // MediaPlayer.stop().release()
  Vibrator.cancel()
  wakeLock?.let { if (it.isHeld) it.release() }
  // Todas las operaciones envueltas en try/catch — un fallo en una NO debe impedir las siguientes
```

## Estados

| Estado | isRunning | Audio | Vibración | Wake lock | Notif | Activity |
|---|---|---|---|---|---|---|
| `IDLE` (service no instanciado) | `false` | apagado | apagada | liberado | no mostrada | cerrada |
| `RUNNING` | `true` | reproduciendo (loop) | activa (waveform repeat) | adquirido | visible | visible |

Transiciones:
- `IDLE` → `RUNNING`: por `ACTION_RING`.
- `RUNNING` → `IDLE`: por `ACTION_DISMISS` o `onDestroy` (system killed).
- `RUNNING` → `RUNNING`: re-trigger en estado `RUNNING` se descarta silenciosamente (idempotencia).

## Inyección Hilt

```kotlin
@AndroidEntryPoint
class AlarmRingService : Service() {
    @Inject lateinit var alarmRinger: AlarmRinger
    @Inject lateinit var vibrator: Vibrator     // Provided by RingerModule
    @Inject lateinit var powerManager: PowerManager
    @Inject lateinit var notificationManager: NotificationManager
    @Inject lateinit var pendingIntents: PendingIntents
    ...
}
```

`RingerModule` (di/) provee `Vibrator`, `PowerManager`, `NotificationManager` desde el `@ApplicationContext`. `AlarmRinger` se inyecta como `@Singleton` (un solo cliente del MediaPlayer; el service es el único consumidor en este spike).

## Garantías

1. **Single instance** (FR-016): el flag `companion object isRunning` impide segunda invocación útil. Service de Android es single-instance por default, pero el flag protege contra trigger duplicado entre `onStartCommand` calls.
2. **Cleanup completo**: `releaseResources()` se invoca en ambos paths (`ACTION_DISMISS` y `onDestroy`). Wake lock se libera siempre (chequeado con `isHeld`).
3. **No throw al sistema**: cada operación de cleanup en try/catch independiente. Un fallo en `MediaPlayer.stop()` no impide `Vibrator.cancel()` ni la liberación del wake lock.

## Tests

- **Instrumentado** (`AlarmRingServiceTest`):
  - Iniciar service con `ACTION_RING` y verificar que `isRunning == true` dentro de un timeout.
  - Enviar `ACTION_DISMISS` y verificar que `isRunning == false` y el service ya no está en foreground.
  - Re-entrancia: dos `ACTION_RING` seguidos no crashean.
- **Manual**: verificable solo en device físico — la cadena completa audio + vibración + lock screen sólo se valida ahí (criterio SC-001 del spec).

## Errores y degradación

| Error | Acción | Resultado |
|---|---|---|
| `MediaPlayer.setDataSource` lanza `IOException` con default URI | Caer al fallback `R.raw.default_alarm` | Audio sigue sonando, con el fallback |
| `MediaPlayer.setDataSource` también falla con fallback | Log error; continuar sin audio | Alarma muestra pantalla + vibra + wake lock pero silenciosa |
| `Vibrator.vibrate` falla (hardware ausente) | Log error; continuar | Alarma sin vibración (no aplicable en POCO F5) |
| Sistema killea el service entre `RING` y la Activity launch | Service no relanzado (START_NOT_STICKY); usuario ve notificación con `fullScreenIntent` | Alarma se ve por la notificación; al tocarla, abre la Activity |
