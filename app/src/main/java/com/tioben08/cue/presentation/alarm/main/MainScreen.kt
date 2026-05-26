package com.tioben08.cue.presentation.alarm.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tioben08.cue.presentation.permissions.HyperOsPermissionsScreen
import com.tioben08.cue.presentation.permissions.HyperOsPermissionsViewModel

@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    val permissionsViewModel: HyperOsPermissionsViewModel = hiltViewModel()
    val state by permissionsViewModel.state.collectAsStateWithLifecycle()

    if (state.allGranted) {
        TriggerScreen(modifier = modifier)
    } else {
        HyperOsPermissionsScreen(
            modifier = modifier,
            viewModel = permissionsViewModel,
        )
    }
}

@Composable
private fun TriggerScreen(modifier: Modifier = Modifier) {
    val viewModel: MainViewModel = hiltViewModel()
    val countdown by viewModel.countdownSeconds.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Cue",
                style = MaterialTheme.typography.displayMedium,
            )
            Text(
                text = "Sistema de alarmas para hábitos",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(48.dp))

            val secondsLeft = countdown
            if (secondsLeft != null) {
                Text(
                    text = "Disparando en $secondsLeft s…",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { viewModel.onCancelCountdown() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                ) {
                    Text("Cancelar")
                }
            } else {
                Button(
                    onClick = { viewModel.onTriggerPressed() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                ) {
                    Text("Disparar alarma (cuenta atrás 5 s)")
                }
            }
        }
    }
}
