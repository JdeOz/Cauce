# Estado de sesión — handoff para próxima conversación

**Última actualización**: 2026-06-29
**Branch activa**: `004-wake-up-alarm`

Este documento describe **dónde estamos exactamente** y **qué falta hacer**, para que una nueva conversación pueda continuar sin perder contexto. Léelo apenas retomes la sesión.

---

## Resumen de 1 párrafo

Estamos en feature 004 (despertador en 2 etapas separado de rutina matutina). El MVP está implementado y commiteado (4 commits en branch `004-wake-up-alarm`). En validación manual reciente en POCO F5 surgieron **5 bugs de UX/comportamiento que deben arreglarse antes de mergear a main**, todos relacionados con anti-skip y persistencia del estado de alarma activa. Estos bugs aplican TANTO al despertador (feature 004) como a las rutinas (feature 002/003) — son los mismos patrones del FGS subyacente.

---

## Lo que SÍ está hecho y commiteado

### Feature 003 (QR Dismiss) — completa
- Commits: `17b9f12` `cd36509` `6483b5c` `5e1e0cf` `d0057ac` `a03ec2a` `d2206fc` `6a32e99` y `fb93fa8`
- Branch `003-qr-dismiss` (mergeada visualmente en branch 004 al crear)
- QR dismiss method funcional, posponer simplificado (5min, 1 vez, reprograma), auto-abandono de rutinas atascadas (60min con re-cue cada 15min).
- ADRs: 020 (lib QR scanner), 021 (permiso cámara on-demand).
- Tests JVM verdes. Lint verde. Validación manual parcial en device.

### Feature 004 (Despertador 2 etapas) — MVP implementado
- Commits: `b49b5f6` `f798878` `cddf460` `6539120`
- Estructura completa: domain/wakeup/, data/wakeup/, presentation/wakeup/, AndroidWakeUpScheduler, WakeUpStageOneActivity, WakeUpStageTwoActivity, WakeUpAlarmCard en NowScreen.
- Migración Room v2→v3 aditiva (tabla wake_up_alarms single-row + onboarding_state.wake_up_migration_done).
- InitializeWakeUpAlarmFromLegacyUseCase migra QR de Matutina al despertador.
- ADR-022 documenta el diseño completo.
- Runbook `docs/runbooks/wake-up-alarm-manual.md` con 8 escenarios.
- Etapa 1 ahora es full-screen con botón "Apagar" gigante (NO notif minimalista — eso lo corregimos tras feedback del user en device real, commit `b49b5f6`).
- Reuso máximo de feature 003 (QrCameraPreview, QrRegisterDialog, canal routines_cue_ringing FSI, DismissMethod.QrScan, ValidateQrAttemptUseCase).
- Tests JVM verdes (WakeUpAlarmTest 7 casos + WakeUpAlarmDismissMethodTest 4 casos).

### Research / sustento empírico
- Deep research workflow ejecutado (109 agentes, 18 claims verificadas adversarial 3-vote).
- `docs/research/habit-science-findings.md` — resumen ejecutable + citas verificadas.
- Asunciones críticas del spec respaldadas por papers primarios (Hilditch 2017 sobre sleep inertia, Gollwitzer 2006 sobre implementation intentions, Wood 2024 sobre context cuing).

---

## BUGS PENDIENTES (descubiertos en validación manual reciente en POCO F5)

**TODOS son anti-skip o persistencia de estado. Aplican tanto al despertador como a las rutinas (mismo `AlarmRingService`).**

### Bug 1 (CRÍTICO) — La notif persistente del FGS se puede cerrar con swipe
**Síntoma**: el user deslizó la notif de la barra y la cerró. El FGS sigue corriendo pero ya no hay forma visual de saber que la alarma sigue activa.
**Causa**: `setOngoing(true)` ya está pero HyperOS permite swipe de todas formas.
**Solución propuesta**: investigar `setOngoing(true) + setAutoCancel(false)` + tal vez `setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`. Si no se puede impedir swipe en HyperOS, **el banner in-app (bug 3) se vuelve obligatorio como salvaguarda**.

