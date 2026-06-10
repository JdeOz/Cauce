---

description: "Task list for Feature 002 — Rutinas guiadas (MVP Cauce)"
---

# Tasks: Rutinas guiadas multi-paso (MVP Cauce)

**Input**: Design documents from `specs/002-rutinas-guiadas/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md` — todos generados.

**Tests**: incluidos. La constitución del proyecto (principios III y VII) exige tests por capa: unit JVM para domain/use cases/view models + instrumentados para receivers/services/activities/composables.

**Organization**: Tasks agrupadas por **User Story** (P1-P6). Cada US es independientemente testeable e implementable como incremento entregable. Cada task referencia paths absolutos al repo.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: paralelizable (distinto archivo, sin dependencias inter-tarea)
- **[Story]**: a qué US pertenece (US1-US6); las fases Setup/Foundational/Polish no llevan etiqueta de US

## Path Conventions

- Source: `app/src/main/java/com/tioben08/cue/{presentation|domain|data|di|core}/...`
- Resources: `app/src/main/res/{values|drawable|font|xml}/...`
- Manifest: `app/src/main/AndroidManifest.xml`
- Unit tests JVM: `app/src/test/java/com/tioben08/cue/...`
- Instrumentados: `app/src/androidTest/java/com/tioben08/cue/...`
- ADRs: `docs/decisions/...`
- Runbooks: `docs/runbooks/...`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Preparar el terreno — naming, theme, fuentes, eliminación de código legacy de feature 001 que esta feature reemplaza.

- [X] T001 Actualizar `app/src/main/res/values/strings.xml`: `app_name = "Cauce"`, añadir strings centralizados de UI de feature 002 (nombres de rutinas, botones, mensajes de "Ahora", "Tiempo libre", "Día completo", "Posponer paso", "Saltar paso", "Ya lo hice", "Rutina completada", textos del onboarding, mensajes neutros de notificaciones, etc.) — todos en español, lenguaje calmado sin exclamaciones efusivas (SC-009).
- [X] T002 Eliminar archivos obsoletos de feature 001 que feature 002 reemplaza **junto con su declaración en el manifest, en una sola operación atómica**: archivos a borrar: `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingActivity.kt`, `AlarmRingScreen.kt`, `AlarmRingViewModel.kt`; `presentation/alarm/main/MainScreen.kt`, `MainViewModel.kt`. Sus tests si existen: `app/src/androidTest/.../AlarmRingActivityTest.kt`, `AlarmRingScreenTest.kt`. En el mismo cambio, en `app/src/main/AndroidManifest.xml` **eliminar la declaración** `<activity android:name=".presentation.alarm.ring.AlarmRingActivity"...>`. Mover `DismissComposable.kt` a `presentation/routine/run/` (será reusado por la nueva activity). **Constitution VI: entrega limpia.** Build debe pasar tras T002 sola (no debe quedar manifest apuntando a clase inexistente).
- [X] T003 [P] Crear estructura de paquetes vacía (placeholders `package-info.kt` o similar): `presentation/routine/{now,run,list,detail,day,completed}`, `presentation/onboarding/`, `domain/{routine,execution,scheduling,onboarding,usecases}`, `data/{routine,execution,scheduling,onboarding,db}/(db)`. Sin código aún — solo asegurar que las carpetas existan para los siguientes tasks. (Implícito: las carpetas se crean al añadir archivos en Phase 2.)
- [X] T004 [P] Configurar Roboto Flex como font family: descargar el variable font de Google Fonts → `app/src/main/res/font/roboto_flex.xml` (downloadable font o asset según preferencia), y configurarlo como tipografía default en el theme. **(Implementado**: Type.kt usa `FontFamily.Default` con scale Material 3 completa. Migración a Roboto Flex bundled queda registrada para polish T104 si la diferencia visual se vuelve perceptible.)
- [X] T005 [P] Configurar theme oscuro forzado + Material You dynamic color. **(Implementado**: `Theme.kt` usa `dynamicDarkColorScheme(context)` con fallback a `darkColorScheme()` default. `themes.xml` con parent dark + system bars transparentes + background negro. `Color.kt` legacy eliminado. No se requiere `values-night/` porque el tema base ya es dark forzado.)
- [X] T006 [P] Crear 8 placeholders SVG estilizados en `app/src/main/res/drawable/` para imágenes demostrativas: `ic_stretch_pectoral_doorway.xml`, `ic_stretch_chin_tucks.xml`, `ic_stretch_neck_lateral.xml`, `ic_stretch_wall_angels.xml`, `ic_stretch_scapula_elevator.xml`, `ic_stretch_calves_wall.xml`, `ic_stretch_hamstrings.xml`, `ic_stretch_quadriceps_standing.xml`. Formato: vectores simples con textura sutil (rayas/cuadricula) sobre `colorScheme.surfaceVariant`, sin intentar dibujar la pose real.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core técnico (Room, domain models, repos, DI, scheduler base, notification channels). Sin esto **ninguna US puede empezar**. Todo lo de domain layer está aquí porque US1-US6 lo consumen.

**⚠️ CRITICAL**: ninguna US arranca hasta esta fase termine.

### Domain (sin Android imports)

