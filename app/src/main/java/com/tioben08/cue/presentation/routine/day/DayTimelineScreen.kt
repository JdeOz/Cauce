package com.tioben08.cue.presentation.routine.day

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.tioben08.cue.presentation.routine.now.iconForRoutine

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
                title = {
                    Text(
                        stringResource(R.string.day_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Normal,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        DayTimelineContent(snapshot = snapshot, onOpenRoutine = onOpenRoutine, padding = padding)
    }
}

@Composable
fun DayTimelineContent(
    snapshot: GetEnabledRoutinesForTodayUseCase.DaySnapshot,
    onOpenRoutine: (RoutineId) -> Unit,
    padding: PaddingValues,
) {
    val routines = snapshot.routines
    val nowMin = snapshot.nowMinutesFromMidnight

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
    ) {
        val nowInsertIndex = routines.indexOfFirst { it.triggerTime.minutesFromMidnight > nowMin }
            .let { if (it == -1) routines.size else it }

        routines.forEachIndexed { idx, routine ->
            if (idx == nowInsertIndex) NowDivider()
            TimelineEntry(
                routine = routine,
                isPast = routine.triggerTime.minutesFromMidnight <= nowMin,
                onClick = { onOpenRoutine(routine.id) },
            )
            if (idx < routines.size - 1) Spacer(Modifier.height(12.dp))
        }
        if (nowInsertIndex == routines.size) {
            Spacer(Modifier.height(12.dp))
            NowDivider()
        }
    }
}

@Composable
private fun TimelineEntry(
    routine: Routine,
    isPast: Boolean,
    onClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        // Carril de hora (izquierda)
        Column(
            modifier = Modifier.width(60.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = routine.triggerTime.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.width(14.dp))
        // Indicador a la izquierda del card
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPast) MaterialTheme.colorScheme.outlineVariant
                        else MaterialTheme.colorScheme.primary,
                    ),
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(50.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
        Spacer(Modifier.width(14.dp))

        // Card de la rutina
        Surface(
            modifier = Modifier.weight(1f),
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = if (isPast) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = iconForRoutine(routine),
                    contentDescription = null,
                    tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "${routine.stepCount} pasos · ${formatDuration(routine.totalDuration)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun NowDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(60.dp))
        Spacer(Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .height(2.dp)
                .weight(1f)
                .background(MaterialTheme.colorScheme.error),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.day_now_marker),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun formatDuration(d: java.time.Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total == 0L -> "—"
        total < 60 -> "${total}m"
        total % 60 == 0L -> "${total / 60}h"
        else -> "${total / 60}h ${total % 60}m"
    }
}
