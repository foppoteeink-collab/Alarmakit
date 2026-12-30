package com.example.engine

import com.example.model.AlarmMelody
import com.example.model.CLINICAL_FREQUENCIES_HZ
import com.example.model.MelodyTuningMode
import com.example.model.WaveformType
import kotlin.math.roundToInt

/**
 * Structured representation of a user's clinical pure-tone air-conduction audiogram (dB HL)
 * across standard frequencies 250 Hz to 8000 Hz for Right Ear (OD) and Left Ear (OI).
 */
data class ClinicalAudiogram(
    val rightEarDb: Map<Int, Int> = defaultNormalMap(),
    val leftEarDb: Map<Int, Int> = defaultNormalMap(),
    val rightBoneLowDb: Int? = null,
    val leftBoneLowDb: Int? = null,
    val clinicalNote: String = ""
) {
    companion object {
        fun defaultNormalMap(): Map<Int, Int> = mapOf(
            250 to 40,
            500 to 45,
            1000 to 50,
            2000 to 50,
            3000 to 55,
            4000 to 60,
            6000 to 60,
            8000 to 65
        )
    }
}

data class ClinicalProfileRecommendation(
    val primaryHz: Int,
    val secondaryHz: Int,
    val waveform: WaveformType,
    val melody: AlarmMelody,
    val tuningMode: MelodyTuningMode,
    val highPowerBoost: Boolean,
    val recommendStrongVibration: Boolean,
    val isDeafOptimized: Boolean,
    val rightPtaDb: Int,
    val leftPtaDb: Int,
    val betterEarLabel: String,
    val hasStrongBoneConduction: Boolean,
    val explanationEs: String
)

/**
 * Computes optimal smartphone alarm frequencies and sensory reinforcement directly from
 * a clinical OD/OI audiogram, accounting for real-world smartphone speaker acoustics.
 */
object ClinicalAudiometryEngine {

    /**
     * Approximate acoustic roll-off (dB attenuation) of a typical smartphone loudspeaker.
     * Phone speakers project maximum SPL around 2000–3800 Hz and lose significant energy below 600 Hz.
     */
    private val phoneSpeakerPenaltyDb: Map<Int, Int> = mapOf(
        250 to 24,
        500 to 13,
        1000 to 5,
        2000 to 0,
        3000 to 0,
        4000 to 2,
        6000 to 8,
        8000 to 15
    )

    fun computePta(earDb: Map<Int, Int>): Int {
        val bands = listOf(500, 1000, 2000).mapNotNull { earDb[it] }
        if (bands.isEmpty()) return 50
        return bands.average().roundToInt()
    }

