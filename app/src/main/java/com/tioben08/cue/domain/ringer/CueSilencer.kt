package com.tioben08.cue.domain.ringer

/**
 * Apaga el cue (sonido + vibración) de la rutina activa sin terminar la
 * ejecución. Idempotente: invocarlo varias veces es seguro.
 */
fun interface CueSilencer {
    fun silence()
}
