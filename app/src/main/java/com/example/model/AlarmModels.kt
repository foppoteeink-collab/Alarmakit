package com.example.model

import java.util.Calendar
import java.util.Locale

enum class WaveformType(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    PURE_SINE(
        displayName = "Onda Pura",
        shortName = "Pura",
        description = "Tono limpio enfocado exactamente en los Hz elegidos"
    ),
    HARMONIC_PULSE(
        displayName = "Pulso Armónico",
        shortName = "Armónico",
        description = "Refuerza sobretonos ricos, ideal para audición residual"
    ),
    MODULATED_SWEEP(
        displayName = "Barrido Modulado",
        shortName = "Barrido",
        description = "Oscila entre dos frecuencias para evitar fatiga auditiva"
    );

    companion object {
        fun fromName(name: String): WaveformType =
            entries.firstOrNull { it.name == name } ?: HARMONIC_PULSE
    }
}

enum class AlarmMelody(
    val displayName: String,
    val shortName: String,
    val category: String,
    val description: String
) {
    CLASSIC_PULSE(
        displayName = "Tono Clásico (Pulso)",
        shortName = "Pulso",
        category = "Alerta",
        description = "Pulso directo en tu frecuencia exacta para máxima claridad"
    ),
    ODE_TO_JOY(
        displayName = "Himno a la Alegría",
        shortName = "Himno Alegría",
        category = "Clásica",
        description = "Beethoven · Melodía clásica transpuesta a tu zona audible"
    ),
    FUR_ELISE(
        displayName = "Para Elisa",
        shortName = "Para Elisa",
        category = "Clásica",
        description = "Beethoven · Motivo clásico reconocible con envolvente suave"
    ),
    MORNING_BIRDS(
        displayName = "Canto de Pájaros",
        shortName = "Pájaros",
        category = "Naturaleza",
        description = "Trinos y gorjeos matutinos naturales alrededor de tu frecuencia"
    ),
    JINGLE_BELLS(
        displayName = "Cascabeles (Jingle Bells)",
        shortName = "Cascabeles",
        category = "Navideña",
        description = "Melodía navideña alegre y rítmica adaptada a tus Hz"
    ),
    SILENT_NIGHT(
        displayName = "Noche de Paz",
        shortName = "Noche de Paz",
        category = "Navideña",
        description = "Melodía navideña cálida y serena para despertar sin sobresaltos"
    ),
    MUSIC_BOX_CHIMES(
        displayName = "Campanas Caja de Música",
        shortName = "Campanas",
        category = "Melódica",
        description = "Arpegio cristalino tipo carillón calibrado en tu frecuencia"
    );

    companion object {
        fun fromName(name: String): AlarmMelody =
            entries.firstOrNull { it.name == name } ?: CLASSIC_PULSE
    }
}

enum class MelodyTuningMode(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    MUSICAL_CENTERED(
        displayName = "Afinación musical real",
        shortName = "Musical",
        description = "Respeta los intervalos reales de la canción centrados en tu frecuencia"
    ),
    STRICT_BAND(
        displayName = "Rango estricto (±250 Hz)",
        shortName = "Rango estricto",
        description = "Comprime todas las notas dentro de ±250 Hz alrededor de tu frecuencia"
    );

    companion object {
        fun fromName(name: String): MelodyTuningMode =
            entries.firstOrNull { it.name == name } ?: MUSICAL_CENTERED
    }
}

enum class PulseCadence(
    val displayName: String,
    val onMs: Int,
    val offMs: Int
) {
    STEADY("Continuo", 1000, 0),
    RHYTHMIC("Rítmico", 520, 260),
    URGENT("Rápido", 240, 140),
    BEACON("Faro largo", 850, 420);

    companion object {
        fun fromName(name: String): PulseCadence =
            entries.firstOrNull { it.name == name } ?: RHYTHMIC
    }
}

enum class VibrationPattern(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    HEARTBEAT(
        displayName = "Pulso Cardíaco",
        shortName = "Cardíaco",
        description = "Doble latido enérgico con pausa definida"
    ),
    SOS_INTENSE(
        displayName = "SOS Intenso",
        shortName = "SOS",
        description = "Secuencia de alerta inconfundible de máxima amplitud"
    ),
    CRESCENDO_WAVES(
        displayName = "Olas Crecientes",
        shortName = "Olas",
        description = "Vibraciones progresivas que escalan en fuerza"
    ),
    INTERVAL_BURSTS(
        displayName = "Ráfagas Rítmicas",
        shortName = "Ráfagas",
        description = "Golpes largos separados por tu intervalo de pausa"
    );

    companion object {
        fun fromName(name: String): VibrationPattern =
            entries.firstOrNull { it.name == name } ?: HEARTBEAT
    }
}

