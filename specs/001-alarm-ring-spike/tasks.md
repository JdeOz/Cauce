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

- [ ] T001 Crear estructura de subpaquetes vacíos: `app/src/main/java/com/tioben08/cue/presentation/alarm/main/`, `presentation/alarm/ring/`, `presentation/permissions/`, `domain/alarm/`, `domain/permissions/`, `data/ringer/`, `data/scheduler/`, `data/permissions/`, `di/`, `core/` (paquetes Kotlin con `.gitkeep` si quedan vacíos al final del setup)
- [ ] T002 Añadir asset `app/src/main/res/raw/default_alarm.ogg` (~30 KB, tono fallback libre de royalties — usar `Free Sound` o similar; OGG Vorbis, mono, 44.1 kHz, 5-10s loop-friendly)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: infraestructura compartida que US1 y US2 dependen — bloquea ambas

**⚠️ CRITICAL**: ninguna tarea de US1 ni US2 puede empezar hasta que esta fase esté completa

- [ ] T003 [P] Crear `app/src/main/java/com/tioben08/cue/core/PendingIntents.kt` con helper `PendingIntents.activity(ctx, requestCode, intent, flags)` que aplica `ActivityOptions.setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` (ADR-005). API: retorna `PendingIntent`.
- [ ] T004 [P] Añadir style `Theme.Cue.Fullscreen` en `app/src/main/res/values/themes.xml` extendiendo `Theme.Material3.DayNight.NoActionBar` con `windowFullscreen=true`, `windowBackground=@android:color/black`, `statusBarColor`/`navigationBarColor` transparentes, `windowLayoutInDisplayCutoutMode=shortEdges` (research R5)
- [ ] T005 Actualizar `app/src/main/AndroidManifest.xml` añadiendo los 10 permisos: `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`, `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM`, `WAKE_LOCK`, `VIBRATE`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (no declarar service/activity todavía — eso va en T015 y T019)
- [ ] T006 [P] Crear canal de notificación `alarm_ring` en `CueApplication.onCreate()` con `IMPORTANCE_HIGH`, `setSound(null, null)`, `setBypassDnd(false)` (research R6). El canal queda registrado al primer launch.

**Checkpoint**: Foundation lista — US1 y US2 pueden arrancar en paralelo

---

## Phase 3: User Story 1 — Disparar y apagar alarma de prueba (Priority: P1) 🎯 MVP

**Goal**: presionando un botón, una alarma se dispara con audio + vibración + pantalla full-screen sobre lock screen, y se apaga con un botón.

**Independent Test**: con permisos HyperOS concedidos manualmente, presionar el botón "Disparar alarma de prueba" en `MainScreen` debe ejecutar el flujo descrito en SC-001 escenarios A-E. El botón Aceptar debe apagar todo en <500ms (SC-003). Doble-tap no duplica audio (SC-005).

### Tests para US1 (escribir y verificar que FALLAN antes de implementación)

- [ ] T007 [P] [US1] Crear `app/src/test/java/com/tioben08/cue/domain/alarm/DismissMethodTest.kt` con: (a) test exhaustividad `when` que falla en compilación si añades variante sin actualizar — usar reflection o sealedSubclasses; (b) round-trip de serialización con `kotlinx.serialization.json.Json.encodeToString/decodeFromString` para `DismissMethod.ButtonTap`.
- [ ] T008 [P] [US1] Crear `app/src/androidTest/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingActivityTest.kt` con `ActivityScenarioRule<AlarmRingActivity>` y `createComposeRule()`: verifica que (a) la Activity tiene `showWhenLocked` y `turnScreenOn` seteados (vía `window.attributes.flags`); (b) el botón "Aceptar" existe en pantalla; (c) tap "Aceptar" dispara `finish()` de la Activity.

### Implementación de US1 — Domain

- [ ] T009 [P] [US1] Crear `app/src/main/java/com/tioben08/cue/domain/alarm/DismissMethod.kt` con `@Serializable sealed interface DismissMethod` y `@Serializable data object ButtonTap : DismissMethod` (ADR-010, data-model §1). Sin imports `android.*` / `androidx.*`.

