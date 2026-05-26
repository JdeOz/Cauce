package com.tioben08.cue.presentation.alarm.ring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.tioben08.cue.domain.alarm.DismissMethod
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

data class AlarmRingUiState(
    val label: String,
    val dismissMethod: DismissMethod,
)

@Composable
fun AlarmRingScreen(state: AlarmRingUiState, onDismiss: (DismissMethod) -> Unit) {
    val formatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1.seconds)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = now.format(formatter),
                color = Color.White,
                fontSize = 96.sp,
                fontWeight = FontWeight.Light,
            )
            Text(
                text = state.label,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(48.dp))
            DismissComposable(
                method = state.dismissMethod,
                onCompleted = { onDismiss(state.dismissMethod) },
            )
        }
    }
}
