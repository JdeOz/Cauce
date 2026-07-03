package com.tioben08.cue.data.scheduler

object AlarmActions {
    // Acciones nuevas de feature 002
    const val ACTION_ROUTINE_TRIGGER = "com.tioben08.cue.action.ROUTINE_TRIGGER"
    const val ACTION_PREWARNING = "com.tioben08.cue.action.PREWARNING"
    const val EXTRA_ROUTINE_ID = "routine.id"
    const val EXTRA_TRIGGERED_AT = "routine.triggeredAt"

    // Legacy de feature 001 — `AlarmRingService` aún los consume con su path
    // degradado hasta que T041 (US1) reescriba el wiring completo apuntando a
    // `RoutineRunActivity`. Mantener temporalmente.
    const val ACTION_TRIGGER_ALARM = "com.tioben08.cue.action.TRIGGER_ALARM"
    const val ACTION_RING = "com.tioben08.cue.action.RING"
    const val ACTION_DISMISS = "com.tioben08.cue.action.DISMISS"

    /**
     * Apaga el cue (audio + vibración + wake lock) sin terminar el foreground
     * service. La rutina sigue activa con su notif persistente y el observer
     * de pasos. Se dispara cuando el usuario interactúa por primera vez con
     * la rutina (advance/skip/postpone) — el cue ya cumplió su función.
     */
    const val ACTION_SILENCE = "com.tioben08.cue.action.SILENCE"

    /**
     * T050 (Phase 7): pide al FGS que asegure la activity full-screen sobre
     * la pantalla. Enviado desde `onStop` de las 3 activities cuando el user
     * las cierra sin dismiss explícito, y el FGS decide qué activity lanzar
     * según su `currentCue`. El FGS tiene BAL opt-in — bypaseía BAL_BLOCK
     * de Android 15+ y HyperOS agresivo.
     */
    const val ACTION_ENSURE_VISIBLE = "com.tioben08.cue.action.ENSURE_VISIBLE"

    /**
     * Solo testing/debug: si está presente y vale true, AlarmTriggerReceiver
     * saltea el check de "ventana 15min" y dispara la rutina aunque no sea
     * su hora. Solo se acepta del receiver exported=true de debug builds.
     */
    const val EXTRA_FORCE = "alarm.force"

    // Feature 004: despertador en 2 etapas.
    const val ACTION_WAKEUP_STAGE_ONE = "com.tioben08.cue.action.WAKEUP_STAGE_ONE"
    const val ACTION_WAKEUP_STAGE_TWO = "com.tioben08.cue.action.WAKEUP_STAGE_TWO"
    /** "STAGE_ONE" o "STAGE_TWO" — extra leído por AlarmRingService. */
    const val EXTRA_WAKEUP_STAGE = "wakeup.stage"
    const val WAKEUP_STAGE_ONE = "STAGE_ONE"
    const val WAKEUP_STAGE_TWO = "STAGE_TWO"
    const val EXTRA_ALARM_ID = "alarm.id"
    const val EXTRA_ALARM_LABEL = "alarm.label"
    const val EXTRA_DISMISS_METHOD_KIND = "alarm.dismissMethod.kind"
    const val DEFAULT_LABEL = "Alarma de prueba"
    const val DEFAULT_DISMISS_METHOD_KIND = "ButtonTap"
}
