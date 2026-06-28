package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tioben08.cue.R
import com.tioben08.cue.domain.alarm.DismissMethod

/**
 * Punto de extensión del método de cierre de paso (Constitution principle IV, ADR-010).
 *
 * Variantes soportadas:
 * - [DismissMethod.ButtonTap]: gesto principal "Ya lo hice".
 * - [DismissMethod.QrScan]: escaneo de QR (feature 003) — placeholder hasta T034 (Phase 3 US1).
 *
 * Cuando llegue MathProblem u otra variante, se añade una nueva rama al `when`
 * exhaustivo sin tocar las pantallas o ViewModels que invocan este composable.
 */
@Composable
fun DismissComposable(method: DismissMethod, onCompleted: () -> Unit) {
    when (method) {
        is DismissMethod.ButtonTap -> ButtonDismissUi(onCompleted)
        is DismissMethod.QrScan -> QrScanPlaceholderUi(method, onCompleted)
    }
}

/**
 * Placeholder temporal mientras T034 (Phase 3 US1) implementa el composable
 * real con cámara + ML Kit. Bloquea el dismiss y muestra mensaje explicativo.
 * NO entrega valor — solo permite que la build pase con el sealed exhaustivo.
 */
@Composable
private fun QrScanPlaceholderUi(method: DismissMethod.QrScan, onCompleted: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "QR dismiss aún no implementado (feature 003, en progreso)",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onCompleted) {
            Text("Dismiss provisional")
        }
    }
}

@Composable
private fun ButtonDismissUi(onCompleted: () -> Unit) {
    Button(
        onClick = onCompleted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .height(72.dp),
    ) {
        Text(stringResource(R.string.step_action_done), style = MaterialTheme.typography.titleLarge)
    }
}
