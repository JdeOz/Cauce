package com.tioben08.cue.domain.execution

import java.time.Duration

/**
 * Opciones de posponer un paso. El usuario las ve como "+5 min" / "+10 min"
 * en la pantalla de rutina en ejecución (FR-013).
 *
 * Sealed para que cualquier nueva opción futura ("+30 min", "hasta mañana")
 * sea un `data object` adicional sin romper el `when` exhaustivo.
 */
sealed interface PostponeOption {
    val delta: Duration

    data object FiveMin : PostponeOption {
        override val delta: Duration = Duration.ofMinutes(5)
    }

    data object TenMin : PostponeOption {
        override val delta: Duration = Duration.ofMinutes(10)
    }
}
