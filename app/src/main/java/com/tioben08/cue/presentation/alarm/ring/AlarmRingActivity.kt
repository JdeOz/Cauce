package com.tioben08.cue.presentation.alarm.ring

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.tioben08.cue.data.scheduler.AlarmActions
import com.tioben08.cue.domain.alarm.DismissMethod
import com.tioben08.cue.theme.CueTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    private val viewModel: AlarmRingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val label = intent.getStringExtra(AlarmActions.EXTRA_ALARM_LABEL)
            ?: AlarmActions.DEFAULT_LABEL
        val dismissMethod = parseDismissMethod(
            intent.getStringExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND)
        )
        val state = AlarmRingUiState(label = label, dismissMethod = dismissMethod)

        setContent {
            CueTheme {
                AlarmRingScreen(
                    state = state,
                    onDismiss = { method ->
                        viewModel.onUserDismissed(method)
                        finish()
                    },
                )
            }
        }
    }

    private fun parseDismissMethod(kind: String?): DismissMethod = when (kind) {
        "ButtonTap", null -> DismissMethod.ButtonTap
        else -> DismissMethod.ButtonTap
    }
}
