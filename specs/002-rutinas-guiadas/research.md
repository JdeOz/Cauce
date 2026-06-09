# Research — Feature 002: Rutinas guiadas

**Feature**: 002-rutinas-guiadas | **Branch**: `002-rutinas-guiadas` | **Date**: 2026-06-09

Resolución de las 9 decisiones técnicas no triviales que surgen al transformar el modelo "1 alarma = 1 acción" de feature 001 al modelo "1 rutina = N pasos guiados con timer y persistencia" de feature 002. Cada sección usa el formato **Decision / Rationale / Alternatives** y referencia el ADR si la decisión merece registro permanente.

## R1 — Modelado de las 5 rutinas hardcoded

**Decisión**: Las 5 rutinas y sus 39 pasos efectivos se persisten en Room (tablas `routines` y `steps`), seedeadas en una **Room migration v1 → v1** (initial seed dentro del callback `onCreate` del `RoomDatabase`). El estado on/off de cada rutina vive en una tabla separada `routine_enabled_state` (1 row por rutina, default solo Matutina ON). Ver **ADR-014**.

**Rationale**:

- Aunque "hardcoded" sugiere objetos in-memory en Kotlin, mover los datos a Room desde el día 1 da tres ventajas clave:
    - **Queries unificadas vía Flow**: la pantalla "Lista" lee `RoutineRepository.observeAll(): Flow<List<RoutineWithEnabled>>`, igual que lee cualquier otra tabla. No hay dos paths de datos.
    - **El estado on/off necesita persistencia de todas formas**. Si las rutinas son in-memory pero el on/off vive en SharedPreferences, hay dos fuentes de verdad para "qué rutinas existen y cuáles están activas". Mejor unificar.
    - **Foundation para features futuras**: cuando llegue la feature de edición de rutinas (post-MVP, descartada para esta feature), no hay refactor de datos — solo UI que muta filas existentes.
- El seed se hace en una migration "callback `onCreate`" de Room, ejecutado **una sola vez** cuando la base se crea por primera vez. Versions futuras (v1 → v2) NO re-seedean.

**Alternatives considered**:

- **In-memory objects en Kotlin** (`object RoutinesCatalog { val all = listOf(matutina, mediodia, ...) }`) — más simple en V1, pero parte los datos en dos lugares (catálogo + estado on/off + estado de progreso). Rechazado por inconsistencia arquitectónica.
- **JSON externo** (`res/raw/routines.json` parsed en el primer arranque) — útil si el contenido lo edita un no-developer. No es el caso; las edita el usuario único modificando código fuente. Overhead innecesario.
- **DataStore Proto** para el on/off + in-memory routines — separa storage de tipos distintos (DataStore para preferencias, Room para datos). Para esta escala (5 booleanos) es over-engineering.

## R2 — Scheduling de alarmas y pre-avisos + ID scheme

**Decisión**: Se programan hasta **9 alarmas simultáneas** (5 disparos exactos + 4 pre-avisos, la Matutina no tiene pre-aviso por spec). Cada PendingIntent usa un `requestCode` único derivado de una función pura `RoutineAlarmIds.idFor(routineId, kind)` donde `kind ∈ {TRIGGER, PREWARNING}`. Estructura:

```kotlin
// RoutineAlarmIds.kt
object RoutineAlarmIds {
    private const val TRIGGER_OFFSET = 1000
    private const val PREWARNING_OFFSET = 2000
    fun idFor(routineId: RoutineId, kind: AlarmKind): Int = when (kind) {
        TRIGGER    -> TRIGGER_OFFSET + routineId.value
        PREWARNING -> PREWARNING_OFFSET + routineId.value
    }
}
```

Las alarmas se programan al boot y cada vez que se cambia un switch on/off (un único `ReprogramAllAlarmsUseCase` que cancela todas y reprograma las activas). Es decisión menor; **no se documenta como ADR** (es plumbing interno trivial y reversible).

**Rationale**:

