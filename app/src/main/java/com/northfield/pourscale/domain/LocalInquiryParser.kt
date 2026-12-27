package com.northfield.pourscale.domain

object LocalInquiryParser {
    private val guestRegex = Regex(
        """(\d{1,4})\s*(?:guests?|pax|people|attendees|headcount|persons)""",
        RegexOption.IGNORE_CASE,
    )
    private val headcountPrefixRegex = Regex(
        """(?:headcount|guests?|for)\s*[:=-]?\s*(\d{2,4})\b""",
        RegexOption.IGNORE_CASE,
    )
    private val hoursRegex = Regex(
        """(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|hr)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val clientRegex = Regex(
        """(?:from|client|name|regards,?|best,?)\s*[:\-]?\s*([A-Z][a-z]+(?:\s+[A-Z][a-z]+)?)""",
    )

    private val weatherKeywords: List<Pair<WeatherCondition, List<String>>> = listOf(
        WeatherCondition.HUMID_HEATWAVE to listOf("heatwave", "95", "100", "humid"),
        WeatherCondition.HOT_OUTDOOR to listOf("hot", "august", "july", "direct sun", "beach"),
        WeatherCondition.MILD_OUTDOOR to listOf("outdoor", "patio", "garden", "tent", "vineyard"),
        WeatherCondition.INDOOR_AC to listOf("indoor", "ballroom", "hotel", "a/c"),
    )

    private val barStyleKeywords: List<Pair<BarServiceStyle, List<String>>> = listOf(
        BarServiceStyle.ZERO_PROOF to listOf("dry", "zero proof", "zero-proof", "non-alcoholic only"),
        BarServiceStyle.SIGNATURE_COCKTAILS to listOf("signature cocktail", "craft cocktail"),
        BarServiceStyle.FULL_OPEN_BAR to listOf("full open bar", "open bar", "liquor", "spirits"),
        BarServiceStyle.BEER_AND_WINE to listOf("beer and wine", "beer & wine", "wine & beer"),
    )

    private val chafingKeywords: List<Pair<ChafingCourseStyle, List<String>>> = listOf(
        ChafingCourseStyle.FULL_BANQUET to listOf("banquet", "3 course", "plated"),
        ChafingCourseStyle.BUFFET_TWO_ENTREE to listOf("buffet", "entree", "entrée"),
        ChafingCourseStyle.PASSED_APPS to listOf("appetizer", "passed", "cocktail hour"),
    )

    private val dietaryKeywords: List<Pair<String, List<String>>> = listOf(
        "Gluten-Free Options" to listOf("gluten"),
        "Vegan Tray Split" to listOf("vegan"),
        "Nut-Free Prep" to listOf("nut"),
        "Zero-Proof Reserve" to listOf("mocktail", "non-alcoholic"),
        "Halal Compliant" to listOf("halal"),
        "Dairy-Free" to listOf("dairy"),
    )

    private val eventNameKeywords: List<Pair<String, List<String>>> = listOf(
        "Wedding Bar & Reception" to listOf("wedding"),
        "Corporate Gala Service" to listOf("corporate", "gala"),
        "Milestone Birthday Bar" to listOf("birthday"),
        "Graduation Celebration" to listOf("graduation"),
        "Rehearsal Dinner Bar" to listOf("rehearsal"),
    )

    fun parse(
        rawText: String,
        engineLabel: String = "Offline Smart Parser",
    ): ParsedInquiryResult {
        val text = rawText.trim()
        if (text.isBlank()) {
            return ParsedInquiryResult(
                suggestedEventName = "Custom Catering Event",
                clientName = "",
                guestCount = null,
                durationHours = null,
                weatherCondition = null,
                barServiceStyle = null,
                chafingCourseStyle = null,
                dietaryFlags = emptyList(),
                confidenceSummary = "Paste a client email, SMS, or menu note to extract counts.",
                sourceEngine = engineLabel,
            )
        }

        val lower = text.lowercase()
        val guests = extractGuests(text)
        val hours = extractHours(text)
        val weather = matchFirst(lower, weatherKeywords)
        val barStyle = matchFirst(lower, barStyleKeywords)
        val chafingStyle = matchFirst(lower, chafingKeywords)
        val dietary = dietaryKeywords.filter { (_, keys) -> keys.any { lower.contains(it) } }.map { it.first }
        val eventName = matchFirst(lower, eventNameKeywords) ?: "Client Inquiry Prep Plan"
        val clientName = clientRegex.find(text)?.groupValues?.getOrNull(1).orEmpty()

        val foundParts = buildList {
            if (guests != null) add("$guests guests")
            if (hours != null) add("${hours}h service")
            if (weather != null) add(weather.label)
            if (barStyle != null) add(barStyle.label)
            if (dietary.isNotEmpty()) add(dietary.joinToString(", "))
        }
        val summary = if (foundParts.isEmpty()) {
            "Parsed inquiry text; adjust sliders to fine-tune bar ratios."
        } else {
            "Detected: ${foundParts.joinToString(" · ")}"
        }

        return ParsedInquiryResult(
            suggestedEventName = eventName,
            clientName = clientName,
            guestCount = guests,
            durationHours = hours,
            weatherCondition = weather,
            barServiceStyle = barStyle,
            chafingCourseStyle = chafingStyle,
            dietaryFlags = dietary,
            confidenceSummary = summary,
            sourceEngine = engineLabel,
        )
    }

    private fun extractGuests(text: String): Int? {
        val direct = guestRegex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val prefixed = headcountPrefixRegex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return (direct ?: prefixed)?.coerceIn(1, 5000)
    }

    private fun extractHours(text: String): Double? {
        val value = hoursRegex.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        return value?.coerceIn(1.0, 12.0)
    }

    private fun <T> matchFirst(lower: String, table: List<Pair<T, List<String>>>): T? =
        table.firstOrNull { (_, keywords) -> keywords.any { lower.contains(it) } }?.first
}
