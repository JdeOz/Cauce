package com.tioben08.cue.domain.routine

import com.tioben08.cue.domain.alarm.DismissMethod

/**
 * Decide qué [DismissMethod] aplica a esta rutina. Es el ÚNICO punto del
 * código permitido para hacer este mapeo — el resto del sistema solo conoce
 * `DismissMethod` polimórfico (Constitution Principio IV).
 *
 * Fallback defensivo: si `requiresQr=true` pero `qrPayload` viene null/vacío
 * (estado solo posible si llega de DB tras migración mal hecha — `Routine.init`
 * ya impide construirlo así en código nuevo), degrada a `ButtonTap` para que
 * el cue siga siendo apagable. La impl debe loguear el evento al detectarlo
 * (feature 003 FR-019).
 */
fun Routine.toDismissMethod(): DismissMethod = when {
    requiresQr && !qrPayload.isNullOrEmpty() -> DismissMethod.QrScan(qrPayload)
    else -> DismissMethod.ButtonTap
}