- `requestCode` único garantiza que `PendingIntent.getBroadcast(..., FLAG_UPDATE_CURRENT)` actualice cada alarma sin colisionar.
- Centralizar el cálculo del ID en una función pura permite testear (`assertEquals(1001, idFor(matutina.id, TRIGGER))`) y evita números mágicos dispersos.
- "Cancelar todas y reprogramar" en cada cambio de switch (en lugar de programar/cancelar individualmente) es más simple y robusto que mantener delta logic; la operación es barata (≤9 llamadas a AlarmManager).

**Alternatives considered**:

- Hash del nombre como requestCode — frágil; un rename rompe alarmas en vuelo.
- Auto-increment del Room rowId como requestCode — vincula scheduling al schema de la base. Si hay re-seed, los IDs cambian. Frágil.

## R3 — Timer wall-time real

**Decisión**: El timer del paso persiste su `stepStartedAt: Long` (epoch millis) en `step_executions.startedAt`. La UI calcula en cada frame `remaining = (durationMin * 60_000) - (System.currentTimeMillis() - startedAt)` y muestra `max(0, remaining)`. Cuando `remaining == 0`, la UI muestra "00:00" fijo y aplica `colorScheme.tertiary` (cambio visual sutil) — el paso NO avanza solo. Ver **ADR-015**.

**Rationale**:

- Una rutina como "Paseo con el perro (25 min)" se ejecuta con la app en background. Un timer que solo cuenta tiempo de pantalla activa convertiría la app en un cronómetro de uso de pantalla, lo cual viola la filosofía del producto y rompe el contrato con el usuario (los 25 min son reales, no de uso de app).
- La notif persistente del foreground service muestra el mismo `remaining` calculado del mismo `startedAt`, garantizando consistencia entre la pantalla y la notif.
- Persistir `startedAt` en lugar de `remaining` también resiste correctamente:
    - Cierre y reapertura de la app (la rutina sigue activa, la UI recalcula remaining al onResume).
    - Reboot del dispositivo (al reanudar, se recalcula remaining contra `System.currentTimeMillis()`).
    - Cambios del reloj del sistema (no se intenta detectar; ver Edge Case en spec).

**Alternatives considered**:

- Persistir `remaining` y "decrementar" en cada tick: viola wall-time tan pronto la app sale a background sin un service activo. Crash en reboot.
- Usar `SystemClock.elapsedRealtime()` (monotonic) en lugar de `System.currentTimeMillis()` (wall): elapsedRealtime no sobrevive al reboot (se resetea). Wall sí, pero es susceptible a cambios manuales de reloj. Para el caso de uso (alarmas reales del día), wall es lo correcto.
- Mantener un `Flow<Duration>` emitido cada segundo desde un coroutine — viable para la UI mientras está visible, pero hay que combinarlo con el `startedAt` persistido para consistencia con la notif. Esto es lo que se va a implementar: `tickerFlow(every = 1.second)` que emite recalculaciones de `now - startedAt` y la UI re-renderiza. La fuente de verdad sigue siendo `startedAt`.

## R4 — Estado de rutina y reanudación post-reboot

**Decisión**: `RoutineExecution.state` es un enum de 6 valores: `Pending`, `Running`, `WaitingTurn`, `Completed`, `Abandoned`, `Lost`. Las transiciones están documentadas en `data-model.md` y validadas en `ExecutionRepository`. La reanudación post-reboot la maneja `BootCompletedReceiver` (declarado `directBootAware=true` y `LOCKED_BOOT_COMPLETED`), que ejecuta `ResumeRoutineAfterBootUseCase` antes del unlock. La lógica:

1. Si hay un `RoutineExecution` con `state == Running` y `now - startedAt <= 2h`: la rutina se reanuda (su pantalla full-screen se relanza vía `AlarmRingService`).
2. Si hay un `Running` con `now - startedAt > 2h`: se marca `Abandoned` y se cancela.
3. Si una rutina debía disparar en `[lastBootStart, now]` y han pasado **≤ 15 min** desde su hora de disparo: dispara con su retraso real. Si > 15 min: se marca `Lost` ese día y se reprograma para mañana.
4. Todas las alarmas futuras se reprograman.

