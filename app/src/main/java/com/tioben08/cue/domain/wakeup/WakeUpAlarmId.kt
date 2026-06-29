package com.tioben08.cue.domain.wakeup

/**
 * Identidad del despertador. Siempre vale 1L porque el dominio tiene UN
 * solo despertador activo (single-instance constraint, ver
 * `contracts/wake-up-alarm.md`).
 */
@JvmInline value class WakeUpAlarmId(val value: Long) {
    companion object {
        val DEFAULT: WakeUpAlarmId = WakeUpAlarmId(1L)
    }
}
