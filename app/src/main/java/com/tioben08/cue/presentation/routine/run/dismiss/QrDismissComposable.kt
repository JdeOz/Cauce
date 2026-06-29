package com.tioben08.cue.presentation.routine.run.dismiss

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tioben08.cue.domain.usecases.ValidateQrAttemptUseCase
import com.tioben08.cue.presentation.qr.QrCameraPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Visor de cámara que apaga el cue al detectar un QR cuyo contenido coincide
 * exactamente con [expectedPayload]. Feature 003 — FR-008..FR-018.
 *
 * Layout: header mínimo + visor 70-80%. Tras 60s sin éxito, aparece el botón
 * de emergencia "No puedo escanear".
 */
@Composable
fun QrDismissComposable(
    expectedPayload: String,
    routineName: String,
    currentStepTitle: String,
    validateUseCase: ValidateQrAttemptUseCase,
    onDismissed: () -> Unit,
    onEmergencyDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var cameraOpen by remember { mutableStateOf(false) }
    var showWrongQrToast by remember { mutableStateOf(false) }
    var showEmergencyButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(60_000L)
        showEmergencyButton = true
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = routineName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = currentStepTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (cameraOpen) "Apunta al QR para apagar" else "Escanea el QR para apagar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            if (cameraOpen) {
                QrCameraPreview(
                    onQrDetected = { payload ->
                        if (validateUseCase.execute(payload, expectedPayload)) {
                            onDismissed()
                        } else if (!showWrongQrToast) {
                            showWrongQrToast = true
                            scope.launch {
                                delay(2_000L)
                                showWrongQrToast = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                if (showWrongQrToast) {
                    Card(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Text(
                            text = "QR incorrecto",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            } else {
                // Estado inicial — botón "Abrir cámara" para que el user decida
                // cuándo encender la cámara (evita intrusión al despertar).
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Button(
                        onClick = { cameraOpen = true },
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(64.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = "Abrir cámara para escanear",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        if (showEmergencyButton) {
            OutlinedButton(
                onClick = onEmergencyDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .height(48.dp),
            ) {
                Text(
                    text = "No puedo escanear",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
