package com.tioben08.cue.presentation.wakeup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tioben08.cue.core.installAntiSkipReLaunch
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Feature 004 — Pantalla full-screen para la etapa 1 del despertador.
 *
 * Audio + vibración + full-screen sobre lock. Solo un botón "Apagar".
 * NO hay botón de posponer ni de QR — el "posponer" implícito es ignorar
 * y esperar la etapa 2 que sí pedirá QR.
 *
 * Al apagar, la etapa 2 SIGUE programada y disparará a su hora.
 */
@AndroidEntryPoint
class WakeUpStageOneActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // T050 — anti-skip: si el user minimiza (back/home/swipe) y el FGS
        // sigue vivo, la activity se relanza automáticamente vía el FGS.
        installAntiSkipReLaunch()

        // Back NO cierra — minimiza. El user tiene que tocar "Apagar".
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Despertador",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Hora de despertar",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "En 15 min sonará la alarma con QR.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = { dismissAndFinish() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = "Apagar",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun dismissAndFinish() {
        // Envía ACTION_DISMISS al service: apaga audio, vibración, wakelock,
        // cierra FGS. La etapa 2 SIGUE programada en AlarmManager.
        val dismissIntent = Intent(this, AlarmRingService::class.java).apply {
            action = AlarmActions.ACTION_DISMISS
        }
        runCatching { startService(dismissIntent) }
        finish()
    }
}
