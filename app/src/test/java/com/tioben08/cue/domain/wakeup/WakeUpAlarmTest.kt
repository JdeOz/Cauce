package com.tioben08.cue.domain.wakeup

import com.tioben08.cue.domain.routine.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WakeUpAlarmTest {

    @Test fun `default disabled construye OK`() {
        val a = WakeUpAlarm(stageOneTime = TimeOfDay(7, 45))
        assertEquals(false, a.isEnabled)
        assertEquals(null, a.qrPayload)
    }

    @Test fun `enabled requiere qrPayload`() {
        assertThrows(IllegalArgumentException::class.java) {
            WakeUpAlarm(stageOneTime = TimeOfDay(7, 45), isEnabled = true, qrPayload = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WakeUpAlarm(stageOneTime = TimeOfDay(7, 45), isEnabled = true, qrPayload = "")
        }
    }

    @Test fun `disabled rechaza qrPayload presente`() {
        assertThrows(IllegalArgumentException::class.java) {
            WakeUpAlarm(stageOneTime = TimeOfDay(7, 45), isEnabled = false, qrPayload = "leftover")
        }
    }

    @Test fun `gapMinutes fuera de rango rechaza`() {
        assertThrows(IllegalArgumentException::class.java) {
            WakeUpAlarm(stageOneTime = TimeOfDay(7, 45), gapMinutes = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            WakeUpAlarm(stageOneTime = TimeOfDay(7, 45), gapMinutes = 61)
        }
    }

    @Test fun `stageTwoTime suma 15 min default`() {
        val a = WakeUpAlarm(stageOneTime = TimeOfDay(7, 45))
        assertEquals(TimeOfDay(8, 0), a.stageTwoTime)
    }

    @Test fun `stageTwoTime cruza medianoche`() {
        val a = WakeUpAlarm(stageOneTime = TimeOfDay(23, 55))
        assertEquals(TimeOfDay(0, 10), a.stageTwoTime)
    }

    @Test fun `stageTwoTime con gap distinto`() {
        val a = WakeUpAlarm(
            stageOneTime = TimeOfDay(7, 0),
            gapMinutes = 30,
            qrPayload = "k",
            isEnabled = true,
        )
        assertEquals(TimeOfDay(7, 30), a.stageTwoTime)
    }
}
