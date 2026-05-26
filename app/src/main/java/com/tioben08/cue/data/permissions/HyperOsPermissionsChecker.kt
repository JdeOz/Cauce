package com.tioben08.cue.data.permissions

import com.tioben08.cue.domain.permissions.HyperOsPermissionsAck
import com.tioben08.cue.domain.permissions.HyperOsPermissionsState
import com.tioben08.cue.domain.permissions.MissingPermission
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Construye el [HyperOsPermissionsState] a partir de un [PermissionVerifier]
 * (estado runtime de los toggles verificables) y un [HyperOsPermissionsAck]
 * (los que el usuario marcó manualmente como concedidos).
 *
 * Sin `Context` — testable con fakes JUnit puros.
 */
@Singleton
class HyperOsPermissionsChecker @Inject constructor(
    private val verifier: PermissionVerifier,
    private val ack: HyperOsPermissionsAck,
) {

    fun check(): HyperOsPermissionsState {
        val verifiable = mapOf(
            MissingPermission.BATTERY_OPTIMIZATION to verifier.isIgnoringBatteryOptimizations(),
            MissingPermission.OVERLAY to verifier.canDrawOverlays(),
            MissingPermission.FULL_SCREEN_INTENT to verifier.canUseFullScreenIntent(),
            MissingPermission.EXACT_ALARM to verifier.canScheduleExactAlarms(),
            MissingPermission.POST_NOTIFICATIONS to verifier.hasPostNotifications(),
        )
        return HyperOsPermissionsState(
            verifiable = verifiable,
            acknowledgedUnverifiable = ack.load(),
        )
    }
}