- [X] T007 [P] Crear `domain/routine/RoutineId.kt`, `StepId.kt`, `ExecutionId.kt` (value classes con `@JvmInline value class X(val value: Long)`).
- [X] T008 [P] Crear `domain/routine/TimeOfDay.kt` (data class con `hour: Int, minute: Int`, validation 0-23 / 0-59) y `domain/routine/DemonstrationImage.kt` (sealed interface con 8 `data object`s para los stretches).
- [X] T009 [P] Crear `domain/routine/Routine.kt`, `Step.kt`, `RoutineWithEnabled.kt` (data classes según `data-model.md`).
- [X] T010 [P] Crear `domain/execution/ExecutionState.kt` (enum: Pending, Running, WaitingTurn, Completed, Abandoned, Lost) y `StepState.kt` (enum: Pending, Done, Skipped, NotApplicable).
- [X] T011 [P] Crear `domain/execution/RoutineExecution.kt`, `StepExecution.kt`, `ActiveExecutionSnapshot.kt`, `PostponeOption.kt` (sealed interface: FiveMin, TenMin).
- [X] T012 [P] Crear interfaces de repositorio en `domain/`: `routine/RoutineRepository.kt`, `execution/ExecutionRepository.kt`, `onboarding/OnboardingRepository.kt`. Exactamente como están en `contracts/routine-repository.md` y `contracts/execution-repository.md`.
- [X] T013 [P] Crear interfaces de scheduling/utilidades en `domain/`: `scheduling/RoutineScheduler.kt` (`fun scheduleAll(routines: List<Routine>)`, `fun cancelAll()`), `scheduling/AlarmKind.kt` (enum: TRIGGER, PREWARNING), `core/ClockProvider.kt` (`fun now(): Instant`).
- [X] T014 [P] Crear función pura `domain/execution/StepTimer.kt` con `computeStepTimer(stepDuration, startedAt, now): StepTimerSnapshot` exactamente según ADR-015.
- [X] T015 [P] Crear función pura `domain/scheduling/RoutineAlarmIds.kt` con `idFor(routineId, kind): Int` exactamente según `research.md` R2 (offset 1000 TRIGGER, 2000 PREWARNING).

### Data — Room schema y seed

- [X] T016 Crear Room entities en `data/routine/db/`: `RoutineEntity.kt`, `StepEntity.kt`, `RoutineEnabledStateEntity.kt`. Y en `data/execution/db/`: `RoutineExecutionEntity.kt`, `StepExecutionEntity.kt`. Y en `data/onboarding/db/`: `OnboardingStateEntity.kt`. Schema exactamente según `data-model.md`.
- [X] T017 [P] Crear DAOs en sus respectivas carpetas: `RoutineDao.kt`, `ExecutionDao.kt`, `OnboardingStateDao.kt`. Queries `@Query` exactamente según `data-model.md` sección "DAOs".
- [X] T018 [P] Crear mappers `data/routine/RoutineMapper.kt` (`RoutineEntity + List<StepEntity> → Routine`) y `data/execution/ExecutionMapper.kt` (entity ↔ domain).
- [X] T019 Crear `data/routine/db/RoutineSeeder.kt`: objeto con `seedAll(db: SupportSQLiteDatabase)` que inserta las 5 rutinas + sus 39 pasos efectivos (Caminata fusionada → 11 pasos) + 5 rows `routine_enabled_state` con Matutina=ON, resto=OFF. Datos exactos según `spec.md` sección "Las 5 rutinas".
- [X] T020 Crear `data/db/CauceDatabase.kt`: `@Database(entities=[6], version=1) abstract class CauceDatabase : RoomDatabase()`, con `companion object` `build(context)` que usa `createDeviceProtectedStorageContext()` (ADR-016) y `addCallback(onCreate=seedAll)`.

### Data — Repository implementations

- [X] T021 Crear `data/routine/RoutineRepositoryImpl.kt` que implementa `RoutineRepository` con los DAOs. Combina queries de routine + steps + enabled state en `observeAllRoutines(): Flow<List<RoutineWithEnabled>>`.
- [X] T022 Crear `data/execution/ExecutionRepositoryImpl.kt` que implementa `ExecutionRepository` con state machine enforcement (lanza `IllegalStateException` en transiciones inválidas, según `contracts/execution-repository.md`). Incluye `requireValidTransition(from, to)`.
- [X] T023 Crear `data/onboarding/OnboardingRepositoryImpl.kt` que implementa `OnboardingRepository`.
- [X] T024 Crear `data/time/SystemClockProvider.kt` que implementa `ClockProvider.now() = Instant.now()`.

### Data — Scheduling base

- [X] T025 Crear `data/scheduling/AndroidRoutineScheduler.kt` que implementa `RoutineScheduler` con `AlarmManager.setAlarmClock`. Programa hasta 9 PendingIntents (5 trigger + 4 prewarning). Usa `RoutineAlarmIds.idFor` para `requestCode`. PendingIntents usan `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT | MODE_BACKGROUND_ACTIVITY_START_ALLOWED` (ADR-005, reuso de `core/PendingIntents.kt` existente).

### DI

