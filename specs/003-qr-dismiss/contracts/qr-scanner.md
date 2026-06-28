# Contract: `QrScanner`

**Layer**: `domain/qr/QrScanner.kt`
**Implementation**: `data/qr/MlKitQrScanner.kt` (CameraX + ML Kit, inyectado vía Hilt)

## Interface

```kotlin
package com.tioben08.cue.domain.qr

import kotlinx.coroutines.flow.Flow

interface QrScanner {
    /**
     * Inicia un stream continuo de detecciones de QR mientras el collector esté
     * suscrito. Al cancelar la coroutine que colecta el Flow, la cámara se
     * libera automáticamente (binding por lifecycle de CameraX).
     *
     * Emite:
     * - [ScanResult.Ok] por cada QR decodificado exitosamente. Puede emitir el
     *   mismo payload varias veces consecutivas si el QR permanece en cámara —
     *   el consumidor debe deduplicar si le importa.
     * - [ScanResult.Error] cuando hay un fallo recuperable (DECODE_FAILED) o no
     *   recuperable (CAMERA_UNAVAILABLE, PERMISSION_DENIED). En errores no
     *   recuperables el Flow se completa tras emitir el error.
     *
     * No lanza excepciones de control flow. Todos los errores van por [ScanResult.Error].
     */
    fun observe(): Flow<ScanResult>
}

sealed interface ScanResult {
    data class Ok(val payload: String) : ScanResult
    data class Error(val cause: ErrorCause) : ScanResult

    enum class ErrorCause {
        PERMISSION_DENIED,    // android.permission.CAMERA revocado en runtime
        CAMERA_UNAVAILABLE,   // hardware ocupado por otra app, sin cámara trasera, etc.
        DECODE_FAILED,        // ML Kit retornó error procesando un frame específico (recuperable)
    }
}
```

## Comportamiento esperado

| Caso | Comportamiento |
|---|---|
| Permiso CAMERA concedido + cámara disponible + QR válido en frame | Emite `Ok(payload)` |
| Permiso CAMERA denegado al momento de suscribirse | Emite `Error(PERMISSION_DENIED)` y completa |
| Cámara hardware ocupada por otra app | Emite `Error(CAMERA_UNAVAILABLE)` y completa |
| Frame procesado sin QR detectable | No emite nada (espera el siguiente frame) |
| Frame con error de decodificación temporal | Emite `Error(DECODE_FAILED)` y sigue procesando los siguientes frames (Flow no completa) |
| Collector cancela la coroutine | Cámara liberada vía `cameraProvider.unbindAll()` automáticamente por lifecycle |

## Inyección

- Bind en `di/QrModule.kt`:
  ```kotlin
  @Module
  @InstallIn(SingletonComponent::class)
  abstract class QrModule {
      @Binds
      @Singleton
      abstract fun bindQrScanner(impl: MlKitQrScanner): QrScanner
  }
  ```
- Consumido por: `QrDismissComposable`, `QrRegisterViewModel`.

## Tests

### Unit (JVM, no requiere device)

`FakeQrScanner` para tests instrumented y de presentación:

```kotlin
class FakeQrScanner : QrScanner {
    private val flow = MutableSharedFlow<ScanResult>(replay = 0)
    override fun observe(): Flow<ScanResult> = flow
    suspend fun emitPayload(payload: String) = flow.emit(ScanResult.Ok(payload))
    suspend fun emitError(cause: ErrorCause) = flow.emit(ScanResult.Error(cause))
}
```

### Instrumented (requiere device)

- `QrDismissComposableTest` inyecta `FakeQrScanner`, emite `Ok("foo")` y `Ok("expected")`, verifica que `onDismissed` se llama solo con el segundo.
- `MlKitQrScannerInstrumentedTest` (opcional, smoke test): valida que el wrapper arranca CameraX sin crash en el device. NO verifica decodificación real (eso requiere un QR físico, que es manual).

### Manual

Cubierto por `docs/runbooks/qr-dismiss-manual.md` (POCO F5).

## Contrato de no-violación

- **NO** debe importar nada de `androidx.*` ni `android.*`. La interface es 100% Kotlin puro.
- **NO** debe exponer tipos de CameraX ni ML Kit. El consumidor recibe `String` y `ErrorCause` — la impl es intercambiable.
- **NO** debe asumir UI específica. El consumidor decide qué hacer con los eventos.