Ver **ADR-016**.

**Rationale**:

- `directBootAware` + `LOCKED_BOOT_COMPLETED` permite ejecutar la lógica de recovery antes de que el usuario desbloquee. Para Room hay que usar `createDeviceProtectedStorageContext()` para que la base esté disponible en directBoot mode.
- El state machine explícito previene transiciones inválidas (no se puede pasar de `Completed` a `Running`).
- La ventana de 15 min (ver Clarification Q1) se evalúa contra `System.currentTimeMillis() - routine.scheduledTimeToday()` en el receiver de boot.

**Alternatives considered**:

- WorkManager job al boot en lugar de receiver directBootAware: WorkManager no garantiza ejecución antes del unlock y tiene latencia. Para alarmas críticas, receiver directo es la opción correcta (cfr. AOSP DeskClock).
- Polling cada N minutos para detectar "rutinas perdidas" en lugar de evaluarlo en el boot/inicio: viola batería y no aporta vs evaluación on-demand al abrir la app.

## R5 — Superposición de rutinas (handover)

**Decisión**: Cuando dispara una rutina (B) y ya hay otra (A) con `state == Running`, B se crea con `state == WaitingTurn` y `waitingSince: Long = now`. Se emite una notificación silenciosa con texto "[B] esperando — termina o cierra la actual". Un `OverlapTimeoutWorker` (WorkManager one-shot scheduled para `waitingSince + 30 min`) verifica:

- Si B sigue en `WaitingTurn`: marca `Lost`, cancela la notif "esperando", emite la notif silenciosa "[B] no entró hoy. Mañana vuelve a su hora.", y reprograma B para mañana.
- Si B ya está `Running` (porque el usuario cerró A antes del timeout): no hace nada (no-op).

Cuando A pasa a `Completed`/`Abandoned`, el `CompleteRoutineUseCase` (o `AbandonRoutineUseCase`) verifica si hay un B en `WaitingTurn` y, si lo hay, lo transiciona a `Running` y lanza `AlarmRingService` con el routineId de B. Ver **ADR-017**.

**Rationale**:

- WorkManager es apropiado para el timeout porque no es time-critical al segundo (es 30 min — ±2 min de holgura es aceptable) y sobrevive a procesos kill.
- El handover A → B es síncrono dentro del UseCase, en la coroutine del repo: cero latencia perceptible para el usuario.
- La notificación silenciosa "esperando" usa el canal `routine_waiting` con `IMPORTANCE_LOW`. La notif persistente del foreground service de A es independiente y sigue mostrando el progreso de A.

**Alternatives considered**:

- Cola FIFO de rutinas pendientes (si hay 3 rutinas superponiéndose): YAGNI. Para 5 rutinas con horas dispersas, la probabilidad de triple superposición es despreciable. Si llega a pasar, la 3a simplemente se descarta al disparar contra una WaitingTurn ya existente (warning en log).
- AlarmManager.setAlarmClock para el timeout de 30 min en lugar de WorkManager: gasta un slot de alarma exacta para algo que no es exacto. WorkManager es la API correcta.
- Bloquear el dispara de B hasta que A termine ("no dispara hasta que A no cierre"): viola el principio de visibilidad — el usuario no ve que B está esperando. La notif "esperando" es UX explícita.

## R6 — Notificación persistente con timer

**Decisión**: Mientras una rutina está `Running`, el `AlarmRingService` se mantiene como foreground service con tipo `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` (heredado de feature 001) y una notificación persistente que muestra: nombre de la rutina, paso actual ("Paso X de Y: lavar dientes"), y tiempo restante del paso ("01:23"). La notificación se actualiza **cada 60 segundos** (no cada segundo), salvo cuando el usuario hace step advance (en ese caso, update inmediato). Ver **ADR-018**.

**Rationale**:

