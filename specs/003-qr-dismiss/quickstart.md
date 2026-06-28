# Quickstart: QR Dismiss

**Audiencia**: desarrollador (o IA agent) que vaya a implementar o iterar sobre esta feature.

## Setup

### Pre-requisitos

- `JAVA_HOME` apuntando al JBR de Android Studio (ya configurado persistente).
- POCO F5 conectado por USB con depuración USB activada (o cualquier device Android 14+).
- Permiso de instalación desbloqueado en HyperOS (popup "Bloquear instalación" aprobado).

### Dependencias nuevas a añadir

En `app/build.gradle.kts` (o `gradle/libs.versions.toml`):

```kotlin
// CameraX
implementation("androidx.camera:camera-camera2:<version>")
implementation("androidx.camera:camera-lifecycle:<version>")
implementation("androidx.camera:camera-view:<version>")

// ML Kit Barcode (bundled — sin Play Services)
implementation("com.google.mlkit:barcode-scanning:<version>")
```

**Verificar versiones contra docs oficiales antes de fijarlas** (Principio I):
- https://developer.android.com/jetpack/androidx/releases/camera
- https://developers.google.com/ml-kit/vision/barcode-scanning/android

### Manifest

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera.any" android:required="false" />
```

`android:required="false"` permite que la app instale en dispositivos sin cámara — degradan a `ButtonDismiss` siempre que intenten activar QR.

## Comandos típicos

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"

# Unit tests (JVM, rápido)
./gradlew :app:testDebugUnitTest

# Instrumented tests (requiere device)
./gradlew :app:connectedDebugAndroidTest

# Build APK debug
./gradlew :app:assembleDebug

# Install + lanzar
android run --apks=app/build/outputs/apk/debug/app-debug.apk
```

## Flujo de desarrollo recomendado (por orden)

### 1. Migración Room

- Bumpear versión de `CueDatabase`.
- Añadir migración aditiva en `Migrations.kt` (o donde estén las definidas).
- Test `CueDatabaseMigrationTest` con `MigrationTestHelper` que cargue una DB v=N con rutinas + ejecuciones, migre a v=N+1 y verifique que todas las filas tienen `requires_qr = 0`, `qr_payload = null`, `emergency_dismiss = 0`.

### 2. Dominio puro

- Añadir campos a `Routine` y `RoutineExecution` con `init` invariants.
- Añadir `QrScanDismiss` a `DismissMethod`.
- Crear `Routine.toDismissMethod()`.
- Crear `QrScanner`, `ScanResult` interfaces en `domain/qr/`.
- Tests unit (JVM) para los 4 use cases.

### 3. Data

- Actualizar `RoutineEntity`, `RoutineDao`, `RoutineMapper`, `RoutineRepositoryImpl`.
- Análogo para `RoutineExecutionEntity`, etc.
- Crear `MlKitQrScanner` con CameraX + ML Kit.
- Bind en `QrModule`.

### 4. Presentation — configuración

- `RoutineDetailScreen` + `RoutineDetailViewModel`: añadir toggle y wiring del lanzamiento de `QrRegisterScreen`.
- `QrRegisterScreen` + `QrRegisterViewModel`: nueva pantalla con cámara y confirmación.
- Permission rationale via `ActivityResultContracts.RequestPermission`.

### 5. Presentation — cue

- Refactor menor: extraer botón actual a `ButtonDismissComposable` si no está ya.
- Crear `DismissComposable` con `when` exhaustivo.
- Crear `QrDismissComposable` con preview + timer 60s + botón emergencia.
- Integrar en `RoutineRunScreen` reemplazando el botón inline.

### 6. Tests instrumented

- `QrRegisterScreenTest` con `FakeQrScanner`.
- `QrDismissComposableTest` con `FakeQrScanner` (incluyendo el path de 60s emergencia).
- `RoutineDetailScreenQrTest`.

### 7. Verificación manual obligatoria (Principio III)

Seguir `docs/runbooks/qr-dismiss-manual.md` (a crear durante implement).

### 8. ADRs

- `docs/decisions/020-qr-scanner-mlkit-camerax.md` (decisión 1 de research).
- `docs/decisions/021-camera-permission-on-demand.md` (decisión 2 de research).

## Cómo probar el path crítico

### Test manual mínimo (debe pasar antes de mergear)

1. Instala el APK debug en POCO F5.
2. Crea una rutina cualquiera (puede ser dummy con duración 1 min).
3. Edita la rutina → activa "Requerir QR".
4. Concede el permiso de cámara cuando lo pida.
5. Apunta a un QR conocido (puede ser cualquiera — genera uno con `python -c "import qrcode; qrcode.make('test123').save('test.png')"` o usa uno de un envase).
6. Confirma el registro.
7. Programa el trigger de la rutina para 1-2 minutos en el futuro.
8. Bloquea la pantalla y espera.
9. Al sonar, verifica:
   - Pantalla full-screen aparece con visor de cámara en lugar del botón.
   - Apuntar a un QR distinto → mensaje "QR incorrecto", sigue sonando.
   - Apuntar al QR correcto → silencia instantáneamente, pasa al siguiente paso.
10. Repite el escenario tapando la cámara con la mano y esperando 60s para verificar que aparece el botón de emergencia.
11. Repite revocando el permiso de cámara desde Settings y disparando: verifica el prompt de FR-016.

### Test pre-acostarse (validación SC-001 a 30 días)

Activar QR en la rutina del despertador. Pegar el QR en la cocina. Dormir. Repetir 30 días. Medir % de mañanas donde el primer paso se completó (vs solo se posponió o se usó emergencia).

## Debugging tips

- **Cámara no abre**: chequear logs de `CameraX` — `cameraProvider.bindToLifecycle` lanza si el lifecycle ya está STOPPED.
- **ML Kit no detecta nada**: el QR puede estar muy lejos, muy borroso, o el preview puede no estar respetando la rotación. CameraX `ImageAnalysis` debe configurarse con `setTargetRotation(display.rotation)`.
- **Permiso revocado entre sessions**: `RoutineDetailViewModel` debe re-chequear el permiso en `onResume` (igual que el patrón existente para permisos HyperOS).
- **Botón emergencia no aparece tras 60s**: verificar que el timer no se cancela en cada emisión del `Flow` del scanner — el timer debe vivir en su propio `LaunchedEffect` independiente del scan loop.

## No-go list (cosas que NO se hacen en esta feature)

- ❌ No generar QRs desde la app.
- ❌ No tocar la lógica de `Posponer` (sigue sin requerir QR — Asunción 6).
- ❌ No añadir el permiso de cámara al `OnboardingFlow`.
- ❌ No tocar la rutina de "acostarse temprano" (problema distinto — Asunción 8).
- ❌ No añadir UI para listar/inspeccionar QRs registrados (overkill).
- ❌ No añadir métricas/telemetría más allá del flag `emergency_dismiss` ya persistido.
