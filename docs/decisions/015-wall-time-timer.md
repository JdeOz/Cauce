# ADR-015: Timer del paso en wall-time real (persistiendo `startedAt`)

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

El timer del paso de una rutina debe contar el tiempo restante. En el clarify (sesión 2026-06-09, Q4), el usuario eligió **wall-time real**: el timer cuenta tiempo del reloj, independientemente de si la app está en foreground, background, o si la pantalla está apagada. La mayoría de los pasos se ejecutan con la app no visible (paseo, ducha, cocinar).

La implementación naïve sería persistir `remaining: Duration` y decrementar en un coroutine cada segundo. Esto **viola wall-time** tan pronto el coroutine se pausa (background sin service activo, reboot, kill).

## Decisión

Se persiste en Room el campo `step_executions.started_at: Long` (epoch millis del momento en que el paso se volvió "el paso actual"). La UI calcula `remaining = (step.duration.inWholeMilliseconds) - (System.currentTimeMillis() - startedAt)` y muestra `max(0L, remaining)`. La notificación persistente del foreground service hace el mismo cálculo, garantizando consistencia.

Cuando `remaining == 0`, el timer queda fijo en 00:00 con cambio visual sutil (color → `colorScheme.tertiary` o un suave pulse). **No** se pasa a negativo. **No** se avanza el paso automáticamente.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Persistir `remaining` y decrementar cada tick | Lógica simple | Viola wall-time tras background; crash en reboot; rompe el contrato del usuario | Rechazada |
| `SystemClock.elapsedRealtime()` (monotonic) en lugar de `System.currentTimeMillis()` (wall) | Robusto a cambios manuales del reloj | No sobrevive a reboot (se resetea); alarmas reales del día usan wall, debe coincidir | Rechazada |
| `WorkManager` periodic worker que actualiza un campo `remaining` cada minuto | Trabajo en background | Latencia inaceptable (no actualiza en pantalla activa al instante); over-engineering | Rechazada |
| Persistir `startedAt` y calcular `remaining` en cada render | Wall-time real; resiste background/reboot; coherencia entre UI y notif | El cálculo se repite en cada tick (barato); requiere `tickerFlow` para refresco de UI | **Elegida** |

## Razones

1. **Wall-time es lo que el usuario espera**. Los 25 minutos de "Paseo con el perro" son del mundo real. Cualquier otra semántica convierte la app en un cronómetro de actividad, no en un guía de rutina.
2. **Resiste todas las pausas**. Background, reboot, kill — al volver a renderizar se calcula el nuevo `remaining` correctamente desde `startedAt` persistido.
3. **Consistencia entre UI y notif**. Ambos consumen el mismo `startedAt` y la misma fórmula. No hay deriva.
4. **Es la práctica estándar** en apps de timer (Pomodoro, time trackers).

## Consecuencias

### Positivas
- Cierra y reabre la app: el timer salta a su nuevo valor sin animación rara (consistente con el reloj real).
- Reboot: tras reanudar la rutina (per ADR-016), el timer del paso actual continúa con su tiempo real.
- Pruebas: con un `ClockProvider` injectable que retorna un timestamp controlable, los tests pueden adelantar tiempo y verificar UI sin coroutines reales.

### Negativas
- El timer no se "pausa" cuando el usuario sale a hacer otra cosa de no-actividad. Si el usuario se acuesta a media rutina, el timer se va a cero y la rutina entra en timeout 2h. Esperado per spec.
- Cambios manuales del reloj del sistema (zona horaria, DST) alteran el comportamiento. Edge case documentado en spec.

### Neutrales
- Un coroutine `tickerFlow(period = 1.second)` en cada ViewModel/Service activo emite "ticks" para refrescar la UI/notif. No es trabajo real — solo dispara el render.

## Implementación

```kotlin
// domain/execution/StepTimer.kt (función pura, sin Android)
data class StepTimerSnapshot(
    val remaining: Duration,
    val isExpired: Boolean,
)

fun computeStepTimer(
    stepDuration: Duration,
    startedAt: Instant,
    now: Instant,
): StepTimerSnapshot {
    val elapsed = Duration.between(startedAt, now)
    val remaining = stepDuration.minus(elapsed)
    return StepTimerSnapshot(
        remaining = remaining.coerceAtLeast(Duration.ZERO),
        isExpired = remaining.isNegative || remaining.isZero,
    )
}

// presentation/routine/run/RoutineRunViewModel.kt
val uiState: StateFlow<RoutineRunUiState> = combine(
    executionRepository.observeActiveExecution(),
    tickerFlow(period = 1.seconds),
) { execution, _ ->
    val now = clockProvider.now()
    val timer = computeStepTimer(execution.currentStep.duration, execution.stepStartedAt, now)
    RoutineRunUiState(...)
}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState)
```

## Referencias

- [java.time.Instant docs](https://developer.android.com/reference/java/time/Instant)
- [Kotlin Flow tickerFlow recipe](https://github.com/Kotlin/kotlinx.coroutines/issues/2034)
- Spec: `specs/002-rutinas-guiadas/spec.md` FR-015, FR-019a
- Clarification: `spec.md` Q4 (sesión 2026-06-09)
- Research: `research.md` R3
