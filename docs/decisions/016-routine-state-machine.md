# ADR-016: State machine de `RoutineExecution` + recovery post-reboot

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

Una rutina pasa por múltiples estados durante su lifecycle: pendiente del día, activa, esperando turno por superposición, completada, abandonada por timeout, perdida por superposición prolongada. El spec define los timeouts (2h para abandono, 30 min para superposición, 15 min para tolerancia post-reboot). La pregunta es cómo modelar estos estados de forma consistente y testeable, y cómo manejar la reanudación tras un reinicio del dispositivo.

## Decisión

`RoutineExecution.state` es un enum cerrado de 6 valores: `Pending`, `Running`, `WaitingTurn`, `Completed`, `Abandoned`, `Lost`. Las transiciones válidas están enforced en `ExecutionRepository` (cualquier transición inválida lanza `IllegalStateException`). Los estados terminales son `Completed`, `Abandoned`, `Lost`.

La reanudación post-reboot la maneja un `BootCompletedReceiver` declarado en el manifest con `directBootAware=true` y filtros `BOOT_COMPLETED` + `LOCKED_BOOT_COMPLETED`. Su flujo:

1. Si hay execution `Running` con `now - triggeredAt ≤ 2h`: relanzar `AlarmRingService` para reanudar la pantalla full-screen.
2. Si hay `Running` con `now - triggeredAt > 2h`: marcar `Abandoned`.
3. Para cada rutina activada cuyo disparo cayó durante el boot: si `now - scheduledFor ≤ 15 min`, disparar igual con retraso; si no, marcar `Lost` y reprogramar para mañana.
4. Cancelar y reprogramar todas las alarmas futuras.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Booleans dispersos (`isRunning`, `isCompleted`, `isWaiting`) | Simple inicial | Combinaciones inválidas posibles; lógica de transición dispersa; bug-prone | Rechazada |
| Sealed interface con data objects por state | Type-safe; exhaustivo en `when`; ergonómico en Kotlin | Misma semántica que enum pero menos serializable directamente en Room | Rechazada (preferimos enum por simplicidad de DB) |
| Enum `ExecutionState` + validación en repo | Type-safe; serializable trivial en Room; transiciones documentadas | Necesita un guardian (repo) para enforcement | **Elegida** |
| WorkManager + estados implícitos via tags | Soporta retries y backoff | Over-engineering para 5 rutinas; alarm scheduling sigue siendo AlarmManager | Rechazada |

Para el receiver de boot:

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| WorkManager `OneTimeWorkRequest` con tag `boot` | Resiliente, retryable | Latencia (>30s posibles); no garantiza ejecución pre-unlock | Rechazada |
| `BroadcastReceiver` para `BOOT_COMPLETED` solo | Latencia baja | No ejecuta pre-unlock — la matutina si dispositivo arranca tarde no funciona | Rechazada |
| `BroadcastReceiver` con `directBootAware=true` + `LOCKED_BOOT_COMPLETED` + `BOOT_COMPLETED` | Ejecuta pre-unlock; Room funciona con `createDeviceProtectedStorageContext()` | Requiere coordinar uso de Room en directBoot | **Elegida** |

## Razones

1. **State machine explícito previene bugs**. Las transiciones inválidas (ej. Completed → Running) son `IllegalStateException` en tests inmediatamente. No hay state cuestionable.
2. **`directBootAware` + Room en device-protected storage es el patrón AOSP**. DeskClock usa el mismo approach para alarmas matutinas en dispositivos que se quedan sin batería.
3. **6 estados es lo mínimo necesario**. No hay over-engineering: cada estado tiene un trigger, una semántica y consecuencias claras (cubierto en `data-model.md`).
4. **Centralizar el enforcement en el repo** simplifica testing y debug. Los UseCases solo invocan métodos; las invariantes están en un solo sitio.

## Consecuencias

### Positivas
- Cualquier intento de transición inválida es un crash inmediato en debug, ningún silent bug.
- Recovery post-reboot es predecible y testeable (con `Clock` mockeado).
- La matutina dispara aunque el dispositivo arranque pre-unlock.

### Negativas
- Room en directBoot requiere `createDeviceProtectedStorageContext()`. Hay que asegurar que las tablas necesarias para recovery (routines, routine_enabled_state, routine_executions) son accesibles ahí — esto se aplica creando la base en device-protected storage desde el inicio.
- Cualquier nuevo state futuro (ej. `Paused`) requiere actualizar las transiciones en `ExecutionRepository` + tests.

### Neutrales
- El receiver de boot puede tardar hasta 500ms en completar su recovery (mediciones de feature 001 sugieren ~150ms). No bloquea unlock.

## Implementación

```kotlin
// domain/execution/ExecutionState.kt
enum class ExecutionState {
    Pending,
    Running,
    WaitingTurn,
    Completed,
    Abandoned,
    Lost,
}

// data/execution/ExecutionRepositoryImpl.kt
private fun requireValidTransition(from: ExecutionState, to: ExecutionState) {
    val valid = when (from) {
        Pending -> to in setOf(Running, WaitingTurn)
        Running -> to in setOf(Completed, Abandoned)
        WaitingTurn -> to in setOf(Running, Lost)
        Completed, Abandoned, Lost -> false
    }
    if (!valid) throw IllegalStateException("Invalid transition: $from → $to")
}

// data/scheduler/BootCompletedReceiver.kt
class BootCompletedReceiver : BroadcastReceiver() {
    @Inject lateinit var resumeRoutineAfterBoot: ResumeRoutineAfterBootUseCase
    @Inject lateinit var reprogramAllAlarms: ReprogramAllAlarmsUseCase
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                CoroutineScope(Dispatchers.IO).launch {
                    resumeRoutineAfterBoot.execute(now = Instant.now())
                    reprogramAllAlarms.execute()
                }
            }
        }
    }
}
```

```xml
<receiver
    android:name=".data.scheduler.BootCompletedReceiver"
    android:exported="true"
    android:directBootAware="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
        <action android:name="android.intent.action.LOCKED_BOOT_COMPLETED" />
    </intent-filter>
</receiver>
```

## Referencias

- [Direct Boot - Android Developers](https://developer.android.com/training/articles/direct-boot)
- [Room with directBootAware](https://developer.android.com/reference/androidx/room/Room#databaseBuilder(android.content.Context,java.lang.Class,java.lang.String))
- [AOSP DeskClock recovery pattern](https://android.googlesource.com/platform/packages/apps/DeskClock/)
- ADRs relacionadas: `@001-scheduling-setalarmclock.md`, `@004-direct-boot-storage.md`
- Spec: FR-018 a FR-021a, FR-024
- Research: `research.md` R4
