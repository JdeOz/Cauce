# Implementation Plan: QR Dismiss

**Branch**: `003-qr-dismiss` | **Date**: 2026-06-26 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-qr-dismiss/spec.md`

## Summary

Añadir una variante `QrScanDismiss` al `DismissMethod` sealed interface ya existente (Principio IV). La rutina puede opcionalmente requerir escanear un QR físico específico, previamente registrado por el usuario, para apagar el cue (audio + vibración + wake lock) — reemplazando el botón "Ya lo hice" trivial actual. Esto introduce fricción física: el QR está fuera de la cama, obligando al usuario a levantarse. Recuperación con botón de emergencia tras 60s si el QR no se reconoce. Permiso de cámara on-demand al activar el toggle (no añadido al onboarding general).

**Aproximación técnica**: CameraX + ML Kit Barcode Scanning (on-device, sin red, alineado con la regla "sin backend"). Wrapper de scanner en `domain/qr/` (interfaz) + `data/qr/` (impl). `DismissMethod.QrScanDismiss(expectedPayload)` como variante nueva. Composable `QrDismissComposable` despachado por `when` exhaustivo en `DismissComposable` — la `RoutineRunActivity` y el `RoutineRunViewModel` permanecen agnósticos del método de apagado concreto (cumpliendo Principio IV literalmente).

## Technical Context

**Language/Version**: Kotlin 2.3.21 (constitution lock).

**Primary Dependencies**:
- **CameraX** (`androidx.camera:camera-camera2`, `camera-lifecycle`, `camera-view`) — versión estable más reciente compatible con compileSdk 36, a fijar en research.md.
- **ML Kit Barcode Scanning** (`com.google.mlkit:barcode-scanning`) — on-device, sin Play Services para barcode (modelo bundled, agrega ~2-3 MB al APK; alternativa: `barcode-scanning-com` con descarga dinámica vía Play Services, agrega 0 MB pero requiere Google Play). Decisión y trade-off en research.md.
- Compose UI (`AndroidView` envolviendo `PreviewView`).
- Hilt 2.59.2 (ya en stack) para inyectar el wrapper de scanner.
- Room 2.7.2 (ya en stack) — migración SQL para columnas nuevas.

**Storage**: Room. Migración aditiva en `routines` (2 columnas: `requires_qr INTEGER`, `qr_payload TEXT?`) y `routine_executions` (1 columna: `emergency_dismiss INTEGER DEFAULT 0`).

**Testing**:
- Unit (JVM): `ValidateQrAttemptUseCase`, mappers Room, migración Room (Room MigrationTestHelper).
- Instrumented (`androidTest`): `QrRegisterScreen` con fake `QrScanner`; `QrDismissComposable` con fake `QrScanner` emitiendo payloads; flujo end-to-end del cue con QR activo usando `MainDispatcherRule` + `ComposeTestRule`.
- Manual obligatorio (Principio III): alarma con QR en POCO F5 / HyperOS — toca el path crítico de alarma.

**Target Platform**: Android 14+ (minSdk 34, targetSdk/compileSdk 36 — constitution lock). Dispositivo principal de validación: POCO F5 con HyperOS.

**Project Type**: Mobile app nativa Android.

**Performance Goals**:
- Decodificación de QR: ≤ 500 ms desde que el QR entra en el visor (ML Kit típicamente < 200 ms en hardware Snapdragon 7+).
- Apertura de cámara desde que arranca la pantalla full-screen: ≤ 1 segundo.
- Sin frame drops en el preview de cámara (60 fps mantenido en POCO F5).

**Constraints**:
- 100% offline — ML Kit on-device sin red.
- Sin sobrescribir `RoutineRunActivity` ni `RoutineRunViewModel` principales (Principio IV).
- Sin tocar el path `AlarmManager → BroadcastReceiver → ForegroundService → Activity` salvo para añadir el callback de dismiss vía sealed interface (extensión, no modificación).
- Migración Room aditiva con default values para rutinas existentes (Principio: "rutinas existentes sin esta config deben seguir funcionando igual", FR-022).
- Sin abrir cámara si la rutina no tiene QR activado (no degrada batería ni privacidad para usuarios que no opten in).

**Scale/Scope**:
- Usuario único, ~3-10 rutinas activas (real-world según feedback).
- 1 QR físico por rutina (puede repetirse el mismo QR entre rutinas — sin restricción).
- ~5 archivos nuevos en `domain/qr/`, ~6 en `data/qr/` y `data/camera/`, ~4 en `presentation/qr/` y `presentation/routine/run/dismiss/`. 2 ADRs nuevos.

## Constitution Check

| Principio | Aplicable | Cumplimiento |
|---|---|---|
| **I. Honestidad técnica** | Sí | Versiones de CameraX y ML Kit a verificar en research.md contra docs oficiales antes de fijarlas. Trade-off bundled vs Play Services documentado con datos reales (tamaño APK, latencia, disponibilidad). |
| **II. Clean Architecture estricta** | Sí | `QrScanner` interface en `domain/qr/`, impl en `data/qr/MlKitQrScanner`. `DismissMethod.QrScanDismiss` en `domain/` sin imports Android. Toggle/UI en `presentation/`. ViewModels nunca tocan CameraX/ML Kit directamente. |
| **III. Fiabilidad alarma invariante** | Sí — toca path crítico | **ADR-020 (lib scanner)** justifica decisión. **ADR-021 (permiso cámara on-demand)** justifica no agregar al onboarding. Verificación manual obligatoria en POCO F5 documentada en `docs/runbooks/qr-dismiss-manual.md`. Tests instrumentados para `QrDismissComposable` y `QrRegisterScreen`. |
| **IV. Extensibilidad DismissMethod** | Sí — esta feature ES el primer uso real | `QrScanDismiss(expectedPayload: String)` añadida como variante. El `when` exhaustivo sobre `DismissMethod` vive ÚNICAMENTE en `DismissComposable`. `RoutineRunActivity` NO se toca. `RoutineRunViewModel` se extiende mínimamente para (a) exponer `dismissMethod` como propiedad polimórfica del UiState y (b) ofrecer handler genérico `onEmergencyDismiss` reutilizable por cualquier futura variante con fallback — NUNCA contiene `when` sobre tipo concreto ni lógica específica de QR (eso vive en `QrDismissComposable`). Si la feature requiriera un `when` o lógica de variante en la Activity/VM, la feature está mal diseñada. |
| **V. Diagnóstico antes que parche** | Sí | El bug raíz era "botón trivialmente fácil de tapear dormido" (feedback real semanas de uso). La fix de raíz es endurecer el método, no añadir confirmaciones extra al botón actual. Solución alineada con la causa. |
| **VI. Entrega limpia** | Sí | Sin código legacy del `ButtonDismiss` "comentado por si acaso". `ButtonDismiss` sigue vivo como variante válida (default cuando `requires_qr = false`); no se mantiene fork. |
| **VII. Disciplina portfolio** | Sí | Tests JVM para use cases puros, instrumented para composables, runbook manual para POCO F5, 2 ADRs para decisiones no obvias, sin comentarios redundantes. |

**Gate result**: PASS. No hay violaciones. Pasa a Phase 0.

## Project Structure

### Documentation (this feature)

```text
specs/003-qr-dismiss/
├── plan.md              # Este archivo
├── research.md          # Phase 0 — investigación de librerías y patrones
├── data-model.md        # Phase 1 — entidades extendidas + migración Room
├── quickstart.md        # Phase 1 — cómo desarrollar/probar la feature
├── contracts/
│   ├── qr-scanner.md            # Contrato del wrapper de scanner
│   ├── dismiss-method-qr.md     # Contrato de la nueva variante del sealed interface
│   └── routine-qr-config.md     # Contrato de toggle/registro/cambio de QR
├── checklists/
│   └── requirements.md  # Ya creado por /speckit-specify
├── spec.md              # Ya escrito
└── tasks.md             # Phase 2 — /speckit-tasks (no creado por /speckit-plan)
```

### Source Code (repository root)

Sigue la estructura existente de Cue (modular por capas con package por feature). Esta tabla lista solo los archivos NUEVOS o MODIFICADOS por esta feature:

```text
app/src/main/java/com/tioben08/cue/
├── domain/
│   ├── alarm/
│   │   └── DismissMethod.kt                  [MODIFY] añade QrScanDismiss
│   ├── qr/
│   │   ├── QrScanner.kt                      [NEW] interface
│   │   ├── QrPayload.kt                      [NEW] value class (opcional, simplifica firmas)
│   │   └── ScanResult.kt                     [NEW] sealed result (Ok | Error)
│   ├── routine/
│   │   └── Routine.kt                        [MODIFY] añade requiresQr + qrPayload
│   ├── execution/
│   │   └── RoutineExecution.kt               [MODIFY] añade emergencyDismiss flag
│   └── usecases/
│       ├── RegisterQrForRoutineUseCase.kt    [NEW]
│       ├── RemoveQrFromRoutineUseCase.kt     [NEW]
│       ├── ValidateQrAttemptUseCase.kt       [NEW]
│       └── MarkEmergencyDismissUseCase.kt    [NEW]
├── data/
│   ├── qr/
│   │   └── MlKitQrScanner.kt                 [NEW] impl de QrScanner usando CameraX + ML Kit
│   ├── routine/
│   │   ├── db/
│   │   │   ├── RoutineEntity.kt              [MODIFY] añade requires_qr, qr_payload
│   │   │   └── RoutineDao.kt                 [MODIFY] queries para QR
│   │   ├── RoutineMapper.kt                  [MODIFY] mapea campos nuevos
│   │   └── RoutineRepositoryImpl.kt          [MODIFY] métodos QR
│   ├── execution/
│   │   └── db/
│   │       └── RoutineExecutionEntity.kt     [MODIFY] añade emergency_dismiss
│   └── db/
│       └── CueDatabase.kt                    [MODIFY] bumpear versión + migración aditiva
├── di/
│   └── QrModule.kt                           [NEW] bind QrScanner → MlKitQrScanner
└── presentation/
    ├── routine/
    │   ├── detail/
    │   │   ├── RoutineDetailScreen.kt        [MODIFY] toggle + acciones QR
    │   │   └── RoutineDetailViewModel.kt     [MODIFY] activate/change/remove QR
    │   ├── run/
    │   │   └── dismiss/
    │   │       ├── DismissComposable.kt      [NEW o MODIFY] when exhaustivo
    │   │       ├── ButtonDismissComposable.kt[NEW si no existe ya — refactor del botón actual]
    │   │       └── QrDismissComposable.kt    [NEW] camera preview + 60s timer + emergency button
    │   └── qrregister/
    │       ├── QrRegisterScreen.kt           [NEW] camera preview + preview de payload + confirm
    │       └── QrRegisterViewModel.kt        [NEW]

