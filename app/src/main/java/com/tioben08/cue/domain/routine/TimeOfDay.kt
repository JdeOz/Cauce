package com.tioben08.cue.domain.routine

/**
 * Hora del día sin fecha (8:00, 13:00, etc.). Validada al construir.
 *
 * El dominio nunca habla en términos de timestamps absolutos para las horas
 * programadas de las rutinas — esas son hora-del-día puras que se resuelven
 * contra `LocalDate.now()` en la capa de scheduling.
 */
data class TimeOfDay(val hour: Int, val minute: Int) {
    init {
        require(hour in 0..23) { "hour must be 0..23, was $hour" }
        require(minute in 0..59) { "minute must be 0..59, was $minute" }
    }

    /** Minutos desde medianoche. Útil para ordenar / comparar. */
    val minutesFromMidnight: Int get() = hour * 60 + minute

    /** Formato `HH:mm` (ej. "08:00"). */
    override fun toString(): String = "%02d:%02d".format(hour, minute)
}
