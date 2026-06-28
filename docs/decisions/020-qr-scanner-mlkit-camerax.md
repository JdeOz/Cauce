# ADR-020: Escaneo de QR con ML Kit Barcode (bundled) sobre CameraX

**Estado:** Aceptada
**Fecha:** 2026-06-26

## Contexto

La feature 003 (QR Dismiss) introduce el escaneo de QR como método de apagado del cue de una rutina. Necesitamos elegir:
1. Librería de decodificación de QR.
2. Wrapper de cámara para alimentar la decodificación.

Restricciones del proyecto:
- **Sin backend** (Constitution, Technology Stack table). La decodificación debe ser 100% on-device.
- **Sin dependencia de Google Play Services** preferible — el dispositivo target (POCO F5 / HyperOS) lo tiene, pero queremos robustez offline.
- **Compatibilidad con Compose** — la app es Compose puro, sin XML views.
- Tamaño del APK no es restricción para uso personal.

## Decisión

Usar **`com.google.mlkit:barcode-scanning:17.3.0` (variante bundled)** sobre **CameraX 1.6.1** (`camera-camera2` + `camera-lifecycle` + `camera-view`). El preview se integra en Compose mediante `AndroidView { PreviewView }`.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| ML Kit Barcode bundled + CameraX | On-device, offline, mantenido por Google, integración natural con CameraX `ImageAnalysis`, ~200ms decode en Snapdragon 7+. | +2.4 MB APK. | **Elegida** |
| ML Kit Barcode `-com` (Play Services) | 0 MB APK inicial. | Requiere Play Services + descarga dinámica del modelo al primer uso (latencia inicial + dependencia). | Rechazada |
| ZXing-android-embedded | Open source, mantenido. | API más verbosa, sin integración nativa con CameraX, fork del proyecto trae Activity propia que choca con Compose. | Rechazada |
| Camera2 API directa | Control total. | Boilerplate enorme (lifecycle, rotación, selección cámara). Sin justificación para descender. | Rechazada |
| OpenCV | Robusto, multiformat. | +30 MB APK. Overkill total para un caso QR estándar. | Rechazada |

## Razones

1. **On-device sin Google Play Services**: la variante bundled embeded el modelo ML Kit en el APK al build time. El cue de una alarma debe funcionar offline en cualquier estado del dispositivo (avión, sin red), sin esperar descarga dinámica.
2. **Integración natural CameraX + ML Kit**: ambos productos del mismo team de Google. `ImageAnalysis` use case se conecta a `BarcodeScanning.getClient()` con un `ImageProxy` directo — sin glue code custom.
3. **CameraX abstrae lifecycle**: `cameraProvider.bindToLifecycle(lifecycleOwner, ...)` libera la cámara al pasar a STOPPED sin gestión manual. Crítico para que el escáner se cierre cuando el usuario completa la rutina o sale de la pantalla.
4. **Compose-friendly**: `PreviewView` se incrusta vía `AndroidView`, patrón oficial recomendado por Google.
5. **Latencia aceptable**: ML Kit en Snapdragon 7+ (POCO F5) decodifica QR estándar en <200 ms — bien dentro de la meta de 500 ms del plan.

## Consecuencias

### Positivas
- Decodificación offline garantizada.
- Cero coste cognitivo para integrar — patrones documentados oficiales.
- Liberación de cámara automática por lifecycle (privacy by default).

### Negativas
- +2.4 MB al APK debug (insignificante para uso personal, pero documentado).
- Lock-in con Google ML Kit — si Google deprecara la librería habría que migrar a ZXing.

### Neutrales
- Requiere permiso runtime `android.permission.CAMERA` (gestionado en ADR-021).
- Soporta sólo QR Code estándar — no Aztec/Data Matrix/Barras 1D. Coherente con scope de feature 003.

## Implementación

`gradle/libs.versions.toml`:

```toml
androidxCamera = "1.6.1"
mlkitBarcode = "17.3.0"

androidx-camera-camera2 = { module = "androidx.camera:camera-camera2", version.ref = "androidxCamera" }
androidx-camera-lifecycle = { module = "androidx.camera:camera-lifecycle", version.ref = "androidxCamera" }
androidx-camera-view = { module = "androidx.camera:camera-view", version.ref = "androidxCamera" }
mlkit-barcode-scanning = { module = "com.google.mlkit:barcode-scanning", version.ref = "mlkitBarcode" }
```

`app/build.gradle.kts`:

```kotlin
implementation(libs.androidx.camera.camera2)
implementation(libs.androidx.camera.lifecycle)
implementation(libs.androidx.camera.view)
implementation(libs.mlkit.barcode.scanning)
```

Wrapper en `data/qr/MlKitQrScanner.kt` implementa la interface `domain/qr/QrScanner` (`fun observe(): Flow<ScanResult>`). El detalle del wrapper queda en `contracts/qr-scanner.md` del feature dir.

## Referencias

- [CameraX overview](https://developer.android.com/training/camerax)
- [ML Kit Barcode Scanning Android](https://developers.google.com/ml-kit/vision/barcode-scanning/android)
- ADRs relacionadas: [ADR-021](021-camera-permission-on-demand.md) sobre el permiso runtime.
