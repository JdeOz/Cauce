# Contract: `DismissMethod.QrScanDismiss`

**Layer**: `domain/alarm/DismissMethod.kt`

## Definición

Variante nueva del `sealed interface DismissMethod` ya existente. Coexiste con `ButtonDismiss` sin reemplazarlo.

```kotlin
package com.tioben08.cue.domain.alarm

sealed interface DismissMethod {
    data object ButtonDismiss : DismissMethod

    /**
     * Apaga el cue solo cuando el usuario escanee un QR cuyo contenido
     * textual coincida exactamente (byte-for-byte) con [expectedPayload].
     *
     * @param expectedPayload contenido del QR previamente registrado para
     *                        la rutina. No vacío (validado en `init`).
     */
    data class QrScanDismiss(val expectedPayload: String) : DismissMethod {
        init {
            require(expectedPayload.isNotEmpty()) {
                "expectedPayload no puede ser vacío. Si la rutina no tiene QR registrado, usar ButtonDismiss en su lugar."
            }
        }
    }
}
```

## Construcción

El único punto que decide qué variante construir es la función pura:

```kotlin
// domain/routine/RoutineDismissMethod.kt
fun Routine.toDismissMethod(): DismissMethod = when {
    requiresQr && !qrPayload.isNullOrEmpty() -> DismissMethod.QrScanDismiss(qrPayload)
    else -> DismissMethod.ButtonDismiss
}
```

- Si `requiresQr = true` pero `qrPayload` es null/vacío (estado inconsistente, no debería ocurrir por la invariante de `Routine.init`, pero como defensa adicional), degrada a `ButtonDismiss` y se loguea evento (FR-019). El `Routine.init` ya impide construir la entidad en ese estado, así que esta rama es la red de seguridad para datos viejos cargados desde DB tras una migración mal hecha.

## Despacho

```kotlin
// presentation/routine/run/dismiss/DismissComposable.kt
@Composable
fun DismissComposable(
    method: DismissMethod,
    routineName: String,
    currentStepTitle: String,
    onDismissed: () -> Unit,
    onEmergencyDismiss: () -> Unit,
) {
    when (method) {
        is DismissMethod.ButtonDismiss -> ButtonDismissComposable(
            onDismissed = onDismissed,
        )
        is DismissMethod.QrScanDismiss -> QrDismissComposable(
            expectedPayload = method.expectedPayload,
            routineName = routineName,
            currentStepTitle = currentStepTitle,
            onDismissed = onDismissed,
            onEmergencyDismiss = onEmergencyDismiss,
        )
    }
    // when exhaustivo — el compilador rechaza la build si se añade una variante
    // nueva y se olvida cubrirla aquí. Cumple Principio IV.
}
```

## Reglas de oro (NON-NEGOTIABLE — Principio IV)

1. **NO** se permite `if (method is QrScanDismiss)` fuera del `when` exhaustivo del `DismissComposable`. Cualquier rama condicional sobre el tipo concreto en otro sitio es un anti-patrón.
2. **NO** se permite que `RoutineRunActivity` o `RoutineRunViewModel` conozcan el tipo concreto. Solo reciben/exponen `DismissMethod` y delegan.
3. **NO** se permite añadir lógica de validación del QR fuera de `ValidateQrAttemptUseCase` y del propio `QrDismissComposable`. La validación es un caso de uso de dominio + render de UI; nada más.
4. Cualquier futura variante (`MathProblemDismiss`, `ShakeDismiss`) se añade SIN tocar `ButtonDismiss`, `QrScanDismiss`, ni el `RoutineRunActivity`.

## Tests

```kotlin
// app/src/test/java/.../DismissMethodTest.kt
class DismissMethodTest {
    @Test fun `QrScanDismiss rechaza payload vacío`() {
        assertThrows<IllegalArgumentException> { DismissMethod.QrScanDismiss("") }
    }

    @Test fun `Routine sin QR mapea a ButtonDismiss`() {
        val routine = routineFixture(requiresQr = false, qrPayload = null)
        assertEquals(DismissMethod.ButtonDismiss, routine.toDismissMethod())
    }

    @Test fun `Routine con QR mapea a QrScanDismiss con payload correcto`() {
        val routine = routineFixture(requiresQr = true, qrPayload = "abc123")
        assertEquals(DismissMethod.QrScanDismiss("abc123"), routine.toDismissMethod())
    }
}
```
