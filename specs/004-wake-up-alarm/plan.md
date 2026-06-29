# Implementation Plan: Wake-Up Alarm (despertador en 2 etapas)

**Branch**: `004-wake-up-alarm` | **Date**: 2026-06-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/004-wake-up-alarm/spec.md`

## Summary

Separar el concepto **Despertador** de las rutinas matutinas. El despertador es un objeto nuevo del dominio con DOS etapas en cadena:

1. **Etapa 1 (suave)**: notif sonora visible con botón "Apagar" — NO full-screen. Permite "medio despertar" durante el periodo de sleep inertia (~15-30 min post-wake según Hilditch 2017).
2. **Etapa 2 (dura)**: 15 min después. Full-screen + visor QR. SÍ exige escanear QR para apagar.

La rutina matutina queda desacoplada: hora propia (ej 8:15), pre-warning estándar (FR-009 de feature 002), dismiss por ButtonTap (FR-015). Migración aditiva mueve cualquier QR previo de "Matutina" al nuevo despertador.

**Aproximación técnica**: nueva entidad `WakeUpAlarm` en `domain/wakeup/`. `WakeUpStage` sealed (`StageOne`, `StageTwo`). Reusa toda la infraestructura ya implementada: `MIGRATION_2_3` aditiva, `AlarmRingService` extendido para reconocer `EXTRA_WAKEUP_STAGE`, dos canales de notif (uno suave nuevo, uno HIGH+FSI ya existe de feature 003), `QrCameraPreview` ya existe, `ValidateQrAttemptUseCase` ya existe. UI nueva: tarjeta del despertador en `NowScreen` + `WakeUpAlarmConfigDialog`. Scheduler nuevo `AndroidWakeUpScheduler` que programa ambas etapas con `setAlarmClock`.

## Technical Context

**Language/Version**: Kotlin 2.3.21 (constitution lock).

**Primary Dependencies**: las ya existentes — CameraX 1.6.1 + ML Kit Barcode 17.3.0 (feature 003), AlarmManager (`setAlarmClock`, ADR-001), Room 2.7.2, Hilt 2.59.2, WorkManager 2.10.4. **NO se añaden dependencias nuevas.**

**Storage**: Room. Migración aditiva `MIGRATION_2_3`:
- Tabla nueva `wake_up_alarms` (single row: id=1, hora etapa 1 minutos-desde-medianoche, qr_payload, is_enabled).

**Testing**:
- Unit JVM: `WakeUpAlarm` invariants, `WakeUpStage` sealed, `WakeUpAlarmRepository` mock-based, use cases.
- Instrumented: `CauceDatabaseMigrationV3Test` valida MIGRATION_2_3.
- Manual obligatorio (Principio III): el despertador toca el path crítico de alarma. Verificación en POCO F5 documentada en runbook nuevo `docs/runbooks/wake-up-alarm-manual.md`.

**Target Platform**: Android 14+ (constitution lock).

**Project Type**: Mobile app nativa Android.

**Performance Goals**:
- Programación de ambas etapas atómica (<200 ms).
- Etapa 1 → etapa 2 con drift máximo de ±2 segundos respecto al gap configurado (consistente con `setAlarmClock`).

**Constraints**:
- Constitución II: `domain/wakeup/` sin imports Android.
- Constitución III: ambas etapas usan `setAlarmClock` (NO `setExact()` ni `setInexactRepeating()`).
- Constitución IV: el dismiss de etapa 2 reusa `DismissMethod.QrScan` ya definido. **NO se añade variante nueva** — el despertador "consume" la variante existente.
- Single instance: hay UN solo `WakeUpAlarm` activo. Constraint a nivel de UI + invariante en repo (id fijo = 1L en DB).

**Scale/Scope**:
- Usuario único, UNA `WakeUpAlarm` activa.
- ~5 archivos nuevos en `domain/wakeup/`, ~6 en `data/wakeup/` y `data/scheduler/`, ~3 en `presentation/wakeup/`. 1 ADR. 1 runbook.

## Constitution Check

| Principio | Aplicable | Cumplimiento |
|---|---|---|
| **I. Honestidad técnica** | Sí | Asunciones 1 y 2 del spec respaldadas por papers verificados (Hilditch 2017, Singh 2024). Gap de 15 min defendido. |
| **II. Clean Architecture estricta** | Sí | `domain/wakeup/` puro Kotlin. `data/wakeup/` para Room. Presentation separada. VMs no tocan AlarmManager directo — siempre via `WakeUpScheduler`. |
| **III. Fiabilidad alarma invariante** | Sí — toca path crítico | **ADR-022** documentará la decisión. Runbook manual obligatorio. Reusa `setAlarmClock` existente. |
| **IV. Extensibilidad DismissMethod** | Sí — reuso, no extiende | Etapa 1 usa `DismissMethod.ButtonTap`. Etapa 2 usa `DismissMethod.QrScan(payload)`. **NO se añade variante nueva**. |
| **V. Diagnóstico antes que parche** | Sí | La causa raíz (despertar fusionado con rutina → QR a las 8am es contraproducente) se valida con research; el fix ataca exactamente esa causa. |
| **VI. Entrega limpia** | Sí | Migración deja el sistema sin código legacy. Sin flags. |
| **VII. Disciplina portfolio** | Sí | Tests JVM, runbook manual, ADR. |

**Gate result**: PASS.

## Project Structure

### Documentation (this feature)

```text
specs/004-wake-up-alarm/
├── plan.md              # Este archivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   ├── wake-up-alarm.md
│   ├── wake-up-scheduler.md
│   └── wake-up-config-ui.md
├── checklists/
│   └── requirements.md  # Ya creado
├── spec.md              # Ya escrito
└── tasks.md             # Phase 2
```

### Source Code

Solo lista los archivos nuevos/modificados de esta feature:

```text
app/src/main/java/com/tioben08/cue/
├── domain/
│   ├── wakeup/
│   │   ├── WakeUpAlarm.kt              [NEW]
│   │   ├── WakeUpStage.kt              [NEW]
│   │   ├── WakeUpAlarmRepository.kt    [NEW]
│   │   └── WakeUpAlarmId.kt            [NEW] (siempre 1L)
│   ├── scheduling/
│   │   └── WakeUpScheduler.kt          [NEW] interface
│   └── usecases/
│       ├── ConfigureWakeUpAlarmUseCase.kt   [NEW]
│       ├── RegisterWakeUpQrUseCase.kt       [NEW]
│       └── GetWakeUpAlarmUseCase.kt         [NEW]
├── data/
│   ├── wakeup/
│   │   ├── db/
│   │   │   ├── WakeUpAlarmEntity.kt
│   │   │   └── WakeUpAlarmDao.kt
│   │   ├── WakeUpAlarmMapper.kt
│   │   └── WakeUpAlarmRepositoryImpl.kt
│   ├── scheduler/
│   │   ├── AndroidWakeUpScheduler.kt   [NEW]
│   │   └── AlarmActions.kt             [MODIFY] +ACTION_WAKEUP_STAGE_ONE/TWO, +EXTRA_WAKEUP_STAGE
│   ├── ringer/
│   │   └── AlarmRingService.kt         [MODIFY] reconoce extras de wakeup
│   └── db/
│       └── CauceDatabase.kt            [MODIFY] v3 + MIGRATION_2_3
├── di/
│   ├── WakeUpModule.kt                 [NEW]
│   └── SchedulingModule.kt             [MODIFY] +WakeUpScheduler bind
├── CueApplication.kt                   [MODIFY] +canal wake_up_stage_one
└── presentation/
    └── wakeup/
        ├── WakeUpAlarmCard.kt          [NEW]
        ├── WakeUpAlarmConfigDialog.kt  [NEW]
        └── WakeUpAlarmViewModel.kt     [NEW]

app/src/test/java/com/tioben08/cue/
├── domain/wakeup/
│   ├── WakeUpAlarmTest.kt
│   └── WakeUpStageTest.kt
└── domain/usecases/
    ├── ConfigureWakeUpAlarmUseCaseTest.kt
    └── RegisterWakeUpQrUseCaseTest.kt

app/src/androidTest/java/com/tioben08/cue/
└── data/db/CauceDatabaseMigrationV3Test.kt  [NEW]

docs/
├── decisions/022-wake-up-alarm-two-stage.md
└── runbooks/wake-up-alarm-manual.md
```

**Structure Decision**: nuevo package `wakeup/` en cada capa, siguiendo convención. UI es tarjeta + dialog (no pantalla aparte) — mismo enfoque que `QrRegisterDialog` de feature 003.

## Complexity Tracking

Sin violaciones. La feature reusa la infraestructura de feature 003 al máximo (QR, FSI, canal HIGH, scheduler).
