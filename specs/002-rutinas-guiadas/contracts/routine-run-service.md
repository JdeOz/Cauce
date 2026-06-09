# Contract — AlarmRingService ↔ RoutineRunActivity

**Layer**: data/ringer + presentation/routine/run

**Reused from feature 001**: `AlarmRingService` (extendido), `AlarmRinger` (sin cambios), `PendingIntents` (sin cambios).

**New for feature 002**: `RoutineForegroundNotification`, `RoutineRunActivity` (sustituye a `AlarmRingActivity`).

## Responsabilidad del Service

`AlarmRingService` se mantiene como `ForegroundService` de tipo `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` (declarado en manifest). Su contrato evoluciona de "sonar para una alarma única" a "ser el host de la rutina activa mientras esté corriendo".

### Inputs del Service

| Source | Action | Extras | Effect |
|---|---|---|---|
| `AlarmTriggerReceiver` | `ACTION_START_ROUTINE` | `EXTRA_ROUTINE_ID: Long`, `EXTRA_TRIGGERED_AT: Long` | Inicia el service en foreground, crea `RoutineExecution(state=Running)`, lanza `RoutineRunActivity` vía PendingIntent con BAL opt-in. Si ya hay una execution Running, en lugar de start, crea WaitingTurn y emite notif "esperando" (sin start del service para esa segunda rutina). |
| `RoutineRunActivity` | `ACTION_DISMISS_REQUEST` (vía bound service o `LocalBroadcast`) | `EXTRA_DISMISS_METHOD: DismissMethod` | Notifica al service que el usuario completó/saltó/abandonó. Service actualiza notif y, si rutina completa, hace `stopForeground(STOP_FOREGROUND_REMOVE)` + `stopSelf()`. |
| `RoutineRunViewModel` | step advance / skip / postpone (vía repository → flow) | (no Intent; el service observa el repository) | Service actualiza notif al detectar cambio en `executionRepository.observeActiveExecution()`. |

### Outputs del Service

| Channel | Trigger | Content |
|---|---|---|
| Foreground notification (`routines_running` channel, `IMPORTANCE_LOW`) | While `state==Running` | Title: `routine.name`. Text: `"Paso X de Y: <step.title>"`. Big text: `"<step.title>\n<remaining mm:ss>"`. Tap action: `PendingIntent` → `RoutineRunActivity` (resume). Update period: cada 60s (ADR-018). |
| Audio playback (`AlarmRinger`) | Al iniciar, una sola vez por execution | Tono de alarma del sistema (URI configurable post-MVP, por ahora `RingtoneManager.getDefaultUri(TYPE_ALARM)`). |
| Vibration | Al iniciar, pattern = `[0, 1000, 500, 1000, 500]`, repeat = 0 | (no se repite durante toda la rutina; solo al disparar) |
| Wake lock | `PowerManager.WakeLock(PARTIAL_WAKE_LOCK)` while Running | Liberado en `onDestroy` o cuando `state` deja de ser Running |

### Lifecycle

```
onCreate:
    crear notif channels (routines_running, routines_prewarning, routines_waiting, routines_lost)
    crear wake lock
    inject AlarmRinger, ExecutionRepository, RoutineRepository, NotificationManager

onStartCommand(ACTION_START_ROUTINE):
    if (executionRepository.hasRunning()) {
        executionRepository.createWaitingTurn(routineId)
        showWaitingNotification(routineId)
        return START_NOT_STICKY  // este start no mantiene el service vivo solo por la waiting
    }
    val execution = executionRepository.startExecution(routineId, triggeredAt)
    startForeground(NOTIFICATION_ID_RUNNING, buildRunningNotification(execution))
    acquireWakeLock()
    alarmRinger.start()
    launchRoutineRunActivity(routineId)
    startNotificationUpdater()  // coroutine que actualiza notif cada 60s
    return START_REDELIVER_INTENT

onStartCommand(ACTION_DISMISS_REQUEST):
    when (dismissMethod) {
        ButtonDismiss -> alarmRinger.stop()  // pero el service sigue vivo hasta completar todos los pasos
        // futuras: QrScan, MathProblem
    }
    // No para el service aquí; lo para cuando el repo emite COMPLETED/ABANDONED.

onDestroy:
    notificationUpdater.cancel()
    alarmRinger.stop()
    wakeLock.release()
```

