package com.tioben08.cue.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Abstracción del reloj para tests determinísticos.
 *
 * Los UseCases / ViewModels NUNCA llaman `System.currentTimeMillis()` ni
 * `Instant.now()` directamente — todos consumen un `ClockProvider` inyectado.
 *
 * En producción, la impl `SystemClockProvider` delega al reloj real.
 * En tests, una `FakeClockProvider` puede avanzar tiempo controladamente.
 */
interface ClockProvider {
    fun now(): Instant
    fun zoneId(): ZoneId
    fun today(): LocalDate = now().atZone(zoneId()).toLocalDate()
}
