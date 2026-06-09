package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tioben08.cue.R
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.execution.StepState
import com.tioben08.cue.domain.routine.Step

@Composable
fun RoutineRunScreen(
    state: RoutineRunUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    onPostpone: (PostponeOption) -> Unit,
    onCloseCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (state) {
            RoutineRunUiState.Loading,
            RoutineRunUiState.Idle -> {
                Text(
                    text = stringResource(R.string.now_stub_title),
                    style = MaterialTheme.typography.displayLarge,
                )
            }
            is RoutineRunUiState.Running -> RunningContent(
                state = state,
                onAdvance = onAdvance,
                onSkip = onSkip,
                onPostpone = onPostpone,
            )
            is RoutineRunUiState.Completed -> CompletedContent(
                state = state,
                onClose = onCloseCompleted,
            )
        }
    }
}

@Composable
private fun RunningContent(
    state: RoutineRunUiState.Running,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    onPostpone: (PostponeOption) -> Unit,
) {
    var showPostponeSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Header: rutina + indicador "Paso X de Y" + chip opcional si aplica
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.snapshot.routine.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.step_indicator,
                    state.snapshot.currentStepOrder,
                    state.snapshot.totalSteps,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Centro: título del paso + anillo
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.snapshot.currentStep.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            if (state.snapshot.currentStep.isOptional) {
                Spacer(Modifier.height(8.dp))
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.step_optional_badge)) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                )
            }
            Spacer(Modifier.height(24.dp))
            StepTimerRing(
                stepDuration = state.snapshot.currentStep.duration,
                remaining = state.remaining,
                isExpired = state.isExpired,
            )
        }

        // Bottom: botón principal + acciones secundarias
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onAdvance,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
            ) {
                Text(
                    text = stringResource(R.string.step_action_done),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { showPostponeSheet = true }) {
                    Text(stringResource(R.string.step_action_postpone))
                }
                TextButton(onClick = onSkip) {
                    Text(stringResource(R.string.step_action_skip))
                }
            }
        }
    }

    if (showPostponeSheet) {
        PostponeSheet(
            onPick = { option ->
                showPostponeSheet = false
                onPostpone(option)
            },
            onDismiss = { showPostponeSheet = false },
        )
    }
}

@Composable
private fun PostponeSheet(
    onPick: (PostponeOption) -> Unit,
    onDismiss: () -> Unit,
) {
    // Sheet simple inline; un día se moverá a ModalBottomSheet de Material 3.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { onPick(PostponeOption.FiveMin) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.postpone_5min))
            }
            Button(onClick = { onPick(PostponeOption.TenMin) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.postpone_10min))
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun CompletedContent(
    state: RoutineRunUiState.Completed,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.routine_completed_title, state.routineName),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                R.string.routine_completed_summary,
                state.doneCount,
                state.skippedCount,
                formatDuration(state.realDuration),
                formatDuration(state.estimatedDuration),
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onClose, modifier = Modifier.width(220.dp)) {
            Text(stringResource(R.string.close))
        }
    }
}

private fun formatDuration(d: java.time.Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total < 60 -> "${total}m"
        else -> "${total / 60}h ${total % 60}m"
    }
}

// Suppress warnings sobre imports no usados en el cuerpo principal — los usamos
// para tests/preview futuros.
@Suppress("unused") private fun _refs(step: Step, state: StepState) = Pair(step, state)
