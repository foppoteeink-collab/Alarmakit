package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.engine.ClinicalAudiogram
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AudiometryPhotoAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_EDGE_PX = 1440

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AudiometryAnalysisResult(
    val audiogram: ClinicalAudiogram,
    val summaryEs: String
)

/**
 * Multimodal clinical audiogram photo reader powered by Firebase AI Logic.
 * Reads 1 to 3 clinical audiometry photos (OD, OI, vocal/diagnostic sheet) and extracts
 * structured air-conduction thresholds (250..8000 Hz) plus low-frequency bone conduction.
 */
class AudiometryPhotoAnalyzer {

    private val audiogramSchema = Schema.obj(
        properties = mapOf(
            "rightEar250" to Schema.integer(description = "Oído derecho (OD, círculos rojos O) vía aérea en 250 Hz (dB HL, 0-120)", nullable = true),
            "rightEar500" to Schema.integer(description = "OD vía aérea en 500 Hz (dB HL, 0-120)", nullable = true),
            "rightEar1000" to Schema.integer(description = "OD vía aérea en 1000 Hz (dB HL, 0-120)", nullable = true),
            "rightEar2000" to Schema.integer(description = "OD vía aérea en 2000 Hz (dB HL, 0-120)", nullable = true),
            "rightEar3000" to Schema.integer(description = "OD vía aérea en 3000 Hz (dB HL, 0-120)", nullable = true),
            "rightEar4000" to Schema.integer(description = "OD vía aérea en 4000 Hz (dB HL, 0-120)", nullable = true),
            "rightEar6000" to Schema.integer(description = "OD vía aérea en 6000 Hz (dB HL, 0-120)", nullable = true),
            "rightEar8000" to Schema.integer(description = "OD vía aérea en 8000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar250" to Schema.integer(description = "Oído izquierdo (OI, cruces azules X) vía aérea en 250 Hz (dB HL, 0-120)", nullable = true),
            "leftEar500" to Schema.integer(description = "OI vía aérea en 500 Hz (dB HL, 0-120)", nullable = true),
            "leftEar1000" to Schema.integer(description = "OI vía aérea en 1000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar2000" to Schema.integer(description = "OI vía aérea en 2000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar3000" to Schema.integer(description = "OI vía aérea en 3000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar4000" to Schema.integer(description = "OI vía aérea en 4000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar6000" to Schema.integer(description = "OI vía aérea en 6000 Hz (dB HL, 0-120)", nullable = true),
            "leftEar8000" to Schema.integer(description = "OI vía aérea en 8000 Hz (dB HL, 0-120)", nullable = true),
            "rightBoneLowDb" to Schema.integer(description = "Vía ósea OD en graves 250-500 Hz ([ o < rojo) si está visible, en dB HL", nullable = true),
            "leftBoneLowDb" to Schema.integer(description = "Vía ósea OI en graves 250-500 Hz (] o > azul) si está visible, en dB HL", nullable = true),
            "summaryEs" to Schema.string(description = "Resumen breve en español (máximo 2 frases) de los valores leídos para calibrar la alarma. No emitirá diagnóstico médico.")
        ),
        optionalProperties = listOf(
            "rightEar250", "rightEar500", "rightEar1000", "rightEar2000",
            "rightEar3000", "rightEar4000", "rightEar6000", "rightEar8000",
            "leftEar250", "leftEar500", "leftEar1000", "leftEar2000",
            "leftEar3000", "leftEar4000", "leftEar6000", "leftEar8000",
            "rightBoneLowDb", "leftBoneLowDb"
        )
    )

    private val systemPrompt = content {
        text(
            "Eres un asistente técnico de ingeniería acústica que extrae umbrales numéricos (en dB HL, múltiplos de 5 entre 0 y 120) " +
                "de fotografías de audiometrías clínicas para calibrar las frecuencias de una alarma personal. " +
                "Identifica los símbolos estándar: círculos rojos (O) o triángulos para vía aérea de Oído Derecho (OD), " +
                "cruces azules (X) o cuadrados para vía aérea de Oído Izquierdo (OI), y corchetes/flechas (<, [, >, ]) para vía ósea. " +
                "Si una imagen está rotada, léela correctamente. Si un punto no aparece en las fotos, devuelve null para ese campo. " +
                "Redacta summaryEs en español claro y conciso sin reemplazar una consulta médica."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = audiogramSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun analyzePhotos(
        context: Context,
        uris: List<Uri>,
        currentAudiogram: ClinicalAudiogram
    ): AudiometryAnalysisResult {
        val bitmaps = withContext(Dispatchers.IO) {
            uris.take(3).mapNotNull { decodeScaledBitmap(context, it) }
        }
        if (bitmaps.isEmpty()) {
            throw IllegalArgumentException("No se pudieron cargar las imágenes seleccionadas.")
        }

        val prompt: Content = content {
            text(
                "Analiza estas imágenes de audiometría clínica y extrae los valores aproximados de vía aérea (en dB HL) " +
                    "para Oído Derecho (OD) y Oído Izquierdo (OI) en 250, 500, 1000, 2000, 3000, 4000, 6000 y 8000 Hz, " +
                    "además de la vía ósea en graves (250-500 Hz) si está marcada."
            )
            bitmaps.forEach { bmp -> image(bmp) }
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("La IA devolvió una respuesta vacía al analizar la audiometría.")
        }

        return parseAudiogramJson(jsonText, currentAudiogram)
    }

    private fun parseAudiogramJson(
        jsonText: String,
        fallback: ClinicalAudiogram
    ): AudiometryAnalysisResult {
        val json = JSONObject(jsonText)

        fun readDb(key: String, defaultValue: Int): Int {
            if (json.isNull(key)) return defaultValue
            val raw = json.optInt(key, defaultValue)
            return ((raw / 5.0).roundToInt() * 5).coerceIn(0, 120)
        }

        fun readOptionalDb(key: String, defaultValue: Int?): Int? {
            if (json.isNull(key) || !json.has(key)) return defaultValue
            val raw = json.optInt(key, -1)
            return if (raw in 0..120) ((raw / 5.0).roundToInt() * 5) else defaultValue
        }

        val rightMap = mapOf(
            250 to readDb("rightEar250", fallback.rightEarDb[250] ?: 55),
            500 to readDb("rightEar500", fallback.rightEarDb[500] ?: 60),
            1000 to readDb("rightEar1000", fallback.rightEarDb[1000] ?: 60),
            2000 to readDb("rightEar2000", fallback.rightEarDb[2000] ?: 60),
            3000 to readDb("rightEar3000", fallback.rightEarDb[3000] ?: 65),
            4000 to readDb("rightEar4000", fallback.rightEarDb[4000] ?: 65),
            6000 to readDb("rightEar6000", fallback.rightEarDb[6000] ?: 65),
            8000 to readDb("rightEar8000", fallback.rightEarDb[8000] ?: 65)
        )

        val leftMap = mapOf(
            250 to readDb("leftEar250", fallback.leftEarDb[250] ?: 55),
            500 to readDb("leftEar500", fallback.leftEarDb[500] ?: 60),
            1000 to readDb("leftEar1000", fallback.leftEarDb[1000] ?: 60),
            2000 to readDb("leftEar2000", fallback.leftEarDb[2000] ?: 60),
            3000 to readDb("leftEar3000", fallback.leftEarDb[3000] ?: 65),
            4000 to readDb("leftEar4000", fallback.leftEarDb[4000] ?: 65),
            6000 to readDb("leftEar6000", fallback.leftEarDb[6000] ?: 65),
            8000 to readDb("leftEar8000", fallback.leftEarDb[8000] ?: 65)
        )

        val rightBone = readOptionalDb("rightBoneLowDb", fallback.rightBoneLowDb)
        val leftBone = readOptionalDb("leftBoneLowDb", fallback.leftBoneLowDb)
        val summary = json.optString(
            "summaryEs",
            "Audiometría leída correctamente. Revisa los puntos OD y OI antes de guardar tu perfil."
        )

        return AudiometryAnalysisResult(
            audiogram = ClinicalAudiogram(
                rightEarDb = rightMap,
                leftEarDb = leftMap,
                rightBoneLowDb = rightBone,
                leftBoneLowDb = leftBone,
                clinicalNote = summary
            ),
            summaryEs = summary
        )
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_IMAGE_EDGE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val maxDim = max(decoded.width, decoded.height)
            if (maxDim > MAX_IMAGE_EDGE_PX) {
                val scale = MAX_IMAGE_EDGE_PX.toFloat() / maxDim.toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode audiometry image URI", e)
            null
        }
    }
}
