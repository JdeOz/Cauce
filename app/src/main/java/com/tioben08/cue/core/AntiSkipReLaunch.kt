package com.tioben08.cue.core

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions

/**
 * T050 — Anti-skip para activities full-screen del cue.
 *
 * Instalación: llamar en `onCreate` de cada activity que corre "sobre el
 * cue" (RoutineRunActivity, WakeUpStageOneActivity, WakeUpStageTwoActivity).
 *
 * Comportamiento: cuando la activity entra en `ON_STOP` y NO está haciendo
 * `finish()` explícito (i.e. no fue dismiss deliberado del user) Y el FGS
 * sigue vivo con un cue activo, se manda `ACTION_ENSURE_VISIBLE` al FGS
 * para que relance la activity. El FGS tiene BAL opt-in y bypasea el
 * BAL_BLOCK de Android 15+ / HyperOS.
 *
 * Casos de re-launch:
 *  - Back → `moveTaskToBack()` en callback → onStop con isFinishing=false
 *  - Home → onStop con isFinishing=false
 *  - Recents swipe → onStop con isFinishing=false
 *
 * Caso sin re-launch (deseado):
 *  - Botón "Apagar" (StageOne) o QR válido (StageTwo) → `dismissAndFinish()`
 *    → startService(DISMISS) → `finish()` → onStop con isFinishing=true.
 *  - Rutina completada normalmente → ViewModel manda DISMISS → onStop
 *    con FGS ya no corriendo → `AlarmRingService.isRunning == false`.
 */
fun ComponentActivity.installAntiSkipReLaunch() {
    val activity = this
    lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            if (activity.isFinishing) return
            if (!AlarmRingService.isRunning) return
            val intent = Intent(activity, AlarmRingService::class.java).apply {
                action = AlarmActions.ACTION_ENSURE_VISIBLE
            }
            runCatching { activity.startService(intent) }
        }
    })
}