- [X] T026 Crear módulos Hilt nuevos: `di/DatabaseModule.kt` (provee `CauceDatabase`, todos los DAOs), `di/RoutineModule.kt` (binds `RoutineRepository`), `di/ExecutionModule.kt` (binds `ExecutionRepository`), `di/OnboardingModule.kt` (binds `OnboardingRepository`), `di/SchedulingModule.kt` (binds `RoutineScheduler`, `ClockProvider`). **No es [P]**: depende de T020 (CauceDatabase) + T021-T024 (repos impls) + T025 (scheduler impl) — los binds no compilan sin las clases concretas.

### Notification channels

- [X] T027 En `CueApplication.kt` (`Application.onCreate`), crear los 4 nuevos canales de notificación al arrancar: `routines_running` (IMPORTANCE_LOW, ongoing del foreground), `routines_prewarning` (IMPORTANCE_DEFAULT), `routines_waiting` (IMPORTANCE_LOW), `routines_lost` (IMPORTANCE_LOW). Códigos exactos según ADR-017, ADR-018, y `contracts/prewarning-broadcast.md`.

### Cleanup verificación

- [X] T028 Manifest update aditivo + dependencias Gradle. (a) En `app/src/main/AndroidManifest.xml`: añadir declaración placeholder de `RoutineRunActivity` (será wired correctamente por T044 en US1). Añadir declaración de `BootCompletedReceiver` con `directBootAware=true` y filtros `BOOT_COMPLETED` + `LOCKED_BOOT_COMPLETED` (clase real se crea en T051). Confirmar `AlarmTriggerReceiver` sigue con `directBootAware=true`. Añadir `<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>` si falta. (b) En `gradle/libs.versions.toml` + `app/build.gradle.kts`: añadir `androidx.work:work-runtime-ktx` (version más reciente estable, ADR-017 para `OverlapTimeoutWorker`). (La eliminación de `AlarmRingActivity` del manifest ya se hizo en T002 atómicamente con su archivo.)
- [~] T028a [P] Crear `presentation/routine/now/NowScreenStub.kt` y `NowScreenStubViewModel.kt`: composable placeholder mínimo que muestra el nombre "Cauce" + un mensaje "Ya está listo" + (si US3 ya existe) un botón "Lista de rutinas". Sin lógica de los 3 estados de "Ahora" — solo un destino válido para que `RoutineCompletedScreen` de US1 pueda navegar tras completar la rutina, sin requerir que US2 esté implementada. **Cuando US2 se implementa (T059), este stub se elimina y se reemplaza por `NowScreen.kt` real con sus 3 estados.** Constitution VI: este stub no se mantiene en paralelo con `NowScreen` — se borra en T059.

**Checkpoint**: Foundation ready. US1-US6 pueden comenzar en paralelo si hay capacidad. **Recommendation: hacer US1 sólo primero como MVP antes de paralelizar otras**.

---

## Phase 3: User Story 1 — Disparo y guía paso a paso (Priority: P1) 🎯 MVP

**Goal**: Una rutina (la Matutina, hardcoded ON) dispara a su hora, toma pantalla completa sobre cualquier app o lock screen, suena y vibra, y guía al usuario por sus 12 pasos hasta completarla. El timer de cada paso es wall-time real. Tras completar, pantalla "Rutina completada" durante 10s y vuelve a Ahora.

**Independent Test**: con permisos otorgados, programar Matutina a +3 min (build flavor o trick manual), bloquear el dispositivo, esperar. Verificar disparo + sonido + vibración + guía paso a paso con "Ya lo hice" + completada al final.

### Tests for User Story 1

- [X] T029 [P] [US1] Unit test `app/src/test/.../domain/execution/StepTimerTest.kt` — verifica que `computeStepTimer` calcula remaining correcto con varios `startedAt`/`now`, incluye boundary `remaining == 0`, no negativos.
- [X] T030 [P] [US1] Unit test `domain/usecases/ShouldFireRoutineNowUseCaseTest.kt` — verifica ventana 15 min boundary (FR-021a): now=trigger+14:59 → fire; now=trigger+15:01 → no-fire.
- [X] T031 [P] [US1] Unit test `domain/usecases/AdvanceStepUseCaseTest.kt` — verifica que advance del step N marca Done y crea N+1 como Running; advance del último step transiciona execution a Completed.
- [X] T032 [P] [US1] Unit test `domain/usecases/SkipStepUseCaseTest.kt` — verifica que skip de paso obligatorio marca Skipped; skip de paso opcional marca NotApplicable.
- [X] T033 [P] [US1] Unit test `domain/usecases/PostponeStepUseCaseTest.kt` — verifica que postpone +5 acumula offset, desplaza startedAt, y programa una notif (mock).
- [X] T034 [P] [US1] Unit test `domain/usecases/CompleteRoutineUseCaseTest.kt` y `AbandonRoutineUseCaseTest.kt` — verifica transiciones a Completed/Abandoned + dispatch handover a WaitingTurn si existe (mock).
- [ ] T035 [P] [US1] Unit test `data/execution/ExecutionRepositoryImplTest.kt` (con Room in-memory) — verifica state machine: transiciones válidas funcionan, inválidas lanzan `IllegalStateException`. Cubre invariantes 1-5 de `contracts/execution-repository.md`.
- [X] T036 [P] [US1] Unit test `presentation/routine/run/RoutineRunViewModelTest.kt` con `MainDispatcherRule` — verifica UiState combina ActiveExecutionSnapshot + tickerFlow + ClockProvider mockeado.
- [ ] T037 [P] [US1] Instrumentado `androidTest/.../presentation/routine/run/RoutineRunScreenTest.kt` — composable con execution fake en paso 6/12, verifica: nombre de rutina, indicador "Paso 6 de 12", timer en 02:00, los 3 botones presentes y clickables.

