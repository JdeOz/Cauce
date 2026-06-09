package com.tioben08.cue.data.time

import com.tioben08.cue.core.time.ClockProvider
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemClockProvider @Inject constructor() : ClockProvider {
    private val clock: Clock = Clock.systemDefaultZone()
    override fun now(): Instant = Instant.now(clock)
    override fun zoneId(): ZoneId = clock.zone
}
