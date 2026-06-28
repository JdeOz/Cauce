---

description: "Tasks for QR Dismiss feature implementation"
---

# Tasks: QR Dismiss

**Input**: Design documents from `/specs/003-qr-dismiss/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Incluidos por mandato de la constitution (Principio VII — tests JVM para use cases, instrumented para composables). NO opcionales para esta feature.

**Organization**: Tasks agrupadas por user story (US1 = cue con QR; US2 = configuración del QR; US3 = recuperación/fallbacks). Cada US es entregable e independientemente testeable.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Paralelizable (distinto archivo, sin dependencias en tareas incompletas previas).
- **[Story]**: A qué US pertenece. Setup/Foundational/Polish sin etiqueta.
- Path conventions: módulo único Android Compose en `app/src/main/java/com/tioben08/cue/`, tests JVM en `app/src/test/`, instrumented en `app/src/androidTest/`. Docs en `docs/decisions/`, `docs/runbooks/`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Dependencias y permisos base. Sin tocar código de dominio aún.

- [X] T001 Verificar versiones más recientes estables de CameraX (`androidx.camera:camera-{camera2,lifecycle,view}`) y ML Kit (`com.google.mlkit:barcode-scanning`) contra `developer.android.com/jetpack/androidx/releases/camera` y `developers.google.com/ml-kit/vision/barcode-scanning/android`. Anotar las versiones exactas en `research.md` (sección "Verificaciones obligatorias"). **Resultado**: CameraX 1.6.1, ML Kit 17.3.0 (bundled, offline).
- [X] T002 Añadir las dependencias verificadas en T001 a `gradle/libs.versions.toml` y referenciarlas en `app/build.gradle.kts`. Ejecutar `./gradlew :app:assembleDebug` para validar resolución sin warnings nuevos.
- [X] T003 [P] Añadir `<uses-permission android:name="android.permission.CAMERA" />` y `<uses-feature android:name="android.hardware.camera.any" android:required="false" />` en `app/src/main/AndroidManifest.xml`. Actualizar la tabla de permisos en `CLAUDE.md` para reflejar el cambio.
- [X] T004 [P] Crear `docs/decisions/020-qr-scanner-mlkit-camerax.md` siguiendo `docs/decisions/000-template-adr.md` con la decisión 1 del `research.md` (ML Kit bundled + CameraX). Contenido completo, no stub.
- [X] T005 [P] Crear `docs/decisions/021-camera-permission-on-demand.md` con la decisión 2 del `research.md` (permiso on-demand, no en onboarding).

**Checkpoint**: Setup listo. Build verde con dependencias resueltas.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Modelos dominio extendidos + migración Room + DAOs/repos extendidos. Bloquea US1 y US2.

**⚠️ CRITICAL**: Ninguna tarea de US puede empezar hasta completar esta fase.

- [ ] T006 Extender `Routine` data class en `app/src/main/java/com/tioben08/cue/domain/routine/Routine.kt` añadiendo `requiresQr: Boolean = false` y `qrPayload: String? = null` con los dos `init { require(...) }` que enforzan la invariante (`requiresQr ↔ qrPayload != null`).
- [ ] T007 [P] Extender `RoutineExecution` data class en `app/src/main/java/com/tioben08/cue/domain/execution/RoutineExecution.kt` añadiendo `emergencyDismiss: Boolean = false`.
- [ ] T008 [P] Añadir variante `QrScanDismiss(expectedPayload: String)` a `DismissMethod` sealed interface en `app/src/main/java/com/tioben08/cue/domain/alarm/DismissMethod.kt` con `init { require(expectedPayload.isNotEmpty()) }`. Si `DismissMethod.kt` no existe aún (modelo aún implícito), crearlo como sealed interface con `ButtonDismiss` + `QrScanDismiss`.
- [ ] T009 [P] [Tests] `RoutineTest` en `app/src/test/java/com/tioben08/cue/domain/routine/RoutineTest.kt`: cubrir las dos invariantes con `assertThrows<IllegalArgumentException>` y el caso happy path.
- [ ] T010 [P] [Tests] `DismissMethodTest` en `app/src/test/java/com/tioben08/cue/domain/alarm/DismissMethodTest.kt`: cubrir `QrScanDismiss("")` lanza, payload válido construye OK.
- [ ] T011 Crear función pura `Routine.toDismissMethod()` en `app/src/main/java/com/tioben08/cue/domain/routine/RoutineDismissMethod.kt` con el `when` documentado en `contracts/dismiss-method-qr.md`. Incluye fallback defensivo a `ButtonDismiss` si `requiresQr=true` pero `qrPayload` es null/vacío (FR-019).
- [ ] T012 [P] [Tests] `RoutineDismissMethodTest` en `app/src/test/java/com/tioben08/cue/domain/routine/RoutineDismissMethodTest.kt`: cubrir los 3 casos (sin QR → Button; con QR → QrScanDismiss; inconsistente → Button).
- [ ] T013 Bumpear `version` del `CueDatabase` (Room) en `app/src/main/java/com/tioben08/cue/data/db/CueDatabase.kt` (de N a N+1). Añadir migración aditiva: `ALTER TABLE routines ADD COLUMN requires_qr INTEGER NOT NULL DEFAULT 0`, `ALTER TABLE routines ADD COLUMN qr_payload TEXT`, `ALTER TABLE routine_executions ADD COLUMN emergency_dismiss INTEGER NOT NULL DEFAULT 0`. Registrar la migración en el builder.
- [ ] T014 Extender `RoutineEntity` en `app/src/main/java/com/tioben08/cue/data/routine/db/RoutineEntity.kt` con `@ColumnInfo(name = "requires_qr") val requiresQr: Int` y `@ColumnInfo(name = "qr_payload") val qrPayload: String?`.
- [ ] T015 [P] Extender `RoutineExecutionEntity` en `app/src/main/java/com/tioben08/cue/data/execution/db/RoutineExecutionEntity.kt` con `@ColumnInfo(name = "emergency_dismiss") val emergencyDismiss: Int`.
- [ ] T016 Extender `RoutineMapper` en `app/src/main/java/com/tioben08/cue/data/routine/RoutineMapper.kt` para mapear `requiresQr`/`qrPayload` en ambas direcciones (entity ↔ domain). Manejar la coerción Int↔Boolean.
- [ ] T017 [P] [Tests] `RoutineMapperTest` (o añadir casos al existente) en `app/src/test/java/com/tioben08/cue/data/routine/RoutineMapperTest.kt` cubriendo round-trip con QR activado y desactivado.
- [ ] T018 Añadir query `updateQrConfig` en `RoutineDao` en `app/src/main/java/com/tioben08/cue/data/routine/db/RoutineDao.kt`: `@Query("UPDATE routines SET requires_qr = :requiresQr, qr_payload = :qrPayload WHERE id = :routineId") suspend fun updateQrConfig(routineId: Long, requiresQr: Int, qrPayload: String?)`.
- [ ] T019 [P] Añadir query `markEmergencyDismiss` en `RoutineExecutionDao` (path real a confirmar; usualmente `app/src/main/java/com/tioben08/cue/data/execution/db/RoutineExecutionDao.kt`): `@Query("UPDATE routine_executions SET emergency_dismiss = 1 WHERE id = :executionId") suspend fun markEmergencyDismiss(executionId: Long)`.
- [ ] T020 Extender `RoutineRepository` interface en `app/src/main/java/com/tioben08/cue/domain/routine/RoutineRepository.kt` añadiendo `suspend fun setQrRequirement(routineId: RoutineId, requiresQr: Boolean, qrPayload: String?)`.
- [ ] T021 Extender `RoutineRepositoryImpl` en `app/src/main/java/com/tioben08/cue/data/routine/RoutineRepositoryImpl.kt` implementando `setQrRequirement` con la invariante guard documentada en `contracts/routine-qr-config.md`.
- [ ] T022 [P] Extender `ExecutionRepository` interface (path: `app/src/main/java/com/tioben08/cue/domain/execution/ExecutionRepository.kt`) y su impl con `suspend fun markEmergencyDismiss(executionId: ExecutionId)`.
- [ ] T023 [P] [Tests] `CueDatabaseMigrationTest` en `app/src/androidTest/java/com/tioben08/cue/data/db/CueDatabaseMigrationTest.kt` usando `MigrationTestHelper`: crear DB v=N con N rutinas + N ejecuciones, migrar a v=N+1, verificar todas las filas tienen `requires_qr=0`, `qr_payload=null`, `emergency_dismiss=0`.

**Checkpoint**: Modelos extendidos, persistencia migrada, tests JVM verdes. US1 y US2 ya pueden empezar en paralelo (si dos devs).

---

## Phase 3: User Story 1 - Despertar con QR físico fuera de la cama (Priority: P1) 🎯 MVP

**Goal**: La rutina con QR activado obliga a escanear el QR registrado para apagar el cue (audio + vibración + wake lock). El primer paso queda bloqueado a esto; pasos posteriores siguen el flujo normal.

**Independent Test**: Configurar manualmente una rutina con `requires_qr=1` y `qr_payload="test"` directamente en DB (sin pasar por US2). Disparar el cue. Verificar que la pantalla full-screen muestra el visor con el header del paso, que un QR "wrong" no apaga, que un QR "test" sí apaga y avanza al siguiente paso.

### Implementation US1

- [ ] T024 [US1] Crear `QrScanner` interface en `app/src/main/java/com/tioben08/cue/domain/qr/QrScanner.kt` siguiendo `contracts/qr-scanner.md` (devuelve `Flow<ScanResult>`, sin imports Android).
- [ ] T025 [P] [US1] Crear `ScanResult` sealed interface en `app/src/main/java/com/tioben08/cue/domain/qr/ScanResult.kt` con variantes `Ok(payload: String)` y `Error(cause: ErrorCause)`, donde `ErrorCause` es enum `{ PERMISSION_DENIED, CAMERA_UNAVAILABLE, DECODE_FAILED }`.
- [ ] T026 [US1] Crear `MlKitQrScanner` impl en `app/src/main/java/com/tioben08/cue/data/qr/MlKitQrScanner.kt` usando CameraX (`ProcessCameraProvider`, `ImageAnalysis`) + ML Kit `BarcodeScanning.getClient()`. Bind a `LifecycleOwner` recibido vía función auxiliar (no se inyecta el lifecycle — el composable lo pasa al recolectar el Flow). Manejar todos los casos del contrato (permission denied, camera unavailable, decode failed).
- [ ] T027 [P] [US1] Crear `QrModule` Hilt en `app/src/main/java/com/tioben08/cue/di/QrModule.kt` con `@Binds @Singleton abstract fun bindQrScanner(impl: MlKitQrScanner): QrScanner`.
- [ ] T028 [US1] Crear `ValidateQrAttemptUseCase` en `app/src/main/java/com/tioben08/cue/domain/usecases/ValidateQrAttemptUseCase.kt` (función pura: `fun execute(scanned: String, expected: String): Boolean = scanned == expected`).
- [ ] T029 [P] [US1] [Tests] `ValidateQrAttemptUseCaseTest` en `app/src/test/java/com/tioben08/cue/domain/usecases/ValidateQrAttemptUseCaseTest.kt`: cubrir match exacto (true), case differ (false), espacio trailing (false), strings vacíos.
- [ ] T030 [US1] Crear `MarkEmergencyDismissUseCase` en `app/src/main/java/com/tioben08/cue/domain/usecases/MarkEmergencyDismissUseCase.kt` que delega a `ExecutionRepository.markEmergencyDismiss`.
- [ ] T031 [P] [US1] [Tests] `MarkEmergencyDismissUseCaseTest` en `app/src/test/java/com/tioben08/cue/domain/usecases/MarkEmergencyDismissUseCaseTest.kt` con mockk: verifica delegación al repo.
- [ ] T032 [US1] Refactor: extraer `ButtonDismissComposable` en `app/src/main/java/com/tioben08/cue/presentation/routine/run/dismiss/ButtonDismissComposable.kt` desde el botón actual de `RoutineRunScreen`. Sin cambio de comportamiento — solo aislamiento. Mantener firma `(onDismissed: () -> Unit)`.
- [ ] T033 [US1] Crear `DismissComposable` en `app/src/main/java/com/tioben08/cue/presentation/routine/run/dismiss/DismissComposable.kt` con el `when` exhaustivo descrito en `contracts/dismiss-method-qr.md`. Despacha a `ButtonDismissComposable` o `QrDismissComposable` según `DismissMethod`. Esta es la única función con `when` sobre `DismissMethod` permitida en presentation (Principio IV).
- [ ] T034 [US1] Crear `QrDismissComposable` en `app/src/main/java/com/tioben08/cue/presentation/routine/run/dismiss/QrDismissComposable.kt`:
  - Layout: header 20-30% (routine name + step title), `AndroidView { PreviewView }` 70-80%, overlay "Escanea el QR para apagar".
  - **Controles de posponer (FR-014) accesibles desde el composable sin requerir escaneo**: botones discretos (5/10/15 min) integrados como Bottom App Bar o action row sobre el header — visibles desde el primer segundo, sin esperar 60s. Invocan `onPostpone(option)` que pasa al ViewModel. NO requieren escaneo previo.
  - `LaunchedEffect(expectedPayload)` que recolecta `qrScanner.observe()` y compara cada `Ok.payload` con `ValidateQrAttemptUseCase`. En match: `onDismissed()`. En no-match: muestra Snackbar "QR incorrecto" 2s y sigue.
  - Timer independiente `LaunchedEffect` que tras 60s habilita botón "No puedo escanear" abajo. Tap → `onEmergencyDismiss()`.
  - Manejo de `ScanResult.Error(PERMISSION_DENIED)` → mostrar prompt con CTA a settings (delegado a US3 si requiere lógica adicional, pero el composable tiene placeholder).
- [ ] T035 [US1] Integrar `DismissComposable` en `RoutineRunScreen` (`app/src/main/java/com/tioben08/cue/presentation/routine/run/RoutineRunScreen.kt`): reemplazar el botón inline del primer paso por `DismissComposable(method = state.dismissMethod, ...)`. La pantalla NO cambia comportamiento para rutinas sin QR (renderiza `ButtonDismissComposable`).
- [ ] T036 [US1] Modificar `RoutineRunViewModel` (`app/src/main/java/com/tioben08/cue/presentation/routine/run/RoutineRunViewModel.kt`) para que el `RoutineRunUiState.Running` exponga `dismissMethod: DismissMethod` derivado de `snapshot.routine.toDismissMethod()`. Añadir handler `onEmergencyDismiss()` que llama a `MarkEmergencyDismissUseCase` + `cueSilencer.silence()` + el flujo equivalente a `advanceStep` para pasar al siguiente paso. NO debe contener `when` sobre `DismissMethod`.
- [ ] T037 [P] [US1] [Tests] `RoutineRunViewModelDismissMethodTest` extendiendo el test existente en `app/src/test/java/com/tioben08/cue/presentation/routine/run/RoutineRunViewModelTest.kt`: verifica que `uiState` Running expone el dismissMethod correcto según la rutina, y que `onEmergencyDismiss` llama al use case + silencer + avanza.
- [ ] T038 [P] [US1] [Tests Instrumented] `QrDismissComposableTest` en `app/src/androidTest/java/com/tioben08/cue/presentation/routine/run/dismiss/QrDismissComposableTest.kt` inyectando `FakeQrScanner` (creado en el mismo archivo o en `app/src/androidTest/java/.../qr/FakeQrScanner.kt`): emitir `Ok("wrong")` → verifica que `onDismissed` NO se llamó y "QR incorrecto" visible; emitir `Ok("expected")` → `onDismissed` invocado.
- [ ] T039 [P] [US1] [Tests Instrumented] Test del botón de emergencia tras 60s en el mismo `QrDismissComposableTest`: avanzar reloj virtual 60s sin emisiones del scanner, verificar que el botón aparece y al pulsarlo llama `onEmergencyDismiss`.
- [ ] T039a [P] [US1] [Tests Instrumented] Test de FR-015 en `RoutineRunScreenTest` (`app/src/androidTest/java/com/tioben08/cue/presentation/routine/run/RoutineRunScreenTest.kt`, ampliar el existente o crear si no hay): verifica que el segundo paso (no primero) de una rutina con `requiresQr=true, qrPayload="x"` renderiza `ButtonDismissComposable` y NO el `QrDismissComposable` — el QR sólo bloquea el cue (paso 1), no los pasos posteriores. Caso simétrico: rutina sin QR → primer paso renderiza `ButtonDismissComposable`.
- [ ] T039b [P] [US1] [Tests Instrumented] Test de FR-014 en `QrDismissComposableTest`: con `FakeQrScanner` que no emite nada, verificar que los botones de posponer (5/10/15 min) están visibles y clicables desde el segundo 0, sin esperar timer. Tap → `onPostpone` invocado con el `PostponeOption` correcto. NO requiere QR escaneado.

**Checkpoint**: US1 completa. Configurando QR manualmente en DB (vía adb shell sqlite o similar), el flujo de cue con QR funciona end-to-end. Validable sin US2.

---

## Phase 4: User Story 2 - Configurar QR al editar la rutina (Priority: P1)

**Goal**: El usuario activa "Requerir QR" en el detalle de la rutina, escanea el QR físico, confirma. La rutina queda persistida con el QR como llave de apagado.

**Independent Test**: Abrir el detalle de una rutina cualquiera, activar el toggle, escanear cualquier QR, confirmar. Verificar en DB (o re-abriendo el detalle) que `requires_qr=1` y `qr_payload` contiene el contenido escaneado.

### Implementation US2

- [ ] T040 [US2] Crear `RegisterQrForRoutineUseCase` en `app/src/main/java/com/tioben08/cue/domain/usecases/RegisterQrForRoutineUseCase.kt` siguiendo `contracts/routine-qr-config.md`.
- [ ] T041 [P] [US2] Crear `RemoveQrFromRoutineUseCase` en `app/src/main/java/com/tioben08/cue/domain/usecases/RemoveQrFromRoutineUseCase.kt`.
- [ ] T042 [P] [US2] [Tests] `RegisterQrForRoutineUseCaseTest` en `app/src/test/java/com/tioben08/cue/domain/usecases/RegisterQrForRoutineUseCaseTest.kt`: cubrir payload vacío → throw, payload válido → delega al repo.
- [ ] T043 [P] [US2] [Tests] `RemoveQrFromRoutineUseCaseTest` en `app/src/test/java/com/tioben08/cue/domain/usecases/RemoveQrFromRoutineUseCaseTest.kt`: verifica que llama al repo con `requiresQr=false, qrPayload=null`.
- [ ] T044 [US2] Crear `QrRegisterViewModel` Hilt en `app/src/main/java/com/tioben08/cue/presentation/qrregister/QrRegisterViewModel.kt`:
  - Estados: `Idle`, `Scanning`, `Detected(payload, preview)`, `PermissionDenied`, `Confirming`, `Done`.
  - Inyecta `QrScanner` + `RegisterQrForRoutineUseCase` + `RoutineId` (vía SavedStateHandle).
  - Métodos `onPayloadDetected(payload)`, `onConfirm()`, `onReScan()`, `onCancel()`.
- [ ] T045 [US2] Crear `QrRegisterScreen` Composable en `app/src/main/java/com/tioben08/cue/presentation/qrregister/QrRegisterScreen.kt`:
  - Layout análogo a `QrDismissComposable` (preview de cámara + overlay) pero al primer payload detectado pausa el scan y muestra vista previa truncada a 40 chars + botones `Confirmar` / `Reescanear` / `Cancelar`.
  - Maneja PERMISSION_DENIED mostrando prompt con `ActivityResultContracts.RequestPermission` para abrir settings de la app.
- [ ] T046 [US2] Añadir destino de navegación al `QrRegisterScreen` en el navigation graph (`app/src/main/java/com/tioben08/cue/MainNavigation.kt` o equivalente). Acepta `RoutineId` como argumento. Al `onConfirmed` regresa al detalle con un resultado.
- [ ] T047 [US2] Modificar `RoutineDetailScreen` en `app/src/main/java/com/tioben08/cue/presentation/routine/detail/RoutineDetailScreen.kt`: añadir `RoutineQrSection` composable interno con toggle "Requerir QR para apagar", preview del payload truncado si activo, y botones "Cambiar QR" / "Desactivar". El toggle al activarse dispara permission check → navega a `QrRegisterScreen`. Al desactivarse llama directamente a `RemoveQrFromRoutineUseCase`.
- [ ] T048 [US2] Modificar `RoutineDetailViewModel` en `app/src/main/java/com/tioben08/cue/presentation/routine/detail/RoutineDetailViewModel.kt`: exponer `requiresQr` y `qrPayload` en `UiState`, handlers `onToggleQrRequested`, `onChangeQrRequested`, `onRemoveQr`, `onQrRegistered(payload)`. Inyectar los 2 use cases nuevos.
- [ ] T049 [P] [US2] [Tests] `RoutineDetailViewModelQrTest` extendiendo el test existente (`app/src/test/java/com/tioben08/cue/presentation/routine/detail/RoutineDetailViewModelTest.kt`): cubrir que `onRemoveQr` invoca el use case correcto, que `onQrRegistered` invoca el otro, y que el estado se actualiza.
- [ ] T050 [P] [US2] [Tests Instrumented] `QrRegisterScreenTest` en `app/src/androidTest/java/com/tioben08/cue/presentation/qrregister/QrRegisterScreenTest.kt` con `FakeQrScanner`: simular permiso concedido, emitir payload, verificar vista previa, confirmar → callback invocado con el payload.
- [ ] T051 [P] [US2] [Tests Instrumented] `RoutineDetailScreenQrTest` en `app/src/androidTest/java/com/tioben08/cue/presentation/routine/detail/RoutineDetailScreenQrTest.kt`: verificar que el toggle on lanza la navegación al QrRegisterScreen y que el toggle off limpia el estado.

**Checkpoint**: US2 completa. Configuración del QR vía UI funciona end-to-end. Combinada con US1, el flujo completo (configurar + dispararse + escanear) está cerrado.

---

## Phase 5: User Story 3 - Recuperación cuando falla cámara o QR (Priority: P2)

**Goal**: La feature no atrapa al usuario si la cámara falla. Prompt explicativo si revoca permiso, botón emergencia tras 60s (ya implementado en US1 — aquí lo refinamos y le damos UX completa al fallback de permisos).

**Independent Test**: Disparar el cue con `android.permission.CAMERA` revocada manualmente. Verificar prompt y botón hacia settings. Bloquear la cámara con la mano por 60s y verificar que aparece el botón emergencia (ya cubierto en T039 de US1 — aquí confirmamos integración end-to-end con repo).

### Implementation US3

- [ ] T052 [US3] En `QrDismissComposable` (extender desde T034): cuando el scanner emite `ScanResult.Error(PERMISSION_DENIED)` o `CAMERA_UNAVAILABLE` reemplazar el visor por un `Card` explicativo con CTA. Para `PERMISSION_DENIED`: botón "Abrir configuración" usa `Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))`. Para `CAMERA_UNAVAILABLE`: mensaje "Cámara no disponible — cierra la app que la esté usando". El botón "No puedo escanear" sigue apareciendo tras 60s independientemente.
- [ ] T053 [US3] En `RoutineRunViewModel`: si el `dismissMethod` viene como `QrScanDismiss` pero el use case detecta payload vacío en runtime (estado inconsistente FR-019), degradar a `ButtonDismiss` para esa sesión + loguear el evento con `Log.w("RoutineRun", "Rutina ${id} requiere QR pero qr_payload está vacío — degradando a ButtonDismiss")`. La lógica de degradación ya vive en `Routine.toDismissMethod()`; solo añadir el log.
- [ ] T054 [P] [US3] [Tests Instrumented] Extender `QrDismissComposableTest` con casos: emit `Error(PERMISSION_DENIED)` → verifica Card de permisos + CTA; emit `Error(CAMERA_UNAVAILABLE)` → verifica mensaje correspondiente.
- [ ] T055 [P] [US3] [Tests] `RoutineRunViewModelInconsistentTest` en `app/src/test/java/...`: verifica que una rutina con `requiresQr=true, qrPayload=null` (caso solo posible si llega del DB tras una migración mal hecha) cae a `ButtonDismiss` sin crashear.
- [ ] T056 [US3] Verificación manual obligatoria en POCO F5 — escenarios del runbook `qr-dismiss-manual.md` (creado en Polish T060), específicamente los casos 9-11 (permiso denegado, cámara bloqueada con mano por 60s, permiso revocado tras configurar).

**Checkpoint**: US3 completa. Casos de fallo no dejan al usuario atrapado. Todas las US funcionan end-to-end.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Verificación final, docs, runbook, commit limpio.

- [ ] T057 [P] Auditar logs nuevos: solo dejar el `Log.w` de FR-019 (T053). Eliminar `Log.d` exploratorios usados durante desarrollo.
- [ ] T058 [P] Run `./gradlew :app:lint` y resolver cualquier warning nuevo introducido por esta feature. Documentar suppressions justificados (si los hay).
- [ ] T059 [P] Run `./gradlew :app:testDebugUnitTest` y `./gradlew :app:connectedDebugAndroidTest` (con device conectado) — todos verdes. Si algún test instrumented requiere device específico, anotar en `quickstart.md`.
- [ ] T060 Crear `docs/runbooks/qr-dismiss-manual.md` con los 11 escenarios de prueba manual del `quickstart.md` formalizados, screenshots de POCO F5 si aplica, y la checklist de validación pre-merge.
- [ ] T061 Ejecutar el runbook completo en POCO F5 (Principio III). Adjuntar evidencia (screenshots o video) si algún caso es no trivial. Marcar como completado en el runbook.
- [ ] T062 [P] Actualizar `CLAUDE.md`: en la sección "Permisos del manifest", marcar `CAMERA` como ✅ y añadir nota "(Feature 003 — solo requerida si el usuario activa QR)".
- [ ] T063 [P] Actualizar `docs/architecture.md` (sección de DismissMethod) con la nueva variante y el patrón de despacho. Si la sección no existe, añadir un párrafo corto referenciando ADR-020.
- [ ] T064 Run quickstart.md validation completa (sección "Cómo probar el path crítico") — sirve como verificación final integrada.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sin dependencias. T001 bloquea T002 (verifica antes de añadir). T003-T005 paralelizables entre sí.
- **Foundational (Phase 2)**: depende de Setup. Bloquea Phase 3 y Phase 4. Dentro de Phase 2:
  - T006/T007/T008 paralelizables (modelos distintos).
  - T009/T010/T012 (tests) paralelizables con T011 (función mapping).
  - T013-T023 secuencia: bumpear DB → entities → mapper → DAO → repo → tests migración.
- **User Stories**:
  - **US1 (Phase 3)**: depende de Foundational. Paralelizable con US2.
  - **US2 (Phase 4)**: depende de Foundational. Paralelizable con US1.
  - **US3 (Phase 5)**: depende de US1 completo (extiende `QrDismissComposable`) + Foundational. NO depende de US2.
- **Polish (Phase 6)**: depende de US1/US2/US3 completos.

### Within Phase 3 (US1)

- T024/T025 (interfaces) → T026 (impl) → T027 (Hilt) — secuencia natural.
- T028/T030 (use cases) paralelizables.
- T029/T031 (tests use cases) paralelizables.
- T032 (refactor button) antes de T033 (DismissComposable).
- T033 → T034 (QrDismissComposable) → T035 (integración) → T036 (VM) → T037 (test VM).
- T038/T039 (tests instrumented) paralelizables al final.

### Within Phase 4 (US2)

- T040/T041 (use cases) paralelizables.
- T042/T043 (tests use cases) paralelizables.
- T044 → T045 → T046 (VM → Screen → Nav) secuencia.
- T047 → T048 (Screen → VM detalle) secuencia.
- T049/T050/T051 (tests) paralelizables al final.

### Within Phase 5 (US3)

- T052/T053 (UI fallbacks + VM degradación) paralelizables.
- T054/T055 (tests) paralelizables.
- T056 (verificación manual) última.

### Parallel Opportunities

- Setup: T003/T004/T005 simultáneos.
- Foundational: T006/T007/T008 simultáneos; T009/T010/T012 simultáneos; T015/T017/T019/T022/T023 simultáneos.
- US1: T024/T025 simultáneos; T028/T030 simultáneos; T029/T031 simultáneos; T037/T038/T039 simultáneos.
- US2: T040/T041 simultáneos; T042/T043 simultáneos; T049/T050/T051 simultáneos.
- US3: T052/T053 simultáneos; T054/T055 simultáneos.
- Polish: T057/T058/T059/T062/T063 simultáneos; T060/T061/T064 secuencial.

### Parallel Example: US1

```text
# Tras Foundational completo, lanzar en paralelo:
Task T024: Create QrScanner interface in domain/qr/QrScanner.kt
Task T025: Create ScanResult sealed in domain/qr/ScanResult.kt
Task T027: Create QrModule Hilt in di/QrModule.kt
Task T028: Create ValidateQrAttemptUseCase in domain/usecases/
Task T030: Create MarkEmergencyDismissUseCase in domain/usecases/