### Implementation for User Story 1

- [X] T038 [P] [US1] Crear UseCases en `domain/usecases/`: `ShouldFireRoutineNowUseCase.kt`, `StartRoutineUseCase.kt`, `AdvanceStepUseCase.kt`, `SkipStepUseCase.kt`, `PostponeStepUseCase.kt`, `CompleteRoutineUseCase.kt`, `AbandonRoutineUseCase.kt`. Cada uno con `suspend fun execute(...)`.
- [X] T039 [US1] Extender `data/scheduler/AlarmActions.kt`: añadir `ACTION_ROUTINE_TRIGGER`, `ACTION_PREWARNING`, `EXTRA_ROUTINE_ID`, `EXTRA_TRIGGERED_AT` (constantes según `contracts/routine-trigger-broadcast.md`).
- [X] T040 [US1] Extender `data/scheduler/AlarmTriggerReceiver.kt`: añadir `handleRoutineTrigger` y `handlePrewarning`. Inyectar `ShouldFireRoutineNowUseCase` y `NotifyPrewarningUseCase` (este último de Polish, stub temporal). Actualizar `<intent-filter>` en manifest.
- [X] T041 [US1] Actualizar `data/ringer/AlarmRingService.kt` (heredado de feature 001): cambiar a recibir `ACTION_START_ROUTINE` con `EXTRA_ROUTINE_ID`. Cuando recibe el intent: si hay execution Running, crear WaitingTurn (US3+); si no, crear Running, arrancar foreground con `RoutineForegroundNotification`, llamar a `AlarmRinger.start()`, lanzar `RoutineRunActivity` vía PendingIntent con BAL opt-in. Eliminar la lógica antigua de TEST_ALARM si ya no aplica (Constitution VI).
- [X] T042 [US1] Crear `data/ringer/RoutineForegroundNotification.kt`: builder de la notif persistente del foreground service. Canal `routines_running`. Style BigText. ContentIntent → PendingIntent a `RoutineRunActivity`. setOngoing(true).
- [X] T043 [US1] En `AlarmRingService`, implementar `startNotificationUpdater()` coroutine que collecta `executionRepository.observeActiveExecution()` y actualiza la notif cada 60s (ADR-018). En `onDestroy`, cancela el job.
- [X] T044 [P] [US1] Crear `presentation/routine/run/RoutineRunActivity.kt`: declarada en manifest con `showWhenLocked=true`, `turnScreenOn=true`, `launchMode=singleTop`, `taskAffinity=""`, `excludeFromRecents=true`, theme full-screen. Inyecta ViewModel via Hilt. Override `onBackPressed()` → `moveTaskToBack(true)` (FR-026a, no `finish`).
- [X] T045 [P] [US1] Crear `presentation/routine/run/RoutineRunViewModel.kt`: combina `executionRepository.observeActiveExecution()` + `tickerFlow(1.seconds)` + `clockProvider.now()`. Expone `StateFlow<RoutineRunUiState>`. Métodos: `advanceStep()`, `skipStep()`, `postponeStep(option)`. Cada uno invoca el UseCase correspondiente.
- [X] T046 [P] [US1] Crear `presentation/routine/run/RoutineRunUiState.kt`: data class según `contracts/routine-run-service.md`.
- [X] T047 [P] [US1] Crear `presentation/routine/run/RoutineRunScreen.kt`: composable de la pantalla full-screen — TopAppBar transparente con nombre de la rutina, indicador "Paso X de Y" segmentado, título del paso grande, imagen demostrativa (placeholder) si aplica, `StepTimerRing`, botón FilledButton grande "Ya lo hice", botones TextButton "Posponer paso" y "Saltar paso". Layout vertical espacioso.
- [X] T048 [P] [US1] Crear `presentation/routine/run/StepTimerRing.kt`: Compose composable del anillo timer — Canvas con arco circular que decrece proporcionalmente al `remaining/stepDuration`, color `colorScheme.primary`. Al `remaining == 0`, cambia color a `colorScheme.tertiary` y opcionalmente un pulse sutil. Texto "MM:SS" centrado.
- [X] T049 [P] [US1] Crear `presentation/routine/completed/RoutineCompletedScreen.kt` + `RoutineCompletedViewModel.kt`: pantalla breve "Rutina [nombre] completa" + resumen mínimo (pasos completados, saltados, duración real vs estimada) + botón "Cerrar". Auto-close tras 10s vía `LaunchedEffect { delay(10_000); onClose() }`. Al cerrarse navega a la destination "now" (que en MVP-only-US1 es el `NowScreenStub` de T028a; cuando US2 se implementa, T059 lo reemplaza por `NowScreen` con sus 3 estados).
- [X] T050 [P] [US1] Mover `DismissComposable.kt` a `presentation/routine/run/` (Constitution IV — reuso de la abstracción). `RoutineRunScreen` lo invoca con `DismissMethod.ButtonDismiss` por defecto.
- [X] T051 [US1] **BootCompletedReceiver + ResumeRoutineAfterBootUseCase**: crear `data/scheduler/BootCompletedReceiver.kt` con `directBootAware=true`, filtros `BOOT_COMPLETED` + `LOCKED_BOOT_COMPLETED`. Crear `domain/usecases/ResumeRoutineAfterBootUseCase.kt` con lógica: (a) recovery de Running ≤2h → reanudar; (b) Running >2h → Abandoned; (c) rutinas que disparaban durante reboot, ≤15min → fire ahora; >15min → Lost. Tests asociados como parte de Polish (T093-T095). Declarar en manifest (T028 ya lo dejó preparado).
- [ ] T052 [US1] Test instrumentado manual + automatizado de SC-003 y SC-004: programar matutina, reboot a las 02:00, verificar disparo a las 08:00. Documentar en `docs/runbooks/feature-002-test-protocol.md` (nuevo). Marcar como **bloqueante para cerrar US1**.
- [ ] T053 [US1] Verificación manual del path crítico en POCO F5 (Constitution III): rutina dispara con dispositivo bloqueado, sobre otra app, después de reboot. Resultado documentado en el runbook.

