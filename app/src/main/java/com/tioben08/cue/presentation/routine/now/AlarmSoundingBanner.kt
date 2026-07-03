package com.tioben08.cue.presentation.routine.now

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.ringer.CueType
import com.tioben08.cue.presentation.routine.run.RoutineRunActivity
import com.tioben08.cue.presentation.wakeup.WakeUpStageOneActivity
import com.tioben08.cue.presentation.wakeup.WakeUpStageTwoActivity

/**
 * T049 — banner "🚨 Alarma sonando" en NowScreen cuando `AlarmRingService`
 * tiene un cue activo. Salvaguarda contra Bug 1 (notif FGS se puede cerrar
 * en HyperOS) + Bug 2 (activity full-screen se puede cerrar).
 *
 * Aparece solo cuando `AlarmRingService.currentCue != null`. Al tocarlo,
 * relanza la activity correspondiente según el tipo de cue.
 */
@Composable
fun AlarmSoundingBanner(modifier: Modifier = Modifier) {
    val cue by AlarmRingService.currentCue.collectAsState()
    val currentCue = cue ?: return

    val context = LocalContext.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable { relaunch(context, currentCue) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(28.dp),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Alarma sonando",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle(currentCue),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private fun subtitle(cue: CueType): String = when (cue) {
    is CueType.Routine -> "Toca para volver a la rutina"
    CueType.WakeUpStageOne -> "Despertador — toca para apagar"
    CueType.WakeUpStageTwo -> "Despertador — escanea el QR"
}

private fun relaunch(context: Context, cue: CueType) {
    val activityClass = when (cue) {
        is CueType.Routine -> RoutineRunActivity::class.java
        CueType.WakeUpStageOne -> WakeUpStageOneActivity::class.java
        CueType.WakeUpStageTwo -> WakeUpStageTwoActivity::class.java
    }
    val intent = Intent(context, activityClass).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    context.startActivity(intent)
}
