package com.tioben08.cue.presentation.routine.run

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tioben08.cue.core.installAntiSkipReLaunch
import com.tioben08.cue.domain.usecases.ValidateQrAttemptUseCase
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Pantalla full-screen de "Rutina en ejecución" (T044, FR-007/FR-010).
 *
 * - `showWhenLocked` + `turnScreenOn` (en manifest) hacen que aparezca sobre
 *   el lock screen y enciendan la pantalla apagada.
 * - El botón "back" del dispositivo NO cierra la rutina: la minimiza a
 *   background (FR-026a). La notif persistente del foreground service queda
 *   como ancla para volver tocándola.
 */
@AndroidEntryPoint
class RoutineRunActivity : ComponentActivity() {

    private val viewModel: RoutineRunViewModel by viewModels()

    @Inject lateinit var validateQrUseCase: ValidateQrAttemptUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // T050 — anti-skip: mientras el FGS de la rutina siga vivo, si el
        // user cierra la activity (back/home/swipe), se relanza sola.
        installAntiSkipReLaunch()

        // Back → minimizar (no finish).
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                moveTaskToBack(true)
            }
        })

        setContent {
            CueTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    val event by viewModel.events.collectAsState()

                    LaunchedEffect(event) {
                        when (event) {
                            is RoutineRunEvent.PostponedAndShouldMinimize -> {
                                viewModel.consumeEvent()
                                moveTaskToBack(true)
                            }
                            null -> Unit
                        }
                    }

                    // Si llegamos a Idle (no hay rutina activa) cerramos la activity.
                    LaunchedEffect(state) {
                        if (state is RoutineRunUiState.Idle) finish()
                    }

                    RoutineRunScreen(
                        state = state,
                        onAdvance = viewModel::onAdvanceStep,
                        onSkip = viewModel::onSkipStep,
                        onPostpone = viewModel::onPostponeStep,
                        onCloseCompleted = {
                            viewModel.dismissCompletedOverlay()
                            finish()
                        },
                        validateQrUseCase = validateQrUseCase,
                        onEmergencyDismiss = viewModel::onEmergencyDismiss,
                        onMinimize = { moveTaskToBack(true) },
                    )
                }
            }
        }
    }
}
