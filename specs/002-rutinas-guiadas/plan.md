# Implementation Plan: Rutinas guiadas multi-paso (MVP Cauce)

**Branch**: `002-rutinas-guiadas` | **Date**: 2026-06-09 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/002-rutinas-guiadas/spec.md`

## Summary

Cauce es una app personal Android que funciona como **función ejecutiva externa** para una persona con sospecha de TDAH adulto. La feature 002 reemplaza el modelo de "alarmas individuales" de feature 001 por **rutinas multi-paso guiadas**: 5 rutinas hardcoded (matutina, mediodía, caminata, cena, nocturna) que disparan a hora fija, toman pantalla completa sobre cualquier app (incluso con dispositivo bloqueado), y guían al usuario paso a paso con un timer visual por paso. La pantalla "Ahora" responde permanentemente a "¿qué toca hacer ahora?" con tres estados (rutina activa, tiempo libre con próximas rutinas, día completo).

**Aproximación técnica**: la feature reusa al máximo la infraestructura de alarmas de feature 001 (AlarmManager.setAlarmClock, AlarmTriggerReceiver, AlarmRingService, permisos HyperOS), introduce Room como persistencia primaria del proyecto (datos de rutinas, estado de progreso, ejecuciones del día), añade Navigation 3 routing para 6 pantallas (Ahora, Rutina en ejecución, Lista, Detalle, Día completo, Onboarding 3-pasos), implementa timer wall-time real (persiste `triggerTime`, calcula `remaining = triggerTime - now()`), y reemplaza la `AlarmRingActivity` actual por una nueva multi-paso. Se proponen **6 ADRs nuevos** (014-019) para decisiones técnicas no triviales identificadas en research.

## Technical Context

**Language/Version**: Kotlin 2.3.21 (JDK 17 toolchain).

**Primary Dependencies**:
- Jetpack Compose (BOM 2026.05.00) + Material 3 + Material You dynamic color
- Navigation 3 (androidx.navigation3 1.1.0) — ADR-009
- Hilt 2.59.2 con KSP 2.3.8 — ADR-007
- Room 2.7.2 — ADR-008 (primer uso real en este proyecto; feature 001 lo cableó sin entidades)
- WorkManager (`androidx.work:work-runtime-ktx`) — ADR-017 (timeouts no-exactos de superposición; sobrevive a kill y reboot)
- Coroutines + Flow
- `android.media.MediaPlayer` — ADR-006 (prohibido ExoPlayer para ringtones)
- `AlarmManager.setAlarmClock` — ADR-001

**Storage**: Room (local, sin red). Tablas: `routines`, `steps`, `routine_executions`, `step_executions`, `routine_enabled_state`, `onboarding_state`. Detalle completo en `data-model.md`.

**Testing**:
- Unit tests JVM puros: `app/src/test/` — JUnit 4, kotlinx.coroutines.test, Turbine (Flow), MockK
- Instrumentados: `app/src/androidTest/` — Hilt Android Testing, Compose Test, `HiltTestRunner` custom
- **Sin Robolectric** (ADR-012)

**Target Platform**: Android 14+ (minSdk 34, targetSdk 36, compileSdk 36 — Android 16). Device de referencia: POCO F5 con HyperOS.

**Project Type**: Mobile-app nativa (single-module Gradle, Compose-only).

**Performance Goals**:
- Pantalla "Ahora" responde a "¿qué toca ahora?" en <2s de lectura (SC-002).
- Notificación persistente actualiza UI por minuto (no por segundo) para no drenar batería (ADR-018).
- Reprogramación de alarmas tras `BOOT_COMPLETED` debe completar en <500ms (no hay UI; corre en `directBootAware` receiver).

**Constraints**:
- 100% offline. Sin Play Services. Sin red. Sin cuentas. Sin sincronización.
- Tema único oscuro. Material You dynamic color del wallpaper (no colores fijos).
- Tipografía Roboto Flex.
- Filosofía TDAH como ancla permanente (sin streaks, sin culpa, lenguaje calmado, una tarea por pantalla).
- Reuso obligatorio de feature 001 (no duplicar AlarmTriggerReceiver, AlarmRingService, AlarmRinger, PendingIntents, HyperOS permissions).
- `DismissMethod` sealed interface (ADR-010) intacta — esta feature solo usa `ButtonDismiss` pero la abstracción se mantiene para QrScan/MathProblem futuros.

**Scale/Scope**:
- 5 rutinas, 39 pasos efectivos totales (12 matutina + 4 mediodía + 11 caminata + 4 cena + 8 nocturna; "Volver a casa" de Caminata fusionado con paso anterior).
- 6 pantallas Compose + 1 Activity full-screen.
- Hasta 10 alarmas programadas simultáneamente (5 disparos + 4 pre-avisos; matutina no tiene pre-aviso).
- 1 usuario único (sin multi-tenancy).
- Volumen de datos: <1MB ever (las rutinas son fijas, las ejecuciones se podrían acumular pero feature 002 no incluye historial — se sobrescribe la ejecución de hoy al pasar el día).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cumplimiento | Notas |
|---|---|---|
| **I. Honestidad técnica** | ✅ | Toda API Android usada en este plan se verifica contra developer.android.com en `research.md` (no asumir de memoria). `MediaPlayer` con `USAGE_ALARM`, `setAlarmClock`, `START_REDELIVER_INTENT`, `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`, etc. |
| **II. Clean Architecture estricta** | ✅ | `domain/routine/`, `domain/execution/`, `domain/onboarding/` sin imports Android. ViewModels solo consumen interfaces de `RoutineRepository`, `ExecutionRepository`, `OnboardingRepository`. `data/routine/`, `data/execution/`, `data/onboarding/` implementan los contratos con Room + AlarmManager. **Zero violaciones planificadas.** |
| **III. Fiabilidad de la alarma como invariante** | ✅ | Sigue usándose `setAlarmClock` (ADR-001). El path crítico AlarmManager → AlarmTriggerReceiver → AlarmRingService → Activity se mantiene; solo cambia el contenido de la Activity (de 1-paso a N-pasos). Sin overlay puro, sin `setExact`/`setExactAndAllowWhileIdle`. **Tests instrumentados nuevos para el service updateado** + verificación manual en POCO F5 antes de cerrar la feature. |
| **IV. Extensibilidad del DismissMethod** | ✅ | `DismissMethod.ButtonDismiss` sigue siendo el único método usado. La nueva pantalla `RoutineRunActivity` lo invoca igual que `AlarmRingActivity` lo hacía. **La sealed interface no se modifica.** Nuevos métodos futuros (QR, math) se añaden sin tocar `RoutineRunActivity` ni `RoutineRunViewModel`. |
| **V. Diagnóstico antes que parche** | ✅ | Los 9 problemas técnicos no triviales identificados se resuelven en `research.md` con análisis de mecanismo + alternativas consideradas + decisión justificada, no con parches puntuales. |
| **VI. Entrega limpia** | ✅ | La `AlarmRingActivity` antigua y `MainScreen` del placeholder se **eliminan** (no se mantienen como legacy junto a las nuevas). Migración a Room reemplaza por completo cualquier estado in-memory de feature 001 (no hay actualmente). |
| **VII. Disciplina portfolio sobre velocidad** | ✅ | Tests unitarios para todos los UseCases nuevos, ViewModels con `MainDispatcherRule`, composables con `ComposeTestRule`. Cada nueva decisión técnica → ADR. Runbook actualizado si la prueba manual cambia. |

**Resultado del Gate**: **PASS — todos los 7 principios cumplidos sin desviación**. No hay justificaciones requeridas en Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/002-rutinas-guiadas/
├── plan.md              # This file
├── research.md          # 9 decisiones técnicas + 6 ADRs propuestos
├── data-model.md        # Entities Room + estado de ejecución + transiciones
├── quickstart.md        # Test plan manual + instrumentado por US y SC
├── contracts/           # Contratos internos (Service↔Activity, Receiver, Repos)
│   ├── routine-run-service.md
│   ├── routine-trigger-broadcast.md
│   ├── prewarning-broadcast.md
│   ├── routine-repository.md
│   └── execution-repository.md
├── checklists/
│   └── requirements.md  # Quality checklist (16/16 ✅ post-clarify)
└── spec.md              # Feature specification (post-clarify)
```

