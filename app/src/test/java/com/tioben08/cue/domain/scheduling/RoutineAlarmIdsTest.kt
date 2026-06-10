package com.tioben08.cue.domain.scheduling

import com.tioben08.cue.domain.routine.RoutineId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RoutineAlarmIdsTest {

    @Test fun `trigger ids start at 1001`() {
        assertEquals(1001, RoutineAlarmIds.idFor(RoutineId(1), AlarmKind.TRIGGER))
        assertEquals(1005, RoutineAlarmIds.idFor(RoutineId(5), AlarmKind.TRIGGER))
    }

    @Test fun `prewarning ids start at 2001`() {
        assertEquals(2001, RoutineAlarmIds.idFor(RoutineId(1), AlarmKind.PREWARNING))
        assertEquals(2005, RoutineAlarmIds.idFor(RoutineId(5), AlarmKind.PREWARNING))
    }

    @Test fun `trigger and prewarning of same routine never collide`() {
        for (id in 1L..5L) {
            assertNotEquals(
                RoutineAlarmIds.idFor(RoutineId(id), AlarmKind.TRIGGER),
                RoutineAlarmIds.idFor(RoutineId(id), AlarmKind.PREWARNING),
            )
        }
    }

    @Test fun `different routines produce different ids within same kind`() {
        val triggers = (1L..5L).map { RoutineAlarmIds.idFor(RoutineId(it), AlarmKind.TRIGGER) }
        assertEquals(5, triggers.toSet().size)
    }

    @Test fun `ids are deterministic`() {
        repeat(3) {
            assertEquals(1003, RoutineAlarmIds.idFor(RoutineId(3), AlarmKind.TRIGGER))
            assertEquals(2003, RoutineAlarmIds.idFor(RoutineId(3), AlarmKind.PREWARNING))
        }
    }
}
