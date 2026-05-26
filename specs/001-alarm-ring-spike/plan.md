# Implementation Plan: Alarm Ring Spike

**Branch**: `001-alarm-ring-spike` | **Date**: 2026-05-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-alarm-ring-spike/spec.md`

## Summary

Validar la cadena técnica completa de la alarma de Cue — `BroadcastReceiver` → `ForegroundService` (`systemExempted`) → `Activity` full-screen sobre lock screen + audio con `MediaPlayer USAGE_ALARM` + vibración continua + wake lock — disparada manualmente por un botón, en POCO F5 con HyperOS. El spike NO programa alarmas a futuro ni persiste nada; existe únicamente para asegurar que la maquinaria Android funciona antes de invertir en scheduling, persistencia o UI de configuración.

**Approach**: separar UI (`presentation/`) de mecánica Android (`data/`) según Clean Architecture. La pantalla principal de Cue (`MainScreen`) muestra el onboarding HyperOS si faltan permisos, o el botón "Disparar alarma de prueba" cuando todo está concedido. Al pulsar el botón, `MainViewModel` envía un broadcast local `ACTION_TRIGGER_ALARM`. `AlarmTriggerReceiver` lo recibe e inicia `AlarmRingService` (FGS `systemExempted`), que reproduce el tono con `MediaPlayer`, vibra con `VibratorManager`, adquiere `PARTIAL_WAKE_LOCK`, lanza `AlarmRingActivity` con BAL opt-in (`ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED`), y muestra una notificación FGS con `setFullScreenIntent` como fallback. `AlarmRingActivity` aparece sobre lock screen (`showWhenLocked` + `turnScreenOn`) y muestra `AlarmRingScreen` Compose con hora, label, y botón Aceptar. El tap dispara `ACTION_DISMISS` al servicio, que limpia recursos en cascada.

## Technical Context

**Language/Version**: Kotlin 2.3.21

**Primary Dependencies**: Jetpack Compose (BOM 2026.05.00), Material 3, `androidx.navigation3` 1.1.0, Hilt 2.59.2 (DI con KSP 2.3.8), Coroutines 1.10.2 + Flow, AndroidX Core 1.18.0, Activity 1.13.0, Lifecycle 2.10.0

**Storage**: N/A en este spike. `SharedPreferences` para una sola key (`acknowledgedUnverifiableHyperOsPermissions`) — sin Room. Sin red.

**Testing**:
- Unit: JUnit 4 + `kotlinx-coroutines-test` + `MainDispatcherRule` para ViewModels.
- Instrumented: Compose UI Test + Espresso para `AlarmRingActivity` (verifica `showWhenLocked`/`turnScreenOn` y flujo del botón Aceptar).
- Manual: criterios de éxito SC-001 a SC-005 verificables sólo en device físico — no automatizables fielmente.

**Target Platform**: Android 14+ (`minSdk` 34 — bumpeado de 31 en ADR-013 por uso de APIs Android 14 como `FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED`, `MODE_BACKGROUND_ACTIVITY_START_ALLOWED`, `canUseFullScreenIntent`), `compileSdk`/`targetSdk` 36 (Android 16). Device primario POCO F5 con HyperOS. Java toolchain 17.

**Project Type**: mobile-app (Android nativo, single module `app/`).

**Performance Goals**:
- Dismiss → silencio completo: < 500 ms percibidos (SC-003).
- Trigger → pantalla de alarma visible: < 1 s en cualquier escenario.
- APK delta sobre el bootstrap: ≈ +150 KB esperado (sin assets pesados).

**Constraints**:
- Funcionamiento garantizado sólo con los 5 toggles HyperOS concedidos manualmente (sin atajos por código).
- Una alarma activa simultánea (FR-016: re-disparos durante alarma activa se descartan).
- Anti-patterns prohibidos (constitución III): sin `setExact`/`setExactAndAllowWhileIdle`/`set`/`setInexactRepeating`; sin `TYPE_APPLICATION_OVERLAY` como mecanismo principal; sin FGS sin tipo explícito; sin ExoPlayer para audio del ringtone.

**Scale/Scope**:
- ~10 archivos Kotlin nuevos en `app/src/main/`.
- 1 archivo en `app/src/main/res/raw/` (`default_alarm.ogg`, ~30 KB).
- 1 actualización de `AndroidManifest.xml` (10 permisos + 1 service + 1 activity).
- 3-4 tests unitarios + 1 test instrumentado.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| # | Principio | Aplicación al spike | Gate |
|---|---|---|---|
| I | Honestidad técnica | Cada API Android (FGS type, BAL mode, `showWhenLocked`, `VibrationEffect.createWaveform`, `canScheduleExactAlarms`) verificada contra developer.android.com 2026 antes de uso. | ✅ |
| II | Clean Architecture estricta | UI en `presentation/`, mecánica Android en `data/`, sealed `DismissMethod` + modelos puros en `domain/` sin imports `android.*`/`androidx.*`. Tests unitarios de `domain/` con JUnit puro. | ✅ |
| III | Fiabilidad alarma (NON-NEGOTIABLE) | Spike entero dedicado a validar este invariante. Anti-patterns prohibidos respetados. SC-001 exige 25/25 ejecuciones manuales exitosas. | ✅ |
| IV | Extensibilidad `DismissMethod` | `sealed interface DismissMethod` desde día 1 con `ButtonTap` único hoy. `AlarmRingScreen` y `AlarmRingViewModel` hacen `when` exhaustivo. Añadir variante = añadir branch + Composable, sin tocar Activity ni VM principal. | ✅ |
| V | Diagnóstico antes que parche | Si algún build falla (recordatorio: Hilt 2.57 vs AGP 9 ya pasó), se diagnostica root cause antes de workaround. Se mantienen los aprendizajes en ADRs. | ✅ |
| VI | Entrega limpia | Sin código de exploración en el merge final. Estructura definitiva desde el inicio según `Project Structure`. | ✅ |
| VII | Disciplina portfolio | Tests unitarios para `DismissMethod` (exhaustividad) y `HyperOsPermissionsChecker` (con fakes). Test instrumentado para `AlarmRingActivity`. Criterios manuales documentados. ADRs cubren cada decisión. | ✅ |

**Resultado**: todos los gates pasan. **Sin violaciones que justificar.** `Complexity Tracking` queda vacío.

## Project Structure

### Documentation (this feature)

```text
specs/001-alarm-ring-spike/
├── plan.md                          # Este archivo (output de /speckit-plan)
├── spec.md                          # /speckit-specify output
├── research.md                      # Phase 0 — decisiones resueltas (output de /speckit-plan)
├── data-model.md                    # Phase 1 — estado runtime y tipos del dominio
├── quickstart.md                    # Phase 1 — guía de testing manual en device
├── contracts/
│   ├── alarm-trigger-broadcast.md   # Intent action del broadcast
│   └── alarm-ring-service.md        # Intent actions del FGS
├── checklists/
│   └── requirements.md              # Quality checklist generada por /speckit-specify
└── tasks.md                         # Phase 2 — generado por /speckit-tasks (no este comando)
```

### Source Code (repository root)

```text
app/src/main/java/com/tioben08/cue/
├── CueApplication.kt                # Existente — @HiltAndroidApp
├── MainActivity.kt                  # Existente — @AndroidEntryPoint (host de presentation/alarm/main)
├── Navigation.kt, NavigationKeys.kt # Existentes — navigation3 graph
├── presentation/
│   ├── alarm/
│   │   ├── main/
│   │   │   ├── MainScreen.kt        # Onboarding visible si faltan permisos; botón trigger si todo OK
│   │   │   └── MainViewModel.kt     # Observa HyperOsPermissionsState; dispara broadcast al pulsar
│   │   └── ring/
│   │       ├── AlarmRingActivity.kt # @AndroidEntryPoint; showWhenLocked + turnScreenOn
│   │       ├── AlarmRingScreen.kt   # Compose: hora + label + DismissComposable
│   │       ├── AlarmRingViewModel.kt # Recibe DismissMethod; when exhaustivo
│   │       └── DismissComposable.kt # Renderiza UI por variante de DismissMethod
│   ├── permissions/
│   │   ├── HyperOsPermissionsScreen.kt # UI del onboarding
│   │   └── HyperOsPermissionsViewModel.kt
│   └── theme/                       # Existentes
├── domain/
│   ├── alarm/
│   │   └── DismissMethod.kt         # sealed interface
│   └── permissions/
│       ├── MissingPermission.kt     # enum con severity (CRITICAL / CRITICAL_UNVERIFIABLE)
│       └── HyperOsPermissionsState.kt
├── data/
│   ├── ringer/
│   │   ├── AlarmRingService.kt      # FGS systemExempted; @AndroidEntryPoint
│   │   └── AlarmRinger.kt           # Wrapper de MediaPlayer + Vibrator + WakeLock
│   ├── scheduler/
│   │   └── AlarmTriggerReceiver.kt  # BroadcastReceiver; directBootAware=true
│   └── permissions/
│       ├── HyperOsPermissionsChecker.kt # Runtime check (PowerManager, NotificationManager, etc.)
│       └── HyperOsPermissionsAck.kt # SharedPreferences wrapper para permisos no verificables
├── di/
│   ├── RingerModule.kt              # Provides Vibrator, PowerManager
│   └── PermissionsModule.kt         # Provides HyperOsPermissionsChecker
└── core/
    └── PendingIntents.kt            # Helper centralizado para BAL opt-in (ADR-005)

