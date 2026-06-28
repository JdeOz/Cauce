package com.tioben08.cue.domain.usecases

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateQrAttemptUseCaseTest {

    private val useCase = ValidateQrAttemptUseCase()

    @Test fun `match exacto retorna true`() {
        assertTrue(useCase.execute("abc123", "abc123"))
    }

    @Test fun `case differ retorna false`() {
        assertFalse(useCase.execute("Abc123", "abc123"))
    }

    @Test fun `whitespace trailing retorna false`() {
        assertFalse(useCase.execute("abc123 ", "abc123"))
    }

    @Test fun `payload distinto retorna false`() {
        assertFalse(useCase.execute("https://example.com/a", "https://example.com/b"))
    }

    @Test fun `ambos vacios retorna true (caso edge sin sentido real pero matematicamente equal)`() {
        assertTrue(useCase.execute("", ""))
    }

    @Test fun `uno vacio uno no retorna false`() {
        assertFalse(useCase.execute("", "abc"))
        assertFalse(useCase.execute("abc", ""))
    }

    @Test fun `payload largo coincide byte for byte`() {
        val long = "https://example.com/" + "a".repeat(500)
        assertTrue(useCase.execute(long, long))
        assertFalse(useCase.execute(long + "x", long))
    }
}
