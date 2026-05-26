package com.tioben08.cue.presentation.alarm.ring

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tioben08.cue.domain.alarm.DismissMethod
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmRingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displays_label_and_aceptar_button() {
        composeRule.setContent {
            AlarmRingScreen(
                state = AlarmRingUiState(
                    label = "Alarma de prueba",
                    dismissMethod = DismissMethod.ButtonTap,
                ),
                onDismiss = {},
            )
        }
        composeRule.onNodeWithText("Alarma de prueba").assertIsDisplayed()
        composeRule.onNodeWithText("Aceptar").assertIsDisplayed()
    }

    @Test
    fun aceptar_button_invokes_dismiss_callback_with_method() {
        var dismissedWith: DismissMethod? = null
        composeRule.setContent {
            AlarmRingScreen(
                state = AlarmRingUiState(
                    label = "Alarma de prueba",
                    dismissMethod = DismissMethod.ButtonTap,
                ),
                onDismiss = { dismissedWith = it },
            )
        }
        composeRule.onNodeWithText("Aceptar").performClick()
        assertTrue(dismissedWith is DismissMethod.ButtonTap)
    }
}