- Update por segundo gasta batería sin aportar precisión perceptible al usuario en una notif. 60s es el granularidad mínima razonable.
- El handler de update es un coroutine en el scope del service (`serviceScope.launch { while (isActive) { updateNotif(); delay(60_000) } }`).
- Cuando el usuario hace tap en "Ya lo hice" / "Saltar paso" / "Posponer paso", el ViewModel notifica al service vía `LocalBroadcastManager` o un `MutableStateFlow` compartido (vía DI singleton). El service actualiza la notif inmediatamente y reinicia su loop de 60s.
- Si la app está cerrada y solo el service está vivo, tocar la notif lanza la `RoutineRunActivity` con el `routineId` de la execución activa, recuperando la pantalla completa.

**Alternatives considered**:

- Update cada 1s: drena batería innecesariamente, sin valor perceptible.
- No actualizar nunca (notif estática solo con paso actual, sin timer): pierde feedback de "cuánto falta", afecta US2 acceptance scenario 1.
- Usar `NotificationCompat.Builder.setWhen()` con `chronometer = true` para que Android haga el timer counting él mismo: viable pero el chronometer cuenta hacia arriba, no hacia abajo. Habría que invertir el visual (tiempo transcurrido vs restante). Decisión: implementarlo manualmente para tener control total del formato y del decremento.

## R7 — Notificación silenciosa de rutina perdida por superposición

**Decisión**: Canal de notificación nuevo `routines_lost` con `IMPORTANCE_LOW` (no `IMPORTANCE_MIN` para que sí aparezca en el lock screen). Sin sonido, sin vibración, prioridad baja. Mensaje neutro: "[Rutina] no entró hoy. Mañana vuelve a su hora." Tap → PendingIntent a `MainActivity` con extra para abrir "Ahora". **Sin ADR** — es decisión derivada de spec (Clarification Q2) + uso estándar de canales Android.

**Rationale**: Las "decisiones derivadas" de spec no merecen ADR; los ADRs documentan decisiones técnicas con alternativas no obvias. Este es uso textbook de Notification Channels.

**Alternatives considered**:

- `IMPORTANCE_MIN`: el usuario no la ve en el lock screen ni en heads-up. Esconde info, viola el clarify.
- `IMPORTANCE_DEFAULT`: hace sonido. Viola el clarify.

## R8 — Deep-link onboarding 6.2 → HyperOS checklist

**Decisión**: La sub-pantalla 6.2 (Permisos) es un composable que internamente tiene dos secciones: (a) botón "Otorgar permisos" que dispara los diálogos runtime nativos en secuencia, y (b) sección "Configurar HyperOS" que aparece **después** de completar runtime (o si los permisos ya estaban concedidos), con un botón que navega vía Navigation 3 a la pantalla `HyperOsPermissionsScreen` existente de feature 001. Para que el back stack funcione correctamente, la `HyperOsPermissionsScreen` se muestra dentro del **mismo nested NavGraph del onboarding** (no como una destination top-level), de modo que back devuelve al usuario a la 6.2 (o, si fue su última acción, avanza a 6.3 al confirmar). El botón "Continuar" siempre está disponible para skip. Ver **ADR-019**.

**Rationale**:

- Navigation 3 (androidx.navigation3 1.1.0) soporta nested graphs via `entries { ... }`. La pantalla HyperOS se reusa con su existing route key pero dentro del subgraph onboarding.
- El estado del onboarding se hoistea en el `OnboardingViewModel`: cuando la HyperOsPermissionsScreen marca el ack (vía `HyperOsPermissionsAck`), el ViewModel del onboarding observa esto y muestra una sección "Listo, sigamos" en la 6.2 cuando el usuario vuelve.
- El botón "Después" del propio onboarding 6.2 salta totalmente el subflow (incluso si el usuario está dentro del HyperOS checklist, hay un botón "Continuar onboarding" en una topbar).

**Alternatives considered**:

