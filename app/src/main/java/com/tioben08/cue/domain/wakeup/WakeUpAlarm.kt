package com.tioben08.cue.domain.wakeup

import com.tioben08.cue.domain.routine.TimeOfDay

/**
 * Despertador (feature 004). UN solo despertador activo en el sistema.
 *
 * `stageOneTime` es la hora de la alarma suave. `stageTwoTime` se calcula
 * sumando `gapMinutes` (default 15 min, validado por Hilditch 2017 sobre
 * sleep inertia — ver `docs/research/habit-science-findings.md`).
 *
 * Invariantes:
 * - Si `isEnabled = true`, `qrPayload` DEBE estar presente y no vacío
 *   (la etapa 2 sin QR no tiene sentido — sería un botón normal).
 * - Si `isEnabled = false`, `qrPayload` DEBE ser null.
 * - `gapMinutes` está en [1, 60] (validación defensiva; en v1 siempre 15).
 */
data class WakeUpAlarm(
    val id: WakeUpAlarmId = WakeUpAlarmId.DEFAULT,
    val stageOneTime: TimeOfDay,
    val gapMinutes: Int = DEFAULT_GAP_MINUTES,
    val qrPayload: String? = null,
    val isEnabled: Boolean = false,
) {
    init {
        require(!isEnabled || !qrPayload.isNullOrEmpty()) {
            "WakeUpAlarm con isEnabled=true requiere qrPayload no vacío."
        }
        require(isEnabled || qrPayload == null) {
            "WakeUpAlarm con isEnabled=false debe tener qrPayload null."
        }
        require(gapMinutes in 1..60) {
            "gapMinutes fuera de rango [1,60]: $gapMinutes"
        }
    }

    /**
     * Hora calculada de la etapa 2 = `stageOneTime + gapMinutes`. Maneja
     * el cruce de medianoche correctamente (ej. 23:55 + 15 → 00:10 del día
     * siguiente — modulo 24h).
     */
    val stageTwoTime: TimeOfDay
        get() {
            val totalMinutes = stageOneTime.hour * 60 + stageOneTime.minute + gapMinutes
            val wrapped = totalMinutes % (24 * 60)
            return TimeOfDay(hour = wrapped / 60, minute = wrapped % 60)
        }

    companion object {
        const val DEFAULT_GAP_MINUTES: Int = 15
    }
}
