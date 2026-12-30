package com.example.engine

import com.example.model.AlarmMelody
import com.example.model.MelodyTuningMode
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A single note or rest in a public-domain melody sequence.
 * [semitoneOffset] is relative to the melody's center note (0 = center, null = rest).
 * [durationMs] is total slot duration; [gateRatio] controls audible sound vs separation gap.
 */
data class MelodyNote(
    val semitoneOffset: Int?,
    val durationMs: Int,
    val gateRatio: Double = 0.84
)

/**
 * A procedural songbird chirp syllable (start offset -> end offset glide with optional rapid trill).
 */
data class BirdSyllable(
    val startRatio: Double, // Frequency multiplier relative to center Hz (or -1.0 for silence)
    val endRatio: Double,
    val durationMs: Int,
    val trillHz: Double = 0.0,
    val trillDepth: Double = 0.0
)

/**
 * Offline public-domain melody & procedural birdsong definitions with exact Hz transposition
 * supporting both true 12-TET musical intervals and strict ±250 Hz audible-window compression.
 */
object MelodyCatalog {

    const val STRICT_HALF_BAND_HZ = 250.0

    // Beethoven — Himno a la Alegría (Ode to Joy, Symphony No. 9, public domain)
    // Centered around D (offset 0): C=-2, D=0, E=+2, F=+3, G=+5, G3=-7
    private val odeToJoy = listOf(
        MelodyNote(2, 380), MelodyNote(2, 380), MelodyNote(3, 380), MelodyNote(5, 380),
        MelodyNote(5, 380), MelodyNote(3, 380), MelodyNote(2, 380), MelodyNote(0, 380),
        MelodyNote(-2, 380), MelodyNote(-2, 380), MelodyNote(0, 380), MelodyNote(2, 380),
        MelodyNote(2, 560), MelodyNote(0, 200), MelodyNote(0, 740),
        MelodyNote(null, 140),
        MelodyNote(2, 380), MelodyNote(2, 380), MelodyNote(3, 380), MelodyNote(5, 380),
        MelodyNote(5, 380), MelodyNote(3, 380), MelodyNote(2, 380), MelodyNote(0, 380),
        MelodyNote(-2, 380), MelodyNote(-2, 380), MelodyNote(0, 380), MelodyNote(2, 380),
        MelodyNote(0, 560), MelodyNote(-2, 200), MelodyNote(-2, 760),
        MelodyNote(null, 360)
    )

    // Beethoven — Para Elisa (Für Elise, Bagatelle No. 25, public domain)
    // Centered around B4/C5: A4=-3, B4=-1, C5=0, D5=2, D#5=3, E5=4, E4=-8, G#4=-4
    private val furElise = listOf(
        MelodyNote(4, 230), MelodyNote(3, 230), MelodyNote(4, 230), MelodyNote(3, 230),
        MelodyNote(4, 230), MelodyNote(-1, 230), MelodyNote(2, 230), MelodyNote(0, 230),
        MelodyNote(-3, 520), MelodyNote(null, 140),
        MelodyNote(-5, 230), MelodyNote(-3, 230), MelodyNote(-1, 480), MelodyNote(null, 140),
        MelodyNote(-4, 230), MelodyNote(-1, 230), MelodyNote(0, 520), MelodyNote(null, 140),
        MelodyNote(4, 230), MelodyNote(3, 230), MelodyNote(4, 230), MelodyNote(3, 230),
        MelodyNote(4, 230), MelodyNote(-1, 230), MelodyNote(2, 230), MelodyNote(0, 230),
        MelodyNote(-3, 520), MelodyNote(null, 140),
        MelodyNote(-5, 230), MelodyNote(-3, 230), MelodyNote(-1, 480), MelodyNote(null, 120),
        MelodyNote(0, 230), MelodyNote(-1, 230), MelodyNote(-3, 640),
        MelodyNote(null, 380)
    )

    // Jingle Bells — Cascabeles (James Lord Pierpont, 1857, public domain)
    // Centered around E (offset 0): C=-4, D=-2, E=0, F=1, G=3
    private val jingleBells = listOf(
        MelodyNote(0, 280), MelodyNote(0, 280), MelodyNote(0, 540),
        MelodyNote(0, 280), MelodyNote(0, 280), MelodyNote(0, 540),
        MelodyNote(0, 280), MelodyNote(3, 280), MelodyNote(-4, 380), MelodyNote(-2, 180), MelodyNote(0, 740),
        MelodyNote(null, 120),
        MelodyNote(1, 280), MelodyNote(1, 280), MelodyNote(1, 380), MelodyNote(1, 180),
        MelodyNote(1, 280), MelodyNote(0, 280), MelodyNote(0, 280), MelodyNote(0, 160), MelodyNote(0, 160),
        MelodyNote(0, 280), MelodyNote(-2, 280), MelodyNote(-2, 280), MelodyNote(0, 280),
        MelodyNote(-2, 520), MelodyNote(3, 560),
        MelodyNote(null, 360)
    )

