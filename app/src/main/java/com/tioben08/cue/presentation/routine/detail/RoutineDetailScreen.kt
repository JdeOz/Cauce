package com.tioben08.cue.presentation.routine.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tioben08.cue.R
import com.tioben08.cue.domain.routine.DemonstrationImage
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.Step
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineDetailViewModel = hiltViewModel(),
) {
    val routine by viewModel.routine.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(routine?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("‹", style = MaterialTheme.typography.headlineMedium)
                    }
                },
            )
        },
    ) { padding ->
        routine?.let { RoutineDetailContent(routine = it, padding = padding) }
    }
}

@Composable
fun RoutineDetailContent(routine: Routine, padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        item { GeneralInfo(routine) }
        item { HorizontalDivider() }
        items(routine.steps, key = { it.id.value }) { step ->
            StepCard(step)
        }
    }
}

@Composable
private fun GeneralInfo(routine: Routine) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        InfoColumn(
            label = stringResource(R.string.detail_starts_at),
            value = routine.triggerTime.toString(),
        )
        InfoColumn(
            label = stringResource(R.string.detail_total_duration),
            value = formatDuration(routine.totalDuration),
        )
        InfoColumn(
            label = stringResource(R.string.detail_steps_count),
            value = routine.stepCount.toString(),
        )
    }
}

@Composable
private fun InfoColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun StepCard(step: Step) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Orden a la izquierda
            Text(
                text = "${step.orderInRoutine}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(40.dp),
            )
            Spacer(Modifier.width(8.dp))

            // Imagen demostrativa (placeholder)
            step.demonstrationImage?.let { image ->
                Image(
                    painter = painterResource(image.drawableRes()),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatDuration(step.duration),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (step.isOptional) {
                        Spacer(Modifier.width(8.dp))
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    stringResource(R.string.step_optional_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun DemonstrationImage.drawableRes(): Int = when (this) {
    DemonstrationImage.PectoralDoorway -> R.drawable.ic_stretch_pectoral_doorway
    DemonstrationImage.ChinTucks -> R.drawable.ic_stretch_chin_tucks
    DemonstrationImage.NeckLateral -> R.drawable.ic_stretch_neck_lateral
    DemonstrationImage.WallAngels -> R.drawable.ic_stretch_wall_angels
    DemonstrationImage.ScapulaElevator -> R.drawable.ic_stretch_scapula_elevator
    DemonstrationImage.CalvesWall -> R.drawable.ic_stretch_calves_wall
    DemonstrationImage.Hamstrings -> R.drawable.ic_stretch_hamstrings
    DemonstrationImage.QuadricepsStanding -> R.drawable.ic_stretch_quadriceps_standing
}

private fun formatDuration(d: Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total == 0L -> "—"
        total < 60 -> "${total}m"
        else -> "${total / 60}h ${total % 60}m"
    }
}
