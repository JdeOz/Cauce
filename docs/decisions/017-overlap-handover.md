# ADR-017: Handover de rutinas superpuestas

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

Dos rutinas pueden caer en horarios cercanos. Por ejemplo, Caminata (17:30, ~2h 30min) puede seguir activa cuando dispara Cena (21:00). El spec define que la rutina nueva NO toma pantalla — espera con una notificación, y entra solo cuando la anterior termina. Si pasan más de 30 min sin que el usuario cierre la anterior, la nueva se pierde y se reprograma para mañana.

Esto requiere: una representación del "esperando turno", un mecanismo de timeout para el límite de 30 min, y un handover automático cuando la rutina bloqueante termina.

## Decisión

La rutina nueva (B) que dispara durante una A `Running` se persiste con `state = WaitingTurn` y `waiting_since = now`. Se emite una notificación silenciosa al canal `routines_waiting` con el texto "[B] esperando — termina o cierra la actual".

Un `OverlapTimeoutWorker` (WorkManager `OneTimeWorkRequest`) se programa para `waiting_since + 30.minutes`. Cuando dispara:
- Si B sigue en `WaitingTurn`: transición a `Lost`, cancela notif "esperando", emite notif silenciosa "[B] no entró hoy. Mañana vuelve a su hora.", reprograma B para mañana.
- Si B ya está `Running` (porque A se cerró antes): no-op.

Cuando A pasa a `Completed`/`Abandoned`, el UseCase responsable (`CompleteRoutineUseCase` o `AbandonRoutineUseCase`) verifica si hay una B en `WaitingTurn`. Si la hay, llama a `ExecutionRepository.promoteWaitingToRunning(B)` y arranca `AlarmRingService` con B.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Cola FIFO de rutinas pendientes | Soporta triple/cuádruple superposición | YAGNI — 5 rutinas con horas dispersas hacen 3+ superposición despreciable | Rechazada |
| AlarmManager para el timeout de 30 min | Consistente con el resto del scheduling | Gasta slot de alarma exacta para algo que no es exacto (30 min ± 2 min es OK) | Rechazada |
| Bloquear el disparo de B hasta que A termine | Sin notif "esperando", UX más simple | Viola visibilidad del estado — el usuario no ve B esperando | Rechazada |
| `WaitingTurn` state + WorkManager `OneTimeWorkRequest` para timeout | Persiste, sobrevive a kill, programable | WorkManager tiene latencia ±5 min para jobs cortos (aceptable acá) | **Elegida** |

## Razones

1. **Visibilidad del estado**. El usuario debe saber que B está esperando — la notif silenciosa lo comunica sin presionar. Bloquear el disparo invisible viola el principio TDAH "visibilidad permanente".
2. **WorkManager es la API correcta para timeouts no exactos**. ±5 min de variación en 30 min de espera es invisible al usuario. El servicio sobrevive a procesos kill, reboot, doze.
3. **Handover sincrónico en el UseCase de cierre**. Sin race condition: cuando A pasa a Completed, en la misma coroutine atómica el repo busca B y la promueve. Cero latencia perceptible.
4. **Tercera superposición despreciable**. Caminata (17:30, 2h30m) → Cena (21:00) → Nocturna (23:30) son los más cercanos. Para que las 3 se solapen en un solo evento, Caminata tendría que durar >4h (no por design). Bug perceptible: 0%.

## Consecuencias

### Positivas
- Sin pérdida silenciosa de rutinas — siempre hay una notif visible (esperando o lost).
- Handover instantáneo cuando A cierra (no espera al worker).
- Sobrevive a reboots durante la espera: `WaitingTurn` persiste; al reanudar, el worker re-evalúa el timeout.

### Negativas
- Si A se cierra muy cerca del límite de 30 min, hay una pequeña race: el worker podría disparar antes de detectar el handover ya hecho. Mitigación: el worker verifica `state` actual en cada ejecución y hace no-op si ya está `Running`.
- Si hay 3 rutinas que disparan en cascada (A `Running`, B llega a `WaitingTurn`, C llega a... ¿qué?), la 3a se rechaza (warning en log) y se reprograma para mañana directo, sin pasar por WaitingTurn. Documentado como edge case rare.

### Neutrales
- El canal de notif `routines_waiting` es nuevo. `IMPORTANCE_LOW`, sin sonido. Permite al usuario silenciarlo si lo encuentra molesto.

## Implementación

```kotlin
// domain/usecases/StartRoutineUseCase.kt
class StartRoutineUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
    private val notifyWaiting: NotifyWaitingUseCase,
    private val workManager: WorkManager,
    private val clock: ClockProvider,
) {
    suspend fun execute(routineId: RoutineId) {
        val now = clock.now()
        val activeExecution = executionRepository.getActiveExecution()
        if (activeExecution != null) {
            // Hay otra Running: ir a WaitingTurn
            val waitingId = executionRepository.startWaitingExecution(routineId, requestedAt = now)
            notifyWaiting.show(routineId)
            scheduleOverlapTimeout(waitingId, deadline = now.plus(Duration.ofMinutes(30)))
        } else {
            val executionId = executionRepository.startExecution(routineId, triggeredAt = now)
            // ... arranque del service, etc.
        }
    }

    private fun scheduleOverlapTimeout(executionId: ExecutionId, deadline: Instant) {
        val delay = Duration.between(clock.now(), deadline)
        val work = OneTimeWorkRequestBuilder<OverlapTimeoutWorker>()
            .setInputData(workDataOf("execution_id" to executionId.value))
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .addTag("overlap_timeout_${executionId.value}")
            .build()
        workManager.enqueue(work)
    }
}

// data/scheduler/OverlapTimeoutWorker.kt
class OverlapTimeoutWorker(...) : CoroutineWorker(...) {
    override suspend fun doWork(): Result {
        val executionId = ExecutionId(inputData.getLong("execution_id", -1))
        val execution = executionRepository.getById(executionId) ?: return Result.success()
        if (execution.state == ExecutionState.WaitingTurn) {
            loseRoutineByOverlap.execute(executionId)
        }
        return Result.success()
    }
}
```

## Referencias

- [WorkManager - One-time work](https://developer.android.com/reference/androidx/work/OneTimeWorkRequest)
- ADRs relacionadas: `@016-routine-state-machine.md`, `@001-scheduling-setalarmclock.md`
- Spec: FR-022 a FR-024a
- Research: `research.md` R5
