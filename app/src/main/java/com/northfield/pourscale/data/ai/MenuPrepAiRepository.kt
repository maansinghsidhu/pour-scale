package com.northfield.pourscale.data.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.northfield.pourscale.domain.BarServiceStyle
import com.northfield.pourscale.domain.ChafingCourseStyle
import com.northfield.pourscale.domain.LocalInquiryParser
import com.northfield.pourscale.domain.ParsedInquiryResult
import com.northfield.pourscale.domain.WeatherCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GeminiMenuParsePayload(
    val suggestedEventName: String? = null,
    val clientName: String? = null,
    val guestCount: Int? = null,
    val durationHours: Double? = null,
    val weatherCondition: String? = null,
    val barServiceStyle: String? = null,
    val chafingCourseStyle: String? = null,
    val dietaryFlags: List<String> = emptyList(),
    val confidenceSummary: String? = null,
)

class MenuPrepAiRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun parseMenuOrInquiry(
        inquiryText: String,
        menuPhoto: Bitmap? = null,
    ): ParsedInquiryResult = withContext(Dispatchers.IO) {
        val localBaseline = LocalInquiryParser.parse(inquiryText)
        val hasFirebase = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        if (!hasFirebase) {
            return@withContext localBaseline.copy(
                sourceEngine = "Offline Smart Parser (CI / Local Preview)",
            )
        }

        runCatching {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel("gemini-2.5-flash")

            val prompt = buildString {
                appendLine("You are a hospitality catering bar & prep calculator assistant.")
                appendLine("Extract structured event scaling data from the client inquiry and/or menu photo.")
                appendLine("Return ONLY valid JSON with these keys:")
                appendLine(
                    """{"suggestedEventName": string, "clientName": string, "guestCount": int|null, """ +
                        """"durationHours": number|null, """ +
                        """"weatherCondition": "INDOOR_AC"|"MILD_OUTDOOR"|"HOT_OUTDOOR"|"HUMID_HEATWAVE"|null, """ +
                        """"barServiceStyle": "BEER_AND_WINE"|"SIGNATURE_COCKTAILS"|"FULL_OPEN_BAR"|"ZERO_PROOF"|null, """ +
                        """"chafingCourseStyle": "PASSED_APPS"|"BUFFET_TWO_ENTREE"|"FULL_BANQUET"|null, """ +
                        """"dietaryFlags": string[], "confidenceSummary": string}""",
                )
                if (inquiryText.isNotBlank()) {
                    appendLine()
                    appendLine("Client inquiry / menu text:")
                    appendLine(inquiryText.take(4000))
                }
            }

            val response = if (menuPhoto != null) {
                model.generateContent(
                    content {
                        image(menuPhoto)
                        text(prompt)
                    },
                )
            } else {
                model.generateContent(prompt)
            }

            val rawJson = cleanJsonFence(response.text.orEmpty())
            val payload = json.decodeFromString<GeminiMenuParsePayload>(rawJson)
            ParsedInquiryResult(
                suggestedEventName = payload.suggestedEventName?.takeIf { it.isNotBlank() }
                    ?: localBaseline.suggestedEventName,
                clientName = payload.clientName?.takeIf { it.isNotBlank() } ?: localBaseline.clientName,
                guestCount = payload.guestCount?.coerceIn(1, 5000) ?: localBaseline.guestCount,
                durationHours = payload.durationHours?.coerceIn(1.0, 12.0) ?: localBaseline.durationHours,
                weatherCondition = payload.weatherCondition?.let { name ->
                    WeatherCondition.entries.firstOrNull { it.name == name }
                } ?: localBaseline.weatherCondition,
                barServiceStyle = payload.barServiceStyle?.let { name ->
                    BarServiceStyle.entries.firstOrNull { it.name == name }
                } ?: localBaseline.barServiceStyle,
                chafingCourseStyle = payload.chafingCourseStyle?.let { name ->
                    ChafingCourseStyle.entries.firstOrNull { it.name == name }
                } ?: localBaseline.chafingCourseStyle,
                dietaryFlags = payload.dietaryFlags.ifEmpty { localBaseline.dietaryFlags },
                confidenceSummary = payload.confidenceSummary?.takeIf { it.isNotBlank() }
                    ?: localBaseline.confidenceSummary,
                sourceEngine = "Gemini 2.5 Flash",
            )
        }.getOrElse {
            localBaseline.copy(
                sourceEngine = if (menuPhoto != null) {
                    "Offline Smart Parser (Photo OCR requires online Gemini)"
                } else {
                    "Offline Smart Parser"
                },
            )
        }
    }

    private fun cleanJsonFence(raw: String): String {
        val trimmed = raw.trim()
        return trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }
}
