---

description: "Tasks for Wake-Up Alarm feature implementation"
---

# Tasks: Wake-Up Alarm

**Input**: Design documents from `/specs/004-wake-up-alarm/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md, `docs/research/habit-science-findings.md`

**Tests**: Tests JVM obligatorios por Constitución VII. Tests instrumented mínimos (solo migración Room).

**Organization**: Tasks por user story (US1 = cue 2 etapas; US2 = configurar despertador; US3 = rutina matutina desacoplada).

## Format: `[ID] [P?] [Story] Description`

---

## Phase 1: Setup (Shared Infrastructure)

- [X] T001 [P] Crear canal nuevo `wake_up_stage_one` en `app/src/main/java/com/tioben08/cue/CueApplication.kt`: `IMPORTANCE_HIGH`, sin FSI. Strings nuevos en `strings.xml`.
- [X] T002 [P] Crear placeholder `docs/decisions/022-wake-up-alarm-two-stage.md` con la decisión técnica (modelo + reuso de DismissMethod + scheduler).

**Checkpoint**: build verde con canal nuevo. ADR creada.

---

## Phase 2: Foundational (Domain + Persistencia)

- [X] T003 [Foundational] Crear `WakeUpAlarmId` value class en `app/src/main/java/com/tioben08/cue/domain/wakeup/WakeUpAlarmId.kt`.
- [X] T004 [Foundational] Crear `WakeUpStage` sealed en `app/src/main/java/com/tioben08/cue/domain/wakeup/WakeUpStage.kt` con `StageOne` y `StageTwo`.
- [X] T005 [Foundational] Crear `WakeUpAlarm` data class en `app/src/main/java/com/tioben08/cue/domain/wakeup/WakeUpAlarm.kt` con invariantes (init) según `data-model.md`. Incluir computed `stageTwoTime`.
- [X] T006 [P] [Foundational] [Tests] `WakeUpAlarmTest` (`app/src/test/java/com/tioben08/cue/domain/wakeup/WakeUpAlarmTest.kt`): cubre invariantes + stageTwoTime (incluso cruzando medianoche).
- [X] T007 [Foundational] Crear `Routine.dismissMethodForStage(stage)` ... NO — se hace en `WakeUpAlarm`. Crear `WakeUpAlarm.dismissMethodForStage(stage: WakeUpStage): DismissMethod` en archivo separado `WakeUpAlarmDismissMethod.kt` (pure function).
- [X] T008 [P] [Foundational] [Tests] `WakeUpAlarmDismissMethodTest`: verifica StageOne → ButtonTap, StageTwo → QrScan, error si isEnabled=false en StageTwo.
- [X] T009 [Foundational] Crear `WakeUpAlarmRepository` interface en `app/src/main/java/com/tioben08/cue/domain/wakeup/WakeUpAlarmRepository.kt` con `observe()`, `get()`, `upsert(alarm)`, `clear()`.
- [X] T010 [Foundational] Crear `WakeUpAlarmEntity` en `app/src/main/java/com/tioben08/cue/data/wakeup/db/WakeUpAlarmEntity.kt` con `@Entity tableName="wake_up_alarms"`, single-row, columnas según data-model.md.
- [X] T011 [Foundational] Crear `WakeUpAlarmDao` en `app/src/main/java/com/tioben08/cue/data/wakeup/db/WakeUpAlarmDao.kt` con `observe()`, `get()`, `@Upsert upsert(entity)`.
- [X] T012 [Foundational] Crear `WakeUpAlarmMapper` en `app/src/main/java/com/tioben08/cue/data/wakeup/WakeUpAlarmMapper.kt`.
- [X] T013 [Foundational] Crear `WakeUpAlarmRepositoryImpl` en `app/src/main/java/com/tioben08/cue/data/wakeup/WakeUpAlarmRepositoryImpl.kt`. Implementa la interface.
- [X] T014 [Foundational] Bumpear `CauceDatabase` versión a 3 + agregar `MIGRATION_2_3` (CREATE TABLE wake_up_alarms + INSERT default row) + registrar DAO. En `app/src/main/java/com/tioben08/cue/data/db/CauceDatabase.kt`.
- [ ] T015 [P] [Foundational] [Tests Instrumented] `CauceDatabaseMigrationV3Test` en `app/src/androidTest/java/com/tioben08/cue/data/db/`: valida v2 → v3 sin pérdida + crea wake_up_alarms con default row.
- [X] T016 [Foundational] Añadir `OnboardingStateEntity.wakeUpMigrationDone` columna (migración v3 incluye este ALTER también).
- [X] T017 [Foundational] Crear `WakeUpModule` Hilt en `app/src/main/java/com/tioben08/cue/di/WakeUpModule.kt` con `@Binds WakeUpAlarmRepository → WakeUpAlarmRepositoryImpl`.

**Checkpoint**: dominio + persistencia listos. Tests verdes.

---

## Phase 3: User Story 1 — Despertar con 2 alarmas + QR (P1) 🎯

**Goal**: que las 2 etapas suenen correctamente con el comportamiento esperado.

### Implementation US1

- [X] T018 [US1] Crear `WakeUpScheduler` interface en `app/src/main/java/com/tioben08/cue/domain/scheduling/WakeUpScheduler.kt` (`scheduleAlarm(alarm)`, `cancelAlarm()`).
- [X] T019 [US1] Modificar `AlarmActions.kt`: añadir `ACTION_WAKEUP_STAGE_ONE`, `ACTION_WAKEUP_STAGE_TWO`, `EXTRA_WAKEUP_STAGE` (String: "STAGE_ONE" / "STAGE_TWO"). Documentar.
- [X] T020 [US1] Crear `AndroidWakeUpScheduler` en `app/src/main/java/com/tioben08/cue/data/scheduler/AndroidWakeUpScheduler.kt` con `setAlarmClock` para ambas etapas. Calcular próximo trigger (hoy si aún no pasó, sino mañana). PendingIntents con request codes únicos.
- [X] T021 [US1] Bind en `SchedulingModule.kt`: `WakeUpScheduler → AndroidWakeUpScheduler`.
- [X] T022 [US1] Modificar `AlarmTriggerReceiver` para manejar `ACTION_WAKEUP_STAGE_ONE` y `ACTION_WAKEUP_STAGE_TWO`. Lee el `WakeUpAlarmRepository`, valida que esté `isEnabled`, lanza `AlarmRingService` con `EXTRA_WAKEUP_STAGE` correspondiente.
- [X] T023 [US1] Modificar `AlarmRingService.handleRing()` para reconocer `EXTRA_WAKEUP_STAGE`:
  - StageOne: arranca FGS con notif del canal `wake_up_stage_one` (sin FSI), audio MEDIO (volumen reducido). Action button "Apagar" en la notif que envía `ACTION_DISMISS`.
  - StageTwo: arranca FGS con notif canal `routines_cue_ringing` (FSI activo, como feature 003), full audio, lanza la activity full-screen con visor QR.
- [X] T024 [US1] Crear/modificar `RoutineForegroundNotification` o nueva `WakeUpForegroundNotification` que construya la notif suave de etapa 1.
- [X] T025 [US1] Modificar `RoutineRunActivity` (o crear flujo paralelo) para que al recibir el extra de StageTwo, configure el `DismissMethod` como `QrScan(qrPayload)` extraído del repo de WakeUp en lugar del repo de Routine. **Decisión a tomar en implementación**: ¿extender `RoutineRunActivity` o crear `WakeUpStageTwoActivity` separada? Preferido: extender la existente para reusar `QrDismissComposable`. El activity recibe extra para saber si es wakeup o routine.
- [X] T026 [US1] Cuando la etapa 2 se apaga (QR escaneado o emergencia tras 60s), reschedule del despertador para mañana (próximo día). Asegurar idempotencia (si ya está programado, cancel+reprogram).
- [ ] T027 [P] [US1] [Tests] `WakeUpAlarmRepositoryImplTest` (instrumented Room): cubrir upsert + get + observe.
- [ ] T028 [P] [US1] Manual: verificar en POCO F5 que la etapa 1 suena con notif visible sin full-screen, y la etapa 2 con full-screen + QR.

**Checkpoint**: US1 completo. El despertador funciona end-to-end vía adb broadcast de testing.

---

## Phase 4: User Story 2 — Configurar despertador desde UI (P1)

### Implementation US2

- [X] T029 [US2] Crear `GetWakeUpAlarmUseCase`, `ConfigureWakeUpAlarmUseCase`, `RegisterWakeUpQrUseCase` en `domain/usecases/`. El `Configure` invoca `WakeUpScheduler.scheduleAlarm(alarm)` o `cancelAlarm()`.
- [X] T030 [P] [US2] [Tests] Tests JVM para los 3 use cases con mocks.
- [X] T031 [US2] Crear `WakeUpAlarmViewModel` HiltViewModel en `presentation/wakeup/`.
- [X] T032 [US2] Crear `WakeUpAlarmCard` composable en `presentation/wakeup/` (tarjeta horizontal con hora + switch + tap para configurar).
- [X] T033 [US2] Crear `WakeUpAlarmConfigDialog` composable en `presentation/wakeup/`. Reusa `QrRegisterDialog` para el QR.
- [X] T034 [US2] Integrar `WakeUpAlarmCard` en `NowScreen` como header (antes de las rutinas).
- [ ] T035 [P] [US2] [Tests] `WakeUpAlarmViewModelTest` JVM: cubre flow de toggle, registro QR, save.

**Checkpoint**: US2 completo. El user puede configurar el despertador desde la UI.

---

## Phase 5: User Story 3 — Rutina matutina desacoplada (P2)

### Implementation US3

- [X] T036 [US3] Crear `InitializeWakeUpAlarmFromLegacyUseCase` en `domain/usecases/`. Lee Matutina; si tiene QR, copia al WakeUpAlarm con hora default 7:45 + isEnabled=true, y nullifica QR en Matutina. Usa flag `wake_up_migration_done` en onboarding_state.
- [X] T037 [US3] Invocar `InitializeWakeUpAlarmFromLegacyUseCase.executeIfNeeded()` desde `CueApplication.onCreate` (en un coroutine en background — no bloquea startup).
- [X] T038 [US3] Verificar que la rutina Matutina sigue funcionando con ButtonTap post-migración. NO requiere cambio de código si feature 003 ya está integrado correctamente.
- [ ] T039 [P] [US3] [Tests] `InitializeWakeUpAlarmFromLegacyUseCaseTest` JVM: cubrir idempotencia, caso con QR, caso sin QR.

**Checkpoint**: US3 completo. Migración suave para usuarios existentes.

---

## Phase 6: Polish + Manual Validation

- [X] T040 [P] Crear `docs/runbooks/wake-up-alarm-manual.md` con 8 escenarios del quickstart formalizados.
- [X] T041 Completar `docs/decisions/022-wake-up-alarm-two-stage.md` con estado "Aceptada", citas del research, decisiones técnicas.
- [X] T042 Run `./gradlew :app:lint :app:testDebugUnitTest` — verde.
- [ ] T043 Run `./gradlew :app:assembleDebug` + `adb install -r`. Reinstalar APK en POCO F5. **Device desconectado al final de la sesión — APK lista en disco, instalación pendiente.**
- [ ] T044 Validación manual completa en POCO F5 siguiendo el runbook T040. Reportar resultados. **Pendiente — requiere device + acción del usuario.**
- [X] T045 [P] Actualizar `CLAUDE.md` con la sección "Despertador" en arquitectura.

---

## Phase 7: Anti-Skip & Persistencia (BUGS descubiertos en validación manual)

**⚠️ BLOQUEANTE para merge a main**. Descubiertos validando en POCO F5 + HyperOS. Aplican TANTO al despertador (feature 004) como a las rutinas (feature 002/003) — mismo `AlarmRingService` y mismo patrón FGS. Ver `docs/session-state.md` para contexto completo.

- [ ] T046 [BugFix] Idempotencia al abrir app: `CueApplication.onCreate` llama `wakeUpScheduler.scheduleAlarm(repo.get())` si `isEnabled=true`. Resuelve desincronización DB ↔ AlarmManager (Bug 5).
- [ ] T047 [BugFix] Reprogramar despertador en `BootCompletedReceiver`: añadir wiring para que después de boot, si el despertador está enabled, se reprogramen ambas etapas (Bug 4).
- [ ] T048 [BugFix] `AlarmRingService` expone qué tipo de cue está corriendo (ROUTINE | WAKEUP_STAGE_ONE | WAKEUP_STAGE_TWO | null). Singleton `currentCue: StateFlow<CueType?>`. Necesario para Bug 3.
- [ ] T049 [BugFix] Banner "🚨 Alarma sonando — toca para volver" en `NowScreen` cuando `AlarmRingService.currentCue != null`. Tap → relanza la activity correspondiente. Aplica tanto a despertador como a rutina activa (Bug 3).
- [ ] T050 [BugFix] Anti-skip de activities full-screen: cuando el lifecycle pasa a STOPPED Y el FGS sigue corriendo Y no hubo dismiss explícito, programar re-launch via OneTimeWorkRequest con delay corto. Aplicar a `RoutineRunActivity`, `WakeUpStageOneActivity`, `WakeUpStageTwoActivity` (Bug 2).
- [ ] T051 [BugFix] Notif persistente del FGS reforzada: investigar `setOngoing(true) + setAutoCancel(false) + setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`. Si HyperOS aún permite swipe, depender de banner in-app (T049) como salvaguarda (Bug 1).
- [ ] T052 [BugFix] [Tests JVM] Tests para los nuevos comportamientos: idempotencia de scheduler, expose de currentCue.
- [ ] T053 [BugFix] Verificación manual del runbook completo en POCO F5 tras T046-T051. Confirmar que: (a) cerrar notif no rompe nada, (b) cerrar activity la reabre, (c) banner en NowScreen aparece, (d) reboot mantiene despertador.

## Dependencies & Execution Order

- **Phase 1 (Setup)**: T001 + T002 paralelizables.
- **Phase 2 (Foundational)**: T003-T017. Bloquea US1/US2/US3. Dentro: T003-T008 paralelizables (dominio puro); T009-T013 secuenciales (data layer); T014-T015 (migración); T017 (DI) al final.
- **Phase 3 (US1)**: T018-T028. Depende de Foundational. T027/T028 paralelizables.
- **Phase 4 (US2)**: T029-T035. Depende de Foundational. Paralelizable con US1.
- **Phase 5 (US3)**: T036-T039. Depende de US2 (necesita repo de WakeUp).
- **Phase 6 (Polish)**: T040-T045. Depende de US1+US2+US3.
- **Phase 7 (Anti-Skip)**: T046-T053. **BLOQUEANTE para merge**. T046 + T047 cualquier orden. T048 antes de T049. T050/T051 independientes pero ambos requieren T046/T047 listos. T052 después de T048-T051. T053 último.

## Implementation Strategy

- MVP = Phase 1 + Phase 2 + US1 + US2. Suficiente para validar despertador completo. US3 (migración) es UX nice-to-have.
- Si tiempo limitado: skipear US3, dejar como "user reconfigura manualmente" + warning en notif.
- Tests instrumented mínimos (solo T015 migración + T027 repo). Tests Compose instrumented quedan como deuda explícita en tasks.md.

## Notas

- Constitución III: T044 manual es BLOCKER para merge a main.
- ADR-022 documenta TODO el diseño técnico (no solo "decisiones rotas").
- Reuso máximo de feature 003: `QrCameraPreview`, `QrRegisterDialog`, canal `routines_cue_ringing`, `DismissMethod.QrScan`, `ValidateQrAttemptUseCase`, FSI infra.
