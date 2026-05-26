package com.tioben08.cue.presentation.alarm.ring

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tioben08.cue.domain.alarm.DismissMethod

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
        Text("Aceptar", style = MaterialTheme.typography.titleLarge)
    }
}