### Implementación de US1 — Data (mecánica Android)

- [ ] T010 [US1] Crear `app/src/main/java/com/tioben08/cue/data/scheduler/AlarmActions.kt` con `object AlarmActions { const val ACTION_TRIGGER_ALARM = "com.tioben08.cue.action.TRIGGER_ALARM"; const val ACTION_RING = "com.tioben08.cue.action.RING"; const val ACTION_DISMISS = "com.tioben08.cue.action.DISMISS" }` (contracts).
- [ ] T011 [US1] Crear `app/src/main/java/com/tioben08/cue/data/ringer/AlarmRinger.kt`: clase `@Singleton` inyectable por Hilt, `@Inject constructor(@ApplicationContext context: Context)`. API: `start(toneUri: Uri?)` (null → usa `RingtoneManager.getDefaultUri(TYPE_ALARM)`, fallback `R.raw.default_alarm`), `stop()`. Internamente: `MediaPlayer` con `AudioAttributes(USAGE_ALARM, CONTENT_TYPE_SONIFICATION)`, `isLooping=true`. Try/catch alrededor de `setDataSource` con fallback (research R2).
- [ ] T012 [US1] Crear `app/src/main/java/com/tioben08/cue/data/ringer/AlarmRingService.kt`: `@AndroidEntryPoint class AlarmRingService : Service()`. Companion: `@Volatile var isRunningInternal: Boolean = false; val isRunning: Boolean get() = isRunningInternal`. `@Inject` de `AlarmRinger`, `Vibrator`, `PowerManager`, `NotificationManager`, `PendingIntents`. Implementar `onStartCommand` con switch sobre `ACTION_RING`/`ACTION_DISMISS` siguiendo contrato `alarm-ring-service.md` (lifecycle, idempotencia FR-016, cleanup en cascada).
- [ ] T013 [US1] Crear `app/src/main/java/com/tioben08/cue/data/scheduler/AlarmTriggerReceiver.kt`: `class AlarmTriggerReceiver : BroadcastReceiver()`. En `onReceive`: validar action, chequear `AlarmRingService.isRunning` (idempotencia), construir intent al service con `ACTION_RING` + extras propagados, llamar `context.startForegroundService(serviceIntent)`. Retornar <100ms (contrato `alarm-trigger-broadcast.md`).
- [ ] T014 [US1] Registrar `AlarmTriggerReceiver` en `AndroidManifest.xml` con `android:exported="false"`, `android:directBootAware="true"` e intent-filter para `com.tioben08.cue.action.TRIGGER_ALARM`.
- [ ] T015 [US1] Registrar `AlarmRingService` en `AndroidManifest.xml` con `android:exported="false"`, `android:foregroundServiceType="systemExempted"`, `android:directBootAware="true"` (ADR-002).

### Implementación de US1 — Presentation (UI)

