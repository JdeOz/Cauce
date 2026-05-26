package com.tioben08.cue.data.permissions

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.tioben08.cue.domain.permissions.MissingPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Construye el `Intent` que abre el menú de Ajustes correspondiente a cada
 * permiso. Para HyperOS-only sin API pública intenta el deep link conocido
 * de MIUI y cae a Ajustes generales de la app si no resuelve.
 *
 * Separado de [HyperOsPermissionsChecker] para que el checker pueda testarse
 * sin `Context` (Single Responsibility).
 */
@Singleton
class PermissionDeepLinkResolver @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    // BatteryLife: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` viola Play Store policy según
    // lint, pero Cue NO va a Play Store (app personal, ver constitution). Es uso legítimo
    // y necesario en HyperOS, ver ADR-002 y runbook hyperos-checklist.md.
    @SuppressLint("BatteryLife")
    fun resolveFor(perm: MissingPermission): Intent = when (perm) {
        MissingPermission.BATTERY_OPTIMIZATION ->
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        MissingPermission.OVERLAY ->
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        MissingPermission.FULL_SCREEN_INTENT ->
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        MissingPermission.EXACT_ALARM ->
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        MissingPermission.POST_NOTIFICATIONS ->
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        MissingPermission.AUTOSTART_HYPEROS -> autostartHyperosOrFallback()
        MissingPermission.LOCK_SCREEN_HYPEROS -> appDetailsFallback()
        MissingPermission.BACKGROUND_POPUP_HYPEROS -> appDetailsFallback()
    }.also { intent ->
        if (intent.resolveActivity(context.packageManager) == null) {
            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.parse("package:${context.packageName}")
            intent.component = null
        }
    }

    private fun autostartHyperosOrFallback(): Intent = Intent().apply {
        component = ComponentName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        )
    }

    private fun appDetailsFallback(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
}