    // Silent Night — Noche de Paz (Franz Xaver Gruber, 1818, public domain)
    // Centered around A (offset 0): E=-5, F=-4, G=-2, A=0, B=2, C=3, D=5
    private val silentNight = listOf(
        MelodyNote(-2, 540), MelodyNote(0, 220), MelodyNote(-2, 360), MelodyNote(-5, 920),
        MelodyNote(-2, 540), MelodyNote(0, 220), MelodyNote(-2, 360), MelodyNote(-5, 920),
        MelodyNote(5, 680), MelodyNote(5, 340), MelodyNote(2, 920),
        MelodyNote(3, 680), MelodyNote(3, 340), MelodyNote(-2, 920),
        MelodyNote(0, 680), MelodyNote(0, 340), MelodyNote(3, 520), MelodyNote(2, 220), MelodyNote(0, 340),
        MelodyNote(-2, 540), MelodyNote(0, 220), MelodyNote(-2, 340), MelodyNote(-5, 920),
        MelodyNote(null, 420)
    )

    // Sparkling Music Box Chimes (original gentle waking arpeggio motif)
    // Centered around E (offset 0): C=-4, E=0, G=3, B=7, C5=8 -> gentle pentatonic C-D-E-G-A (-4,-2,0,3,5)
    private val musicBoxChimes = listOf(
        MelodyNote(-4, 280, 0.92), MelodyNote(0, 280, 0.92), MelodyNote(3, 280, 0.92), MelodyNote(5, 420, 0.92),
        MelodyNote(3, 280, 0.92), MelodyNote(0, 280, 0.92), MelodyNote(-2, 460, 0.92),
        MelodyNote(null, 140),
        MelodyNote(-4, 280, 0.92), MelodyNote(-2, 280, 0.92), MelodyNote(0, 280, 0.92), MelodyNote(3, 280, 0.92),
        MelodyNote(5, 380, 0.92), MelodyNote(3, 260, 0.92), MelodyNote(0, 640, 0.92),
        MelodyNote(null, 360)
    )

