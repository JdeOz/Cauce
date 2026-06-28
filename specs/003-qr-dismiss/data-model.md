# Data Model: QR Dismiss

**Phase**: 1 (Design & Contracts)
**Date**: 2026-06-26

## Visión general

Esta feature toca 3 entidades de dominio y 2 tablas Room. Todas las mutaciones son **aditivas** (no se eliminan campos, no se renombran). Las rutinas existentes siguen funcionando con `requires_qr = 0` (default) y el path actual del `ButtonDismiss` intacto (FR-022).

---

## Entidad: `DismissMethod` (sealed interface, `domain/alarm/`)

### Estado actual

```kotlin
sealed interface DismissMethod {
    data object ButtonDismiss : DismissMethod
    // ... potencialmente otras variantes ya existentes
}
```

### Estado tras feature 003

```kotlin
sealed interface DismissMethod {
    data object ButtonDismiss : DismissMethod
    data class QrScanDismiss(val expectedPayload: String) : DismissMethod {
        init { require(expectedPayload.isNotEmpty()) { "expectedPayload no puede ser vacío" } }
    }
}
```

### Reglas

- `expectedPayload` es opaco — cualquier String que decodificó un QR el día del registro. Sin restricción de longitud, charset ni formato. Case-sensitive byte-for-byte.
- `expectedPayload.isNotEmpty()` se valida en `init` — guard de invariante. Si por inconsistencia llegara `""`, el use case `BuildDismissMethodForRoutine` degrada a `ButtonDismiss` y loguea evento (FR-019).
- Cero dependencias Android. Sin import `androidx.*` ni `android.*`.

### Migración futura (no implementada hoy, garantizada arquitectónicamente)

Mañana, mover el QR a nivel de Step solo requiere:
- Eliminar `requires_qr`, `qr_payload` de `Routine` (mover a `Step`).
- Cambiar quien construye `DismissMethod`: hoy `Routine`, mañana `Step`.
- Cero cambios en `DismissMethod`, `QrScanner`, composables, validación. La interfaz `expectedPayload: String` no cambia.

---

## Entidad: `Routine` (`domain/routine/`)

### Estado actual

```kotlin
data class Routine(
    val id: RoutineId,
    val name: String,
    val triggerTime: TimeOfDay,
    val hasPrewarning: Boolean,
    val prewarningOffset: Duration,
    val orderInDay: Int,
    val steps: List<Step>,
)
```

### Estado tras feature 003

```kotlin
data class Routine(
    val id: RoutineId,
    val name: String,
    val triggerTime: TimeOfDay,
    val hasPrewarning: Boolean,
    val prewarningOffset: Duration,
    val orderInDay: Int,
    val steps: List<Step>,
    val requiresQr: Boolean = false,
    val qrPayload: String? = null,
) {
    init {
        require(!requiresQr || !qrPayload.isNullOrEmpty()) {
            "Si requiresQr es true, qrPayload debe estar presente y no vacío"
        }
        require(requiresQr || qrPayload == null) {
            "Si requiresQr es false, qrPayload debe ser null (limpieza implícita)"
        }
    }
}
```

### Reglas

- `requiresQr = false` por defecto → compatibilidad con rutinas existentes (FR-001, FR-022).
- Invariante: `requiresQr ↔ qrPayload != null`. Cualquier rama del código que viole la invariante (ej.: olvida limpiar `qrPayload` al desactivar el toggle) falla `init` en construcción. Esto fuerza correctitud en el repositorio.
- `RoutineRepository.toggleQrRequirement(id, requiresQr, payload)` debe escribir ambos campos en una sola transacción Room.

### Mapeo Routine ↔ DismissMethod

Función pura en `domain/`:

```kotlin
fun Routine.toDismissMethod(): DismissMethod = when {
    requiresQr && !qrPayload.isNullOrEmpty() -> DismissMethod.QrScanDismiss(qrPayload)
    else -> DismissMethod.ButtonDismiss
}
```

Esta función es el único punto donde se decide el método. Fácilmente testeable, fácilmente extensible.

---

## Entidad: `RoutineExecution` (`domain/execution/`)

### Estado actual

```kotlin
data class RoutineExecution(
    val id: ExecutionId,
    val routineId: RoutineId,
    val startedAt: Instant,
    val state: ExecutionState,
    // ... otros campos
)
```

### Estado tras feature 003

```kotlin
data class RoutineExecution(
    val id: ExecutionId,
    val routineId: RoutineId,
    val startedAt: Instant,
    val state: ExecutionState,
    val emergencyDismiss: Boolean = false,
    // ... otros campos
)
```

### Reglas

- `emergencyDismiss = false` por defecto.
- Se setea a `true` solo cuando `MarkEmergencyDismissUseCase` se invoca desde `QrDismissComposable` al pulsar "No puedo escanear".
- Inmutable una vez seteado — es información histórica de la ejecución.

---

## Tabla Room: `routines`