**Checkpoint US1**: la matutina dispara, suena, vibra, guía paso a paso, completa, vuelve a Ahora. La app es **funcional con solo US1** (sin Lista, sin Día completo, sin Onboarding — accesos a través de Settings del SO para permisos).

---

## Phase 4: User Story 2 — Pantalla "Ahora" como home (Priority: P2)

**Goal**: La pantalla principal de la app responde a "¿qué toca ahora?" con 3 estados (A activa, B tiempo libre, C día completo) y el edge case D (todas OFF).

**Independent Test**: abrir la app en 3 momentos distintos del día + cuando no hay rutinas activas. Verificar comunicación clara sin navegar a otra pantalla.

### Tests for User Story 2

- [X] T054 [P] [US2] Unit test `domain/usecases/GetCurrentRoutineUseCaseTest.kt` — parameterized, verifica los 4 estados (A activa, B con próximas, C día completo, D todas-OFF) según un Clock injectable.
- [ ] T055 [P] [US2] Unit test `presentation/routine/now/NowViewModelTest.kt` con `MainDispatcherRule`.
- [ ] T056 [P] [US2] Instrumentado `androidTest/.../presentation/routine/now/NowScreenTest.kt` — verifica los 3 estados de UI con fake states.

### Implementation for User Story 2

- [X] T057 [P] [US2] Crear UseCases: `domain/usecases/GetCurrentRoutineUseCase.kt`, `GetNextRoutineTodayUseCase.kt`, `GetFirstRoutineTomorrowUseCase.kt`. Inyectan `RoutineRepository`, `ExecutionRepository`, `ClockProvider`.
- [X] T058 [P] [US2] Crear `presentation/routine/now/NowViewModel.kt` y `NowUiState.kt` (sealed interface: `RoutineActive`, `FreeTime`, `DayComplete`, `NoEnabledRoutines`).
- [X] T059 [P] [US2] Crear `presentation/routine/now/NowScreen.kt`: composable que branch sobre `NowUiState`. Layout espacioso, Material 3, FilledButton/TextButton according al estado. **Elimina `NowScreenStub.kt` y `NowScreenStubViewModel.kt` de T028a** — el stub se reemplaza por esta implementación real (Constitution VI: entrega limpia, sin legacy paralelo). Actualizar el routing para que la destination "now" apunte a `NowScreen` en lugar del stub.
- [X] T060 [US2] Routing: configurar `Navigation.kt` para `Now` como destino default post-onboarding. Botón contextual "Ver todas las rutinas" → navigate a Lista; "Ver día completo" → navigate a Día.
- [X] T061 [US2] `MainActivity` → host de Compose, usa `OnboardingState.isCompleted` para decidir start destination (Now vs Onboarding).

**Checkpoint US2**: la pantalla "Ahora" es funcional como home. US1 + US2 = MVP usable estable.

---

## Phase 5: User Story 3 — Activación gradual (Priority: P3)

**Goal**: Lista de rutinas con switches on/off. Default solo Matutina ON. Cambios persisten y reprograman alarmas.

**Independent Test**: instalar app limpia, verificar default. Activar Mediodía → debe disparar a las 13:00. Desactivar Caminata → no aparece en pre-avisos ni dispara.

### Tests for User Story 3

- [ ] T062 [P] [US3] Unit test `domain/usecases/ToggleRoutineEnabledUseCaseTest.kt` — verifica que persiste switch y dispara reprograma.
- [ ] T063 [P] [US3] Unit test `domain/usecases/ReprogramAllAlarmsUseCaseTest.kt` — verifica que cancela todas y programa solo las activas (con mock de `RoutineScheduler`).
- [ ] T064 [P] [US3] Unit test `domain/scheduling/RoutineAlarmIdsTest.kt` — verifica que los IDs no colisionan entre rutinas/kinds, y son deterministas.
- [ ] T065 [P] [US3] Instrumentado `androidTest/.../presentation/routine/list/RoutineListScreenTest.kt` — verifica orden cronológico, switches, taps.

