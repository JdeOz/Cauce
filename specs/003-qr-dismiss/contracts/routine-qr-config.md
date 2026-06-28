# Contract: Routine QR Configuration

**Layer**: `domain/usecases/` + `data/routine/`

## Use Cases

### `RegisterQrForRoutineUseCase`

```kotlin
package com.tioben08.cue.domain.usecases

class RegisterQrForRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    /**
     * Asocia un QR a la rutina y activa `requiresQr = true` atómicamente.
     *
     * @throws IllegalArgumentException si [payload] es vacío.
     */
    suspend fun execute(routineId: RoutineId, payload: String) {
        require(payload.isNotEmpty()) { "payload no puede ser vacío" }
        routineRepository.setQrRequirement(
            routineId = routineId,
            requiresQr = true,
            qrPayload = payload,
        )
    }
}
```

### `RemoveQrFromRoutineUseCase`

```kotlin
class RemoveQrFromRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend fun execute(routineId: RoutineId) {
        routineRepository.setQrRequirement(
            routineId = routineId,
            requiresQr = false,
            qrPayload = null,
        )
    }
}
```

### `ValidateQrAttemptUseCase`

```kotlin
class ValidateQrAttemptUseCase @Inject constructor() {
    /**
     * Función pura. Compara `scanned` contra `expected` byte-for-byte.
     *
     * Decisión: no normaliza espacios ni capitalización. Exact-match estricto.
     * Razonamiento: el usuario registró el QR; si se registró con espacios
     * accidentales, debe escanearse igual. Normalizar invitaría a fragilidad
     * silenciosa.
     */
    fun execute(scanned: String, expected: String): Boolean {
        return scanned == expected
    }
}
```

### `MarkEmergencyDismissUseCase`

```kotlin
class MarkEmergencyDismissUseCase @Inject constructor(
    private val executionRepository: ExecutionRepository,
) {
    /**
     * Marca la ejecución activa con `emergency_dismiss = true`. NO silencia
     * el cue ni avanza el paso — eso lo hace el flujo normal de dismiss
     * tras este mark.
     */
    suspend fun execute(executionId: ExecutionId) {
        executionRepository.markEmergencyDismiss(executionId)
    }
}
```

## Repository extensions

### `RoutineRepository` (interface en `domain/routine/`)

Añadir método nuevo:

```kotlin
interface RoutineRepository {
    // ... existentes
    suspend fun setQrRequirement(
        routineId: RoutineId,
        requiresQr: Boolean,
        qrPayload: String?,
    )
}
```

Implementación en `RoutineRepositoryImpl` (data):

```kotlin
override suspend fun setQrRequirement(
    routineId: RoutineId,
    requiresQr: Boolean,
    qrPayload: String?,
) {
    require(requiresQr == (qrPayload != null && qrPayload.isNotEmpty())) {
        "Invariante violada: requiresQr y qrPayload deben coincidir"
    }
    routineDao.updateQrConfig(
        routineId = routineId.value,
        requiresQr = if (requiresQr) 1 else 0,
        qrPayload = qrPayload,
    )
}
```

### `ExecutionRepository` (interface en `domain/execution/`)

Añadir método nuevo:

```kotlin
interface ExecutionRepository {
    // ... existentes
    suspend fun markEmergencyDismiss(executionId: ExecutionId)
}
```

## DAO queries

### `RoutineDao` (Room)

```kotlin
@Query("UPDATE routines SET requires_qr = :requiresQr, qr_payload = :qrPayload WHERE id = :routineId")
suspend fun updateQrConfig(routineId: Long, requiresQr: Int, qrPayload: String?)
```

### `RoutineExecutionDao` (Room)

```kotlin
@Query("UPDATE routine_executions SET emergency_dismiss = 1 WHERE id = :executionId")
suspend fun markEmergencyDismiss(executionId: Long)
```

## Composables/Screens

### `RoutineDetailScreen` (modify)

Añadir bloque:

```kotlin
RoutineQrSection(
    requiresQr = state.requiresQr,
    qrPayloadPreview = state.qrPayload?.take(40),
    onToggleRequested = viewModel::onToggleQrRequested,
    onChangeQr = viewModel::onChangeQrRequested,
)
```

### `QrRegisterScreen` (NEW)

Pantalla independiente lanzada desde el detalle:

- **Entrada**: routine name + `expectedPayload?` (null si es registro inicial; presente si es "cambiar QR" para mostrar el actual como referencia).
- **Layout**:
  - Header: "Escanea el QR para [nombreRutina]"
  - PreviewView de CameraX (~70% pantalla)
  - Estado:
    - Idle: "Apunta la cámara al QR"
    - QR detectado: vista previa del payload truncado + botones `Confirmar` / `Reescanear` / `Cancelar`.
    - Permiso denegado: prompt + botón "Abrir settings"
- **Salida**: callback `onConfirmed(payload: String)` → llama a `RegisterQrForRoutineUseCase` → cierra pantalla.

### `QrDismissComposable` (NEW)

Reemplaza al botón "Ya lo hice" dentro de `DismissComposable` cuando `method is QrScanDismiss`:

- Header mínimo (top ~20-30%): nombre de rutina + título de paso.
- PreviewView (~70-80% bottom).
- Mensaje overlay sobre el visor: "Escanea el QR para apagar".
- Si escanea QR incorrecto: snackbar/overlay "QR incorrecto" por 2s, sigue escaneando.
- Timer interno 60s: si transcurren sin match, aparece botón secundario flotante "No puedo escanear" abajo. Tap → `MarkEmergencyDismissUseCase` + `onDismissed()`.

## Tests

| Test | Layer | Notas |
|---|---|---|
| `RegisterQrForRoutineUseCaseTest` | Unit JVM | Cubre payload vacío (throw), payload válido (delega al repo). |
| `RemoveQrFromRoutineUseCaseTest` | Unit JVM | Cubre que nullifica payload. |
| `ValidateQrAttemptUseCaseTest` | Unit JVM | Casos: igual exacto → true; case differ → false; espacio trailing → false. |
| `MarkEmergencyDismissUseCaseTest` | Unit JVM | Cubre que delega al repo. |
| `RoutineRepositoryImplQrTest` | Instrumented (Room) | Cubre transacción `setQrRequirement`. |
| `RoutineDaoQrTest` | Instrumented (Room) | Cubre `updateQrConfig` con `requiresQr=true` y `=false`. |
| `RoutineDetailScreenQrTest` | Instrumented (Compose) | Cubre toggle on → abre QrRegister; toggle off → confirma desactivación. |
| `QrRegisterScreenTest` | Instrumented (Compose) | Cubre flujo con `FakeQrScanner` emitiendo payload. |
| `QrDismissComposableTest` | Instrumented (Compose) | Cubre QR válido → onDismissed; QR incorrecto → mensaje; 60s sin escaneo → botón emergencia. |
