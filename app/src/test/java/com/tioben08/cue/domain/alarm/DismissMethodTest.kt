package com.tioben08.cue.domain.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
        val methods: List<DismissMethod> = listOf(
            DismissMethod.ButtonTap,
            DismissMethod.QrScan("abc"),
        )
        val results = methods.map { method ->
            when (method) {
                is DismissMethod.ButtonTap -> "button"
                is DismissMethod.QrScan -> "qr:${method.expectedPayload}"
            }
        }
        assertEquals(listOf("button", "qr:abc"), results)
    }

    @Test
    fun `ButtonTap data object is a singleton instance`() {
        val a: DismissMethod = DismissMethod.ButtonTap
        val b: DismissMethod = DismissMethod.ButtonTap
        assertTrue(a === b)
    }

    @Test
    fun `QrScan acepta payload no vacio`() {
        val method = DismissMethod.QrScan("https://example.com/abc")
        assertEquals("https://example.com/abc", method.expectedPayload)
    }

    @Test
    fun `QrScan rechaza payload vacio`() {
        assertThrows(IllegalArgumentException::class.java) {
            DismissMethod.QrScan("")
        }
    }

    @Test
    fun `QrScan exact-match es case-sensitive y respeta whitespace`() {
        assertTrue(DismissMethod.QrScan("Abc") != DismissMethod.QrScan("abc"))
        assertTrue(DismissMethod.QrScan("abc") != DismissMethod.QrScan("abc "))
    }
}