app/src/test/java/...                          (unit tests JVM)
├── domain/usecases/
│   ├── ValidateQrAttemptUseCaseTest.kt       [NEW]
│   ├── RegisterQrForRoutineUseCaseTest.kt    [NEW]
│   └── ... (resto de use cases)
└── data/routine/RoutineMapperTest.kt         [MODIFY o NEW] cubrir QR

app/src/androidTest/java/...                   (instrumented)
├── data/db/CueDatabaseMigrationTest.kt       [MODIFY o NEW] migración v=N → v=N+1
└── presentation/
    ├── routine/run/dismiss/QrDismissComposableTest.kt   [NEW]
    └── presentation/qrregister/QrRegisterScreenTest.kt  [NEW]

docs/
├── decisions/
│   ├── 020-qr-scanner-mlkit-camerax.md       [NEW] ADR librería (renumerado, 018/019 ya tomadas)
│   └── 021-camera-permission-on-demand.md    [NEW] ADR estrategia de permiso
└── runbooks/
    └── qr-dismiss-manual.md                  [NEW] guía de prueba manual en POCO F5
```

**Structure Decision**: Estructura existente respetada (package-by-feature dentro de capas). Nuevo paquete `presentation/qrregister/` para la pantalla de registro (no encaja en `routine/detail/` porque es un flow modal lanzado desde el detalle, pero independiente). Nuevo subpaquete `presentation/routine/run/dismiss/` agrupa los composables del `DismissMethod` — si hoy existen sueltos, este refactor menor los unifica. El runbook manual se ubica en `docs/runbooks/` siguiendo el patrón ya establecido (`hyperos-checklist.md`).

## Complexity Tracking

No hay violaciones de constitution. No aplica.