    fun computeOptimalProfile(audiogram: ClinicalAudiogram): ClinicalProfileRecommendation {
        val rightPta = computePta(audiogram.rightEarDb)
        val leftPta = computePta(audiogram.leftEarDb)
        val bestPta = minOf(rightPta, leftPta)

        val betterEarLabel = when {
            leftPta + 5 <= rightPta -> "Oído Izquierdo (OI · $leftPta dB)"
            rightPta + 5 <= leftPta -> "Oído Derecho (OD · $rightPta dB)"
            else -> "Ambos oídos equilibrados ($bestPta dB)"
        }

        // Compute better-ear dB at each frequency + phone speaker compensation score (lower = easier to hear!)
        val scoredBands = CLINICAL_FREQUENCIES_HZ.map { hz ->
            val od = audiogram.rightEarDb[hz] ?: 90
            val oi = audiogram.leftEarDb[hz] ?: 90
            val betterEarDb = minOf(od, oi)
            val effectiveScore = betterEarDb + (phoneSpeakerPenaltyDb[hz] ?: 6)
            Triple(hz, betterEarDb, effectiveScore)
        }

        val sortedByEffective = scoredBands.sortedBy { it.third }
        val bestBand = sortedByEffective.first()

        // Find a distinct secondary clarity band (e.g., high-frequency rebound at 6000 Hz or adjacent strong band)
        val secondBand = sortedByEffective
            .firstOrNull { kotlin.math.abs(it.first - bestBand.first) >= 800 && it.second <= bestBand.second + 15 }
            ?: sortedByEffective.getOrNull(1)
            ?: bestBand

        // Check if a strong high-frequency rebound exists in either ear (e.g., 6000-8000 Hz <= bestBand.second)
        val trebleReboundHz = listOf(6000, 8000).firstOrNull { hz ->
            val minDb = minOf(audiogram.rightEarDb[hz] ?: 110, audiogram.leftEarDb[hz] ?: 110)
            minDb <= bestBand.second && hz != bestBand.first
        }

        // If 2000 and 3000 Hz are both top performers within 5 dB, center around 2600-3000 Hz for melodies
        val primaryHz = when {
            bestBand.first == 2000 && (scoredBands.find { it.first == 3000 }?.third ?: 999) <= bestBand.third + 5 -> 2600
            bestBand.first == 3000 && (scoredBands.find { it.first == 4000 }?.third ?: 999) <= bestBand.third + 5 -> 3250
            else -> bestBand.first
        }

        val secondaryHz = trebleReboundHz ?: secondBand.first

        val airLowRight = audiogram.rightEarDb[250] ?: 90
        val airLowLeft = audiogram.leftEarDb[250] ?: 90
        val boneGapRight = audiogram.rightBoneLowDb?.let { airLowRight - it } ?: 0
        val boneGapLeft = audiogram.leftBoneLowDb?.let { airLowLeft - it } ?: 0
        val hasStrongBone = (audiogram.rightBoneLowDb != null && audiogram.rightBoneLowDb <= 45 && boneGapRight >= 15) ||
            (audiogram.leftBoneLowDb != null && audiogram.leftBoneLowDb <= 45 && boneGapLeft >= 15)

        val isDeafOptimized = bestPta >= 85 && scoredBands.none { it.second <= 75 }
        val highPowerBoost = bestPta >= 45 || bestBand.second >= 50
        val recommendStrongVibration = bestPta >= 55 || hasStrongBone

        // Count how many bands are within 10 dB of the best audible band
        val narrowAudibleWindow = scoredBands.count { it.second <= bestBand.second + 10 } <= 2
        val tuningMode = if (narrowAudibleWindow) {
            MelodyTuningMode.STRICT_BAND
        } else {
            MelodyTuningMode.MUSICAL_CENTERED
        }

        val explanation = buildString {
            append("PTA clínico: OD $rightPta dB · OI $leftPta dB ($betterEarLabel). ")
            if (isDeafOptimized) {
                append("Umbrales profundos detectados: se activa resonancia táctil máxima, vibración SOS y parpadeo visual.")
            } else {
                append("Combinando tu mejor oído con la proyección real del altavoz del teléfono, tu zona óptima es $primaryHz Hz")
                if (trebleReboundHz != null) {
                    append(" con brillo armónico en $trebleReboundHz Hz para aprovechar tu repunte agudo")
                }
                append(". ")
                if (highPowerBoost) {
                    append("Activamos Modo Potencia Alta para superar cómodamente tu umbral de $bestPta dB. ")
                }
                if (hasStrongBone) {
                    append("Tu excelente vía ósea en graves potencia el despertar con vibración rítmica sobre la mesa de noche.")
                }
            }
        }.trim()

        return ClinicalProfileRecommendation(
            primaryHz = primaryHz,
            secondaryHz = secondaryHz,
            waveform = WaveformType.HARMONIC_PULSE,
            melody = if (isDeafOptimized) AlarmMelody.CLASSIC_PULSE else AlarmMelody.ODE_TO_JOY,
            tuningMode = tuningMode,
            highPowerBoost = highPowerBoost,
            recommendStrongVibration = recommendStrongVibration,
            isDeafOptimized = isDeafOptimized,
            rightPtaDb = rightPta,
            leftPtaDb = leftPta,
            betterEarLabel = betterEarLabel,
            hasStrongBoneConduction = hasStrongBone,
            explanationEs = explanation
        )
    }
}
