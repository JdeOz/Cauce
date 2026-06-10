package com.tioben08.cue

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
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
                    // Hooks de navegación: rellenarán cuando US3/US5 estén implementadas.
                    // Por ahora son no-ops; cuando estén las pantallas Lista y Día,
                    // se conectan al NavBackStack adecuado.
                    onOpenRoutineList = {},
                    onOpenDayTimeline = {},
                    onOpenActiveRoutine = {},
                )
            }
        },
    )
}