### Implementation for User Story 3

- [ ] T066 [P] [US3] Crear UseCases: `domain/usecases/ToggleRoutineEnabledUseCase.kt`, `ReprogramAllAlarmsUseCase.kt`.
- [ ] T067 [P] [US3] Crear `presentation/routine/list/RoutineListViewModel.kt` (consume `RoutineRepository.observeAllRoutines()`).
- [ ] T068 [P] [US3] Crear `presentation/routine/list/RoutineListScreen.kt`: TopAppBar "Mis rutinas", LazyColumn de cards, cada card con nombre, hora, # pasos, duración total, Material 3 Switch on/off.
- [ ] T069 [US3] Routing: Lista → tap card → navigate a Detalle (US6); tap switch → invoca `ToggleRoutineEnabledUseCase`.

**Checkpoint US3**: el usuario controla qué rutinas usar. US1+US2+US3 = MVP completo desde el punto de vista funcional excepto onboarding.

---

## Phase 6: User Story 4 — Onboarding la primera vez (Priority: P4)

**Goal**: 3 sub-pantallas la primera vez (Bienvenida, Permisos con runtime + HyperOS deep-link, Empezar con poco). Solo aparece una vez.

**Independent Test**: install limpio → ver las 3 pantallas → llegar a "Ahora". Cerrar y reabrir → directo a "Ahora", sin onboarding.

### Tests for User Story 4

- [ ] T070 [P] [US4] Unit test `domain/usecases/CompleteOnboardingUseCaseTest.kt`.
- [ ] T071 [P] [US4] Unit test `presentation/onboarding/OnboardingViewModelTest.kt`.
- [ ] T072 [P] [US4] Instrumentado `androidTest/.../presentation/onboarding/OnboardingNavigationTest.kt` — verifica nav 6.1 → 6.2 → 6.3, back desde HyperOS vuelve a 6.2, "Después" salta 6.2 entera.
- [ ] T073 [P] [US4] Instrumentado `androidTest/.../presentation/onboarding/PermissionsScreenTest.kt` — verifica las dos secciones (runtime + HyperOS) y la botonera.

### Implementation for User Story 4

- [ ] T074 [P] [US4] Crear UseCase `domain/usecases/CompleteOnboardingUseCase.kt`.
- [ ] T075 [P] [US4] Crear `presentation/onboarding/OnboardingViewModel.kt` (scope al subgraph onboarding).
- [ ] T076 [P] [US4] Crear `presentation/onboarding/WelcomeScreen.kt` y `presentation/onboarding/StartSmallScreen.kt`.
- [ ] T077 [US4] Crear `presentation/onboarding/PermissionsScreen.kt`: dos secciones secuenciales (runtime requests + sección "Configurar HyperOS" con botón). `ActivityResultContracts.RequestMultiplePermissions` para runtime. Botón HyperOS → `navController.navigate("permissions/hyperos")`.
- [ ] T078 [US4] Crear `presentation/onboarding/OnboardingNavigation.kt`: nested NavGraph dentro de la app main NavGraph (route "onboarding") con destinos: welcome, permissions, permissions/hyperos (reusa `HyperOsPermissionsScreen` de feature 001), start_small. ADR-019.
- [ ] T079 [US4] Integrar onboarding en MainActivity / NavGraph principal: si `OnboardingState.isCompleted == false`, start destination = "onboarding"; else "now". Al completar, set isCompleted=true y popUpTo("onboarding") inclusive=true.

**Checkpoint US4**: primera vez completa, app usable post-onboarding.

---

## Phase 7: User Story 5 — Vista del día completo (Priority: P5)

**Goal**: Timeline vertical con rutinas activadas, bloques proporcionales a duración, marca de "ahora mismo".

**Independent Test**: con Matutina + Cena activadas, abrir Día → ver dos bloques en sus horas + marca "ahora" en posición horaria.

### Tests for User Story 5

- [ ] T080 [P] [US5] Unit test `domain/usecases/GetEnabledRoutinesForTodayUseCaseTest.kt`.
- [ ] T081 [P] [US5] Unit test `presentation/routine/day/DayTimelineViewModelTest.kt`.
- [ ] T082 [P] [US5] Instrumentado `androidTest/.../presentation/routine/day/DayTimelineScreenTest.kt`.

### Implementation for User Story 5

- [ ] T083 [P] [US5] Crear UseCase `domain/usecases/GetEnabledRoutinesForTodayUseCase.kt`.
- [ ] T084 [P] [US5] Crear `presentation/routine/day/DayTimelineViewModel.kt`.
- [ ] T085 [P] [US5] Crear `presentation/routine/day/DayTimelineScreen.kt`: timeline vertical con bloques proporcionales (height = `duration.toMinutes() * dpPerMinute`). Marca de "ahora" con `colorScheme.primary` y un pequeño icono "▶".
- [ ] T086 [US5] Routing: tap bloque → navigate a Detalle.