### Source Code (repository root)

```text
app/src/main/java/com/tioben08/cue/
├── presentation/
│   ├── routine/
│   │   ├── now/             # Pantalla "Ahora" (home, 3 estados)
│   │   │   ├── NowScreen.kt
│   │   │   ├── NowViewModel.kt
│   │   │   └── NowUiState.kt
│   │   ├── run/             # Pantalla "Rutina en ejecución" + Activity
│   │   │   ├── RoutineRunActivity.kt
│   │   │   ├── RoutineRunScreen.kt
│   │   │   ├── RoutineRunViewModel.kt
│   │   │   ├── RoutineRunUiState.kt
│   │   │   ├── StepTimerRing.kt   # composable del anillo timer
│   │   │   └── DismissComposable.kt  # YA EXISTE de feature 001, sin cambios
│   │   ├── list/            # Pantalla "Lista de rutinas" (con switches)
│   │   │   ├── RoutineListScreen.kt
│   │   │   └── RoutineListViewModel.kt
│   │   ├── detail/          # Pantalla "Detalle de rutina"
│   │   │   ├── RoutineDetailScreen.kt
│   │   │   └── RoutineDetailViewModel.kt
│   │   ├── day/             # Pantalla "Vista del día completo"
│   │   │   ├── DayTimelineScreen.kt
│   │   │   └── DayTimelineViewModel.kt
│   │   └── completed/       # Pantalla breve "Rutina completada"
│   │       ├── RoutineCompletedScreen.kt
│   │       └── RoutineCompletedViewModel.kt
│   ├── onboarding/          # 3 sub-pantallas
│   │   ├── OnboardingNavigation.kt
│   │   ├── WelcomeScreen.kt
│   │   ├── PermissionsScreen.kt       # incluye runtime + deep-link HyperOS
│   │   ├── StartSmallScreen.kt
│   │   └── OnboardingViewModel.kt
│   ├── permissions/         # YA EXISTE (HyperOsPermissionsScreen, etc.) — sin cambios
│   └── theme/               # Roboto Flex + Material You dynamic color (refactor de feature 001)
├── domain/
│   ├── routine/
│   │   ├── Routine.kt           # data class
│   │   ├── Step.kt
│   │   ├── RoutineId.kt         # value class
│   │   ├── StepOrder.kt         # value class
│   │   └── RoutineRepository.kt # interface
│   ├── execution/
│   │   ├── RoutineExecution.kt  # data class (estado runtime)
│   │   ├── StepExecution.kt
│   │   ├── ExecutionState.kt    # sealed (Pending, Running, WaitingTurn, Completed, Abandoned, Lost)
│   │   ├── StepState.kt         # sealed (Pending, Done, Skipped, NotApplicable)
│   │   ├── PostponeOption.kt    # sealed (FiveMin, TenMin)
│   │   └── ExecutionRepository.kt # interface
│   ├── scheduling/
│   │   ├── RoutineScheduler.kt  # interface (programar / cancelar alarmas)
│   │   └── ClockProvider.kt     # interface (System.currentTimeMillis abstraction, ya existe)
│   ├── onboarding/
│   │   ├── OnboardingState.kt
│   │   └── OnboardingRepository.kt # interface
│   ├── alarm/
│   │   └── DismissMethod.kt     # YA EXISTE de feature 001 — sin cambios
│   ├── permissions/             # YA EXISTE — sin cambios
│   └── usecases/
│       ├── GetCurrentRoutineUseCase.kt          # qué mostrar en "Ahora"
│       ├── GetNextRoutineTodayUseCase.kt
│       ├── GetFirstRoutineTomorrowUseCase.kt
│       ├── StartRoutineUseCase.kt               # invocado por Receiver/Service
│       ├── AdvanceStepUseCase.kt                # "Ya lo hice"
│       ├── SkipStepUseCase.kt
│       ├── PostponeStepUseCase.kt
│       ├── CompleteRoutineUseCase.kt
│       ├── AbandonRoutineUseCase.kt             # timeout 2h
│       ├── LoseRoutineByOverlapUseCase.kt       # timeout 30 min superposición
│       ├── ToggleRoutineEnabledUseCase.kt
│       ├── ReprogramAllAlarmsUseCase.kt         # boot, on-toggle
│       ├── ResumeRoutineAfterBootUseCase.kt     # post-reboot recovery
│       ├── ShouldFireRoutineNowUseCase.kt       # ventana 15-min reboot
│       └── CompleteOnboardingUseCase.kt
├── data/
│   ├── routine/
│   │   ├── db/
│   │   │   ├── RoutineEntity.kt
│   │   │   ├── StepEntity.kt
│   │   │   ├── RoutineEnabledStateEntity.kt
│   │   │   ├── RoutineDao.kt
│   │   │   └── RoutineSeeder.kt           # seed las 5 rutinas al primer arranque
│   │   ├── RoutineRepositoryImpl.kt
│   │   └── RoutineMapper.kt               # entity ↔ domain
│   ├── execution/
│   │   ├── db/
│   │   │   ├── RoutineExecutionEntity.kt
│   │   │   ├── StepExecutionEntity.kt
│   │   │   ├── ExecutionDao.kt
│   │   ├── ExecutionRepositoryImpl.kt
│   │   └── ExecutionMapper.kt
│   ├── scheduling/
│   │   ├── AndroidRoutineScheduler.kt     # impl basada en AlarmManager.setAlarmClock
│   │   └── RoutineAlarmIds.kt             # ID-numbering scheme para PendingIntent.requestCode
│   ├── ringer/
│   │   ├── AlarmRingService.kt             # YA EXISTE de feature 001 — UPDATE para lanzar RoutineRunActivity con routineId
│   │   ├── AlarmRinger.kt                  # YA EXISTE — sin cambios
│   │   └── RoutineForegroundNotification.kt  # NEW: notif persistente con timer
│   ├── scheduler/
│   │   ├── AlarmTriggerReceiver.kt         # YA EXISTE — EXTEND para distinguir routine_trigger vs prewarning
│   │   ├── AlarmActions.kt                 # YA EXISTE — añadir ACTION_PREWARNING, ACTION_ROUTINE_TRIGGER
│   │   ├── BootCompletedReceiver.kt        # NEW: directBootAware, reprograma alarmas
│   │   └── PrewarningNotification.kt       # NEW: notif silenciosa 10 min antes
│   ├── permissions/                        # YA EXISTE — sin cambios
│   ├── onboarding/
│   │   ├── db/OnboardingStateDao.kt
│   │   └── OnboardingRepositoryImpl.kt
│   ├── db/
│   │   ├── CauceDatabase.kt                # @Database de Room
│   │   └── Migrations.kt                   # migrations + seed
│   └── time/
│       └── SystemClockProvider.kt          # impl de ClockProvider de feature 001 si ya existe
├── di/
│   ├── DatabaseModule.kt                   # NEW
│   ├── RoutineModule.kt                    # NEW
│   ├── ExecutionModule.kt                  # NEW
│   ├── SchedulingModule.kt                 # NEW
│   ├── RingerModule.kt                     # YA EXISTE — UPDATE para el RoutineRunActivity target
│   ├── PermissionsModule.kt                # YA EXISTE — sin cambios
│   └── OnboardingModule.kt                 # NEW
└── core/
    ├── PendingIntents.kt                   # YA EXISTE — sin cambios
    ├── time/                               # formatters de tiempo, ya existe si aplica
    └── Strings.kt                          # NEW: textos centralizados de la app (todos en res/values/strings.xml realmente)

app/src/main/res/
├── values/
│   ├── strings.xml                          # app_name="Cauce" + textos UI (todos en español)
│   ├── colors.xml                           # tokens base (Material You los override)
│   └── themes.xml
├── values-night/                            # tema oscuro forzado (no hay light)
│   └── themes.xml
├── drawable/
│   └── ... (placeholders SVG estilizados para imágenes demostrativas)
├── font/
│   └── roboto_flex.xml                      # font family Roboto Flex (variable font)
└── xml/
    └── ... (FileProvider si aplica, no aplica acá)

app/src/main/AndroidManifest.xml             # UPDATE: añadir BOOT_COMPLETED, LOCKED_BOOT_COMPLETED, nuevos receivers, RoutineRunActivity sustituye AlarmRingActivity

docs/decisions/
├── 014-rutinas-hardcoded-room-seed.md       # NEW
├── 015-wall-time-timer.md                   # NEW
├── 016-routine-state-machine.md             # NEW
├── 017-overlap-handover.md                  # NEW
├── 018-foreground-notification-per-minute.md # NEW
└── 019-deeplink-onboarding-hyperos.md       # NEW
```

