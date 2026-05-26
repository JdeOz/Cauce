package com.tioben08.cue.domain.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissMethodTest {

    @Test
    fun `ButtonTap is a DismissMethod variant`() {
        val method: DismissMethod = DismissMethod.ButtonTap
        assertTrue(method is DismissMethod.ButtonTap)
    }

    @Test
    fun `exhaustive when over DismissMethod compiles and yields correct branch`() {
        val method: DismissMethod = DismissMethod.ButtonTap
        val result: String = when (method) {
            is DismissMethod.ButtonTap -> "button"
        }
        assertEquals("button", result)
    }

    @Test
    fun `ButtonTap data object is a singleton instance`() {
        val a: DismissMethod = DismissMethod.ButtonTap
        val b: DismissMethod = DismissMethod.ButtonTap
        assertTrue(a === b)
    }
}
