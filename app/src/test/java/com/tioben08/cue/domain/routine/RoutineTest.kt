package com.tioben08.cue.domain.routine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration

class RoutineTest {

    @Test
    fun `default routine sin QR construye OK`() {
        val r = baseRoutine()
        assertEquals(false, r.requiresQr)
        assertEquals(null, r.qrPayload)
    }

    @Test
    fun `routine con requiresQr true y payload no vacio construye OK`() {
        val r = baseRoutine().copy(requiresQr = true, qrPayload = "key-123")
        assertEquals(true, r.requiresQr)
        assertEquals("key-123", r.qrPayload)
    }

    @Test
    fun `routine con requiresQr true y payload null rechaza`() {
        assertThrows(IllegalArgumentException::class.java) {
            baseRoutine().copy(requiresQr = true, qrPayload = null)
        }
    }

    @Test
    fun `routine con requiresQr true y payload vacio rechaza`() {
        assertThrows(IllegalArgumentException::class.java) {
            baseRoutine().copy(requiresQr = true, qrPayload = "")
        }
    }

    @Test
    fun `routine con requiresQr false y payload presente rechaza (limpieza implicita)`() {
        assertThrows(IllegalArgumentException::class.java) {
            baseRoutine().copy(requiresQr = false, qrPayload = "leftover")
        }
    }

    private fun baseRoutine(): Routine = Routine(
        id = RoutineId(1L),
        name = "Matutina",
        triggerTime = TimeOfDay(8, 0),
        hasPrewarning = false,
        prewarningOffset = Duration.ofMinutes(10),
        orderInDay = 1,
        steps = emptyList(),
    )
}
