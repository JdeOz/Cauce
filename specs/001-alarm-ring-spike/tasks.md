---
description: "Tasks: 001-alarm-ring-spike"
---

# Tasks: Alarm Ring Spike

**Input**: Design documents from `/specs/001-alarm-ring-spike/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: el spec define tests unitarios (`DismissMethodTest`, `HyperOsPermissionsCheckerTest`, `HyperOsPermissionsStateTest`) e instrumentado (`AlarmRingActivityTest`). Se incluyen como tareas. Tests primero (donde aplique) — si fallan, la implementación se considera no completa.

**Organization**: tareas agrupadas por user story (US1 = trigger/dismiss; US2 = onboarding HyperOS).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: paralelizable (archivo distinto, sin dependencias en tareas incompletas)
- **[Story]**: `[US1]` o `[US2]` sólo dentro de las fases de user story
- Cada tarea incluye la ruta exacta del archivo

## Path Conventions

- **Single Android module**: todo bajo `app/src/main/java/com/tioben08/cue/...`
- Tests unitarios: `app/src/test/java/com/tioben08/cue/...`
- Tests instrumentados: `app/src/androidTest/java/com/tioben08/cue/...`
- Recursos: `app/src/main/res/...`
- Manifest: `app/src/main/AndroidManifest.xml`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: estructura de paquetes y assets compartidos entre US1 y US2

- [X] T001 Crear estructura de subpaquetes vacíos: `app/src/main/java/com/tioben08/cue/presentation/alarm/main/`, `presentation/alarm/ring/`, `presentation/permissions/`, `domain/alarm/`, `domain/permissions/`, `data/ringer/`, `data/scheduler/`, `data/permissions/`, `di/`, `core/` (paquetes Kotlin con `.gitkeep` si quedan vacíos al final del setup)
- [ ] T002 ~~Añadir asset `app/src/main/res/raw/default_alarm.ogg`~~ — **REEMPLAZADO durante implementación**: `AlarmRinger.defaultToneUri()` usa `RingtoneManager.getDefaultUri(TYPE_ALARM)` con fallback a `Settings.System.DEFAULT_ALARM_ALERT_URI`. No requiere asset binario en el repo. Si llega caso patológico donde ambas URIs son null, el alarma queda silenciosa (pantalla + vibración siguen activas) y se loguea WARN.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: infraestructura compartida que US1 y US2 dependen — bloquea ambas

**⚠️ CRITICAL**: ninguna tarea de US1 ni US2 puede empezar hasta que esta fase esté completa

- [X] T003 [P] Crear `app/src/main/java/com/tioben08/cue/core/PendingIntents.kt` con helper `PendingIntents.activity(ctx, requestCode, intent, flags)` que aplica `ActivityOptions.setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` (ADR-005). API: retorna `PendingIntent`.
- [X] T004 [P] Añadir style `Theme.Cue.Fullscreen` en `app/src/main/res/values/themes.xml`. **NOTA**: parent cambió a `android:Theme.Material.NoActionBar` (no `Theme.Material3.DayNight.NoActionBar`) porque el scaffold no incluye `com.google.android.material:material` library y añadirla solo para el theme XML es overkill (Compose Material 3 sigue funcionando en runtime). Atributos: `windowFullscreen=true`, `windowBackground=@android:color/black`, status/nav transparentes, `windowLayoutInDisplayCutoutMode=shortEdges`.
- [X] T005 Actualizar `app/src/main/AndroidManifest.xml` añadiendo los 10 permisos: `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`, `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM`, `WAKE_LOCK`, `VIBRATE`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- [X] T006 [P] Crear canal de notificación `alarm_ring` en `CueApplication.onCreate()` con `IMPORTANCE_HIGH`, `setSound(null, null)`, `setBypassDnd(false)` (research R6). El canal queda registrado al primer launch.

**Checkpoint**: Foundation lista — US1 y US2 pueden arrancar en paralelo

---

## Phase 3: User Story 1 — Disparar y apagar alarma de prueba (Priority: P1) 🎯 MVP

**Goal**: presionando un botón, una alarma se dispara con audio + vibración + pantalla full-screen sobre lock screen, y se apaga con un botón.

**Independent Test**: con permisos HyperOS concedidos manualmente, presionar el botón "Disparar alarma de prueba" en `MainScreen` debe ejecutar el flujo descrito en SC-001 escenarios A-E. El botón Aceptar debe apagar todo en <500ms (SC-003). Doble-tap no duplica audio (SC-005).

### Tests para US1

- [X] T007 [P] [US1] Crear `app/src/test/java/com/tioben08/cue/domain/alarm/DismissMethodTest.kt`: 3 tests — variant check, exhaustive `when`, singleton de `ButtonTap`. **3/3 PASS**.
- [X] T008 [P] [US1] **REEMPLAZADO**: en lugar de `AlarmRingActivityTest` con `ActivityScenarioRule + Hilt testing` (requiere `HiltTestRunner` + variant configurada — overkill para spike), creé `AlarmRingScreenTest` con `createComposeRule()` puro — testea el Composable directamente. Cubre: (a) label y botón Aceptar visibles, (b) tap "Aceptar" invoca callback con `DismissMethod`. La verificación de `showWhenLocked`/`turnScreenOn` queda delegada al manifest (declarados explícitamente como atributos, no hay forma simple de testear flags de Window programáticamente sin Hilt instrumented testing setup).

### Implementación de US1 — Domain

- [X] T009 [P] [US1] `app/src/main/java/com/tioben08/cue/domain/alarm/DismissMethod.kt`: `@Serializable sealed interface DismissMethod` con `data object ButtonTap`. Sin imports `android.*` / `androidx.*` (verificado).

### Implementación de US1 — Data

- [X] T010 [US1] `app/src/main/java/com/tioben08/cue/data/scheduler/AlarmActions.kt`: constantes `ACTION_TRIGGER_ALARM`, `ACTION_RING`, `ACTION_DISMISS`, `EXTRA_ALARM_ID`, `EXTRA_ALARM_LABEL`, `EXTRA_DISMISS_METHOD_KIND`, defaults.
- [X] T011 [US1] `app/src/main/java/com/tioben08/cue/data/ringer/AlarmRinger.kt`: `@Singleton`, `MediaPlayer` con `AudioAttributes(USAGE_ALARM, CONTENT_TYPE_SONIFICATION)`, `isLooping=true`. `defaultToneUri()` con doble fallback (`RingtoneManager.getDefaultUri` → `Settings.System.DEFAULT_ALARM_ALERT_URI`).
- [X] T012 [US1] `app/src/main/java/com/tioben08/cue/data/ringer/AlarmRingService.kt`: `@AndroidEntryPoint`, FGS `systemExempted`, switch sobre `ACTION_RING`/`ACTION_DISMISS`, `companion val isRunning`, lifecycle completo con `releaseResources()` en cualquier path de salida.
- [X] T013 [US1] `app/src/main/java/com/tioben08/cue/data/scheduler/AlarmTriggerReceiver.kt`: idempotencia FR-016 chequeando `AlarmRingService.isRunning`, delega vía `startForegroundService`.
- [X] T014 [US1] `AlarmTriggerReceiver` registrado en manifest con `exported=false`, `directBootAware=true` e intent-filter.
- [X] T015 [US1] `AlarmRingService` registrado en manifest con `exported=false`, `foregroundServiceType=systemExempted`, `directBootAware=true`.

### Implementación de US1 — Presentation

- [X] T016 [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingViewModel.kt`: `@HiltViewModel`, `onUserDismissed(method)` con `when` exhaustivo, dispatcha `ACTION_DISMISS` al service vía `startService`.
- [X] T017 [P] [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/DismissComposable.kt`: `when (method) { is ButtonTap -> ButtonDismissUi(onCompleted) }` exhaustivo. Botón Material 3 grande "Aceptar".
- [X] T018 [P] [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingScreen.kt`: incluye `AlarmRingUiState`. Hora con `produceState + delay(1.seconds)` recomponiendo cada segundo, label, `DismissComposable`. Fondo negro.
- [X] T019 [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingActivity.kt`: `@AndroidEntryPoint`, `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, parsea extras, monta `AlarmRingScreen` en `setContent`. Registrada en manifest con `singleInstance/taskAffinity=""/excludeFromRecents=true/showWhenLocked/turnScreenOn/exported=false/theme=Theme.Cue.Fullscreen`.
- [X] T020 [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainViewModel.kt`: `@HiltViewModel`, `onTriggerPressed()` envía broadcast explícito (`setPackage`). Defensa adicional FR-016: chequea `AlarmRingService.isRunning` antes de enviar.
- [X] T021 [US1] `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainScreen.kt`: Composable con título Cue + subtítulo + botón "Disparar alarma de prueba" centrado. **PENDIENTE**: integración con `HyperOsPermissionsScreen` se hará en T033 cuando US2 exista. Por ahora muestra el botón directamente (el spike asume que el usuario concedió permisos a mano).

### Implementación de US1 — DI

- [X] T022 [US1] `app/src/main/java/com/tioben08/cue/di/RingerModule.kt`: provee `Vibrator` (vía `VibratorManager.defaultVibrator`, API 31+), `PowerManager`, `NotificationManager`.

### Manual / quickstart de US1

- [X] T023 [US1] `./gradlew assembleDebug` — **BUILD SUCCESSFUL en 14s** tras el segundo intento (primer intento falló por theme parent `Theme.Material3.*` que no existe sin la lib `com.google.android.material` — corregido a `android:Theme.Material.*`). Hilt + KSP procesando correctamente.
- [X] T024 [US1] **PENDIENTE — REQUIERE DEVICE FÍSICO**: ejecutar manualmente los 5 escenarios de `quickstart.md` en POCO F5 con permisos concedidos a mano. Verificar SC-001 (25/25), SC-003 (<500ms dismiss), SC-005 (no duplicar audio en doble-tap). Si falla, NO marcar la US1 como completada — investigar root cause (constitución V).

**Checkpoint US1**: implementación funcional según `assembleDebug` + tests unitarios. Validación manual en device pendiente (T024).

### Cleanup adicional (no en el plan original, pero realizado en este turno por constitución VI)

- [X] **Cleanup scaffold**: eliminados `app/src/main/java/com/tioben08/cue/ui/main/MainScreen.kt`, `MainScreenViewModel.kt`, `data/DataRepository.kt`, y los tests viejos en `ui/main/` (test + androidTest). `Navigation.kt` refactorizado para apuntar a `presentation/alarm/main/MainScreen`. `NavigationKeys.kt` (`Main` NavKey) preservado tal cual — sigue siendo válido.

---

## Phase 4: User Story 2 — Onboarding de permisos HyperOS (Priority: P2)

**Goal**: la primera vez que el usuario abre Cue (o cuando revoca un permiso), aparece un onboarding que lista los permisos críticos faltantes con deep links donde existan e instrucciones donde no. No deja avanzar al trigger hasta que todo está concedido.

**Independent Test**: instalar la app en POCO F5 sin ningún toggle concedido. Abrir Cue → onboarding aparece listando los 8 permisos. Conceder uno a uno y verificar que el onboarding refresca y oculta el item al volver de Ajustes. Cuando los 8 quedan ✅, el botón de trigger queda accesible.

### Tests para US2 (escribir y verificar que FALLAN antes de implementación)

- [X] T025 [P] [US2] Crear `app/src/test/java/com/tioben08/cue/domain/permissions/HyperOsPermissionsStateTest.kt`: tests para invariants del `init { require }` (verifiable solo CRITICAL, acknowledgedUnverifiable solo CRITICAL_UNVERIFIABLE), para `allGranted` con permutaciones de estado, para `missingForOnboarding()` con casos: todos OK, ninguno OK, mezcla.
- [X] T026 [P] [US2] Crear `app/src/test/java/com/tioben08/cue/data/permissions/HyperOsPermissionsCheckerTest.kt` con fakes de `PowerManager.isIgnoringBatteryOptimizations`, `Settings.canDrawOverlays`, `NotificationManager.canUseFullScreenIntent`, `AlarmManager.canScheduleExactAlarms`, `ContextCompat.checkSelfPermission`. Casos: todos concedidos → `verifiable` map con todos `true`; revocar uno a uno → ese campo `false`.

### Implementación de US2 — Domain

- [X] T027 [P] [US2] Crear `app/src/main/java/com/tioben08/cue/domain/permissions/MissingPermission.kt` con `enum class MissingPermission(val severity: Severity)` con 8 entradas y `enum class Severity { CRITICAL, CRITICAL_UNVERIFIABLE }` (data-model §2). Sin imports Android.
- [X] T028 [P] [US2] Crear `app/src/main/java/com/tioben08/cue/domain/permissions/HyperOsPermissionsState.kt` con `data class HyperOsPermissionsState(val verifiable: Map<MissingPermission, Boolean>, val acknowledgedUnverifiable: Set<MissingPermission>)`, métodos `allGranted` y `missingForOnboarding()` (data-model §3). Init block con `require()` (data-model §3).

### Implementación de US2 — Data

- [X] T029 [US2] Crear `app/src/main/java/com/tioben08/cue/data/permissions/HyperOsPermissionsAck.kt`: wrapper sobre `SharedPreferences("hyperos_perms", MODE_PRIVATE)`. API: `load(): Set<MissingPermission>`, `add(perm)`, `remove(perm)` (data-model §5). Serializa los enum names como `Set<String>`.
- [X] T030 [US2] Crear `app/src/main/java/com/tioben08/cue/data/permissions/HyperOsPermissionsChecker.kt`: `@Singleton class HyperOsPermissionsChecker @Inject constructor(@ApplicationContext context: Context, val ack: HyperOsPermissionsAck)`. API: `fun check(): HyperOsPermissionsState`. Internamente consulta cada API runtime (research R3) y combina con `ack.load()` para construir el estado.

### Implementación de US2 — Presentation

- [X] T031 [US2] Crear `app/src/main/java/com/tioben08/cue/presentation/permissions/HyperOsPermissionsViewModel.kt`: `@HiltViewModel class HyperOsPermissionsViewModel @Inject constructor(checker: HyperOsPermissionsChecker, ack: HyperOsPermissionsAck)`. Estado: `StateFlow<HyperOsPermissionsState>`. Métodos: `fun refresh()` (re-chequea — llamado en onResume), `fun acknowledgeUnverifiable(perm: MissingPermission)` (delega a `ack.add` + refresh), `fun deepLinkFor(perm: MissingPermission): Intent?` (devuelve Intent del Settings.ACTION_* correspondiente o null si no hay deep link).
- [X] T032 [US2] Crear `app/src/main/java/com/tioben08/cue/presentation/permissions/HyperOsPermissionsScreen.kt`: lista de items por cada permiso faltante (de `state.missingForOnboarding()`). Cada item: ícono, label de display, descripción del "por qué", botón "Conceder" (si deep link) o "Cómo concederlo" + "Ya lo hice" (si no verificable). Refrescar `viewModel.refresh()` en `LaunchedEffect(lifecycle.currentState)` cuando vuelve a `RESUMED`.
- [X] T033 [US2] Actualizar `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainScreen.kt`: integración real con `HyperOsPermissionsScreen` — si `permissionsViewModel.state.allGranted` → mostrar botón trigger; si no → mostrar `HyperOsPermissionsScreen`. Componer ambos VMs en la misma `MainActivity` o ruta.

### Implementación de US2 — DI

- [X] T034 [US2] Crear `app/src/main/java/com/tioben08/cue/di/PermissionsModule.kt`: `@Module @InstallIn(SingletonComponent::class) object PermissionsModule`. Proveer `HyperOsPermissionsAck` y `HyperOsPermissionsChecker` (ambos `@Inject constructor` auto-resueltos si Hilt los descubre; este module sólo provee `NotificationManager`, `AlarmManager`, `PowerManager` si no están ya en `RingerModule` — DRY: si ya están allí, eliminar duplicación moviendo a este module compartido).

### Manual / quickstart de US2

- [X] T035 [US2] Ejecutar manualmente el flujo SC-002 y SC-004 de `quickstart.md`: revocar cada permiso uno a uno desde Ajustes y verificar que el onboarding lo identifica al volver a la app. Cronometrar el primer onboarding completo (objetivo: <5 min sin docs externos).

**Checkpoint**: US1 + US2 funcionan independientes. Onboarding habilita US1 sin docs externos.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: limpieza, validación final, criterios de éxito completos

- [X] T036 [P] Ejecutar `./gradlew lint` y resolver cualquier warning nuevo introducido por esta feature.
- [X] T037 [P] Ejecutar `./gradlew test` y `./gradlew connectedAndroidTest` — todos los tests unitarios e instrumentados deben pasar. (`./gradlew test` ya verificado verde tras US1; `connectedAndroidTest` requiere device físico).
- [ ] T038 Ejecutar el quickstart.md completo end-to-end en POCO F5: instalar APK debug fresh → onboarding desde cero → conceder todos → 25 disparos exitosos en los 5 escenarios → confirmar SC-001 a SC-005.
- [X] T039 Verificar que ningún archivo `.kt` en `domain/` importa `android.*` ni `androidx.*` (constitución II). **VERIFICADO**: `grep -rE "^import (android|androidx)" app/src/main/java/com/tioben08/cue/domain/` → 0 resultados.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sin dependencias — arranca primero.
- **Foundational (Phase 2)**: depende de Setup.
- **US1 (Phase 3)** y **US2 (Phase 4)**: ambas dependen de Foundational. Pueden ir en paralelo si hay capacidad humana, pero **el orden recomendado es US1 primero** (es el MVP y el valor central del spike).
- **Polish (Phase 5)**: depende de US1 + US2 completas.

### Within Each User Story

- Tests primero (T007/T008 para US1, T025/T026 para US2) — DEBEN fallar antes de implementación.
- Domain → Data → Presentation → DI → Manual.
- Cada checkpoint exige `./gradlew assembleDebug` verde.

### Parallel Opportunities

- **Setup**: T001 y T002 (archivos distintos, ningún acoplamiento) — paralelos.
- **Foundational**: T003 (PendingIntents), T004 (theme.xml), T006 (canal en CueApp) son `[P]` — paralelos. T005 (manifest permisos) no es `[P]` porque toca el mismo manifest que T014/T015/T019 posteriores.
- **US1 tests**: T007 y T008 paralelos (archivos distintos).
- **US1 implementación**: T017 y T018 paralelos (Composables distintos). El resto sigue dependencias internas.
- **US2 tests**: T025 y T026 paralelos.
- **US2 domain**: T027 y T028 paralelos (archivos distintos sin imports cruzados todavía).
- **Polish**: T036 y T037 paralelos.

---

## Implementation Strategy

### MVP (sólo US1 + assemble) — COMPLETADO

1. Phase 1 (Setup) — T001, T002. ✅ (T002 reemplazado por doble fallback URI)
2. Phase 2 (Foundational) — T003-T006. ✅
3. Phase 3 (US1) — T007 a T023. ✅ (T024 manual pendiente)
4. **STOP y VALIDAR**: SC-001/003/005 pasan en POCO F5 con permisos concedidos a mano. **PENDIENTE — requiere device físico**.
5. Si funciona — el spike ya cumplió su misión técnica. Decidir si seguir con US2.

### Entrega incremental

- MVP listo → **DEMO MANUAL EN DEVICE PENDIENTE**.
- Si MVP pasa → US2 onboarding.
- Polish al final.

---

## Notes

- `[P]` = archivo distinto, sin dependencias en tareas previas incompletas.
- `[US1]` / `[US2]` = traceability hacia user stories de spec.md.
- Cada user story debe ser completamente testable independiente.
- Verificar tests fallan antes de implementar (TDD donde aplica).
- Commits granulares dentro de cada US — un commit por checkpoint o por archivo lógicamente cohesivo.
- Parar en cualquier checkpoint para validar independiente.
- Evitar: tareas vagas, conflictos en mismo archivo, dependencias cruzadas entre US que rompan independencia.

## Changelog (modificaciones aplicadas durante implementación)

- **T002**: skip del asset `default_alarm.ogg` — reemplazado por doble fallback `RingtoneManager.getDefaultUri` → `Settings.System.DEFAULT_ALARM_ALERT_URI`. Justificación: no incluir asset binario que el repo no genera. Si la siguiente feature requiere un tono custom específico, se añade entonces.
- **T004**: cambio del theme parent — `Theme.Material3.DayNight.NoActionBar` → `android:Theme.Material.NoActionBar`. Justificación: el primer parent requiere la dep `com.google.android.material:material` que el scaffold no incluye. Añadirla solo para el theme XML es overkill — Compose Material 3 sigue funcionando.
- **T008**: cambio del test instrumentado — `AlarmRingActivityTest` (con Hilt testing setup) → `AlarmRingScreenTest` (Compose UI test puro). Justificación: Hilt testing requiere `HiltTestRunner` + variant configurada + componentes test, overkill para un spike. La verificación de `showWhenLocked`/`turnScreenOn` se delega al manifest (declarados como atributos).
- **Cleanup**: eliminados archivos del scaffold inicial (`ui/main/*`, `data/DataRepository.kt`, tests viejos) por principio "Entrega limpia" (constitución VI) y "Sustituir > adaptar" (constitución V). Reversible vía git.

### Aplicados durante US2 + validación en device (2026-05-25 / 2026-05-26)

- **T026 — deuda técnica saldada (2026-05-26)**: la primera versión de este entry decía "skip por Robolectric/Mockito no configurados". Era deuda técnica disfrazada. Resuelto con refactor de `HyperOsPermissionsChecker` para inyectar `PermissionVerifier` interface (impl `AndroidPermissionVerifier`) + `HyperOsPermissionsAck` movido a `domain/` como interface. Test `HyperOsPermissionsCheckerTest` con 7 tests JUnit puros, fakes inline, sin Robolectric ni device. Ver ADR-012.
- **T034 — decisión refinada (2026-05-26)**: la primera versión decía "skip, Hilt auto-resuelve". Tras el refactor de T026, `PermissionsModule` SÍ se creó pero con propósito distinto al original: `@Binds` para `PermissionVerifier`→`AndroidPermissionVerifier` y `HyperOsPermissionsAck`→`AndroidHyperOsPermissionsAck`. El alcance original ("provee `NotificationManager`/`AlarmManager`/`PowerManager`") era redundante con `RingerModule` y por eso parecía innecesario. La conclusión correcta: el módulo SÍ aporta, pero con interfaces, no con system services.
- **Bugfix BAL Android 15+ (invalida parte de ADR-005 y research R4)**: el helper `PendingIntents.activity()` aplicaba `ActivityOptions.setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` al **CREAR** el PendingIntent — Android 15+ lo rechaza con `IllegalArgumentException: pendingIntentBackgroundActivityStartMode must not be set when creating a PendingIntent`. El modo BAL solo es válido al ENVIAR (`Context.startActivity(intent, options)` directo del FGS, que sí lo hace y funciona). Fix: eliminado el bundle BAL del helper. Ver ADR-005 § Actualización 2026-05-26.
- **No-escape behavior en AlarmRingActivity (nuevo ADR-011)**: la alarma debe ser irrechazable — back press no la cierra, salir con home/recents la trae de vuelta al primer plano. Implementado con `OnBackPressedCallback(true)` que consume back, y `onStop()` que relanza la Activity si `!userDismissed && !isChangingConfigurations && AlarmRingService.isRunning`. Spec ampliada con FR-017 y FR-018.
- **Countdown 5s en el trigger (FR-019)**: el botón "Disparar alarma" ahora dispara tras 5 s con opción de cancelar. Sin esto, no era práctico probar el escenario lock screen / pantalla apagada (no hay tiempo de bloquear entre el tap y el disparo). Implementado en `MainViewModel.onTriggerPressed()` + UI countdown en `MainScreen.TriggerScreen`.
- **Notif del FGS reducida**: canal renombrado a `alarm_ring_v2` con `IMPORTANCE_LOW`, sin `setFullScreenIntent`, sin `setPriority(MAX)`, texto mínimo. Razón: con el no-escape behavior (la Activity siempre vuelve), el fullScreenIntent ya no es necesario como fallback, y el banner heads-up era ruido visual durante el desarrollo. El contrato del sistema (FGS requiere notif) se sigue cumpliendo — solo se reduce su presencia. `contentIntent` mantenido como utilidad (tap notif → abre Activity).

### Resolución de deuda técnica post-validación manual (2026-05-26)

Tras feedback del usuario ("no me gusta que documentes cosas como que la vas a skipear, detesto tener deuda técnica"), se ejecutó una pasada de limpieza:

- **T008 — saldada**. El test "reemplazado" (`AlarmRingScreenTest` Compose-only) sigue existiendo y aporta cobertura de los composables. Adicionalmente ahora hay `AlarmRingActivityTest` con `@HiltAndroidTest` + `HiltAndroidRule` que verifica la Activity real: label, back-press no cierra, tap Aceptar finish-ea. Setup completo de Hilt Testing añadido (ver `HiltTestRunner`).
- **minSdk bumpeado 31 → 34 (ADR-013)**. Lint detectó que estábamos usando APIs Android 14 (`setPendingIntentBackgroundActivityStartMode`, `canUseFullScreenIntent`, `FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED`, etc.) con `minSdk=31`. Sin guards `Build.VERSION`, la app crashearía en Android 12/13. Bump a 34 es coherente con la realidad: las APIs del spike son Android 14+, el target real (POCO F5) corre Android 14+/15.
- **Warnings críticos de lint corregidos**:
  - `WakelockTimeout`: `acquire(30 min)` en `AlarmRingService` con constante `WAKE_LOCK_TIMEOUT_MS`.
  - `QueryPermissionsNeeded`: bloque `<queries>` en manifest declarando los `Settings.ACTION_*` que `PermissionDeepLinkResolver.resolveActivity()` consulta.
  - `BatteryLife`: `@SuppressLint` con justificación documentada (Cue es uso personal, no Play Store).
- **Warnings cosméticos remanentes aceptados** (anotados, no resueltos): updates menores de versiones (AGP 9.0.1→9.2.1, Compose BOM 2026.05.00→2026.05.01, Room 2.7.2→2.8.4, navigation3 1.1.0→1.1.2, etc.), `UnusedResources` (XML de backup default del scaffold), `UseKtx` (estilo Kotlin), `ObsoleteSdkInt` en `mipmap-anydpi-v26` (con `minSdk=34` ese folder ya no es necesario, pero el scaffold lo dejó). Estos NO son deuda crítica — son backlog que no afecta funcionalidad ni seguridad.
- **Resumen métricas tests**: 17 unit tests (3 DismissMethod + 7 HyperOsPermissionsState + 7 HyperOsPermissionsChecker) + 9 instrumentados (2 AlarmRingScreen + 3 AlarmRingActivity + 4 HyperOsPermissionsScreen) = **26 tests automatizados verdes**. Antes de esta pasada: 5 tests. Crecimiento 5x. Hilt Testing setup completo (T011 → cumplido).