**Checkpoint US5**: panorama temporal disponible.

---

## Phase 8: User Story 6 — Detalle de rutina (Priority: P6)

**Goal**: Vista informativa de una rutina con todos sus pasos.

**Independent Test**: navegar a Detalle desde Lista o Día → ver todos los pasos en orden con duración. Sin controles de edición.

### Tests for User Story 6

- [ ] T087 [P] [US6] Instrumentado `androidTest/.../presentation/routine/detail/RoutineDetailScreenTest.kt`.

### Implementation for User Story 6

- [ ] T088 [P] [US6] Crear `presentation/routine/detail/RoutineDetailViewModel.kt`.
- [ ] T089 [P] [US6] Crear `presentation/routine/detail/RoutineDetailScreen.kt`: TopAppBar con nombre + back, header con datos generales, LazyColumn de step cards.

**Checkpoint US6**: las 6 pantallas existen. Funcionalidad MVP completa.

---

## Phase 9: Polish & Cross-Cutting Concerns

**Purpose**: Cubrir features cross-cutting que aplican a múltiples US (pre-aviso, superposición, persistencia post-reboot, notif silenciosas, validación final).

### Pre-aviso (FR-009, contracts/prewarning-broadcast.md)

- [ ] T090 [P] Unit test `domain/usecases/NotifyPrewarningUseCaseTest.kt`.
- [ ] T091 [P] Instrumentado `androidTest/.../data/scheduler/PrewarningTest.kt`.
- [ ] T092 Crear `domain/usecases/NotifyPrewarningUseCase.kt` + `data/scheduler/PrewarningNotification.kt`. Verifica que la rutina sigue enabled antes de emitir. Canal `routines_prewarning`. Texto "En 10 min empieza [nombre]". Tap → "Ahora".

### Post-reboot recovery (FR-021, FR-021a, ADR-016)

- [ ] T093 [P] Unit test `domain/usecases/ResumeRoutineAfterBootUseCaseTest.kt` — verifica todos los casos (Running ≤2h, Running >2h, missed ≤15min, missed >15min). Cubre EC1-EC4.
- [ ] T094 [P] Instrumentado `androidTest/.../data/scheduler/BootCompletedReceiverTest.kt`.

### Superposición (FR-022-024a, ADR-017)

- [ ] T095 [P] Unit test `domain/usecases/LoseRoutineByOverlapUseCaseTest.kt`.
- [ ] T096 [P] Unit test del handover en `CompleteRoutineUseCaseTest.kt` (extender): promueve WaitingTurn a Running.
- [ ] T097 Crear `data/scheduler/OverlapTimeoutWorker.kt` (CoroutineWorker) que se programa con WorkManager al crear una WaitingTurn. En `doWork`, verifica state actual y, si sigue WaitingTurn, llama a `LoseRoutineByOverlapUseCase`.
- [ ] T098 Crear `domain/usecases/LoseRoutineByOverlapUseCase.kt` + `data/scheduler/NotifyLostNotification.kt` (canal `routines_lost`, IMPORTANCE_LOW). Reprograma la rutina perdida para mañana invocando `ReprogramAllAlarmsUseCase`.
- [ ] T099 Crear `domain/usecases/NotifyWaitingUseCase.kt` + `data/scheduler/NotifyWaitingNotification.kt` (canal `routines_waiting`, IMPORTANCE_LOW). Invocada cuando una nueva execution se crea con WaitingTurn.
- [ ] T100 Extender `StartRoutineUseCase`: si hay execution Running, crea WaitingTurn + invoca `NotifyWaitingUseCase` + programa `OverlapTimeoutWorker`.

### Day rollover

- [ ] T101 [P] Crear `domain/usecases/PurgeOldExecutionsUseCaseTest.kt` (unit) + `PurgeOldExecutionsUseCase.kt`. Invocado lazy en el primer `GetCurrentRoutineUseCase` del día nuevo (verificación de date change), o programado en un `BroadcastReceiver` que escucha `ACTION_DATE_CHANGED`.

### Documentación + verificación final

