package com.tioben08.cue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tioben08.cue.presentation.onboarding.OnboardingFlow
import com.tioben08.cue.presentation.permissions.HyperOsPermissionsScreen
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CueTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Root(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun Root(viewModel: MainViewModel) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
    var showHyperOsChecklist by remember { mutableStateOf(false) }

    when (onboardingCompleted) {
        null -> {
            // Carga inicial — pantalla en blanco breve.
        }
        false -> {
            if (showHyperOsChecklist) {
                HyperOsPermissionsScreen()
                // Nota: cuando HyperOsPermissionsScreen termine (back o tap aceptar),
                // volvemos al onboarding. Aquí no hay back handling explícito —
                // el usuario puede usar gesto back del sistema para cerrar el checklist.
            } else {
                OnboardingFlow(
                    modifier = Modifier.safeDrawingPadding(),
                    onOpenHyperOsChecklist = { showHyperOsChecklist = true },
                    onComplete = { /* el observe del Flow recargará a MainNavigation */ },
                )
            }
        }
        true -> {
            MainNavigation()
        }
    }
}
