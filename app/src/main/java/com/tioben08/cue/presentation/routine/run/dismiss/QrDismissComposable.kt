package com.tioben08.cue.presentation.routine.run.dismiss

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.camera.view.PreviewView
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tioben08.cue.domain.qr.QrScanner
import com.tioben08.cue.domain.qr.ScanResult
import com.tioben08.cue.domain.usecases.ValidateQrAttemptUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Visor de cámara que apaga el cue al detectar un QR cuyo contenido coincide
 * exactamente con [expectedPayload]. Feature 003 — FR-008..FR-018.
 *
 * Layout: header mínimo 20-30% + visor 70-80%. Sobre el visor: mensajes de
 * estado y, tras 60s sin éxito, botón de emergencia "No puedo escanear".
 *
 * Posponer y saltar viven en el padre (`RoutineRunScreen`) — FR-014/FR-015.
 *
 * @param expectedPayload contenido del QR registrado para la rutina.
 * @param routineName nombre de la rutina (header).
 * @param currentStepTitle título del paso actual (header).
 * @param qrScanner inyectado desde Hilt vía el caller.
 * @param validateUseCase función de validación pura.
 * @param onDismissed callback cuando el QR válido se escanea — el caller
 *                    silencia el cue y avanza al siguiente paso.
 * @param onEmergencyDismiss callback cuando el usuario pulsa "No puedo
 *                          escanear" — el caller marca emergencia + avanza.
 */
@Composable
fun QrDismissComposable(
    expectedPayload: String,
    routineName: String,
    currentStepTitle: String,
    qrScanner: QrScanner,
    validateUseCase: ValidateQrAttemptUseCase,
    onDismissed: () -> Unit,
    onEmergencyDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lastError by remember { mutableStateOf<ScanResult.ErrorCause?>(null) }
    var showWrongQrToast by remember { mutableStateOf(false) }
    var showEmergencyButton by remember { mutableStateOf(false) }

    // Timer 60s: tras transcurrir, habilita el botón de emergencia (FR-017).
    LaunchedEffect(Unit) {
        delay(60_000L)
        showEmergencyButton = true
    }

    // Suscripción al stream del scanner. Al desuscribir (cancel del coroutine
    // scope), la impl Android libera la cámara automáticamente.
    LaunchedEffect(expectedPayload) {
        qrScanner.observe().collectLatest { result ->
            when (result) {
                is ScanResult.Ok -> {
                    if (validateUseCase.execute(result.payload, expectedPayload)) {
                        onDismissed()
                    } else {
                        showWrongQrToast = true
                        scope.launch {
                            delay(2_000L)
                            showWrongQrToast = false
                        }
                    }
                }
                is ScanResult.Error -> {
                    lastError = result.cause
                    if (result.cause == ScanResult.ErrorCause.PERMISSION_DENIED ||
                        result.cause == ScanResult.ErrorCause.CAMERA_UNAVAILABLE
                    ) {
                        // Errores no-recuperables: el Flow completa.
                        // Mantenemos el estado para que el UI muestre el card explicativo.
                    }
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header mínimo 20-30%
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
                text = "Escanea el QR para apagar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // Visor 70-80% + overlays
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            when (lastError) {
                ScanResult.ErrorCause.PERMISSION_DENIED -> PermissionDeniedCard()
                ScanResult.ErrorCause.CAMERA_UNAVAILABLE -> CameraUnavailableCard()
                else -> {
                    // PreviewView en Compose vía AndroidView
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Snackbar inline "QR incorrecto"
            if (showWrongQrToast) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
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
        }


        // Botón emergencia (aparece tras 60s)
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

@Composable
private fun PermissionDeniedCard() {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Esta rutina requiere cámara",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Concede el permiso para escanear el QR.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            Button(
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text("Abrir configuración")
            }
        }
    }
}

@Composable
private fun CameraUnavailableCard() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center,
    ) {
        Card {
            Text(
                text = "Cámara no disponible — cierra la app que la esté usando.",
                modifier = Modifier.padding(20.dp),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