# Después de T024/T025/T028/T030:
Task T029: Test ValidateQrAttemptUseCase (paralelo con T031)
Task T031: Test MarkEmergencyDismissUseCase (paralelo con T029)
```

---

## Implementation Strategy

### MVP First (Foundational + US1 sin US2)

1. Setup (Phase 1) — 1 sesión.
2. Foundational (Phase 2) — 1-2 sesiones.
3. US1 (Phase 3) — 2-3 sesiones.
4. **STOP**: configurar QR manualmente vía adb sqlite, validar el flujo de cue.
5. Si funciona, US2 lo expone como UI editable.

### Incremental Delivery

1. Setup + Foundational → base lista.
2. US1 → MVP demo: "el despertador ya no se apaga con un tap".
3. US2 → usable sin tocar adb: "configura el QR desde la app".
4. US3 → robustez: "si la cámara falla, hay salida razonable".
5. Polish → portfolio-ready.

### Notas operativas

- Cada task que toca código debe ser un commit individual o grupo lógico pequeño. Mensaje: `feat(003): <descripción task>` o `test(003)`, `refactor(003)`.
- Hook `before_implement` (opcional git commit) recomendado activar entre fases.
- Verificación manual T061 es BLOCKER por Principio III — no se puede mergear sin ella aunque todo lo demás verde.

---

## Notes

- Tests son obligatorios por constitution (Principio VII), no opcionales.
- Tareas marcadas con `[Tests]` antes del label de US son específicamente tareas de testing — el label es `[Tests]` informativo dentro del checklist, NO parte del formato `[Story]`.
- File paths exactos según estructura existente del proyecto verificados en `quickstart.md`.
- Stories US1 y US2 son ambas P1 — escencia mínima del MVP. US3 (P2) es robustez.
- No se incluyen tareas de `Posponer con QR` ni `acostarse temprano` — fuera de scope (Asunción 6, Asunción 8).