    // Morning Songbird chirps, rising whistles, and trills around 1.0x center Hz
    val morningBirds: List<BirdSyllable> = listOf(
        // Bright ascending chirp ("chii-up!")
        BirdSyllable(startRatio = 0.92, endRatio = 1.07, durationMs = 150, trillHz = 0.0, trillDepth = 0.0),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 110),
        BirdSyllable(startRatio = 0.95, endRatio = 1.08, durationMs = 140, trillHz = 0.0, trillDepth = 0.0),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 240),
        // Musical morning trill ("trrrrr-ee!")
        BirdSyllable(startRatio = 1.04, endRatio = 0.96, durationMs = 340, trillHz = 34.0, trillDepth = 0.045),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 140),
        // Sweet double warble
        BirdSyllable(startRatio = 0.93, endRatio = 1.05, durationMs = 180, trillHz = 22.0, trillDepth = 0.03),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 90),
        BirdSyllable(startRatio = 1.06, endRatio = 0.94, durationMs = 210, trillHz = 18.0, trillDepth = 0.025),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 460),
        // Three quick joyful tweets
        BirdSyllable(startRatio = 0.96, endRatio = 1.06, durationMs = 115),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 80),
        BirdSyllable(startRatio = 0.98, endRatio = 1.07, durationMs = 115),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 80),
        BirdSyllable(startRatio = 0.94, endRatio = 1.08, durationMs = 190, trillHz = 28.0, trillDepth = 0.035),
        BirdSyllable(startRatio = -1.0, endRatio = -1.0, durationMs = 520)
    )

    fun notesFor(melody: AlarmMelody): List<MelodyNote> = when (melody) {
        AlarmMelody.ODE_TO_JOY -> odeToJoy
        AlarmMelody.FUR_ELISE -> furElise
        AlarmMelody.JINGLE_BELLS -> jingleBells
        AlarmMelody.SILENT_NIGHT -> silentNight
        AlarmMelody.MUSIC_BOX_CHIMES -> musicBoxChimes
        AlarmMelody.CLASSIC_PULSE, AlarmMelody.MORNING_BIRDS -> emptyList()
    }

    /**
     * Maps a musical semitone offset to an exact Hz frequency according to [tuningMode].
     */
    fun mapSemitoneToHz(
        semitone: Int,
        minSemitone: Int,
        maxSemitone: Int,
        centerHz: Double,
        tuningMode: MelodyTuningMode
    ): Double {
        return when (tuningMode) {
            MelodyTuningMode.MUSICAL_CENTERED -> {
                (centerHz * 2.0.pow(semitone.toDouble() / 12.0)).coerceIn(80.0, 9500.0)
            }
            MelodyTuningMode.STRICT_BAND -> {
                val halfBand = STRICT_HALF_BAND_HZ.coerceAtMost(centerHz * 0.35)
                val span = (maxSemitone - minSemitone).coerceAtLeast(1).toDouble()
                val normalized = ((semitone - minSemitone).toDouble() / span) * 2.0 - 1.0 // -1..+1
                (centerHz + normalized * halfBand).coerceIn(80.0, 9500.0)
            }
        }
    }

    /**
     * Maps a birdsong syllable ratio cleanly into either natural bird band or strict ±250 Hz window.
     */
    fun mapBirdRatioToHz(
        ratio: Double,
        centerHz: Double,
        tuningMode: MelodyTuningMode
    ): Double {
        val rawHz = centerHz * ratio
        return when (tuningMode) {
            MelodyTuningMode.MUSICAL_CENTERED -> rawHz.coerceIn(120.0, 9500.0)
            MelodyTuningMode.STRICT_BAND -> {
                val halfBand = STRICT_HALF_BAND_HZ.coerceAtMost(centerHz * 0.35)
                rawHz.coerceIn(centerHz - halfBand, centerHz + halfBand).coerceIn(80.0, 9500.0)
            }
        }
    }

    /**
     * Returns the human-readable [minHz, maxHz] range produced for UI display in Sound Lab & Editor.
     */
    fun computeEffectiveRangeHz(
        melody: AlarmMelody,
        centerHz: Int,
        tuningMode: MelodyTuningMode
    ): Pair<Int, Int> {
        val center = centerHz.coerceIn(80, 8000).toDouble()
        if (melody == AlarmMelody.CLASSIC_PULSE) {
            return centerHz to centerHz
        }
        if (melody == AlarmMelody.MORNING_BIRDS) {
            val minHz = mapBirdRatioToHz(0.92, center, tuningMode).roundToInt()
            val maxHz = mapBirdRatioToHz(1.08, center, tuningMode).roundToInt()
            return minHz to maxHz
        }
        val notes = notesFor(melody).mapNotNull { it.semitoneOffset }
        if (notes.isEmpty()) return centerHz to centerHz
        val minSemi = notes.min()
        val maxSemi = notes.max()
        val low = mapSemitoneToHz(minSemi, minSemi, maxSemi, center, tuningMode).roundToInt()
        val high = mapSemitoneToHz(maxSemi, minSemi, maxSemi, center, tuningMode).roundToInt()
        return low to high
    }

    /**
     * Smooth musical envelope (bell/chime decay for music box, singing piano-like ADSR for classics).
     */
    fun noteEnvelope(
        notePosSamples: Long,
        activeSamples: Long,
        sampleRate: Int,
        isChime: Boolean
    ): Double {
        if (notePosSamples >= activeSamples || activeSamples <= 0L) return 0.0
        val attackSamples = (0.012 * sampleRate).toLong().coerceAtMost(activeSamples / 4L).coerceAtLeast(1L)
        val releaseSamples = (0.035 * sampleRate).toLong().coerceAtMost(activeSamples / 3L).coerceAtLeast(1L)

        val attack = if (notePosSamples < attackSamples) {
            notePosSamples.toDouble() / attackSamples.toDouble()
        } else {
            1.0
        }
        val release = if (notePosSamples > activeSamples - releaseSamples) {
            (activeSamples - notePosSamples).toDouble() / releaseSamples.toDouble()
        } else {
            1.0
        }
        val tNorm = notePosSamples.toDouble() / activeSamples.toDouble()
        val decay = if (isChime) {
            exp(-2.8 * tNorm)
        } else {
            0.55 + 0.45 * exp(-1.6 * tNorm)
        }
        return (attack * release * decay).coerceIn(0.0, 1.0)
    }

    /**
     * Smooth organic bird chirp bell-shaped amplitude contour.
     */
    fun birdEnvelope(posInSyllable: Long, totalSyllableSamples: Long): Double {
        if (totalSyllableSamples <= 0L || posInSyllable >= totalSyllableSamples) return 0.0
        val t = posInSyllable.toDouble() / totalSyllableSamples.toDouble()
        return sin(PI * t).pow(0.75).coerceIn(0.0, 1.0)
    }
}
