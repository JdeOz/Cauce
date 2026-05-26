package com.tioben08.cue.data.permissions

import com.tioben08.cue.domain.permissions.HyperOsPermissionsAck
import com.tioben08.cue.domain.permissions.MissingPermission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperOsPermissionsCheckerTest {

    private class FakeVerifier(
        var battery: Boolean = true,
        var overlay: Boolean = true,
        var fullScreen: Boolean = true,
        var exactAlarm: Boolean = true,
        var postNotifs: Boolean = true,
    ) : PermissionVerifier {
        override fun isIgnoringBatteryOptimizations() = battery
        override fun canDrawOverlays() = overlay
        override fun canUseFullScreenIntent() = fullScreen
        override fun canScheduleExactAlarms() = exactAlarm
        override fun hasPostNotifications() = postNotifs
    }

    private class FakeAck(initial: Set<MissingPermission> = emptySet()) : HyperOsPermissionsAck {
        private var stored: Set<MissingPermission> = initial
        override fun load(): Set<MissingPermission> = stored
        override fun add(perm: MissingPermission) {
            stored = stored + perm
        }
        override fun remove(perm: MissingPermission) {
            stored = stored - perm
        }
    }

    private val allUnverifiable = MissingPermission.entries.filter {
        it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE
    }

    @Test
    fun `check returns all verifiable granted when verifier reports all true`() {
        val checker = HyperOsPermissionsChecker(FakeVerifier(), FakeAck())

        val state = checker.check()

        assertTrue(state.verifiable[MissingPermission.BATTERY_OPTIMIZATION]!!)
        assertTrue(state.verifiable[MissingPermission.OVERLAY]!!)
        assertTrue(state.verifiable[MissingPermission.FULL_SCREEN_INTENT]!!)
        assertTrue(state.verifiable[MissingPermission.EXACT_ALARM]!!)
        assertTrue(state.verifiable[MissingPermission.POST_NOTIFICATIONS]!!)
    }

    @Test
    fun `check reflects each verifiable permission revoked individually`() {
        val verifier = FakeVerifier(battery = false)
        val checker = HyperOsPermissionsChecker(verifier, FakeAck())
        assertFalse(checker.check().verifiable[MissingPermission.BATTERY_OPTIMIZATION]!!)
        assertTrue(checker.check().verifiable[MissingPermission.OVERLAY]!!)

        verifier.battery = true
        verifier.overlay = false
        assertTrue(checker.check().verifiable[MissingPermission.BATTERY_OPTIMIZATION]!!)
        assertFalse(checker.check().verifiable[MissingPermission.OVERLAY]!!)

        verifier.overlay = true
        verifier.fullScreen = false
        assertFalse(checker.check().verifiable[MissingPermission.FULL_SCREEN_INTENT]!!)

        verifier.fullScreen = true
        verifier.exactAlarm = false
        assertFalse(checker.check().verifiable[MissingPermission.EXACT_ALARM]!!)

        verifier.exactAlarm = true
        verifier.postNotifs = false
        assertFalse(checker.check().verifiable[MissingPermission.POST_NOTIFICATIONS]!!)
    }

    @Test
    fun `check reflects ack as acknowledgedUnverifiable in returned state`() {
        val ack = FakeAck(initial = setOf(MissingPermission.AUTOSTART_HYPEROS))
        val checker = HyperOsPermissionsChecker(FakeVerifier(), ack)

        val state = checker.check()

        assertTrue(state.acknowledgedUnverifiable.contains(MissingPermission.AUTOSTART_HYPEROS))
        assertFalse(state.acknowledgedUnverifiable.contains(MissingPermission.LOCK_SCREEN_HYPEROS))
    }

    @Test
    fun `check produces allGranted=true only when verifier all-true AND ack contains all unverifiable`() {
        val ack = FakeAck(initial = allUnverifiable.toSet())
        val checker = HyperOsPermissionsChecker(FakeVerifier(), ack)

        assertTrue(checker.check().allGranted)
    }

    @Test
    fun `check produces allGranted=false when any verifiable is missing`() {
        val ack = FakeAck(initial = allUnverifiable.toSet())
        val checker = HyperOsPermissionsChecker(FakeVerifier(overlay = false), ack)

        assertFalse(checker.check().allGranted)
    }

    @Test
    fun `check produces allGranted=false when any unverifiable is not acknowledged`() {
        val partialAck = FakeAck(initial = setOf(MissingPermission.AUTOSTART_HYPEROS))
        val checker = HyperOsPermissionsChecker(FakeVerifier(), partialAck)

        assertFalse(checker.check().allGranted)
    }

    @Test
    fun `missingForOnboarding from check returns all verifiable missing plus all unverifiable not acked`() {
        val ack = FakeAck(initial = setOf(MissingPermission.AUTOSTART_HYPEROS))
        val checker = HyperOsPermissionsChecker(
            FakeVerifier(overlay = false, exactAlarm = false),
            ack,
        )

        val missing = checker.check().missingForOnboarding()

        assertTrue(missing.contains(MissingPermission.OVERLAY))
        assertTrue(missing.contains(MissingPermission.EXACT_ALARM))
        assertTrue(missing.contains(MissingPermission.LOCK_SCREEN_HYPEROS))
        assertTrue(missing.contains(MissingPermission.BACKGROUND_POPUP_HYPEROS))
        assertFalse(missing.contains(MissingPermission.AUTOSTART_HYPEROS))
        assertEquals(4, missing.size)
    }
}