### Migración

```sql
-- v=N → v=N+1 (N a confirmar al revisar CueDatabase.kt durante implement)
ALTER TABLE routines ADD COLUMN requires_qr INTEGER NOT NULL DEFAULT 0;
ALTER TABLE routines ADD COLUMN qr_payload TEXT;
```

### Estructura final relevante

| Columna | Tipo | Default | Notas |
|---|---|---|---|
| `requires_qr` | INTEGER | 0 | 0 = false, 1 = true. Default 0 → todas las rutinas existentes siguen como ButtonDismiss. |
| `qr_payload` | TEXT | NULL | Contenido textual completo del QR. NULL si `requires_qr = 0`. |

### Constraint

Idealmente: `CHECK ((requires_qr = 0 AND qr_payload IS NULL) OR (requires_qr = 1 AND qr_payload IS NOT NULL))`. Room no soporta CHECK constraints declarativos vía annotations — la invariante se mantiene en el código de dominio (`Routine.init`) y en el repositorio.

---

## Tabla Room: `routine_executions`

### Migración

```sql
ALTER TABLE routine_executions ADD COLUMN emergency_dismiss INTEGER NOT NULL DEFAULT 0;
```

### Estructura final relevante

| Columna | Tipo | Default | Notas |
|---|---|---|---|
| `emergency_dismiss` | INTEGER | 0 | 0 = false, 1 = true. Default 0 → ejecuciones históricas no marcadas. |

---

## Lifecycle: registro y validación del QR

```
        ┌─────────────────────────┐
        │ Toggle "Requerir QR" OFF│
        │ (default)               │
        └───────────┬─────────────┘
                    │ user activa toggle
                    ▼
        ┌─────────────────────────┐
        │ Solicitar permiso CAMERA│
        └───────────┬─────────────┘
            denegado │  concedido
        ┌──────┘     ▼
        │   ┌─────────────────────────┐
        │   │ QrRegisterScreen abierto│
        │   │ (camera preview activo) │
        │   └───────────┬─────────────┘
        │     QR detectado│
        │       ▼
        │   ┌─────────────────────────┐
        │   │ Vista previa del payload│
        │   │ (truncada a 40 chars)   │
        │   └───────────┬─────────────┘
        │ cancela │     │ confirma
        ▼         ▼     ▼
   Toggle vuelve  Persiste qr_payload + requires_qr=1
   a OFF          (transacción Room)
                  Cierra QrRegisterScreen, retorna a detalle.

```

```
              ┌────────────────────────────────┐
              │ Alarma dispara — rutina con QR │
              └─────────────┬──────────────────┘
                            ▼
              ┌────────────────────────────────┐
              │ RoutineRunActivity: full-screen│
              │ con DismissComposable(...)     │
              │ → cuando method is QrScanDismiss│
              │   → QrDismissComposable        │
              └─────────────┬──────────────────┘
                            ▼
              ┌────────────────────────────────┐
              │ Camera preview + ImageAnalysis │
              │ ML Kit decodifica continuamente│
              └─────────────┬──────────────────┘
                            ▼
              ┌────────────────────────────────┐
              │ ValidateQrAttemptUseCase       │
              │ (payload == expectedPayload?)  │
              └─┬──────────────────────────┬───┘
            no  │                          │ sí
                ▼                          ▼
        "QR incorrecto" 2s        onDismissed() → silencia cue
        sigue escaneando          → continúa rutina paso 2
                ▼
        ¿transcurrieron 60s?
                │ sí
                ▼
        Botón "No puedo escanear"
                │ tap
                ▼
        MarkEmergencyDismissUseCase → emergency_dismiss = 1
        onDismissed() → silencia cue + continúa rutina
```

---

## Validaciones cruzadas (tests obligatorios)

| Invariante | Test |
|---|---|
| `Routine(requiresQr=true, qrPayload=null)` lanza `IllegalArgumentException` | Unit (JVM) `RoutineTest` |
| `Routine(requiresQr=false, qrPayload="x")` lanza `IllegalArgumentException` | Unit (JVM) `RoutineTest` |
| `Routine.toDismissMethod()` retorna `QrScanDismiss(payload)` cuando corresponde | Unit (JVM) `RoutineMappingTest` |
| Migración Room v=N → v=N+1 preserva todas las filas existentes con `requires_qr=0` | Instrumented `CueDatabaseMigrationTest` |
| `ValidateQrAttemptUseCase` retorna true solo con exact-match (case-sensitive) | Unit (JVM) `ValidateQrAttemptUseCaseTest` |
| `RegisterQrForRoutineUseCase` setea ambos campos atómicamente y rechaza payload vacío | Unit (JVM) |
| `RemoveQrFromRoutineUseCase` nullifica `qr_payload` al apagar el flag | Unit (JVM) |
| `MarkEmergencyDismissUseCase` setea `emergency_dismiss=1` sin tocar otros campos | Unit (JVM) |
