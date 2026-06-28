package com.tioben08.cue.domain.routine

import com.tioben08.cue.domain.alarm.DismissMethod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class RoutineDismissMethodTest {

    @Test
    fun `routine sin QR mapea a ButtonTap`() {
        val r = baseRoutine()
        assertEquals(DismissMethod.ButtonTap, r.toDismissMethod())
    }

    @Test
    fun `routine con QR activo mapea a QrScan con payload correcto`() {
        val r = baseRoutine().copy(requiresQr = true, qrPayload = "key-xyz")
        val method = r.toDismissMethod()
        assertEquals(DismissMethod.QrScan("key-xyz"), method)
    }

    @Test
    fun `payloads largos se preservan completos (no trunca)`() {
        val long = "https://example.com/" + "a".repeat(500)
        val r = baseRoutine().copy(requiresQr = true, qrPayload = long)
        val method = r.toDismissMethod() as DismissMethod.QrScan
        assertEquals(long, method.expectedPayload)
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
