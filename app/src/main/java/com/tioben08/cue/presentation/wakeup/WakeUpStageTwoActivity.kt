package com.tioben08.cue.presentation.wakeup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.tioben08.cue.core.installAntiSkipReLaunch
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.domain.usecases.ValidateQrAttemptUseCase
import com.tioben08.cue.domain.wakeup.WakeUpAlarmRepository
import com.tioben08.cue.presentation.routine.run.dismiss.QrDismissComposable
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Pantalla full-screen del despertador etapa 2 (feature 004).
 *
 * Reusa el `QrDismissComposable` de feature 003 (mismo visor + validación
 * + timer 60s + emergencia). NO usa `RoutineRunActivity` ni
 * `RoutineRunViewModel` porque el despertador no es un Routine — no tiene
 * pasos, no entra en `ExecutionRepository`.
 *
 * Al escanear QR válido o emergencia, silencia el cue y se cierra.
 */
@AndroidEntryPoint
class WakeUpStageTwoActivity : ComponentActivity() {

    @Inject lateinit var wakeUpAlarmRepository: WakeUpAlarmRepository
    @Inject lateinit var validateQrUseCase: ValidateQrAttemptUseCase

    private val expectedPayloadFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // T050 — anti-skip: si el user minimiza y el FGS sigue vivo, la
        // activity se relanza automáticamente. Sin salida sin QR (o emergencia).
        installAntiSkipReLaunch()

        // Back → minimizar (no finish). El usuario tiene que escanear o
        // dar emergencia para cerrar de verdad.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                moveTaskToBack(true)
            }
        })

        // Cargar el payload del despertador asíncrono.
        lifecycleScope.launch {
            expectedPayloadFlow.value = wakeUpAlarmRepository.get().qrPayload
        }

        setContent {
            CueTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val payload by expectedPayloadFlow.collectAsState()
                    val current = payload

                    // Si no hay payload (despertador deshabilitado entre disparo
                    // y apertura de la activity), cerramos.
                    LaunchedEffect(current) {
                        if (current == null) {
                            // Esperar un tick — puede ser que aún se está cargando.
                        }
                    }

                    if (current != null) {
                        QrDismissComposable(
                            expectedPayload = current,
                            routineName = "Despertador",
                            currentStepTitle = "Es hora de levantarte",
                            validateUseCase = validateQrUseCase,
                            onDismissed = { dismissAndFinish() },
                            onEmergencyDismiss = { dismissAndFinish() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    private fun dismissAndFinish() {
        // Envía ACTION_DISMISS al service (apaga audio + libera wakelock + cierra FGS).
        val dismissIntent = Intent(this, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_DISMISS
        }
        runCatching { startService(dismissIntent) }
        finish()
    }
}
