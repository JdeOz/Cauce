package com.tioben08.cue.presentation.wakeup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tioben08.cue.domain.routine.TimeOfDay
import com.tioben08.cue.presentation.routine.detail.QrRegisterDialog

/**
 * Feature 004 — Tarjeta del despertador en NowScreen.
 *
 * Muestra hora etapa 1 + etapa 2 calculada + switch on/off.
 * Tap → abre dialog de configuración.
 * Toggle ON sin QR → abre dialog de registro QR.
 */
@Composable
fun WakeUpAlarmCard(
    modifier: Modifier = Modifier,
    viewModel: WakeUpAlarmViewModel = hiltViewModel(),
) {
    val alarm by viewModel.alarm.collectAsState()
    val showQrDialog by viewModel.showQrRegisterDialog.collectAsState()
    val showConfigDialog by viewModel.showConfigDialog.collectAsState()

    val current = alarm ?: return  // mientras carga, no renderiza

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = viewModel::onCardTap,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (current.isEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = if (current.isEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Despertador",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (current.isEnabled) {
                        "${formatTime(current.stageOneTime)} → ${formatTime(current.stageTwoTime)} con QR"
                    } else {
                        "Desactivado"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = current.isEnabled,
                onCheckedChange = viewModel::onToggleEnabled,
            )
        }
    }

    if (showQrDialog) {
        QrRegisterDialog(
            onConfirmed = viewModel::onQrRegistered,
            onDismissed = viewModel::onQrRegisterDismissed,
        )
    }
    if (showConfigDialog) {
        WakeUpAlarmConfigDialog(
            alarm = current,
            onTimeChange = viewModel::onTimeChanged,
            onChangeQr = viewModel::onChangeQrRequested,
            onDisable = { viewModel.onToggleEnabled(false) },
            onDismissed = viewModel::onConfigDismissed,
        )
    }
}

private fun formatTime(t: TimeOfDay): String =
    "%02d:%02d".format(t.hour, t.minute)
