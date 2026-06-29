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
     * Solo testing/debug: si está presente y vale true, AlarmTriggerReceiver
     * saltea el check de "ventana 15min" y dispara la rutina aunque no sea
     * su hora. Solo se acepta del receiver exported=true de debug builds.
     */
    const val EXTRA_FORCE = "alarm.force"
    const val EXTRA_ALARM_ID = "alarm.id"
    const val EXTRA_ALARM_LABEL = "alarm.label"
    const val EXTRA_DISMISS_METHOD_KIND = "alarm.dismissMethod.kind"
    const val DEFAULT_LABEL = "Alarma de prueba"
    const val DEFAULT_DISMISS_METHOD_KIND = "ButtonTap"
}
