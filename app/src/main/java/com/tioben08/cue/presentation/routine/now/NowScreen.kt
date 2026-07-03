package com.tioben08.cue.presentation.routine.now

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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tioben08.cue.R
import com.tioben08.cue.domain.execution.ActiveExecutionSnapshot
import com.tioben08.cue.domain.routine.Routine
import com.tioben08.cue.domain.usecases.NowState
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowScreen(
    onOpenRoutineList: () -> Unit,
    onOpenDayTimeline: () -> Unit,
    onOpenActiveRoutine: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Normal,
                    )
                },
                actions = {
                    IconButton(onClick = onOpenDayTimeline) {
                        Icon(Icons.Filled.CalendarViewDay, contentDescription = stringResource(R.string.now_view_day))
                    }
                    IconButton(onClick = onOpenRoutineList) {
                        Icon(Icons.Filled.FormatListBulleted, contentDescription = stringResource(R.string.now_view_all_routines))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        NowScreenContent(
            state = state,
            onOpenRoutineList = onOpenRoutineList,
            onOpenDayTimeline = onOpenDayTimeline,
            onOpenActiveRoutine = onOpenActiveRoutine,
            paddingValues = padding,
        )
    }
}

@Composable
fun NowScreenContent(
    state: NowUiState,
    onOpenRoutineList: () -> Unit,
    onOpenDayTimeline: () -> Unit,
    onOpenActiveRoutine: () -> Unit,
    paddingValues: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
    ) {
        // T049: banner "Alarma sonando" — aparece solo si el AlarmRingService
        // está corriendo. Salvaguarda contra notif+activity cerradas.
        AlarmSoundingBanner()
        // Feature 004: tarjeta del despertador siempre visible arriba.
        com.tioben08.cue.presentation.wakeup.WakeUpAlarmCard()
        Spacer(Modifier.height(12.dp))
        when (state) {
            NowUiState.Loading -> Spacer(Modifier.fillMaxSize())
            is NowUiState.Ready -> when (val s = state.state) {
                is NowState.RoutineActive -> ActiveContent(
                    snapshot = s.snapshot,
                    onOpenActiveRoutine = onOpenActiveRoutine,
                )
                is NowState.FreeTime -> FreeTimeContent(
                    upcoming = s.upcomingToday,
                    onOpenList = onOpenRoutineList,
                    onOpenDay = onOpenDayTimeline,
                )
                is NowState.DayComplete -> DayCompleteContent(
                    nextTomorrow = s.nextTomorrow,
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
private fun ActiveContent(
    snapshot: ActiveExecutionSnapshot,
    onOpenActiveRoutine: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        // Chip de rutina activa
        Row(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = snapshot.routine.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Encabezado "AHORA TOCA"
        Text(
            text = "AHORA TOCA",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Text(
            text = snapshot.currentStep.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.height(22.dp))

        // Indicador de progreso segmentado
        SegmentedProgress(
            current = snapshot.currentStepOrder,
            total = snapshot.totalSteps,
        )

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = onOpenActiveRoutine,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(Icons.Filled.OpenInFull, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("Abrir en pantalla completa", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun FreeTimeContent(
    upcoming: List<Routine>,
    onOpenList: () -> Unit,
    onOpenDay: () -> Unit,
) {
    // Hero card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.now_free_time),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "No hay nada en curso. Es tuyo.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    if (upcoming.isNotEmpty()) {
        val next = upcoming.first()
        val later = upcoming.drop(1).take(2)

        SectionLabel(
            text = "PRÓXIMA RUTINA",
            modifier = Modifier.padding(top = 28.dp, bottom = 12.dp, start = 4.dp),
        )
        NextRoutineCard(routine = next, onClick = onOpenList)

        if (later.isNotEmpty()) {
            SectionLabel(
                text = "MÁS TARDE HOY",
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp, start = 4.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                later.forEach { routine ->
                    LaterRoutineCard(routine = routine, onClick = onOpenList)
                }
            }
        }
    }

    Spacer(Modifier.height(32.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onOpenList,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(999.dp),
        ) {
            Icon(Icons.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.now_view_all_routines))
        }
        TextButton(
            onClick = onOpenDay,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Filled.CalendarViewDay, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.now_view_day))
        }
    }
}

@Composable
private fun DayCompleteContent(
    nextTomorrow: Routine,
    onOpenList: () -> Unit,
    onOpenDay: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Bedtime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Ya terminaste por hoy",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Descansa. Mañana seguimos con ${nextTomorrow.name} a las ${nextTomorrow.triggerTime}.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    Spacer(Modifier.height(48.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onOpenList,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(999.dp),
        ) {
            Icon(Icons.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.now_view_all_routines))
        }
        TextButton(onClick = onOpenDay, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Filled.CalendarViewDay, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.now_view_day))
        }
    }
}

@Composable
private fun NoEnabledRoutinesContent(onOpenList: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.now_no_routines_active),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.now_no_routines_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        OutlinedButton(
            onClick = onOpenList,
            shape = RoundedCornerShape(999.dp),
        ) {
            Icon(Icons.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.now_view_all_routines))
        }
    }
}

@Composable
private fun NextRoutineCard(routine: Routine, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconForRoutine(routine),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${routine.stepCount} pasos · ${formatDur(routine.totalDuration)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = routine.triggerTime.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun LaterRoutineCard(routine: Routine, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconForRoutine(routine),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.fillMaxWidth().padding(end = 8.dp)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${routine.triggerTime} · ${routine.stepCount} pasos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
fun SegmentedProgress(current: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (i in 1..total) {
            val color = if (i <= current) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .weight(1f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

/** Mapeo de rutina a un icono ilustrativo (no parte del dominio). */
fun iconForRoutine(routine: Routine): ImageVector = when (routine.id.value) {
    1L -> Icons.Filled.WbSunny
    2L -> Icons.Filled.Schedule
    3L -> Icons.Filled.SelfImprovement
    4L -> Icons.Filled.WbSunny
    5L -> Icons.Filled.Bedtime
    else -> Icons.Filled.Check
}

private fun formatDur(d: Duration): String {
    val total = maxOf(0L, d.toMinutes())
    return when {
        total == 0L -> "—"
        total < 60 -> "${total} min"
        total % 60 == 0L -> "${total / 60} h"
        else -> "${total / 60} h ${total % 60} m"
    }
}

// Helper imports
@Suppress("unused") private val _refIcons = Icons.Filled.Snooze to Icons.Filled.SkipNext
@Suppress("unused") private val _refSp = 14.sp
