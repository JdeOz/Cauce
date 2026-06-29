package com.tioben08.cue.presentation.wakeup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tioben08.cue.domain.wakeup.WakeUpAlarm

/**
 * Feature 004 — Dialog para configurar el despertador.
 *
 * Muestra:
 * - TimePicker para etapa 1
 * - Hora calculada de etapa 2 (read-only)
 * - Estado del QR (registrado / no registrado) con botón para cambiar
 * - Botón "Desactivar" (cierra dialog + desactiva)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WakeUpAlarmConfigDialog(
    alarm: WakeUpAlarm,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onChangeQr: () -> Unit,
    onDisable: () -> Unit,
    onDismissed: () -> Unit,
) {
    val timeState = rememberTimePickerState(
        initialHour = alarm.stageOneTime.hour,
        initialMinute = alarm.stageOneTime.minute,
        is24Hour = true,
    )

    // Propaga cambios de la hora cuando el user mueve el picker.
    LaunchedEffect(timeState.hour, timeState.minute) {
        onTimeChange(timeState.hour, timeState.minute)
    }

    Dialog(onDismissRequest = onDismissed) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Configurar despertador",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Etapa 1: alarma suave. Etapa 2 (15 min después): alarma dura con QR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))

                TimePicker(state = timeState)

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Etapa 2 calculada: %02d:%02d".format(
                        alarm.stageTwoTime.hour,
                        alarm.stageTwoTime.minute,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onChangeQr,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            if (alarm.qrPayload.isNullOrEmpty()) "Registrar QR"
                            else "Cambiar QR"
                        )
                    }
                    if (alarm.isEnabled) {
                        OutlinedButton(
                            onClick = {
                                onDisable()
                                onDismissed()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Desactivar")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissed) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}
