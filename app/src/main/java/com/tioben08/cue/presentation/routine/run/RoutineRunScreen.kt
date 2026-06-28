package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tioben08.cue.R
import com.tioben08.cue.domain.alarm.DismissMethod
import com.tioben08.cue.domain.execution.PostponeOption
import com.tioben08.cue.domain.qr.QrScanner
import com.tioben08.cue.domain.routine.toDismissMethod
import com.tioben08.cue.domain.usecases.ValidateQrAttemptUseCase
import com.tioben08.cue.presentation.routine.now.SegmentedProgress
import com.tioben08.cue.presentation.routine.run.dismiss.QrDismissComposable
import java.time.Duration

@Composable
fun RoutineRunScreen(
    state: RoutineRunUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    onPostpone: (PostponeOption) -> Unit,
    onCloseCompleted: () -> Unit,
    qrScanner: QrScanner,
    validateQrUseCase: ValidateQrAttemptUseCase,
    onEmergencyDismiss: () -> Unit,
    onMinimize: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        when (state) {
            RoutineRunUiState.Loading,
            RoutineRunUiState.Idle -> Box(Modifier.fillMaxSize())
            is RoutineRunUiState.Running -> RunningContent(
                state = state,
                onAdvance = onAdvance,
                onSkip = onSkip,
                onPostpone = onPostpone,
                onMinimize = onMinimize,
                qrScanner = qrScanner,
                validateQrUseCase = validateQrUseCase,
                onEmergencyDismiss = onEmergencyDismiss,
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
    onMinimize: () -> Unit,
    qrScanner: QrScanner,
    validateQrUseCase: ValidateQrAttemptUseCase,
    onEmergencyDismiss: () -> Unit,
) {
    val dismissMethod = state.snapshot.routine.toDismissMethod()
    val isFirstStep = state.snapshot.currentStepOrder == 1
    val showQrInsteadOfButton = isFirstStep && dismissMethod is DismissMethod.QrScan
    var showPostponeOptions by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header mínimo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMinimize) {
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = "Minimizar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.snapshot.routine.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.step_indicator,
                        state.snapshot.currentStepOrder,
                        state.snapshot.totalSteps,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(48.dp))
        }

        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
            SegmentedProgress(
                current = state.snapshot.currentStepOrder,
                total = state.snapshot.totalSteps,
            )
        }

        // Centro: visor QR (si requiere QR el cue) o paso + timer (default)
        if (showQrInsteadOfButton) {
            QrDismissComposable(
                expectedPayload = (dismissMethod as DismissMethod.QrScan).expectedPayload,
                routineName = state.snapshot.routine.name,
                currentStepTitle = state.snapshot.currentStep.title,
                qrScanner = qrScanner,
                validateUseCase = validateQrUseCase,
                onDismissed = onAdvance,            // QR válido → avanza como "Ya lo hice"
                onEmergencyDismiss = onEmergencyDismiss,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Icono del paso
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = state.snapshot.currentStep.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Normal,
                )
                if (state.snapshot.currentStep.isOptional) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "PASO OPCIONAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(32.dp))
                StepTimerRing(
                    stepDuration = state.snapshot.currentStep.duration,
                    remaining = state.remaining,
                    isExpired = state.isExpired,
                    label = formatStepDurationLabel(state.snapshot.currentStep.duration),
                )
            }
        }

        // Acciones inferiores
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            if (showPostponeOptions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            onPostpone(PostponeOption.FiveMin)
                            showPostponeOptions = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.postpone_5min))
                    }
                    FilledTonalButton(
                        onClick = {
                            onPostpone(PostponeOption.TenMin)
                            showPostponeOptions = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.postpone_10min))
                    }
                }
            }

            // FR-013: el botón "Ya lo hice" NO debe estar disponible cuando
            // el QR está activo. El visor del QR lo reemplaza como dismiss.
            if (!showQrInsteadOfButton) {
                Button(
                    onClick = onAdvance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.step_action_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = { showPostponeOptions = !showPostponeOptions },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.step_action_postpone))
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.step_action_skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
        Spacer(Modifier.weight(0.5f))
        // Círculo grande con check
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(58.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Rutina completada",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Normal,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = state.routineName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Bien hecho. Sin presión para lo que sigue — descansa lo que necesites.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        // Resumen
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SummaryStat(value = "${state.doneCount}", label = "pasos")
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(36.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                SummaryStat(
                    value = formatDuration(state.realDuration),
                    label = "de rutina",
                )
            }
        }
        Spacer(Modifier.weight(1f))

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Volver a Ahora",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatStepDurationLabel(d: Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total == 0L -> ""
        total < 60 -> "$total min"
        else -> "${total / 60} h ${total % 60} m"
    }
}

private fun formatDuration(d: Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total < 60 -> "${total}m"
        else -> "${total / 60}h ${total % 60}m"
    }
}