**Structure Decision**: **Single Android module** (la app es solo Android, sin KMP). Clean Architecture en 3 capas (`presentation/` / `domain/` / `data/`) dentro del único módulo Gradle, organizadas por **subdominio funcional** (routine, execution, scheduling, onboarding, permissions, alarm) en lugar de por tipo de clase. Esto sigue la convención ya establecida en feature 001 (alarm/, permissions/) y respeta el principio de **alta cohesión por feature**. La capa `data/` introduce Room por primera vez de forma real (en feature 001 estaba cableado pero sin entidades).

## Phase 0 — Outline & Research

Generado en `research.md`. 9 decisiones técnicas resueltas:

1. **Modelado de las 5 rutinas hardcoded** → Room con seed migration (ADR-014).
2. **Scheduling de alarmas y pre-avisos + ID scheme** → función pura `RoutineAlarmIds.kt` con offsets fijos (no se documenta como ADR, es decisión menor).
3. **Timer wall-time real** → persiste `triggerTime` en lugar de `remaining` (ADR-015).
4. **Estado de rutina y reanudación post-reboot** → state machine en `ExecutionState` + `BootCompletedReceiver` directBootAware (ADR-016).
5. **Superposición de rutinas (handover)** → buffer in-memory + tabla `routine_executions` con campo `state` (ADR-017).
6. **Notificación persistente con timer** → ForegroundService updated cada 60s (ADR-018).
7. **Notificación silenciosa de rutina perdida por superposición** → canal `routines_lost` con `IMPORTANCE_LOW`, sin sonido (sin ADR; decisión derivada de spec + canales Android estándar).
8. **Deep-link onboarding 6.2 → HyperOS checklist** → Navigation 3 nested graph + state hoisting (ADR-019).
9. **Testabilidad sin Robolectric** → mantener patrón de feature 001 (ya ADR-012); no se necesita ADR nuevo.