- [ ] T016 [US1] Crear `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingViewModel.kt`: `@HiltViewModel class AlarmRingViewModel @Inject constructor(@ApplicationContext context: Context)`. Estado: `StateFlow<AlarmRingUiState>` con label y dismissMethod. `fun onDismissCompleted()` envía `ACTION_DISMISS` al `AlarmRingService` vía `Intent` (no broadcast — intent directo al service). `fun onUserDismissed(method: DismissMethod)` hace `when` exhaustivo y delega a `onDismissCompleted` en el caso `ButtonTap`.
- [ ] T017 [P] [US1] Crear `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/DismissComposable.kt` con `@Composable fun DismissComposable(method: DismissMethod, onCompleted: () -> Unit)`. `when (method) { is DismissMethod.ButtonTap -> ButtonDismissUi(onCompleted) }`. `ButtonDismissUi` es un Button Material 3 grande con texto "Aceptar" y `onClick = onCompleted`.
- [ ] T018 [P] [US1] Crear `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingScreen.kt` con `@Composable fun AlarmRingScreen(state: AlarmRingUiState, onDismiss: (DismissMethod) -> Unit)`. Layout: Column centrada con hora actual (formato `HH:mm` via `DateTimeFormatter` o `SimpleDateFormat`, recompose cada minuto), label estático del state, spacer, `DismissComposable(state.dismissMethod, onCompleted = { onDismiss(state.dismissMethod) })`. Fondo negro (theme fullscreen).
- [ ] T019 [US1] Crear `app/src/main/java/com/tioben08/cue/presentation/alarm/ring/AlarmRingActivity.kt`: `@AndroidEntryPoint class AlarmRingActivity : ComponentActivity()`. En `onCreate`: `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, leer extras (`alarm.label`, `alarm.dismissMethod.kind`), construir `AlarmRingUiState`, `setContent { CueTheme { AlarmRingScreen(...) } }`. ViewModel obtenido por `hiltViewModel()`. Registrar en `AndroidManifest.xml` con `android:launchMode="singleInstance"`, `android:taskAffinity=""`, `android:excludeFromRecents="true"`, `android:showWhenLocked="true"`, `android:turnScreenOn="true"`, `android:theme="@style/Theme.Cue.Fullscreen"`, `android:exported="false"` (ADR-003).
- [ ] T020 [US1] Crear `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainViewModel.kt`: `@HiltViewModel class MainViewModel @Inject constructor(@ApplicationContext context: Context)`. API: `fun onTriggerPressed()` envía broadcast explícito con `context.sendBroadcast(Intent(ACTION_TRIGGER_ALARM).setPackage(context.packageName).putExtra("alarm.label", "Alarma de prueba"))`. Idempotencia: chequea `AlarmRingService.isRunning` antes de enviar (defensa adicional al FR-016 del receiver).
- [ ] T021 [US1] Modificar `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainScreen.kt` (o crearlo si MainScreen.kt todavía es el scaffold del bootstrap): si todos los permisos están concedidos → mostrar botón Material 3 "Disparar alarma de prueba" centrado que llama `viewModel.onTriggerPressed()`. Si no → delegar a `HyperOsPermissionsScreen` (placeholder hasta US2; en US1 standalone se muestra texto "Conceder permisos primero — feature US2"). La integración real con US2 ocurre en T031.

### Implementación de US1 — DI

- [ ] T022 [US1] Crear `app/src/main/java/com/tioben08/cue/di/RingerModule.kt`: `@Module @InstallIn(SingletonComponent::class) object RingerModule` con `@Provides @Singleton fun provideVibrator(@ApplicationContext ctx: Context): Vibrator` (usar `VibratorManager` API 31+: `ctx.getSystemService(VibratorManager::class).defaultVibrator`), `@Provides fun providePowerManager(...)`, `@Provides fun provideNotificationManager(...)`.

### Manual / quickstart de US1

- [ ] T023 [US1] Ejecutar `./gradlew assembleDebug` — debe pasar sin errores ni warnings nuevos.
- [ ] T024 [US1] Ejecutar manualmente los 5 escenarios de `quickstart.md` en POCO F5 con permisos concedidos a mano (sin US2 onboarding todavía). Verificar SC-001 (25/25 ejecuciones), SC-003 (<500ms dismiss), SC-005 (no duplicar audio en doble-tap). Si falla, NO marcar la US1 como completada — investigar root cause (constitución V).

**Checkpoint**: US1 funcional independiente. Spike validado en lo técnico antes de invertir en onboarding.

---

## Phase 4: User Story 2 — Onboarding de permisos HyperOS (Priority: P2)

**Goal**: la primera vez que el usuario abre Cue (o cuando revoca un permiso), aparece un onboarding que lista los permisos críticos faltantes con deep links donde existan e instrucciones donde no. No deja avanzar al trigger hasta que todo está concedido.

**Independent Test**: instalar la app en POCO F5 sin ningún toggle concedido. Abrir Cue → onboarding aparece listando los 8 permisos. Conceder uno a uno y verificar que el onboarding refresca y oculta el item al volver de Ajustes. Cuando los 8 quedan ✅, el botón de trigger queda accesible.

### Tests para US2 (escribir y verificar que FALLAN antes de implementación)

- [ ] T025 [P] [US2] Crear `app/src/test/java/com/tioben08/cue/domain/permissions/HyperOsPermissionsStateTest.kt`: tests para invariants del `init { require }` (verifiable solo CRITICAL, acknowledgedUnverifiable solo CRITICAL_UNVERIFIABLE), para `allGranted` con permutaciones de estado, para `missingForOnboarding()` con casos: todos OK, ninguno OK, mezcla.
- [ ] T026 [P] [US2] Crear `app/src/test/java/com/tioben08/cue/data/permissions/HyperOsPermissionsCheckerTest.kt` con fakes de `PowerManager.isIgnoringBatteryOptimizations`, `Settings.canDrawOverlays`, `NotificationManager.canUseFullScreenIntent`, `AlarmManager.canScheduleExactAlarms`, `ContextCompat.checkSelfPermission`. Casos: todos concedidos → `verifiable` map con todos `true`; revocar uno a uno → ese campo `false`.

### Implementación de US2 — Domain

- [ ] T027 [P] [US2] Crear `app/src/main/java/com/tioben08/cue/domain/permissions/MissingPermission.kt` con `enum class MissingPermission(val severity: Severity)` con 8 entradas y `enum class Severity { CRITICAL, CRITICAL_UNVERIFIABLE }` (data-model §2). Sin imports Android.
- [ ] T028 [P] [US2] Crear `app/src/main/java/com/tioben08/cue/domain/permissions/HyperOsPermissionsState.kt` con `data class HyperOsPermissionsState(val verifiable: Map<MissingPermission, Boolean>, val acknowledgedUnverifiable: Set<MissingPermission>)`, métodos `allGranted` y `missingForOnboarding()` (data-model §3). Init block con `require()` (data-model §3).

### Implementación de US2 — Data

- [ ] T029 [US2] Crear `app/src/main/java/com/tioben08/cue/data/permissions/HyperOsPermissionsAck.kt`: wrapper sobre `SharedPreferences("hyperos_perms", MODE_PRIVATE)`. API: `load(): Set<MissingPermission>`, `add(perm)`, `remove(perm)` (data-model §5). Serializa los enum names como `Set<String>`.
- [ ] T030 [US2] Crear `app/src/main/java/com/tioben08/cue/data/permissions/HyperOsPermissionsChecker.kt`: `@Singleton class HyperOsPermissionsChecker @Inject constructor(@ApplicationContext context: Context, val ack: HyperOsPermissionsAck)`. API: `fun check(): HyperOsPermissionsState`. Internamente consulta cada API runtime (research R3) y combina con `ack.load()` para construir el estado.

### Implementación de US2 — Presentation

- [ ] T031 [US2] Crear `app/src/main/java/com/tioben08/cue/presentation/permissions/HyperOsPermissionsViewModel.kt`: `@HiltViewModel class HyperOsPermissionsViewModel @Inject constructor(checker: HyperOsPermissionsChecker, ack: HyperOsPermissionsAck)`. Estado: `StateFlow<HyperOsPermissionsState>`. Métodos: `fun refresh()` (re-chequea — llamado en onResume), `fun acknowledgeUnverifiable(perm: MissingPermission)` (delega a `ack.add` + refresh), `fun deepLinkFor(perm: MissingPermission): Intent?` (devuelve Intent del Settings.ACTION_* correspondiente o null si no hay deep link).
- [ ] T032 [US2] Crear `app/src/main/java/com/tioben08/cue/presentation/permissions/HyperOsPermissionsScreen.kt`: lista de items por cada permiso faltante (de `state.missingForOnboarding()`). Cada item: ícono, label de display, descripción del "por qué", botón "Conceder" (si deep link) o "Cómo concederlo" + "Ya lo hice" (si no verificable). Refrescar `viewModel.refresh()` en `LaunchedEffect(lifecycle.currentState)` cuando vuelve a `RESUMED`.
- [ ] T033 [US2] Actualizar `app/src/main/java/com/tioben08/cue/presentation/alarm/main/MainScreen.kt`: reemplazar el placeholder de T021 con la integración real — si `permissionsViewModel.state.allGranted` → mostrar botón trigger; si no → mostrar `HyperOsPermissionsScreen`. Componer ambos VMs (`MainViewModel` y `HyperOsPermissionsViewModel`) en la misma `MainActivity` o ruta.

### Implementación de US2 — DI

- [ ] T034 [US2] Crear `app/src/main/java/com/tioben08/cue/di/PermissionsModule.kt`: `@Module @InstallIn(SingletonComponent::class) object PermissionsModule`. Proveer `HyperOsPermissionsAck` y `HyperOsPermissionsChecker` (ambos `@Inject constructor` auto-resueltos si Hilt los descubre; este module sólo provee `NotificationManager`, `AlarmManager`, `PowerManager` si no están ya en `RingerModule` — DRY: si ya están allí, eliminar duplicación moviendo a este module compartido).

### Manual / quickstart de US2

- [ ] T035 [US2] Ejecutar manualmente el flujo SC-002 y SC-004 de `quickstart.md`: revocar cada permiso uno a uno desde Ajustes y verificar que el onboarding lo identifica al volver a la app. Cronometrar el primer onboarding completo (objetivo: <5 min sin docs externos).

**Checkpoint**: US1 + US2 funcionan independientes. Onboarding habilita US1 sin docs externos.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: limpieza, validación final, criterios de éxito completos

- [ ] T036 [P] Ejecutar `./gradlew lint` y resolver cualquier warning nuevo introducido por esta feature.
- [ ] T037 [P] Ejecutar `./gradlew test` y `./gradlew connectedAndroidTest` — todos los tests unitarios e instrumentados deben pasar.
- [ ] T038 Ejecutar el quickstart.md completo end-to-end en POCO F5: instalar APK debug fresh → onboarding desde cero → conceder todos → 25 disparos exitosos en los 5 escenarios → confirmar SC-001 a SC-005.
- [ ] T039 Verificar que ningún archivo `.kt` en `domain/` importa `android.*` ni `androidx.*` (constitución II). Comando: `grep -rE "^import (android|androidx)" app/src/main/java/com/tioben08/cue/domain/` debe devolver 0 resultados.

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

## Parallel Example: Foundational + Setup

```bash
# Paralelo dentro de Setup
Task: T001 estructura de paquetes
Task: T002 default_alarm.ogg en res/raw/

