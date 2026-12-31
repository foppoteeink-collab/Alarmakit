package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundLabRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `navigate across organized 4 tabs, docked studio controls, timer, nightstand, and hearing history`() {
        composeRule.waitForIdle()

        // 1. Verify Alarms home screen has compact reliability pill and nightstand shortcut
        composeRule.onNodeWithTag("reliability_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("open_nightstand_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nightstand_clock_text").assertIsDisplayed()
        composeRule.onNodeWithTag("nightstand_exit_button").performClick()
        composeRule.waitForIdle()

        // 2. Navigate to Timer tab and verify presets + always-visible dock
        composeRule.onNodeWithTag("nav_tab_timer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_readout_text").assertIsDisplayed()
        composeRule.onNodeWithTag("timer_preset_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("05:00").assertIsDisplayed()
        composeRule.onNodeWithTag("timer_start_pause_button").assertIsDisplayed()

        // 3. Navigate to Estudio (Sound Lab) and verify always-visible top monitor & bottom dock
        composeRule.onNodeWithTag("nav_tab_sound_lab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3250 Hz").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_toggle_sound_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_toggle_vibration_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_simulate_full_button").assertIsDisplayed()

        // Fine frequency stepper updates pinned header immediately
        composeRule.onNodeWithTag("lab_freq_step_100").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3350 Hz").assertIsDisplayed()

        // Toggle A/B comparison and stop sound via docked button (no scrolling needed!)
        composeRule.onNodeWithTag("lab_ab_compare_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1000 Hz (Normal)").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_toggle_sound_button").performClick()
        composeRule.waitForIdle()

        // Switch to Vibra y Luz sub-tab and toggle 30s escalation
        composeRule.onNodeWithTag("lab_subtab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lab_escalate_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Switch to Perfiles sub-tab and save custom profile
        composeRule.onNodeWithTag("lab_subtab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lab_save_profile_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 4. Navigate to Oído tab and switch across Prueba, Audiometría IA, and Historial
        composeRule.onNodeWithTag("nav_tab_calibration").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_calibration_button").assertIsDisplayed()

        composeRule.onNodeWithTag("calibration_subtab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clinical_save_profile_button").assertIsDisplayed()

        composeRule.onNodeWithTag("calibration_subtab_2").performClick()
        composeRule.waitForIdle()
    }
}