**Output**: `research.md` con todas las decisiones resueltas y referencias a docs/decisions/014-019.

## Phase 1 — Design & Contracts

**Prerequisites**: `research.md` completo (Phase 0). ✅

### Entidades extraídas

Ver `data-model.md` para detalle completo. Resumen:

- **Routine** (5 rows fijos, seeded en migration)
- **Step** (39 rows fijos, seeded en migration)
- **RoutineEnabledState** (5 rows; switch on/off por rutina, persistido)
- **RoutineExecution** (0..N rows; una por disparo del día, se sobrescribe al pasar el día)
- **StepExecution** (N rows; uno por paso ejecutado dentro de una execution)
- **OnboardingState** (1 row; flag `completed: Boolean`)

State machine: `RoutineExecution.state ∈ {Pending, Running, WaitingTurn, Completed, Abandoned, Lost}`. Transiciones documentadas.

### Contratos internos

Ver `contracts/` para detalle:

- `contracts/routine-run-service.md` — contrato entre `AlarmRingService` y `RoutineRunActivity` (cómo se pasa `routineId`, cómo se notifica de step advance, cómo se cierra).
- `contracts/routine-trigger-broadcast.md` — broadcast `ACTION_ROUTINE_TRIGGER` desde `AlarmTriggerReceiver` con `routineId`.
- `contracts/prewarning-broadcast.md` — broadcast `ACTION_PREWARNING` con `routineId`.
- `contracts/routine-repository.md` — interfaz `RoutineRepository` (queries: `getAll(): Flow<List<Routine>>`, `getById(id)`, `setEnabled(id, enabled)`, `isEnabled(id): Flow<Boolean>`).
- `contracts/execution-repository.md` — interfaz `ExecutionRepository` (queries: `getActiveExecution(): Flow<RoutineExecution?>`, `startExecution(routineId, triggerTime)`, `advanceStep(executionId)`, `skipStep(executionId)`, `postponeStep(executionId, delta)`, `completeExecution(executionId)`, `abandonExecution(executionId)`, `loseExecutionByOverlap(executionId)`).