# Paralelo dentro de Foundational (T005 no es [P])
Task: T003 PendingIntents helper
Task: T004 Theme.Cue.Fullscreen
Task: T006 canal alarm_ring en CueApplication
```

```bash
# Paralelo dentro de US1 tests (antes de implementación)
Task: T007 DismissMethodTest unit
Task: T008 AlarmRingActivityTest instrumentado
```

---

## Implementation Strategy

### MVP (sólo US1 + assemble)

1. Phase 1 (Setup) — T001, T002.
2. Phase 2 (Foundational) — T003-T006.
3. Phase 3 (US1) — T007 a T024.
4. **STOP y VALIDAR**: SC-001/003/005 pasan en POCO F5 con permisos concedidos a mano.
5. Si funciona — el spike ya cumplió su misión técnica. Decidir si seguir con US2.

### Entrega incremental

- MVP listo → demo manual → decisión: si SC-001 falla, NO seguir con US2; investigar HyperOS antes de invertir más.
- Si MVP pasa → US2 onboarding para que la UX no dependa de configurar Ajustes a mano.
- Polish al final.

### Anti-patrón a evitar

- **No empezar US2 antes que US1**. US1 es la validación esencial. Si US1 falla técnicamente (alarma no se ve en lock screen, por ejemplo), US2 no rescata nada — y haber escrito US2 antes es trabajo perdido.
- **No commitear cambios de manifest a la mitad**. Aplicar T005, T014, T015, T019 como cambios coherentes en commits granulares con `./gradlew assembleDebug` verde después de cada commit.

---

## Notes

- `[P]` = archivo distinto, sin dependencias en tareas previas incompletas.
- `[US1]` / `[US2]` = traceability hacia user stories de spec.md.
- Cada user story debe ser completamente testable independiente.
- Verificar tests fallan antes de implementar (TDD donde aplica).
- Commits granulares dentro de cada US — un commit por checkpoint o por archivo lógicamente cohesivo.
- Parar en cualquier checkpoint para validar independiente.
- Evitar: tareas vagas, conflictos en mismo archivo, dependencias cruzadas entre US que rompan independencia.
