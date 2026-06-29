# Research: Wake-Up Alarm

**Phase**: 0
**Date**: 2026-06-29

## Decisión 1: Sleep inertia y el gap de 15 min

**Decision**: gap fijo de 15 min entre etapa 1 y etapa 2.

**Rationale** (de `docs/research/habit-science-findings.md`):
- Hilditch 2017 ([PMC6710480](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710480/)): sleep inertia se disipa a baseline en 30 min; recovery completo en 1h. Cognición inmediata al despertar peor que privación total de sueño.
- PMC9804954: "rarely exceeds 30 minutes under normal conditions".
- 15 min está en el rango bajo del periodo. Defendible y conservador.

**Alternativas consideradas**:
- 5 min: muy corto, etapa 2 cae en sleep inertia.
- 30 min: razonable pero excesivo para uso diario (la rutina matutina ya esperó suficiente).
- Configurable: añade complejidad UX para una decisión que el research ya respalda.

## Decisión 2: Modelo de WakeUpAlarm = single row en DB

**Decision**: tabla `wake_up_alarms` con UN solo row (id=1L hardcoded). Upsert para escritura.

**Rationale**:
- Single instance constraint: el spec explicita "UN solo despertador activo".
- Simplifica DB y queries (no necesita lista).
- Alternativa "tabla key_value polimórfica" descartada por overkill (1 sola entidad de configuración global no justifica polimorfismo).
- Patrón análogo al `OnboardingStateEntity` existente (1 row).

## Decisión 3: Reuso de DismissMethod existente, no nueva variante

**Decision**: etapa 1 → `DismissMethod.ButtonTap`; etapa 2 → `DismissMethod.QrScan(payload)`. **NO se añade variante nueva.**

**Rationale**:
- Constitución IV: el sealed se extiende solo cuando hay nueva mecánica. Dos etapas con diferentes mecánicas YA cubiertas no son nueva mecánica.
- El `WakeUpStage` (sealed nuevo) determina QUÉ DismissMethod usar; pero el dismiss en sí reusa el sealed existente.

## Decisión 4: Canal de notif para etapa 1

**Decision**: canal nuevo `wake_up_stage_one` con IMPORTANCE_HIGH pero **sin FullScreenIntent**. Suena audio fuerte por canal HIGH pero la activity NO se lanza automáticamente.

**Rationale**:
- Necesita sonar (audio) pero NO debe ser intrusiva como la etapa 2 (que sí tiene FSI por canal `routines_cue_ringing`).
- IMPORTANCE_HIGH permite sonido + heads-up notif (visible) sin abrir pantalla.
- Botón "Apagar" como action button en la notif misma.

## Decisión 5: ¿Cómo asegurar que etapa 2 dispara aunque etapa 1 se ignore/apague?

**Decision**: las dos etapas se programan **independientemente** con `setAlarmClock` al activar/cambiar el despertador. Apagar la etapa 1 NO cancela la etapa 2. Solo desactivar el switch del despertador cancela ambas.

**Rationale**:
- Las dos alarmas son separadas en AlarmManager.
- Programación atómica: cuando se guarda config nueva, primero se cancelan ambas + después se programan ambas nuevas.
- Más simple que "etapa 2 se programa cuando dispara etapa 1" (que podría fallar si el process muere).

## Decisión 6: Migración aditiva v2 → v3

**Decision**: nueva tabla `wake_up_alarms`. NO se modifica tabla `routines` (la matutina pierde el QR vía cleanup post-migración, no vía schema).

**Rationale**:
- Aditivo = bajo riesgo.
- La limpieza del QR de Matutina se hace en un `OneTimeInit` o data-init use case que corre una sola vez post-update — si Matutina tenía `requires_qr=true` y la nueva WakeUpAlarm no existía, se migra el qr_payload + se nullifica en Matutina.
- Esto se hace en el use case `InitializeWakeUpAlarmFromLegacyUseCase` que corre desde `CueApplication.onCreate` con guard de "ya migrado".

## Decisión 7: UI - tarjeta + dialog (no pantalla aparte)

**Decision**: la configuración del despertador es una **tarjeta** en `NowScreen` (arriba o como header). Al tocar, abre un `WakeUpAlarmConfigDialog` (igual patrón que `QrRegisterDialog` de feature 003).

**Rationale**:
- Consistencia con feature 003.
- Menos navegación.
- El despertador es UNA cosa configurable — no necesita su propia pantalla.

## Verificaciones obligatorias antes de implement

- [ ] Confirmar que el canal `routines_cue_ringing` (creado en feature 003) puede reusarse para etapa 2 sin conflictos. Probablemente sí — está pensado para el cue de rutina con QR, mismo perfil.
- [ ] Confirmar que `RoutineForegroundNotification` puede recibir un parámetro nuevo "isWakeUpStage" o si conviene crear `WakeUpForegroundNotification` separado. Decisión en implementación.
- [ ] Si el seeder actual (`RoutineSeeder`) inserta la Matutina con un paso "Levantarme" forzado, hay que verificar si removerlo. Probablemente NO toca — el paso solo es contenido, no estructura.
