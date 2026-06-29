package com.tioben08.cue.domain.execution

import java.time.Duration

/**
 * Opciones de posponer un paso. Feature 003 endurece la regla: solo un
 * posponer fijo de 5 min, una sola vez por paso (verificado vía
 * `currentStepPostponeOffset > 0` en el snapshot).
 *
 * Sealed para que cualquier nueva opción futura ("+30 min", "hasta mañana")
 * sea un `data object` adicional sin romper el `when` exhaustivo.
 */
sealed interface PostponeOption {
    val delta: Duration

    data object FiveMin : PostponeOption {
        override val delta: Duration = Duration.ofMinutes(5)
    }
}