### Errores y edge cases

- Si `executionRepository.startExecution` falla (raro), el service hace `stopSelf()` y registra un log error. No reintenta.
- Si la app está en directBoot (pre-unlock) cuando el service inicia, usa `createDeviceProtectedStorageContext()` para Room.
- Si el dispositivo se queda sin batería durante la rutina, al rebootear `BootCompletedReceiver` evalúa si la execution debe reanudarse (ver R4).

## Responsabilidad de la Activity

`RoutineRunActivity` es la pantalla full-screen que el usuario ve durante una rutina activa.

### Manifest declaration

```xml
<activity
    android:name=".presentation.routine.run.RoutineRunActivity"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    android:exported="false"
    android:launchMode="singleTop"
    android:taskAffinity=""
    android:excludeFromRecents="true"
    android:theme="@style/Theme.Cauce.FullScreenRoutine" />
```

### Inputs

| Source | Action | Extras | Effect |
|---|---|---|---|
| `AlarmRingService` | (PendingIntent con BAL opt-in) | `EXTRA_ROUTINE_ID: Long`, `EXTRA_EXECUTION_ID: Long` | Activity se lanza, ViewModel se subscribe al `executionRepository.observeActiveExecution()` |
| User tap "Ya lo hice" | (composable callback) | — | `RoutineRunViewModel.advanceStep()` → `AdvanceStepUseCase.execute(executionId)` |
| User tap "Saltar paso" | (composable callback) | — | `RoutineRunViewModel.skipStep()` → `SkipStepUseCase.execute(executionId)` |
| User tap "Posponer paso" + selecciona +5/+10 | (composable callback) | `PostponeOption` | `RoutineRunViewModel.postponeStep(option)` → `PostponeStepUseCase.execute(executionId, option)`. Activity finishes (la notif del posponer es la siguiente entrada). |
| User presses back | onBackPressed | — | Activity `moveTaskToBack(true)` (NO finish). Rutina sigue Running (FR-026a). |
| User taps notif persistente | (intent fired by system) | `EXTRA_EXECUTION_ID` | Activity se relanza en singleTop, resume al paso actual |

### State emission (UI)

```kotlin
data class RoutineRunUiState(
    val routine: Routine,
    val currentStep: Step,
    val currentStepOrder: Int,
    val totalSteps: Int,
    val stepStartedAt: Instant,  // para cálculo wall-time
    val stepDuration: Duration,
    val stepRemaining: Duration,  // recalculado en cada tick
    val isLastStep: Boolean,
    val isCurrentStepOptional: Boolean,
    val canPostpone: Boolean,  // false si ya se pospuso el paso máximo (post-MVP: límite)
)
```

ViewModel combina `executionRepository.observeActiveExecution()` + `routineRepository.getRoutine(routineId)` + un `tickerFlow(period = 1.second)` para emitir `stepRemaining` actualizado.

### Errors / edge cases

- Si al lanzarse la Activity no hay execution Running (caso edge: service cleanup race), Activity finishes immediately.
- Si la execution transiciona a Completed durante la sesión, Activity navega a `RoutineCompletedScreen` (composable, no Activity nueva).
- Si la execution transiciona a Abandoned, Activity finishes.

## Contrato resumido (single source of truth)

| Quién decide qué | Fuente de verdad |
|---|---|
| ¿Cuál es la rutina actual y su paso? | `ExecutionRepository.observeActiveExecution()` (Room) |
| ¿Cuánto tiempo queda del paso? | UI calcula `triggerTime - now()`, donde `triggerTime = stepStartedAt + stepDuration` |
| ¿La notif y la pantalla muestran lo mismo? | Sí — ambos consumen el mismo `RoutineExecution` del repo |
| ¿Quién decide cuando la rutina termina? | `AdvanceStepUseCase` cuando `isLastStep == true`, o `AbandonRoutineUseCase` en timeout |
| ¿Quién para el service? | El propio service observa el repo y se para cuando `state ∉ {Running, WaitingTurn}` |
