package com.tioben08.cue.presentation.permissions

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tioben08.cue.domain.permissions.HyperOsPermissionsState
import com.tioben08.cue.domain.permissions.MissingPermission
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HyperOsPermissionsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val allUnverifiable = MissingPermission.entries.filter {
        it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE
    }
    private val allVerifiable = MissingPermission.entries.filter {
        it.severity == MissingPermission.Severity.CRITICAL
    }

    @Test
    fun shows_only_missing_verifiable_items() {
        val state = HyperOsPermissionsState(
            verifiable = allVerifiable.associateWith { true }.toMutableMap().apply {
                this[MissingPermission.OVERLAY] = false
                this[MissingPermission.EXACT_ALARM] = false
            },
            acknowledgedUnverifiable = allUnverifiable.toSet(),
        )
        composeRule.setContent {
            HyperOsPermissionsContent(
                state = state,
                paddingValues = androidx.compose.foundation.layout.PaddingValues(),
                onGrantClick = {},
                onAcknowledgeClick = {},
            )
        }
        composeRule.onNodeWithText(MissingPermission.OVERLAY.displayName).assertIsDisplayed()
        composeRule.onNodeWithText(MissingPermission.EXACT_ALARM.displayName).assertIsDisplayed()
        composeRule.onAllNodesWithText(MissingPermission.BATTERY_OPTIMIZATION.displayName)
            .assertCountEquals(0)
    }

    @Test
    fun shows_unverifiable_items_with_two_buttons() {
        val state = HyperOsPermissionsState(
            verifiable = allVerifiable.associateWith { true },
            acknowledgedUnverifiable = emptySet(),
        )
        composeRule.setContent {
            HyperOsPermissionsContent(
                state = state,
                paddingValues = androidx.compose.foundation.layout.PaddingValues(),
                onGrantClick = {},
                onAcknowledgeClick = {},
            )
        }
        composeRule.onNodeWithText(MissingPermission.AUTOSTART_HYPEROS.displayName).assertIsDisplayed()
        composeRule.onAllNodesWithText("Abrir Ajustes").assertCountEquals(allUnverifiable.size)
        composeRule.onAllNodesWithText("Ya lo hice").assertCountEquals(allUnverifiable.size)
    }

    @Test
    fun grant_button_for_verifiable_invokes_callback_with_correct_permission() {
        var grantedFor: MissingPermission? = null
        val state = HyperOsPermissionsState(
            verifiable = mapOf(MissingPermission.OVERLAY to false) +
                allVerifiable.filter { it != MissingPermission.OVERLAY }.associateWith { true },
            acknowledgedUnverifiable = allUnverifiable.toSet(),
        )
        composeRule.setContent {
            HyperOsPermissionsContent(
                state = state,
                paddingValues = androidx.compose.foundation.layout.PaddingValues(),
                onGrantClick = { grantedFor = it },
                onAcknowledgeClick = {},
            )
        }
        composeRule.onNodeWithText("Conceder").performClick()
        assertEquals(MissingPermission.OVERLAY, grantedFor)
    }

    @Test
    fun acknowledge_button_invokes_callback_with_correct_permission() {
        var acknowledgedFor: MissingPermission? = null
        val state = HyperOsPermissionsState(
            verifiable = allVerifiable.associateWith { true },
            acknowledgedUnverifiable = allUnverifiable.toSet() - MissingPermission.AUTOSTART_HYPEROS,
        )
        composeRule.setContent {
            HyperOsPermissionsContent(
                state = state,
                paddingValues = androidx.compose.foundation.layout.PaddingValues(),
                onGrantClick = {},
                onAcknowledgeClick = { acknowledgedFor = it },
            )
        }
        composeRule.onNodeWithText("Ya lo hice").performClick()
        assertEquals(MissingPermission.AUTOSTART_HYPEROS, acknowledgedFor)
    }
}
