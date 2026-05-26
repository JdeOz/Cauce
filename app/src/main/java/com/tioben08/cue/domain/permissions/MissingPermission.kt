package com.tioben08.cue.domain.permissions

enum class MissingPermission(
    val severity: Severity,
    val displayName: String,
    val reason: String,
) {
    BATTERY_OPTIMIZATION(
        severity = Severity.CRITICAL,
        displayName = "Sin restricciones de batería",
        reason = "HyperOS hiberna apps en background. Sin esto, la alarma puede no dispararse cuando toca.",
    ),
    OVERLAY(
        severity = Severity.CRITICAL,
        displayName = "Mostrar sobre otras apps",
        reason = "Refuerza el lanzamiento de la pantalla de alarma desde background en HyperOS.",
    ),
    FULL_SCREEN_INTENT(
        severity = Severity.CRITICAL,
        displayName = "Notificaciones de pantalla completa",
        reason = "Permite que la notificación de la alarma abra automáticamente la pantalla full-screen.",
    ),
    EXACT_ALARM(
        severity = Severity.CRITICAL,
        displayName = "Alarmas y recordatorios",
        reason = "Necesario para programar alarmas exactas y para legitimar el ForegroundService de la alarma.",
    ),
    POST_NOTIFICATIONS(
        severity = Severity.CRITICAL,
        displayName = "Notificaciones",
        reason = "Sin este permiso, el sistema rechaza la notificación obligatoria del ForegroundService de la alarma.",
    ),
    AUTOSTART_HYPEROS(
        severity = Severity.CRITICAL_UNVERIFIABLE,
        displayName = "Inicio automático (Autostart)",
        reason = "HyperOS no permite que Cue reciba el broadcast de la alarma sin esto. La app no puede verificar técnicamente si está concedido — confiamos en lo que marques.",
    ),
    LOCK_SCREEN_HYPEROS(
        severity = Severity.CRITICAL_UNVERIFIABLE,
        displayName = "Mostrar en pantalla de bloqueo",
        reason = "Sin esto, la pantalla de alarma puede quedar detrás del lock screen de HyperOS. Sin API pública para verificarlo.",
    ),
    BACKGROUND_POPUP_HYPEROS(
        severity = Severity.CRITICAL_UNVERIFIABLE,
        displayName = "Ventanas emergentes en segundo plano",
        reason = "Capa propia de HyperOS para apps que lanzan UI estando en background. Sin API pública para verificarlo.",
    );

    enum class Severity { CRITICAL, CRITICAL_UNVERIFIABLE }
}
