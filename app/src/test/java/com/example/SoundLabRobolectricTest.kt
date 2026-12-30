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
    fun `navigate to sound lab and exercise frequency, melodies, tuning, sound, vibration, and profile controls`() {
        composeRule.waitForIdle()

        // Navigate to Laboratorio tab
        composeRule.onNodeWithTag("nav_tab_sound_lab").performClick()
        composeRule.waitForIdle()

        // Verify Lab header and default 3250 Hz (3000-3500 Hz zone) are visible
        composeRule.onNodeWithText("Laboratorio Hz y Vibración").assertIsDisplayed()
        composeRule.onNodeWithText("3250 Hz").assertIsDisplayed()

        // Switch tuning mode to STRICT_BAND at 3250 Hz and verify strict 3000-3500 Hz range badge
        composeRule.onNodeWithTag("tuning_mode_STRICT_BAND").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lab_effective_range_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("3000 – 3500 Hz").performScrollTo().assertIsDisplayed()

        // Select Morning Birds and Christmas Jingle Bells melodies
        composeRule.onNodeWithTag("melody_option_MORNING_BIRDS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("melody_option_JINGLE_BELLS").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tap 1 kHz preset and verify readout updates to 1000 Hz
        composeRule.onNodeWithTag("freq_preset_1000").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1000 Hz").performScrollTo().assertIsDisplayed()

        // Tap +50 fine stepper and verify readout updates to 1050 Hz
        composeRule.onNodeWithTag("freq_step_50").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1050 Hz").performScrollTo().assertIsDisplayed()

        // Toggle live sound preview ON and OFF
        composeRule.onNodeWithTag("lab_toggle_sound_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Detener sonido").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("lab_toggle_sound_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Probar sonido en vivo").performScrollTo().assertIsDisplayed()

        // Switch waveform to MODULATED_SWEEP and verify secondary slider appears
        composeRule.onNodeWithTag("waveform_option_MODULATED_SWEEP").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("secondary_frequency_slider").performScrollTo().assertIsDisplayed()

        // Toggle vibration preview ON and OFF
        composeRule.onNodeWithTag("lab_toggle_vibration_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Detener vibración").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("lab_toggle_vibration_button").performClick()
        composeRule.waitForIdle()

        // Toggle 30-second auto-escalation switch
        composeRule.onNodeWithTag("lab_escalate_30s_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Save custom profile
        composeRule.onNodeWithTag("save_lab_profile_button").performScrollTo().performClick()
        composeRule.waitForIdle()
    }
}
