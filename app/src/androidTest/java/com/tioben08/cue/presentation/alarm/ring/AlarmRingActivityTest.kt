package com.tioben08.cue.presentation.alarm.ring

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests instrumentados de la `AlarmRingActivity` real. Hilt setup vía
 * [com.tioben08.cue.HiltTestRunner] + [HiltAndroidTest].
 *
 * Cubre lo que antes era T024 manual:
 * - Label visible.
 * - Botón "Aceptar" visible y operativo (cierra activity).
 * - Back press NO cierra la activity (FR-017, ADR-011).
 *
 * NO cubre (limitaciones técnicas):
 * - `setShowWhenLocked` / `setTurnScreenOn` runtime flags (no hay getter público
 *   sin reflection; validados por declaración en manifest).
 * - `onStop` relaunch (requiere transición real Activity→Activity con un servicio
 *   vivo en `AlarmRingService.isRunning=true`; validación manual en device, T024).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AlarmRingActivityTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<AlarmRingActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun shows_default_label_and_aceptar_button() {
        composeRule.onNodeWithText("Alarma de prueba").assertIsDisplayed()
        composeRule.onNodeWithText("Aceptar").assertIsDisplayed()
    }

    @Test
    fun back_press_does_not_close_activity() {
        // Invocar el dispatcher directamente evita la dependencia de Espresso con animaciones
        // deshabilitadas (que es requisito de KeyEvent.KEYCODE_BACK via Espresso.pressBack()).
        // El test sigue siendo legítimo: el dispatcher es lo que el sistema invoca cuando el
        // usuario hace back, y nuestro callback (OnBackPressedCallback(true) con no-op) está
        // ahí registrado.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Aceptar").assertIsDisplayed()
        composeRule.onNodeWithText("Alarma de prueba").assertIsDisplayed()
    }

    @Test
    fun aceptar_button_finishes_activity() {
        composeRule.onNodeWithText("Aceptar").performClick()
        composeRule.waitForIdle()
        // Tras finish(), el contenido ya no debería estar en el árbol
        composeRule.onAllNodesWithText("Aceptar").assertCountEquals(0)
    }
}
