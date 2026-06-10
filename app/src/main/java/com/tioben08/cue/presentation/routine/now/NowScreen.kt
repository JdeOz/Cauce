package com.tioben08.cue.presentation.routine.now

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tioben08.cue.R
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.usecases.NowState

@Composable
fun NowScreen(
    onOpenRoutineList: () -> Unit,
    onOpenDayTimeline: () -> Unit,
    onOpenActiveRoutine: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    NowScreenContent(
        state = state,
        onOpenRoutineList = onOpenRoutineList,
        onOpenDayTimeline = onOpenDayTimeline,
        onOpenActiveRoutine = onOpenActiveRoutine,
        modifier = modifier,
    )
}

/** Composable separado para tests (no requiere Hilt). */
@Composable
fun NowScreenContent(
    state: NowUiState,
    onOpenRoutineList: () -> Unit,
    onOpenDayTimeline: () -> Unit,
    onOpenActiveRoutine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp)) {
        when (state) {
            NowUiState.Loading -> Box(Modifier.fillMaxSize())
            is NowUiState.Ready -> when (val s = state.state) {
                is NowState.RoutineActive -> ActiveRoutineContent(
                    state = s,
                    onOpenActiveRoutine = onOpenActiveRoutine,
                )
                is NowState.FreeTime -> FreeTimeContent(
                    state = s,
                    onOpenList = onOpenRoutineList,
                    onOpenDay = onOpenDayTimeline,
                )
                is NowState.DayComplete -> DayCompleteContent(
                    state = s,
                    onOpenList = onOpenRoutineList,
                    onOpenDay = onOpenDayTimeline,
                )
                NowState.NoEnabledRoutines -> NoEnabledRoutinesContent(
                    onOpenList = onOpenRoutineList,
                )
            }
        }
    }
}

@Composable
private fun ActiveRoutineContent(
    state: NowState.RoutineActive,
    onOpenActiveRoutine: () -> Unit,
) {
    val snapshot = state.snapshot
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = snapshot.routine.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.step_indicator,
                snapshot.currentStepOrder,
                snapshot.totalSteps,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = snapshot.currentStep.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onOpenActiveRoutine) {
            Text(stringResource(R.string.step_action_done))
        }
    }
}

@Composable
private fun FreeTimeContent(
    state: NowState.FreeTime,
    onOpenList: () -> Unit,
    onOpenDay: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = stringResource(R.string.now_free_time),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Light,
            )
            Spacer(Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.now_next_today),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            state.upcomingToday.forEach { routine ->
                UpcomingRoutineRow(routine)
                Spacer(Modifier.height(8.dp))
            }
        }
        BottomActions(onOpenList = onOpenList, onOpenDay = onOpenDay)
    }
}

@Composable
private fun DayCompleteContent(
    state: NowState.DayComplete,
    onOpenList: () -> Unit,
    onOpenDay: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = stringResource(R.string.now_day_complete),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Light,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(
                    R.string.now_next_tomorrow,
                    state.nextTomorrow.name,
                    state.nextTomorrow.triggerTime.toString(),
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BottomActions(onOpenList = onOpenList, onOpenDay = onOpenDay)
    }
}

@Composable
private fun NoEnabledRoutinesContent(onOpenList: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.now_no_routines_active),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.now_no_routines_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onOpenList) {
            Text(stringResource(R.string.now_view_all_routines))
        }
    }
}

@Composable
private fun UpcomingRoutineRow(routine: Routine) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = routine.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = routine.triggerTime.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BottomActions(onOpenList: () -> Unit, onOpenDay: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        OutlinedButton(onClick = onOpenList) {
            Text(stringResource(R.string.now_view_all_routines))
        }
        OutlinedButton(onClick = onOpenDay) {
            Text(stringResource(R.string.now_view_day))
        }
    }
}
