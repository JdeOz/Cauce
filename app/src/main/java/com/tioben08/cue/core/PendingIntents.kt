package com.tioben08.cue.core

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Helpers para crear `PendingIntent`s con los flags correctos en Android 14+.
 *
 * Para alarmas que lanzan Activities desde background necesitamos el opt-in
 * explícito BAL (`MODE_BACKGROUND_ACTIVITY_START_ALLOWED`) introducido en
 * Android 15 — ADR-005. Para broadcasts simples, los flags estándar bastan.
 */
object PendingIntents {

    private const val DEFAULT_FLAGS =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun activity(
        context: Context,
        requestCode: Int,
        intent: Intent,
        flags: Int = DEFAULT_FLAGS,
    ): PendingIntent = PendingIntent.getActivity(context, requestCode, intent, flags)

    /**
     * Broadcast PendingIntent estándar para `AlarmManager.setAlarmClock`.
     * El BAL opt-in para el lanzamiento de la Activity desde el service
     * (lo que dispara la pantalla full-screen) se aplica en el momento del
     * `startActivity` con un `ActivityOptions` bundle, no aquí.
     */
    fun broadcast(
        context: Context,
        requestCode: Int,
        intent: Intent,
        flags: Int = DEFAULT_FLAGS,
    ): PendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, flags)
}
