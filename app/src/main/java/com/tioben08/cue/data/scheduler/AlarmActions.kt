package com.tioben08.cue.data.scheduler

object AlarmActions {
    const val ACTION_TRIGGER_ALARM = "com.tioben08.cue.action.TRIGGER_ALARM"
    const val ACTION_RING = "com.tioben08.cue.action.RING"
    const val ACTION_DISMISS = "com.tioben08.cue.action.DISMISS"

    const val EXTRA_ALARM_ID = "alarm.id"
    const val EXTRA_ALARM_LABEL = "alarm.label"
    const val EXTRA_DISMISS_METHOD_KIND = "alarm.dismissMethod.kind"

    const val DEFAULT_LABEL = "Alarma de prueba"
    const val DEFAULT_DISMISS_METHOD_KIND = "ButtonTap"
}