enum class HearingRating(
    val score: Int,
    val label: String
) {
    NOT_HEARD(0, "No lo oigo"),
    FAINT(1, "Lo oigo poco"),
    CLEAR(2, "Lo oigo claro");

    companion object {
        fun fromScore(score: Int): HearingRating =
            entries.firstOrNull { it.score == score } ?: NOT_HEARD
    }
}

enum class DismissChallengeType(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    HOLD(
        displayName = "Mantener pulsado",
        shortName = "Mantener",
        description = "Mantén presionado el botón sin soltar durante varios segundos"
    ),
    SHAKE(
        displayName = "Agitar celular",
        shortName = "Agitar",
        description = "Agita el teléfono 6 veces con firmeza con confirmación táctil"
    ),
    COLOR_SEQUENCE(
        displayName = "Secuencia de colores",
        shortName = "Colores",
        description = "Toca 3 colores brillantes en orden (100% visual, sin audio)"
    );

    companion object {
        fun fromName(name: String?): DismissChallengeType =
            entries.firstOrNull { it.name == name } ?: HOLD
    }
}

/**
 * Standard audiometric test bands spanning deep bass resonance to high treble.
 */
val CALIBRATION_FREQUENCIES_HZ = listOf(125, 250, 500, 750, 1000, 1500, 2000, 3000, 4000, 6000)

/**
 * Standard clinical air-conduction audiogram frequencies (Hz).
 */
val CLINICAL_FREQUENCIES_HZ = listOf(250, 500, 1000, 2000, 3000, 4000, 6000, 8000)

enum class AudioEarChannel(val displayName: String, val shortLabel: String) {
    BOTH("Ambos oídos / Altavoz", "Ambos"),
    LEFT("Oído Izquierdo (OI)", "OI"),
    RIGHT("Oído Derecho (OD)", "OD")
}

/**
 * Days of week bitmask: Mon = 1 shl 0 ... Sun = 1 shl 6
 */
object DayMask {
    const val MONDAY = 1 shl 0
    const val TUESDAY = 1 shl 1
    const val WEDNESDAY = 1 shl 2
    const val THURSDAY = 1 shl 3
    const val FRIDAY = 1 shl 4
    const val SATURDAY = 1 shl 5
    const val SUNDAY = 1 shl 6
    const val WEEKDAYS = MONDAY or TUESDAY or WEDNESDAY or THURSDAY or FRIDAY
    const val EVERY_DAY = WEEKDAYS or SATURDAY or SUNDAY

    val orderedDays = listOf(
        MONDAY to "L",
        TUESDAY to "M",
        WEDNESDAY to "X",
        THURSDAY to "J",
        FRIDAY to "V",
        SATURDAY to "S",
        SUNDAY to "D"
    )

    val orderedFullNames = listOf(
        MONDAY to "Lun",
        TUESDAY to "Mar",
        WEDNESDAY to "Mié",
        THURSDAY to "Jue",
        FRIDAY to "Vie",
        SATURDAY to "Sáb",
        SUNDAY to "Dom"
    )

    fun isDayEnabled(mask: Int, dayBit: Int): Boolean = (mask and dayBit) != 0

    fun toggleDay(mask: Int, dayBit: Int): Int = mask xor dayBit

    fun formatDaysSummary(mask: Int): String = when (mask) {
        0 -> "Una vez"
        EVERY_DAY -> "Todos los días"
        WEEKDAYS -> "Lunes a viernes"
        SATURDAY or SUNDAY -> "Fines de semana"
        else -> orderedFullNames
            .filter { (bit, _) -> isDayEnabled(mask, bit) }
            .joinToString(", ") { it.second }
    }

    fun calendarDayToBit(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> MONDAY
        Calendar.TUESDAY -> TUESDAY
        Calendar.WEDNESDAY -> WEDNESDAY
        Calendar.THURSDAY -> THURSDAY
        Calendar.FRIDAY -> FRIDAY
        Calendar.SATURDAY -> SATURDAY
        Calendar.SUNDAY -> SUNDAY
        else -> MONDAY
    }
}

object AlarmTimeUtils {
    fun formatClock(hour: Int, minute: Int): String =
        String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

    fun calculateNextTriggerMillis(
        hour: Int,
        minute: Int,
        daysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (daysMask == 0) {
            if (!candidate.after(now)) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val testCal = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayBit = DayMask.calendarDayToBit(testCal.get(Calendar.DAY_OF_WEEK))
            if (DayMask.isDayEnabled(daysMask, dayBit) && testCal.after(now)) {
                return testCal.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMs = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return when {
            days > 0 && hours > 0 -> "En $days d $hours h"
            days > 0 -> "En $days d"
            hours > 0 && minutes > 0 -> "En $hours h $minutes min"
            hours > 0 -> "En $hours h"
            minutes <= 1 -> "En menos de 1 min"
            else -> "En $minutes min"
        }
    }
}
