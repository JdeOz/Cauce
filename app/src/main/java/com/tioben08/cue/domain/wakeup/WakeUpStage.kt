package com.tioben08.cue.domain.wakeup

/**
 * Etapa del despertador (feature 004).
 *
 * `StageOne` es la alarma suave inicial: audio + notif visible con botón
 * "Apagar". NO abre full-screen. Permite "medio despertar" durante el
 * periodo de sleep inertia (Hilditch 2017).
 *
 * `StageTwo` es la alarma dura 15 min después: audio fuerte + full-screen
 * + visor QR. SÍ exige escanear el QR registrado para apagar.
 *
 * Sealed para que el `when` en el ringer/scheduler sea exhaustivo.
 */
sealed interface WakeUpStage {
    data object StageOne : WakeUpStage
    data object StageTwo : WakeUpStage
}
