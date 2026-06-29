package com.tioben08.cue

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.tioben08.cue.presentation.routine.day.DayTimelineScreen
import com.tioben08.cue.presentation.routine.detail.RoutineDetailScreen
import com.tioben08.cue.presentation.routine.list.RoutineListScreen
import com.tioben08.cue.presentation.routine.now.NowScreen
import com.tioben08.cue.presentation.routine.run.RoutineRunActivity

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)
    val context = LocalContext.current

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                NowScreen(
                    modifier = Modifier.safeDrawingPadding(),
                    onOpenRoutineList = { backStack.add(RoutineList) },
                    onOpenDayTimeline = { backStack.add(DayTimeline) },
                    onOpenActiveRoutine = {
                        // Relanza la activity full-screen de la rutina activa.
                        // Si no hay rutina Running, RoutineRunActivity detecta
                        // state=Idle y se cierra solo.
                        context.startActivity(
                            Intent(context, RoutineRunActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            }
                        )
                    },
                )
            }
            entry<RoutineList> {
                RoutineListScreen(
                    modifier = Modifier.safeDrawingPadding(),
                    onOpenDetail = { id -> backStack.add(RoutineDetail(id.value)) },
                )
            }
            entry<RoutineDetail> { entry ->
                RoutineDetailScreen(
                    routineId = entry.routineId,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
            entry<DayTimeline> {
                DayTimelineScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenRoutine = { id -> backStack.add(RoutineDetail(id.value)) },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
        },
    )
}

@Composable
private fun PlaceholderEntry(label: String) {
    Box(
        modifier = Modifier
            .safeDrawingPadding()
            .fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(label)
    }
}
