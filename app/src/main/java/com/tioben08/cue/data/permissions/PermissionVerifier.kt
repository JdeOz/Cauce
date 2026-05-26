package com.tioben08.cue.data.permissions

/**
 * Abstracción sobre las APIs Android que verifican permisos en runtime.
 * Permite que `HyperOsPermissionsChecker` sea testeado con fakes JUnit
 * puros, sin Robolectric ni device.
 *
 * La impl real es [AndroidPermissionVerifier]; las fakes para tests son
 * inline en `test/`.
 */
interface PermissionVerifier {
    fun isIgnoringBatteryOptimizations(): Boolean
    fun canDrawOverlays(): Boolean
    fun canUseFullScreenIntent(): Boolean
    fun canScheduleExactAlarms(): Boolean
    fun hasPostNotifications(): Boolean
}
