package com.tioben08.cue.domain.onboarding

import java.time.Instant

/**
 * Estado del onboarding del usuario.
 *
 * Una sola instancia por instalación. `isCompleted == true` hace que la app
 * abra directamente en "Ahora" en aperturas subsecuentes (FR-037).
 *
 * No se ofrece flujo para volver a ver el onboarding una vez completado.
 */
data class OnboardingState(
    val isCompleted: Boolean,
    val completedAt: Instant?,
)
