package com.tioben08.cue.data.permissions

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.tioben08.cue.domain.permissions.HyperOsPermissionsState
import com.tioben08.cue.domain.permissions.MissingPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HyperOsPermissionsChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ack: HyperOsPermissionsAck,
) {

    fun check(): HyperOsPermissionsState {
        val verifiable = mapOf(
            MissingPermission.BATTERY_OPTIMIZATION to isIgnoringBatteryOptimizations(),
            MissingPermission.OVERLAY to Settings.canDrawOverlays(context),
            MissingPermission.FULL_SCREEN_INTENT to canUseFullScreenIntent(),
            MissingPermission.EXACT_ALARM to canScheduleExactAlarms(),
            MissingPermission.POST_NOTIFICATIONS to hasPostNotifications(),
        )
        return HyperOsPermissionsState(
            verifiable = verifiable,
            acknowledgedUnverifiable = ack.load(),
        )
    }

    fun deepLinkFor(perm: MissingPermission): Intent = when (perm) {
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
            // Si el deep link específico no se resuelve, caemos a Ajustes generales de la app
            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.parse("package:${context.packageName}")
            intent.component = null
        }
    }

    private fun autostartHyperosOrFallback(): Intent {
        // Deep link conocido de MIUI/HyperOS — no garantizado entre versiones.
        // El also { } del when superior caerá a appDetailsFallback si esto no resuelve.
        return Intent().apply {
            component = ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            )
        }
    }

    private fun appDetailsFallback(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun canUseFullScreenIntent(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java)
        return nm.canUseFullScreenIntent()
    }

    private fun canScheduleExactAlarms(): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return am.canScheduleExactAlarms()
    }

    private fun hasPostNotifications(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
}