### Quickstart

Ver `quickstart.md`. Plan de verificación manual + instrumentado cubriendo:
- US1-US6 individualmente.
- Edge cases críticos (reboot, superposición, back button, timer wall-time, todas OFF).
- SC-001 a SC-010.

### Agent context update

Actualización pendiente del bloque `<!-- SPECKIT START --> ... <!-- SPECKIT END -->` en `CLAUDE.md` para apuntar a `specs/002-rutinas-guiadas/plan.md`. Si esos markers no existen aún en `CLAUDE.md`, se añadirán al final del archivo en una sección "Active plan".

**Output**: `data-model.md`, `contracts/*`, `quickstart.md`, `CLAUDE.md` actualizado.

## Phase 2 — Re-evaluación del Constitution Check

Post-diseño:

| Principio | Status post-Phase 1 | Notas |
|---|---|---|
| I. Honestidad técnica | ✅ | `research.md` cita developer.android.com en cada decisión con API Android. |
| II. Clean Architecture estricta | ✅ | Verificado: `domain/routine/`, `domain/execution/`, `domain/scheduling/`, `domain/onboarding/`, `domain/usecases/` sin imports Android en el diseño. Las interfaces de repositorio están en `domain/`, implementaciones en `data/`. |
| III. Fiabilidad de la alarma | ✅ | Path crítico intacto. `setAlarmClock` exclusivo. `BootCompletedReceiver` directBootAware. `AlarmRingService` mantiene tipo `mediaPlayback` + sigue lanzando Activity vía PendingIntent con BAL opt-in. |
| IV. Extensibilidad DismissMethod | ✅ | `DismissMethod` sigue siendo sealed interface en `domain/alarm/`. `RoutineRunActivity` lo invoca; nuevos métodos no requieren cambio en la Activity. |
| V. Diagnóstico antes que parche | ✅ | Las 9 decisiones técnicas tienen Decision + Rationale + Alternatives, no parches. |
| VI. Entrega limpia | ✅ | `AlarmRingActivity` antigua se **elimina** (no se mantiene en paralelo). `MainScreen` antigua de feature 001 se **reemplaza** por `NowScreen`. Sin código legacy. |
| VII. Disciplina portfolio | ✅ | Tests planificados por capa. ADRs 014-019 nuevos. Runbook HyperOS actualizado (nuevo deep-link). |

**Resultado del Gate post-design**: **PASS** sin violations. Complexity Tracking vacío.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| _(empty — no constitution violations)_ | — | — |

## Próximos pasos (no parte de este comando)

1. `/speckit-tasks` para descomponer en tareas atómicas verificables.
2. `/speckit-analyze` (opcional) para verificar coherencia spec ↔ plan ↔ tasks.
3. `/speckit-implement` para ejecutar tarea por tarea.
