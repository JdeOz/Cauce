package com.tioben08.cue.domain.permissions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperOsPermissionsStateTest {

    private val allCritical = MissingPermission.entries.filter {
        it.severity == MissingPermission.Severity.CRITICAL
    }
    private val allUnverifiable = MissingPermission.entries.filter {
        it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE
    }

    @Test
    fun `allGranted is true when all verifiable granted and all unverifiable acknowledged`() {
        val state = HyperOsPermissionsState(
            verifiable = allCritical.associateWith { true },
            acknowledgedUnverifiable = allUnverifiable.toSet(),
        )
        assertTrue(state.allGranted)
    }

    @Test
    fun `allGranted is false when at least one verifiable is missing`() {
        val state = HyperOsPermissionsState(
            verifiable = allCritical.associateWith { true }.toMutableMap().apply {
                this[MissingPermission.OVERLAY] = false
            },
            acknowledgedUnverifiable = allUnverifiable.toSet(),
        )
        assertFalse(state.allGranted)
    }

    @Test
    fun `allGranted is false when at least one unverifiable is not acknowledged`() {
        val state = HyperOsPermissionsState(
            verifiable = allCritical.associateWith { true },
            acknowledgedUnverifiable = setOf(MissingPermission.AUTOSTART_HYPEROS),
        )
        assertFalse(state.allGranted)
    }

    @Test
    fun `missingForOnboarding returns all verifiable not granted plus all unverifiable not acknowledged`() {
        val state = HyperOsPermissionsState(
            verifiable = allCritical.associateWith { true }.toMutableMap().apply {
                this[MissingPermission.OVERLAY] = false
                this[MissingPermission.EXACT_ALARM] = false
            },
            acknowledgedUnverifiable = setOf(MissingPermission.AUTOSTART_HYPEROS),
        )
        val missing = state.missingForOnboarding()
        assertTrue(missing.contains(MissingPermission.OVERLAY))
        assertTrue(missing.contains(MissingPermission.EXACT_ALARM))
        assertTrue(missing.contains(MissingPermission.LOCK_SCREEN_HYPEROS))
        assertTrue(missing.contains(MissingPermission.BACKGROUND_POPUP_HYPEROS))
        assertFalse(missing.contains(MissingPermission.AUTOSTART_HYPEROS))
        assertEquals(4, missing.size)
    }

    @Test
    fun `missingForOnboarding returns empty when all granted`() {
        val state = HyperOsPermissionsState(
            verifiable = allCritical.associateWith { true },
            acknowledgedUnverifiable = allUnverifiable.toSet(),
        )
        assertTrue(state.missingForOnboarding().isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `init throws when verifiable contains a CRITICAL_UNVERIFIABLE permission`() {
        HyperOsPermissionsState(
            verifiable = mapOf(MissingPermission.AUTOSTART_HYPEROS to true),
            acknowledgedUnverifiable = emptySet(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `init throws when acknowledgedUnverifiable contains a CRITICAL permission`() {
        HyperOsPermissionsState(
            verifiable = emptyMap(),
            acknowledgedUnverifiable = setOf(MissingPermission.OVERLAY),
        )
    }
}
