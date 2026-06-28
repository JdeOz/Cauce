package com.tioben08.cue.data.ringer

import android.content.Context
import android.content.Intent
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.domain.ringer.CueSilencer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Envía `ACTION_SILENCE` al `AlarmRingService` sin acoplar el ViewModel al
 * Service. El service queda vivo (FGS + observer de pasos); solo se apaga el
 * cue (audio + vibración + wake lock).
 */
@Singleton
class AlarmSilencer @Inject constructor(
    @ApplicationContext private val context: Context,
) : CueSilencer {
    override fun silence() {
        val intent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_SILENCE
        }
        runCatching { context.startService(intent) }
    }
}
