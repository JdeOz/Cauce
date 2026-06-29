package com.tioben08.cue.domain.wakeup

import com.tioben08.cue.domain.alarm.DismissMethod

/**
 * Función pura: dado un despertador y una etapa, decide qué [DismissMethod]
 * aplica.
 *
 * - `StageOne` → `ButtonTap` (apagado con tap en notif).
 * - `StageTwo` → `QrScan(qrPayload)` (apagado solo escaneando QR registrado).
 *
 * Constitución IV: reuso las variantes existentes del sealed `DismissMethod`.
 * NO se añade variante nueva para wake-up. El despertador "consume" lo que
 * feature 003 ya construyó.
 *
 * @throws IllegalStateException si se pide StageTwo sobre un despertador
 *         deshabilitado (qrPayload null). Indica bug en el caller.
 */
fun WakeUpAlarm.dismissMethodFor(stage: WakeUpStage): DismissMethod = when (stage) {
    WakeUpStage.StageOne -> DismissMethod.ButtonTap
    WakeUpStage.StageTwo -> {
        val payload = qrPayload
        check(isEnabled && !payload.isNullOrEmpty()) {
            "StageTwo requiere isEnabled=true y qrPayload presente; got isEnabled=$isEnabled, payload=${payload?.length}"
        }
        DismissMethod.QrScan(payload)
    }
}
