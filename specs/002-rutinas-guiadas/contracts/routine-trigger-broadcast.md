# Contract — AlarmTriggerReceiver (extended)

**Layer**: data/scheduler

**Reused from feature 001**: `AlarmTriggerReceiver`, `AlarmActions`. Feature 002 los **extiende** para distinguir entre disparo de rutina y pre-aviso.

## Acciones aceptadas

Definidas en `AlarmActions.kt`:

```kotlin
object AlarmActions {
    const val ACTION_TEST_ALARM = "com.tioben08.cue.action.TEST_ALARM"           // feature 001, mantenida
    const val ACTION_ROUTINE_TRIGGER = "com.tioben08.cue.action.ROUTINE_TRIGGER"  // NEW feature 002
    const val ACTION_PREWARNING = "com.tioben08.cue.action.PREWARNING"            // NEW feature 002

    const val EXTRA_ROUTINE_ID = "extra.routine_id"  // Long, RoutineId.value
    const val EXTRA_TRIGGERED_AT = "extra.triggered_at"  // Long, epoch millis del disparo programado
}
```

## Manifest declaration

```xml
<receiver
    android:name=".data.scheduler.AlarmTriggerReceiver"
    android:exported="false"
    android:directBootAware="true">
    <intent-filter>
        <action android:name="com.tioben08.cue.action.TEST_ALARM" />
        <action android:name="com.tioben08.cue.action.ROUTINE_TRIGGER" />
        <action android:name="com.tioben08.cue.action.PREWARNING" />
    </intent-filter>
</receiver>
```

`directBootAware=true` permite que las alarmas disparen pre-unlock (importante para la rutina matutina si el dispositivo arranca recién encendido).

## Receiver behavior

```kotlin
class AlarmTriggerReceiver : BroadcastReceiver() {
    @Inject lateinit var shouldFireRoutineNow: ShouldFireRoutineNowUseCase
    @Inject lateinit var notifyPrewarning: NotifyPrewarningUseCase

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TEST_ALARM -> handleTestAlarm(context, intent)  // feature 001, unchanged
            ACTION_ROUTINE_TRIGGER -> handleRoutineTrigger(context, intent)
            ACTION_PREWARNING -> handlePrewarning(context, intent)
        }
    }

    private fun handleRoutineTrigger(context: Context, intent: Intent) {
        val routineId = RoutineId(intent.getLongExtra(EXTRA_ROUTINE_ID, -1))
        val triggeredAt = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_TRIGGERED_AT, 0))

        // Ventana de tolerancia de 15 min para reboot (FR-021a, ADR-016)
        if (!shouldFireRoutineNow.execute(routineId, triggeredAt)) {
            // Más de 15 min de retraso: marcar Lost y reprogramar para mañana
            return
        }

        // Start AlarmRingService con la acción ACTION_START_ROUTINE
        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START_ROUTINE
            putExtra(EXTRA_ROUTINE_ID, routineId.value)
            putExtra(EXTRA_TRIGGERED_AT, triggeredAt.toEpochMilli())
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private fun handlePrewarning(context: Context, intent: Intent) {
        val routineId = RoutineId(intent.getLongExtra(EXTRA_ROUTINE_ID, -1))
        notifyPrewarning.execute(routineId)
    }
}
```

## Side effects esperados

- **`ACTION_ROUTINE_TRIGGER`**: invoca `ShouldFireRoutineNowUseCase` para decidir si dispara (ventana 15 min). Si sí, arranca `AlarmRingService` con `ACTION_START_ROUTINE`. Si no, marca la execution como Lost y reprograma.
- **`ACTION_PREWARNING`**: emite una notificación normal (canal `routines_prewarning`, `IMPORTANCE_DEFAULT`) con el texto "En 10 min empieza [Rutina]". Tap → abre app en "Ahora".
- **`ACTION_TEST_ALARM`** (legacy de feature 001): mantenida por compatibilidad con tests existentes pero **no usada en feature 002**. Pendiente decisión de eliminación en feature 002 tasks (ver Constitution Principle VI — entrega limpia). Probablemente se elimina.

## PendingIntent shape

Cuando `AndroidRoutineScheduler.schedule(routine)` programa las alarmas, genera dos PendingIntents (uno por trigger, uno por prewarning):

```kotlin
fun pendingIntentForTrigger(routine: Routine): PendingIntent {
    val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
        action = ACTION_ROUTINE_TRIGGER
        putExtra(EXTRA_ROUTINE_ID, routine.id.value)
        putExtra(EXTRA_TRIGGERED_AT, /* triggerTime para hoy o mañana */)
    }
    return PendingIntent.getBroadcast(
        context,
        RoutineAlarmIds.idFor(routine.id, AlarmKind.TRIGGER),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            or PendingIntents.modeBackgroundActivityStartAllowed()  // ADR-005
    )
}

fun pendingIntentForPrewarning(routine: Routine): PendingIntent {
    val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
        action = ACTION_PREWARNING
        putExtra(EXTRA_ROUTINE_ID, routine.id.value)
    }
    return PendingIntent.getBroadcast(
        context,
        RoutineAlarmIds.idFor(routine.id, AlarmKind.PREWARNING),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
```

## Edge cases

- **Sin extras válidos** (ej. routineId=-1): receiver loguea warning y retorna sin efecto.
- **Disparo en pre-unlock (directBoot)**: receiver tiene acceso a Room via `createDeviceProtectedStorageContext()`. UseCase `ShouldFireRoutineNowUseCase` debe ser directBoot-safe (no toca SharedPreferences que se cifran post-unlock).
- **Doble disparo de la misma alarma**: improbable pero defensible — el `startExecution` del repo verifica con `(routineId, scheduledForDay) UNIQUE` y rechaza el segundo.
