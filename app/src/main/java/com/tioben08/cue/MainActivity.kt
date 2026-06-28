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
import androidx.compose.ui.Modifier
import com.tioben08.cue.domain.qr.QrScanner
import com.tioben08.cue.presentation.onboarding.OnboardingFlow
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var qrScanner: QrScanner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CueTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Root(viewModel = viewModel, qrScanner = qrScanner)
                }
            }
        }
    }
}

@Composable
private fun Root(viewModel: MainViewModel, qrScanner: QrScanner) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

    when (onboardingCompleted) {
        null -> {
            // Carga inicial — pantalla en blanco breve.
        }
        false -> {
            OnboardingFlow(
                modifier = Modifier.safeDrawingPadding(),
                onComplete = { /* el observe del Flow recargará a MainNavigation */ },
            )
        }
        true -> {
            MainNavigation(qrScanner = qrScanner)
        }
    }
}
