package com.tioben08.cue.presentation.routine.day

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tioben08.cue.R
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.routine.RoutineId
import com.tioben08.cue.domain.usecases.GetEnabledRoutinesForTodayUseCase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayTimelineScreen(
    onBack: () -> Unit,
    onOpenRoutine: (RoutineId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DayTimelineViewModel = hiltViewModel(),
) {
    val snapshot by viewModel.snapshot.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.day_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("‹", style = MaterialTheme.typography.headlineMedium)
                    }
                },
            )
        },
    ) { padding ->
        DayTimelineContent(
            snapshot = snapshot,
            onOpenRoutine = onOpenRoutine,
            padding = padding,
        )
    }
}

@Composable
fun DayTimelineContent(
    snapshot: GetEnabledRoutinesForTodayUseCase.DaySnapshot,
    onOpenRoutine: (RoutineId) -> Unit,
    padding: PaddingValues,
) {
    val routines = snapshot.routines
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        val nowInsertIndex = routines.indexOfFirst {
            it.triggerTime.minutesFromMidnight > snapshot.nowMinutesFromMidnight
        }.let { if (it == -1) routines.size else it }

        routines.forEachIndexed { idx, routine ->
            if (idx == nowInsertIndex) NowMarker()
            TimelineRoutineRow(
                routine = routine,
                onClick = { onOpenRoutine(routine.id) },
            )
        }
        if (nowInsertIndex == routines.size) NowMarker()
    }
}

@Composable
private fun TimelineRoutineRow(routine: Routine, onClick: () -> Unit) {
    val totalMinutes = routine.totalDuration.toMinutes().toInt().coerceAtLeast(15)
    val heightDp = ((totalMinutes / 15) * 12).coerceAtLeast(48).dp // 12dp por bloque de 15min

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = routine.triggerTime.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Spacer(Modifier.width(12.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            onClick = onClick,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "${routine.stepCount} pasos · ${formatDuration(routine.totalDuration)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun NowMarker() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(56.dp))
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape),
        ) {
            Surface(color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxSize()) {}
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.day_now_marker),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun formatDuration(d: java.time.Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total == 0L -> "—"
        total < 60 -> "${total}m"
        else -> "${total / 60}h ${total % 60}m"
    }
}
