package com.tioben08.cue.domain.wakeup

import com.tioben08.cue.domain.alarm.DismissMethod
import com.tioben08.cue.domain.routine.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WakeUpAlarmDismissMethodTest {

    @Test fun `StageOne siempre mapea a ButtonTap`() {
        val a = WakeUpAlarm(stageOneTime = TimeOfDay(7, 45))
        assertEquals(DismissMethod.ButtonTap, a.dismissMethodFor(WakeUpStage.StageOne))
    }

    @Test fun `StageOne con isEnabled tambien mapea a ButtonTap`() {
        val a = WakeUpAlarm(
            stageOneTime = TimeOfDay(7, 45),
            qrPayload = "key",
            isEnabled = true,
        )
        assertEquals(DismissMethod.ButtonTap, a.dismissMethodFor(WakeUpStage.StageOne))
    }

    @Test fun `StageTwo con QR mapea a QrScan con payload correcto`() {
        val a = WakeUpAlarm(
            stageOneTime = TimeOfDay(7, 45),
            qrPayload = "https://example.com/key",
            isEnabled = true,
        )
        val method = a.dismissMethodFor(WakeUpStage.StageTwo)
        assertEquals(DismissMethod.QrScan("https://example.com/key"), method)
    }

    @Test fun `StageTwo sobre despertador disabled lanza`() {
        val a = WakeUpAlarm(stageOneTime = TimeOfDay(7, 45))  // disabled, sin QR
        assertThrows(IllegalStateException::class.java) {
            a.dismissMethodFor(WakeUpStage.StageTwo)
        }
    }
}