### Bug 2 (CRÍTICO) — La pantalla full-screen se puede cerrar y NO se reabre
**Síntoma**: el user cerró la activity (back / botón home / swipe en recents). La alarma sigue sonando en background pero no hay UI visible.
**Solución propuesta**:
- `RoutineRunActivity`, `WakeUpStageOneActivity`, `WakeUpStageTwoActivity`: cuando el lifecycle pasa a `STOPPED` mientras hay FGS activo + el user NO completó/apagó normalmente, programar un re-launch via `WorkManager` (OneTime con delay corto, ej. 2-5 seg) o un `BroadcastReceiver` que re-lance.
- O más simple: en `onStop()`, si la app NO terminó por dismiss explícito, hacer un `startActivity(self)` immediato. (Test en device — HyperOS BAL puede bloquearlo).
- Aplicar el mismo patrón a las 3 activities.

### Bug 3 (IMPORTANTE) — Sin banner "Alarma sonando" en NowScreen
**Síntoma**: si el user cierra notif + activity, NO hay forma desde la app principal de volver a la alarma sonando.
**Solución propuesta**: en `NowScreen`, observar si `AlarmRingService` está corriendo (via singleton flag `AlarmRingService.isRunning` que ya existe). Si está activo, mostrar un banner arriba: "🚨 Alarma sonando — toca para volver" que al tocar lanza la activity correspondiente (`RoutineRunActivity` para rutina, `WakeUpStageOneActivity` o `WakeUpStageTwoActivity` para despertador). Para saber cuál activity, el service debe exponer también qué tipo de cue está corriendo.

### Bug 4 — Despertador no se reprograma al boot del device
**Síntoma**: tras reboot, las dos alarmas del despertador no se vuelven a programar en `AlarmManager`. El user ve la tarjeta como activada pero las alarmas no disparan.
**Solución propuesta**: en `BootCompletedReceiver` (que ya existe para rutinas), añadir wiring para `WakeUpScheduler.scheduleAlarm(repo.get())` si está enabled. Esto NO se hizo en feature 004 — es deuda.

### Bug 5 — Estado de despertador en DB puede desincronizar con AlarmManager
**Síntoma**: tras force-stop o eventos raros, la DB dice `isEnabled=true` pero AlarmManager no tiene las PendingIntents. Resultado: tarjeta activada pero no suena.
**Solución propuesta**: idempotencia — al abrir la app, llamar a `WakeUpScheduler.scheduleAlarm(repo.get())` siempre que `isEnabled=true`. Si ya estaba programado, es no-op (cancel + reprogram).

---

## Decisiones UX recientes (no aún en specs)

### Despertador
- ✅ Etapa 1 es **full-screen + audio + vibración + botón "Apagar"**. NO notif minimalista.
- ✅ Sin botón "Posponer" en etapa 1 — el posponer implícito es "ignorar y esperar etapa 2 con QR".
- ✅ Texto de la notif muy corto ("Despertador" / "Hora de despertar"). No "biblias".
- ❓ Pendiente: anti-skip de las dos activities (bugs 1, 2, 3).

### Rutinas
- ❓ Pendiente: aplicar mismos anti-skip a `RoutineRunActivity`.
- ❓ Pendiente: banner "Alarma sonando" funciona para rutinas también.

### Mensaje del user (paráfrasis literal de la última conversación)
> "Esto es un bug muy importante, tanto acá como lo más probable es que también pasen en las rutinas. Ahora, ojo, esto del onboarding no debería poder cerrarse... debería reabrirse nuevamente de forma indefinida para poder cerrarlo. Y la notificación puede ser que no se pueda cerrar... cuando esté sonando, y entro a la aplicación, pues me debería detectar que está ahora mismo en una rutina, que está sonando la alarma."

---

## Estado del device POCO F5 al momento del handoff

- APK con feature 004 (commit `b49b5f6`) instalada
- Despertador en DB: **desactivado** (switch off, probable desincronización post force-stop — esto valida bug 5)
- Audio actualmente: silenciado (yo hice `am force-stop` para parar audio huérfano)
- Tarjeta del despertador visible en NowScreen
- Screenshot de referencia: `/tmp/cauce-now.png` (no commiteado, solo para esta sesión)

