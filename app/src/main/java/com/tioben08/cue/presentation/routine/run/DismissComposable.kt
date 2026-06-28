package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tioben08.cue.R
import com.tioben08.cue.domain.alarm.DismissMethod

/**
 * Punto de extensión del método de cierre de paso (Constitución IV, ADR-010).
 *
 * Variantes soportadas hoy:
 * - [DismissMethod.ButtonTap]: gesto principal "Ya lo hice".
 * - [DismissMethod.QrScan]: visor de cámara — el render lo hace
 *   `dismiss/QrDismissComposable` directamente desde `RoutineRunScreen` (porque
 *   necesita deps de Hilt: QrScanner + ValidateQrAttemptUseCase). El `when`
 *   exhaustivo aquí abajo NO renderiza QrScan — solo lo cubre formalmente
 *   para que el compilador valide la exhaustividad.
 *
 * Cuando llegue MathProblem u otra variante simple (sin deps Hilt), se añade
 * una rama nueva al `when` sin tocar nada más.
 */
@Composable
fun DismissComposable(method: DismissMethod, onCompleted: () -> Unit) {
    when (method) {
        is DismissMethod.ButtonTap -> ButtonDismissUi(onCompleted)
        is DismissMethod.QrScan -> Unit  // delegado a QrDismissComposable en el screen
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
