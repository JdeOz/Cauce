package com.tioben08.cue.domain.scheduling

/**
 * Tipo de alarma que `AlarmManager` programa por rutina.
 *
 * - `TRIGGER`: la alarma principal que dispara a la hora exacta.
 * - `PREWARNING`: el aviso 10 min antes (FR-009). Solo aplica a 4 de las 5
 *   rutinas (la Matutina no tiene pre-aviso).
 */
enum class AlarmKind {
    TRIGGER,
    PREWARNING,
}
