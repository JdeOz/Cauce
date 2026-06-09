package com.tioben08.cue.presentation.routine.now

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tioben08.cue.R

/**
 * Stub temporal de la pantalla "Ahora" creado en T028a.
 *
 * Solo existe para que `RoutineCompletedScreen` (T049, US1) tenga un destino válido
 * al cerrarse, permitiendo testear US1 sin depender de US2 implementada.
 *
 * **Será eliminado en T059** cuando se implemente `NowScreen` con sus 3 estados
 * (Constitution principle VI: entrega limpia, sin legacy paralelo).
 */
@Composable
fun NowScreenStub(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.now_stub_title),
            style = MaterialTheme.typography.displayLarge,
        )
        Text(
            text = stringResource(R.string.now_stub_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