---

## Próxima acción concreta cuando retomes

**Opción A — Arreglar los 5 bugs antes de cualquier otra cosa** (recomendado):
1. Bug 5 (más fácil): idempotencia al abrir app — llamar `wakeUpScheduler.scheduleAlarm(repo.get())` desde `CueApplication.onCreate` si `isEnabled`.
2. Bug 4: añadir wakeup reprogramación al `BootCompletedReceiver`.
3. Bug 3: banner "Alarma sonando" en NowScreen + service expone tipo de cue activo.
4. Bug 1: investigar opciones HyperOS para notif sticky no-swipe.
5. Bug 2: anti-skip de activities (re-launch al cerrar).

**Opción B — Continuar feature 005 (rutinas con disciplina)** que ya estaba planeada antes de los bugs.

**Opción C — Otras prioridades del user**.

Recomendado: **A primero**, porque sin los anti-skip TODA la feature del despertador queda inutilizable (el user puede cerrar todo y la app pierde control).

---

## Comandos útiles para retomar

```powershell
# Setup
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"

# Build + tests
./gradlew :app:assembleDebug :app:testDebugUnitTest

# Reinstall (cuando device conectado)
adb -s a322731 install -r app/build/outputs/apk/debug/app-debug.apk

# Disparar despertador etapa 1 manualmente (debug only)
adb shell am broadcast -n com.tioben08.cue/.data.scheduler.AlarmTriggerReceiver -a com.tioben08.cue.action.WAKEUP_STAGE_ONE

# Disparar despertador etapa 2 manualmente
adb shell am broadcast -n com.tioben08.cue/.data.scheduler.AlarmTriggerReceiver -a com.tioben08.cue.action.WAKEUP_STAGE_TWO

# Disparar rutina manualmente (1=Matutina, 2=Mediodía, 3=Caminata, 4=Cena, 5=Nocturna)
adb shell am broadcast -n com.tioben08.cue/.data.scheduler.AlarmTriggerReceiver -a com.tioben08.cue.action.ROUTINE_TRIGGER --el routine.id 1 --ez alarm.force true

# Si audio queda huérfano: force-stop
adb shell am force-stop com.tioben08.cue

# Logs del proceso
adb logcat -d | grep -i tioben08

# Inspect DB (la real está en device-protected storage)
adb shell run-as com.tioben08.cue ls -la /data/user_de/0/com.tioben08.cue/databases/
```

---

## Goal hook activo

El usuario activó un goal hook con esta directiva (resumida):
> "Haz todo lo que hemos quedado sin saltarte nada opcional, te autorizo a todo, las decisiones no habladas las tomas tú y al final notificas las importantes."

Mientras este hook esté activo, el flujo es: arreglar bugs → reportar decisiones importantes al final → cerrar al lograr el objetivo.

---

## Features futuras planeadas (después de cerrar bugs)

- **Feature 005 — Rutinas con disciplina**: anti-skip de pantalla, botón "completado" habilitado solo al 70-100% del timer del paso, timers por paso con notif "¿acabado o sigo?", UI de rutinas incompletas.
- **UI de feedback histórico**: BCT validado por research, NO con shame ("hoy 2/3 completadas", no "5 días seguidos saltando").
- **Onboarding text** con expectativas realistas: "los hábitos toman 60+ días, no 21" (Singh 2024).

---

## Lecciones aprendidas en esta sesión

1. **Validación manual destapa lo que tests JVM no pueden**. La etapa 1 como notif minimalista parecía bien en código pero falló en uso real. Hardware + user real es irreemplazable.
2. **HyperOS es agresivo**: BAL_BLOCK, swipe-to-dismiss en notifs FGS, etc. Diseñar contra eso.
3. **El espíritu del proyecto es anti-skip total**: el user prefiere fricción over comodidad para garantizar el hábito. No suavizar la UX.
4. **Sleep inertia es real y respaldado**: el diseño de 2 etapas con gap 15min tiene base empírica directa (Hilditch 2017).
5. **Reuso de infraestructura > abstracción**: feature 004 reusó ~80% de feature 003. Eso es bueno — significa que la arquitectura es sana.