- Duplicar el HyperOS checklist como una pantalla nueva dentro de onboarding: viola DRY y mantenibilidad. El módulo de permisos HyperOS es la fuente de verdad.
- Dejar HyperOS como flujo aparte (feature 001 way) sin deep-link desde onboarding: el clarify Q3 lo descartó explícitamente.
- Dialog modal dentro de 6.2 que abre el HyperOS checklist: dialog es UI pattern para confirmaciones cortas, no para flujos de N pasos con scroll.

## R9 — Testabilidad sin Robolectric

**Decisión**: Se mantiene el patrón establecido en feature 001 (ADR-012):

- **Unit tests JVM** para UseCases, ViewModels, Mappers, RoutineAlarmIds: JUnit 4 + kotlinx.coroutines.test (con `MainDispatcherRule` para ViewModels) + Turbine para Flow + MockK para mocks.
- **Tests instrumentados** para composables, AlarmTriggerReceiver, AlarmRingService, BootCompletedReceiver, RoutineRunActivity, RoutineForegroundNotification: Hilt Android Testing + Compose Test + `HiltTestRunner` custom (heredado de feature 001).
- **No Robolectric**.

**Sin ADR nuevo** — ya existe ADR-012.

**Rationale**:

- Los UseCases y la mayoría de lógica de dominio (state machines, validaciones, transiciones) son puros y testables en JVM sin dependencias Android.
- Los componentes Android (Service, Receiver, Activity) requieren instrumentación real para confianza. Robolectric simula y suele divergir de comportamiento real (especialmente en LifeCycle y Permissions).

## Resumen de ADRs propuestos

| ADR | Título | Justificación |
|---|---|---|
| ADR-014 | Rutinas hardcoded como Room seed | Decisión arquitectónica permanente sobre cómo viven los datos del producto |
| ADR-015 | Wall-time timer persisting startedAt | Define la semántica del timer del paso (real vs uso de pantalla) |
| ADR-016 | Routine state machine + post-reboot recovery | Documenta los 6 estados y las transiciones; receiver directBootAware |
| ADR-017 | Overlap handover entre rutinas | Define el contrato A → B (Running ↔ WaitingTurn) y los timeouts |
| ADR-018 | Foreground notification update cada 60s | Trade-off batería vs feedback |
| ADR-019 | Deep-link onboarding 6.2 → HyperOS checklist | Reuso del módulo de permisos vs duplicación |

Decisiones que **no merecen ADR** porque son plumbing reversible:
- R2 (ID scheme de PendingIntent) — función pura, testable, reemplazable.
- R7 (canal de notificación silenciosa) — uso estándar de Android Notification Channels.
- R9 (testabilidad) — ya cubierta por ADR-012.

## Cumplimiento con principios constitucionales

| Principio | Cumplimiento |
|---|---|
| I — Honestidad técnica | Cada decisión que toca API Android (setAlarmClock, MediaPlayer USAGE_ALARM, FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK, directBootAware, IMPORTANCE_LOW) se verifica contra developer.android.com en el ADR correspondiente antes de cerrar. |
| II — Clean Architecture | Todas las decisiones respetan la dirección `presentation → domain ← data`. State machine vive en `domain/execution/`. Scheduler interfaz en `domain/scheduling/`, impl Android en `data/scheduling/`. |
| III — Fiabilidad de la alarma | El path crítico `setAlarmClock → AlarmTriggerReceiver → AlarmRingService → Activity` se mantiene intacto. Solo cambia el contenido de la Activity (1 paso → N pasos). |
| IV — DismissMethod extensibilidad | `RoutineRunActivity` invoca `DismissMethod.ButtonDismiss` igual que `AlarmRingActivity`. Nuevos métodos no requieren cambio en la Activity. |
| V — Diagnóstico vs parche | Las 9 decisiones son análisis de mecanismo + alternativas + decisión justificada. |
| VI — Entrega limpia | `AlarmRingActivity` antigua y `MainScreen` antigua se eliminan al implementar este plan. No quedan en paralelo. |
| VII — Disciplina portfolio | Tests unitarios por capa + ADRs documentados + runbook actualizable. |
