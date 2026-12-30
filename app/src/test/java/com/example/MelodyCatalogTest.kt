package com.example

import com.example.engine.MelodyCatalog
import com.example.model.AlarmMelody
import com.example.model.MelodyTuningMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyCatalogTest {

    @Test
    fun strictBandAt3250HzKeepsAllMelodiesWithin3000To3500Hz() {
        val centerHz = 3250
        AlarmMelody.entries.forEach { melody ->
            val (minHz, maxHz) = MelodyCatalog.computeEffectiveRangeHz(
                melody = melody,
                centerHz = centerHz,
                tuningMode = MelodyTuningMode.STRICT_BAND
            )
            assertTrue(
                "Expected minHz >= 3000 for $melody, got $minHz",
                minHz in 3000..3500
            )
            assertTrue(
                "Expected maxHz <= 3500 for $melody, got $maxHz",
                maxHz in 3000..3500
            )
            assertTrue(
                "Expected minHz <= maxHz for $melody, got $minHz..$maxHz",
                minHz <= maxHz
            )
        }
    }

    @Test
    fun musicalCenteredModeProducesWiderRangeThanStrictBandForOdeToJoy() {
        val (strictMin, strictMax) = MelodyCatalog.computeEffectiveRangeHz(
            melody = AlarmMelody.ODE_TO_JOY,
            centerHz = 3250,
            tuningMode = MelodyTuningMode.STRICT_BAND
        )
        val (musicalMin, musicalMax) = MelodyCatalog.computeEffectiveRangeHz(
            melody = AlarmMelody.ODE_TO_JOY,
            centerHz = 3250,
            tuningMode = MelodyTuningMode.MUSICAL_CENTERED
        )
        assertEquals(3000, strictMin)
        assertEquals(3500, strictMax)
        assertTrue(
            "Expected musical range ($musicalMin..$musicalMax) to exceed strict 500 Hz span",
            (musicalMax - musicalMin) > (strictMax - strictMin)
        )
    }

    @Test
    fun classicPulseMatchesExactCenterFrequency() {
        val (minHz, maxHz) = MelodyCatalog.computeEffectiveRangeHz(
            melody = AlarmMelody.CLASSIC_PULSE,
            centerHz = 3250,
            tuningMode = MelodyTuningMode.MUSICAL_CENTERED
        )
        assertEquals(3250, minHz)
        assertEquals(3250, maxHz)
    }
}