app/src/main/res/
├── raw/
│   └── default_alarm.ogg            # Fallback tone si RingtoneManager.getDefaultUri falla
└── values/
    └── themes.xml                   # Existente + Theme.Cue.Fullscreen nuevo

app/src/main/AndroidManifest.xml     # Existente + 10 permisos + service + activity

app/src/test/java/com/tioben08/cue/
├── domain/alarm/DismissMethodTest.kt
└── data/permissions/HyperOsPermissionsCheckerTest.kt

app/src/androidTest/java/com/tioben08/cue/
└── presentation/alarm/ring/AlarmRingActivityTest.kt
```

**Structure Decision**: single Android module (`app/`) con sub-paquetes Clean Architecture. No multi-modular yet — sería over-engineering para ~10 archivos. Si la feature 2 (scheduling) o la feature 3 (CRUD persistente) crearan complejidad significativa o tiempos de build inaceptables, se evaluará partir en `:domain`, `:data`, `:app-feature-alarm` entonces. Hoy YAGNI.

## Phase summary

- **Phase 0** (`research.md`): resuelve decisiones de implementación que los ADRs no cubren al detalle (API exacta de vibración Android 12+, fallback de tono, verificación runtime por permiso, theme fullscreen, wake lock, notificación FGS, Compose en lock screen).
- **Phase 1** (`data-model.md`, `contracts/`, `quickstart.md`): documenta tipos del dominio, contratos de Intent (broadcast + service actions), y guía operativa para testear el spike en device físico.
- **Phase 2** (`/speckit-tasks`): descomposición en tareas atómicas, ejecutables y verificables. **NO se ejecuta en este comando** — es output de `/speckit-tasks`.

## Complexity Tracking

*No violations to justify. Section intentionally empty.*

## Referencias

- **Spec**: [spec.md](./spec.md)
- **Research**: [research.md](./research.md)
- **Data model**: [data-model.md](./data-model.md)
- **Contracts**: [contracts/](./contracts/)
- **Quickstart**: [quickstart.md](./quickstart.md)
- **Constitution**: [`@.specify/memory/constitution.md`](../../.specify/memory/constitution.md)
- **ADRs aplicables**: [001-scheduling](../../docs/decisions/001-scheduling-setalarmclock.md) (reusable path), [002-fgs](../../docs/decisions/002-foreground-service-systemexempted.md), [003-lock-screen](../../docs/decisions/003-alarm-ring-activity-lockscreen.md), [005-bal](../../docs/decisions/005-pendingintent-bal-opt-in.md), [006-audio](../../docs/decisions/006-audio-usage-alarm-mediaplayer.md), [007-hilt](../../docs/decisions/007-di-hilt.md), [010-dismiss](../../docs/decisions/010-dismiss-method-sealed-interface.md)
- **Runbook**: [docs/runbooks/hyperos-checklist.md](../../docs/runbooks/hyperos-checklist.md)