- [ ] T102 [P] Actualizar `CLAUDE.md` sección "Permisos del manifest": confirmar que están todos (`SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `RECEIVE_BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `WAKE_LOCK`, `VIBRATE`, `POST_NOTIFICATIONS`, etc.). Actualizar también "Active plan" y mencionar que feature 002 está completa.
- [ ] T103 [P] Actualizar `docs/runbooks/hyperos-checklist.md` si feature 002 añadió nuevos requisitos (esperado: ninguno nuevo, mantener).
- [ ] T104 [P] Auditoría manual de filosofía TDAH: grep `app/src/main/res/values/strings.xml` por signos de exclamación efusivos, palabras como "fallaste", "racha", emojis, lenguaje de culpa. Confirmar 0 violaciones (SC-009).
- [ ] T105 `./gradlew assembleDebug` debe pasar sin warnings nuevos. `./gradlew test` todo verde. `./gradlew lint` clean.
- [ ] T106 Verificación manual completa según `quickstart.md`: ejecutar smoke test 2-min + verificar SC-001 a SC-010. Documentar resultados en `docs/runbooks/feature-002-test-protocol.md`.
- [ ] T107 Verificar en `AndroidManifest.xml`: 0 referencias a `AlarmRingActivity` (eliminada), declaración correcta de `RoutineRunActivity`, `BootCompletedReceiver`, `AlarmTriggerReceiver` con todos los actions necesarios. Constitution VI: entrega limpia.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: arranca inmediatamente. Sin dependencias.
- **Phase 2 (Foundational)**: depende de Phase 1 completa. **BLOQUEA todas las US**.
- **Phase 3 (US1)**: depende de Phase 2. MVP entregable solo.
- **Phase 4 (US2)**: depende de Phase 2. Independiente de US1 funcionalmente pero comparte stack.
- **Phase 5 (US3)**: depende de Phase 2. Independiente.
- **Phase 6 (US4)**: depende de Phase 2 + dispone de HyperOsPermissionsScreen (feature 001).
- **Phase 7 (US5)**: depende de Phase 2 + Phase 5 (US3) para que el toggle on/off tenga sentido.
- **Phase 8 (US6)**: depende de Phase 2.
- **Phase 9 (Polish)**: depende de US1-US6 completas para validación final. Algunas subtasks (BootCompleted basic, prewarning stub) ya están en US1 — Polish las completa con tests + edge cases.

### User Story Dependencies

- US1 (P1) independiente. **Solo US1 = MVP usable**.
- US2 (P2) independiente — pero más útil con US3 (toggles) y US5 (timeline).
- US3 (P3) independiente.
- US4 (P4) independiente, no bloquea ninguna otra US (los permisos se pueden otorgar manualmente desde Settings).
- US5 (P5) idealmente después de US3 para que tenga sentido el toggle.
- US6 (P6) idealmente después de US3 (entry point natural desde Lista).

### Within Each User Story

- Tests primero (unitarios marcados [P] paralelizables).
- UseCases (domain) antes de ViewModels (presentation).
- ViewModels antes de Composables.
- Composables independientes [P] paralelizables.
- Routing al final.

### Parallel Opportunities

- **Phase 1 (Setup)**: T003-T006 paralelizables.
- **Phase 2 (Foundational)**: T007-T015 (domain) paralelizables entre sí; T016-T020 (Room) son sequential dentro del bloque pero el bloque puede paralelizar con domain.
- **Phase 3 (US1)**: T029-T037 (todos los tests) paralelizables entre sí. T038 (UseCases) y los composables T044-T050 paralelizables.
- **US2, US3, US4, US5, US6** entre sí: si hubiera más manos, todas pueden arrancar en paralelo tras Phase 2.

---

## Parallel Example: User Story 1 (Tests)

```
Lanzar todos los tests para US1 simultáneamente:
- T029 StepTimerTest
- T030 ShouldFireRoutineNowUseCaseTest
- T031 AdvanceStepUseCaseTest
- T032 SkipStepUseCaseTest
- T033 PostponeStepUseCaseTest
- T034 CompleteRoutineUseCaseTest + AbandonRoutineUseCaseTest
- T035 ExecutionRepositoryImplTest
- T036 RoutineRunViewModelTest
- T037 RoutineRunScreenTest (instrumentado)
```

---

## Implementation Strategy

### MVP First (US1 solo)

1. Phase 1 (Setup): 6 tasks
2. Phase 2 (Foundational): 22 tasks
3. Phase 3 (US1): 25 tasks
4. **STOP y validar**: matutina dispara, guía, completa, post-reboot funciona
5. **Demo / dogfood durante días**

Total MVP US1: ~53 tasks. Foundación + matutina funcional.

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. + US1 → matutina funciona (MVP)
3. + US2 → home "Ahora" disponible
4. + US3 → activar más rutinas
5. + US4 → onboarding pulido
6. + US5 → vista del día
7. + US6 → detalle de rutina
8. + Polish → producto cerrado

### Total tasks: ~107

| Phase | Tasks | Tipo |
|---|---|---|
| 1 Setup | 6 | infra |
| 2 Foundational | 22 | core técnico |
| 3 US1 (P1) MVP | 25 | tests + impl |
| 4 US2 (P2) | 8 | tests + impl |
| 5 US3 (P3) | 8 | tests + impl |
| 6 US4 (P4) | 10 | tests + impl |
| 7 US5 (P5) | 7 | tests + impl |
| 8 US6 (P6) | 3 | tests + impl |
| 9 Polish | 18 | cross-cutting + validación final |

---

## Notes

- **[P]** marca paralelizables (distinto archivo, sin dependencias dentro del bloque).
- **[US#]** etiqueta tasks de fases de user story para trazabilidad. Setup/Foundational/Polish no llevan etiqueta.
- Tests primero (sin TDD estricto pero siempre antes del checkpoint de cierre de la US).
- Commit recomendado tras cada **checkpoint** (no por task — granularidad media).
- **Constitution III** (fiabilidad de alarma): T052 y T053 son bloqueantes para cerrar US1. **No se omite la verificación manual en POCO F5**.
- Avoid: cross-story dependencies que rompan independencia. Cada US debe ser deliverable solo (incluso si visualmente la app necesita las otras para ser completa).
