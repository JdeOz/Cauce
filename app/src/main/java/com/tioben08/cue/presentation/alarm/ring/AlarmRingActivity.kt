package com.tioben08.cue.presentation.alarm.ring

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.tioben08.cue.data.ringer.AlarmRingService
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.domain.alarm.DismissMethod
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    private val viewModel: AlarmRingViewModel by viewModels()

    private var alarmLabel: String = AlarmActions.DEFAULT_LABEL
    private var dismissKind: String = AlarmActions.DEFAULT_DISMISS_METHOD_KIND
    private var userDismissed: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        // Block back: la alarma exige acción explícita del usuario, no se cierra con back.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )

        alarmLabel = intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL)
            ?: AlarmActions.DEFAULT_LABEL
        dismissKind = intent.getStringExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND)
            ?: AlarmActions.DEFAULT_DISMISS_METHOD_KIND

        val state = AlarmRingUiState(
            label = alarmLabel,
            dismissMethod = parseDismissMethod(dismissKind),
        )

        setContent {
            CueTheme {
                AlarmRingScreen(
                    state = state,
                    onDismiss = { method ->
                        userDismissed = true
                        viewModel.onUserDismissed(method)
                        finish()
                    },
                )
            }
        }
    }

    /**
     * Si el usuario manda la activity a background (home, recents) y la alarma sigue activa,
     * re-lanzamos esta activity para que no pueda "escapar" sin dismiss explícito.
     * No aplicamos esto si está siendo destruida por configuration change o por el dismiss.
     */
    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        if (userDismissed) return
        if (!AlarmRingService.isRunning) return

        val relaunchIntent = Intent(applicationContext, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            putExtra(AlarmActions.EXTRA_ALARM_LABEL, alarmLabel)
            putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, dismissKind)
        }
        startActivity(relaunchIntent)
    }

    private fun parseDismissMethod(kind: String): DismissMethod = when (kind) {
        "ButtonTap" -> DismissMethod.ButtonTap
        else -> DismissMethod.ButtonTap
    }
}
