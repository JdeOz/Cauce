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
 * Punto de extensión del método de cierre de paso (Constitution principle IV, ADR-010).
 *
 * Hoy solo se soporta [DismissMethod.ButtonTap] como gesto principal "Ya lo hice".
 * Cuando llegue QrScan, MathProblem u otra variante, se añade una nueva rama al `when`
 * exhaustivo sin tocar las pantallas o ViewModels que invocan este composable.
 */
@Composable
fun DismissComposable(method: DismissMethod, onCompleted: () -> Unit) {
    when (method) {
        is DismissMethod.ButtonTap -> ButtonDismissUi(onCompleted)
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
