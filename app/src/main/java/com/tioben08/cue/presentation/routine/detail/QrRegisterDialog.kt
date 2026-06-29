package com.tioben08.cue.presentation.routine.detail

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.tioben08.cue.presentation.qr.QrCameraPreview

/**
 * Feature 003 US2 — Dialog modal que pide el permiso de cámara on-demand y
 * abre el visor para registrar un QR como llave de la rutina.
 *
 * Flujo:
 * 1. Si permiso no concedido → pide permiso. Si lo niega → cierra el dialog.
 * 2. Si permiso concedido → arranca el visor.
 * 3. Al detectar primer QR → muestra preview truncada + botones Confirmar /
 *    Reescanear / Cancelar (FR-004).
 * 4. Confirmar → callback `onConfirmed(payload)`.
 */
@Composable
fun QrRegisterDialog(
    onConfirmed: (String) -> Unit,
    onDismissed: () -> Unit,
) {
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) onDismissed()
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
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
                    text = "Registrar QR",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Apunta la cámara al QR que vas a usar para apagar esta alarma. Lo guardamos como llave — solo ese QR servirá.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))

                if (hasCameraPermission) {
                    ScannerBody(onConfirmed = onConfirmed)
                } else {
                    Text(
                        text = "Esperando permiso de cámara…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissed) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerBody(onConfirmed: (String) -> Unit) {
    var detectedPayload by remember { mutableStateOf<String?>(null) }

    if (detectedPayload == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            QrCameraPreview(
                onQrDetected = { payload ->
                    if (detectedPayload == null) detectedPayload = payload
                },
                modifier = Modifier.fillMaxWidth().height(280.dp),
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
        ) {
            Text(
                text = "QR detectado:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = previewOf(detectedPayload!!),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { detectedPayload = null },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reescanear")
                }
                Button(
                    onClick = { onConfirmed(detectedPayload!!) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Confirmar")
                }
            }
        }
    }
}

private fun previewOf(payload: String): String =
    if (payload.length <= 40) payload else payload.take(40) + "…"
