# Contract: `AlarmTriggerReceiver`

Receptor de broadcast que recibe la intención "dispara una alarma ahora" y delega al `AlarmRingService`. Este contrato vale para **este spike y la feature 2 (scheduling)** — la única diferencia entre ambas es quién emite el broadcast: el botón del usuario hoy, `AlarmManager` mañana.

## Intent Action

```
com.tioben08.cue.action.TRIGGER_ALARM
```

Constante en `data/scheduler/AlarmActions.kt`:
```kotlin
object AlarmActions {
    const val ACTION_TRIGGER_ALARM = "com.tioben08.cue.action.TRIGGER_ALARM"
    // ... otras constantes para feature 2
}
```

## Extras (Bundle)

| Key | Tipo | Required | Descripción | Default si ausente |
|---|---|---|---|---|
| `alarm.id` | `Long` | Sí | Identificador de la alarma. En el spike: hardcoded `0L`. En feature 2: ID de Room. | (n/a — required) |
| `alarm.label` | `String` | No | Label a mostrar en la `AlarmRingActivity`. | `"Alarma de prueba"` |
| `alarm.dismissMethod.kind` | `String` | No | Discriminador de la variante de `DismissMethod` (`"ButtonTap"`, futuro `"QrScan"`, etc.). | `"ButtonTap"` |
| `alarm.dismissMethod.payload` | `String` | No | JSON serializado de los parámetros de la variante. En spike: `null` (ButtonTap no tiene parámetros). | `null` |

## Emisores autorizados

- **Spike (esta feature)**: `MainViewModel.onTriggerPressed()` envía el broadcast con `setPackage(packageName)` para garantizar entrega explícita sólo a `AlarmTriggerReceiver` de Cue.
- **Feature 2 (futuro)**: `AlarmScheduler.schedule(alarm, triggerAtMillis)` construye un `PendingIntent.getBroadcast` apuntando a este Receiver y lo registra en `AlarmManager.setAlarmClock(...)`. Cuando llegue la hora, el sistema dispara el mismo broadcast con los mismos extras.

## Receptor

`com.tioben08.cue.data.scheduler.AlarmTriggerReceiver`

Manifest:
```xml
<receiver
    android:name=".data.scheduler.AlarmTriggerReceiver"
    android:exported="false"
    android:directBootAware="true">
    <intent-filter>
        <action android:name="com.tioben08.cue.action.TRIGGER_ALARM" />
    </intent-filter>
</receiver>
```

- `exported="false"`: sólo broadcasts internos (con `setPackage` o desde `AlarmManager` programado por la app).
- `directBootAware="true"`: preparación para feature 2 (re-arme tras boot, antes de unlock).

## Comportamiento esperado

```
onReceive(context, intent):
  1. Verificar action == ACTION_TRIGGER_ALARM. Si no, return.
  2. Si AlarmRingService.isRunning == true → log y return (FR-016 idempotencia).
  3. Extraer extras (con defaults).
  4. Construir intent al AlarmRingService con action ACTION_RING + extras propagados.
  5. context.startForegroundService(serviceIntent).
  6. return (no bloquea más de unos pocos ms).
```

**Garantías**:
- Retorno en < 100 ms (recomendación de Android para `BroadcastReceiver.onReceive`).
- No lanza excepciones al consumidor — todo error de extras se loguea y degrada al default razonable.

**No-garantías**:
- No espera a que el service termine `startForeground`. Si el service falla en iniciar (caso patológico Android 12+ por restricciones), el error lo registra el service, no el receiver.

## Tests

- **Instrumentado** (`AlarmTriggerReceiverTest`): enviar broadcast con `LocalBroadcastManager`-equivalente (`context.sendBroadcast` + `setPackage`), verificar que `AlarmRingService.isRunning` cambia a `true` dentro de un timeout razonable.
- **Idempotencia**: enviar dos broadcasts seguidos con < 100 ms entre ellos, verificar que sólo un service-start ocurrió.
