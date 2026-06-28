package com.tioben08.cue.data.routine

import com.tioben08.cue.data.routine.db.RoutineEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RoutineMapperTest {

    @Test
    fun `entity sin QR mapea a domain sin QR`() {
        val entity = baseEntity()
        val routine = entity.toDomain(steps = emptyList())
        assertFalse(routine.requiresQr)
        assertNull(routine.qrPayload)
    }

    @Test
    fun `entity con QR activo mapea a domain con QR`() {
        val entity = baseEntity().copy(requiresQr = true, qrPayload = "key-abc")
        val routine = entity.toDomain(steps = emptyList())
        assertEquals(true, routine.requiresQr)
        assertEquals("key-abc", routine.qrPayload)
    }

    @Test
    fun `entity inconsistente (requiresQr=true, qrPayload=null) degrada a sin QR`() {
        val entity = baseEntity().copy(requiresQr = true, qrPayload = null)
        val routine = entity.toDomain(steps = emptyList())
        assertFalse(
            "Defensa FR-019: si la DB viene con requires_qr=1 y qr_payload null, degradar",
            routine.requiresQr,
        )
        assertNull(routine.qrPayload)
    }

    @Test
    fun `entity inconsistente (requiresQr=true, qrPayload vacio) degrada a sin QR`() {
        val entity = baseEntity().copy(requiresQr = true, qrPayload = "")
        val routine = entity.toDomain(steps = emptyList())
        assertFalse(routine.requiresQr)
        assertNull(routine.qrPayload)
    }

    @Test
    fun `payload largo se preserva completo (sin truncar)`() {
        val long = "https://example.com/" + "a".repeat(500)
        val entity = baseEntity().copy(requiresQr = true, qrPayload = long)
        val routine = entity.toDomain(steps = emptyList())
        assertEquals(long, routine.qrPayload)
    }

    private fun baseEntity(): RoutineEntity = RoutineEntity(
        id = 1L,
        name = "Matutina",
        triggerHour = 8,
        triggerMinute = 0,
        hasPrewarning = false,
        prewarningOffsetMinutes = 10,
        orderInDay = 1,
    )
}
