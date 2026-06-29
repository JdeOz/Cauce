# ADR-022: Despertador en dos etapas separado de la rutina matutina

**Estado:** Aceptada
**Fecha:** 2026-06-29

## Contexto

La feature 002 (rutinas guiadas) y la feature 003 (QR dismiss) entrelazaron el "despertar" con la "rutina matutina": la rutina arrancaba con un paso "Levantarme" que recibía el cue del despertador. Tras semanas de uso real, el usuario reportó que esto no funcionaba: al sonar el QR a las 8am exacta, el usuario estaba en sueño profundo y exigir la tarea cognitiva del QR era contraproducente.

Causa raíz validada por research (deep research workflow, 2026-06-29):

> "Studies comparing sleep inertia to pre-sleep values have typically shown a return to these levels within 30 mins of awakening though full recovery does not appear to be complete until at least an hour after awakening."
> — Hilditch et al. 2017, [PMC6710480](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710480/)

> "performance on an addition test immediately after waking was significantly more impaired than after one night of sleep deprivation."
> — mismo paper

Exigir QR inmediato es pedirle al usuario una tarea cognitiva en estado peor que privación total de sueño.

## Decisión

Separar el "Despertador" (concepto nuevo) de la "Rutina matutina" (sin cambios estructurales). El Despertador es un objeto del dominio con DOS etapas:

1. **Etapa 1 (suave)**: audio + notificación visible con botón "Apagar". NO abre full-screen. Dispara a la hora configurada.
2. **Etapa 2 (dura)**: 15 minutos después. Audio + vibración + full-screen + visor QR. Solo se apaga escaneando el QR registrado.

La Rutina Matutina queda desacoplada — arranca después (su `triggerTime` propio + pre-warning estándar) con `ButtonTap`.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Dos etapas separadas con 15 min gap | Permite "despertar gradual"; respaldado por Hilditch 2017. | +Complejidad: 2 alarmas en cadena. | **Elegida** |
| Una sola alarma con QR + retry a los 15min si no se escanea | Más simple. | Sigue siendo cruel: te despierta directo con QR; el "retry" llega cuando ya estás frustrado o dormido de nuevo. | Rechazada |
| Tres etapas (suave + media + dura) | Más gradual. | Overkill; literatura sugiere que con 1 etapa de wake-up es suficiente. | Rechazada |
| Gap configurable | Flexibilidad. | UX más compleja por una decisión que la research respalda como fija (15 min). En v1 fija. | Pospuesta a v2 si feedback lo pide |
| Smart wake-up window (detección de ciclos) | Despierta en sueño ligero, ideal. | Requiere sensores no disponibles en POCO F5 sin wearable; out of scope. | Rechazada |

## Razones

1. **Sleep inertia es real y peor que sueño-deprivación inmediata** (Hilditch 2017). Cualquier diseño que ignore esto es contraproducente.
2. **Reuso máximo de feature 003**: la etapa 2 usa exactamente el mismo flujo del cue con QR. `DismissMethod.QrScan` no se duplica.
3. **Constitución IV — DismissMethod sealed se extiende solo con nueva mecánica**: el sealed NO gana variante `WakeUpStageTwo` — el despertador "consume" `ButtonTap` y `QrScan` existentes.
4. **Single-instance**: la app es para un usuario y un schedule. UN solo despertador, hardcoded `id = 1L`. Sin polimorfismo prematuro.
5. **Gap fijo de 15 minutos**: respaldado por Hilditch (sleep inertia disipa en 30 min; 15 min es conservador). Si en uso real se necesita ajustar, feature posterior.

## Consecuencias

### Positivas
- El despertar gradual respeta la sleep inertia.
- La rutina matutina queda desacoplada — el usuario puede tener Matutina, Mediodía, Caminata, etc. con la misma estructura, y el Despertador como objeto distinto.
- Cero duplicación de código del QR: `QrCameraPreview`, `QrDismissComposable`, `ValidateQrAttemptUseCase` se reusan tal cual.

### Negativas
- +Una activity nueva (`WakeUpStageTwoActivity`) — pequeña, dedicada, sin lógica compleja.
- +Una migración Room (`MIGRATION_2_3`, aditiva).
- +Una entidad nueva (`WakeUpAlarm`) y su DAO/repo.

### Neutrales
- La rutina Matutina post-migración pierde el `requires_qr` (vuelve a `ButtonTap`). El QR se mueve al despertador automáticamente vía `InitializeWakeUpAlarmFromLegacyUseCase`.

## Implementación

Arquitectura en capas:

```
domain/wakeup/
├── WakeUpAlarm.kt              entidad inmutable + invariantes init
├── WakeUpAlarmId.kt            value class, siempre 1L
├── WakeUpStage.kt              sealed: StageOne | StageTwo
├── WakeUpAlarmRepository.kt    interface
└── WakeUpAlarmDismissMethod.kt extension fun pure → mapea a DismissMethod existente

domain/scheduling/
└── WakeUpScheduler.kt          interface

domain/usecases/
├── GetWakeUpAlarmUseCase.kt
├── ConfigureWakeUpAlarmUseCase.kt
├── RegisterWakeUpQrUseCase.kt
└── InitializeWakeUpAlarmFromLegacyUseCase.kt

data/wakeup/
├── db/WakeUpAlarmEntity.kt     @Entity, single row, id=1
├── db/WakeUpAlarmDao.kt        @Upsert
├── WakeUpAlarmMapper.kt
└── WakeUpAlarmRepositoryImpl.kt

data/scheduler/
└── AndroidWakeUpScheduler.kt   AlarmManager.setAlarmClock para ambas etapas

data/ringer/
└── WakeUpNotification.kt       builder de notif para StageOne y StageTwo

di/
└── WakeUpModule.kt             @Binds repository

presentation/wakeup/
├── WakeUpAlarmCard.kt
├── WakeUpAlarmConfigDialog.kt
├── WakeUpAlarmViewModel.kt
└── WakeUpStageTwoActivity.kt   full-screen + visor QR
```

Migración Room (`MIGRATION_2_3`):

```sql
CREATE TABLE IF NOT EXISTS wake_up_alarms (
    id INTEGER NOT NULL PRIMARY KEY,
    stage_one_hour INTEGER NOT NULL,
    stage_one_minute INTEGER NOT NULL,
    gap_minutes INTEGER NOT NULL DEFAULT 15,
    qr_payload TEXT,
    is_enabled INTEGER NOT NULL
);
INSERT OR IGNORE INTO wake_up_alarms ... VALUES (1, 7, 45, 15, NULL, 0);
ALTER TABLE onboarding_state ADD COLUMN wake_up_migration_done INTEGER NOT NULL DEFAULT 0;
```

Canal de notificación nuevo: `wake_up_stage_one` con `IMPORTANCE_HIGH` pero SIN FullScreenIntent. Para etapa 2 se reusa el canal existente `routines_cue_ringing` (con FSI) de feature 003.

## Referencias

- Spec completo: `specs/004-wake-up-alarm/spec.md`
- Research backing: `docs/research/habit-science-findings.md`
- Hilditch et al. 2017 "Sleep inertia: current insights": [PMC6710480](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710480/)
- Wood 2024 "Habits, Goals, and Effective Behavior Change": [Journal](https://journals.sagepub.com/doi/abs/10.1177/09637214241246480)
- ADRs relacionadas: [ADR-020](020-qr-scanner-mlkit-camerax.md), [ADR-001](001-scheduling-setalarmclock.md), [ADR-010](010-dismiss-method-sealed-interface.md)
