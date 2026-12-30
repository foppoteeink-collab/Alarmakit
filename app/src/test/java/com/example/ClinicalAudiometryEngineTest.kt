package com.example

import com.example.engine.ClinicalAudiogram
import com.example.engine.ClinicalAudiometryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicalAudiometryEngineTest {

    @Test
    fun asymmetricalModerateSevereAudiogramRecommendsSpeakerOptimalBandAndHighPower() {
        val audiogram = ClinicalAudiogram(
            rightEarDb = mapOf(
                250 to 60, 500 to 75, 1000 to 75, 2000 to 65,
                3000 to 75, 4000 to 75, 6000 to 70, 8000 to 55
            ),
            leftEarDb = mapOf(
                250 to 55, 500 to 60, 1000 to 68, 2000 to 65,
                3000 to 65, 4000 to 70, 6000 to 65, 8000 to 70
            ),
            rightBoneLowDb = 35
        )

        val rec = ClinicalAudiometryEngine.computeOptimalProfile(audiogram)

        assertTrue("Expected OI PTA ~64 dB, got ${rec.leftPtaDb}", rec.leftPtaDb in 63..66)
        assertTrue("Expected OD PTA ~72 dB, got ${rec.rightPtaDb}", rec.rightPtaDb in 70..75)
        assertTrue("Expected speaker-compensated primaryHz in 2000..3500 Hz, got ${rec.primaryHz}", rec.primaryHz in 2000..3500)
        assertTrue("Expected highPowerBoost enabled for 65 dB threshold", rec.highPowerBoost)
        assertTrue("Expected strong bone conduction detected", rec.hasStrongBoneConduction)
        assertTrue("Expected strong vibration reinforcement", rec.recommendStrongVibration)
        assertFalse("Should not be deaf-only mode when thresholds are 65 dB", rec.isDeafOptimized)
        assertEquals(6000, rec.secondaryHz)
    }

    @Test
    fun profoundLossActivatesDeafOptimizedMode() {
        val profound = ClinicalAudiogram(
            rightEarDb = mapOf(250 to 95, 500 to 100, 1000 to 105, 2000 to 110, 3000 to 110, 4000 to 115, 6000 to 120, 8000 to 120),
            leftEarDb = mapOf(250 to 90, 500 to 95, 1000 to 100, 2000 to 105, 3000 to 110, 4000 to 110, 6000 to 115, 8000 to 120)
        )

        val rec = ClinicalAudiometryEngine.computeOptimalProfile(profound)
        assertTrue(rec.isDeafOptimized)
        assertTrue(rec.highPowerBoost)
        assertTrue(rec.recommendStrongVibration)
    }
}
