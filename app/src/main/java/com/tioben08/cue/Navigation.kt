package com.tioben08.cue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.tioben08.cue.presentation.routine.list.RoutineListScreen
import com.tioben08.cue.presentation.routine.now.NowScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                NowScreen(
                    modifier = Modifier.safeDrawingPadding(),
                    onOpenRoutineList = { backStack.add(RoutineList) },
                    onOpenDayTimeline = { backStack.add(DayTimeline) },
                    // Cuando hay rutina activa, abrir vuelve a la full-screen.
                    // Por ahora no-op; cuando llegue el wiring vía PendingIntent
                    // desde la notif persistente, este botón la relanzará.
                    onOpenActiveRoutine = {},
                )
            }
            entry<RoutineList> {
                RoutineListScreen(
                    modifier = Modifier.safeDrawingPadding(),
                    onOpenDetail = { id -> backStack.add(RoutineDetail(id.value)) },
                )
            }
            entry<RoutineDetail> { key ->
                // T088-T089 (US6): RoutineDetailScreen — placeholder por ahora.
                PlaceholderEntry(label = "Detalle rutina #${key.routineId}")
            }
            entry<DayTimeline> {
                // T085 (US5): DayTimelineScreen — placeholder por ahora.
                PlaceholderEntry(label = "Vista del día completo")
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
