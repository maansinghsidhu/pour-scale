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

        val guests = extractGuests(text)
        val hours = extractHours(text)
        val weather = detectWeather(text)
        val barStyle = detectBarStyle(text)
        val chafingStyle = detectChafingStyle(text)
        val dietary = detectDietaryFlags(text)
        val eventName = detectEventName(text)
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

    private fun detectWeather(text: String): WeatherCondition? {
        val lower = text.lowercase()
        return when {
            lower.contains("heatwave") || lower.contains("95") || lower.contains("100") ||
                lower.contains("humid") -> WeatherCondition.HUMID_HEATWAVE
            lower.contains("hot") || lower.contains("august") || lower.contains("july") ||
                lower.contains("direct sun") || lower.contains("beach") -> WeatherCondition.HOT_OUTDOOR
            lower.contains("outdoor") || lower.contains("patio") || lower.contains("garden") ||
                lower.contains("tent") || lower.contains("vineyard") -> WeatherCondition.MILD_OUTDOOR
            lower.contains("indoor") || lower.contains("ballroom") || lower.contains("hotel") ||
                lower.contains("a/c") -> WeatherCondition.INDOOR_AC
            else -> null
        }
    }

    private fun detectBarStyle(text: String): BarServiceStyle? {
        val lower = text.lowercase()
        return when {
            lower.contains("dry") || lower.contains("zero proof") || lower.contains("zero-proof") ||
                lower.contains("non-alcoholic only") -> BarServiceStyle.ZERO_PROOF
            lower.contains("signature cocktail") || lower.contains("craft cocktail") ->
                BarServiceStyle.SIGNATURE_COCKTAILS
            lower.contains("full open bar") || lower.contains("open bar") ||
                lower.contains("liquor") || lower.contains("spirits") -> BarServiceStyle.FULL_OPEN_BAR
            lower.contains("beer and wine") || lower.contains("beer & wine") ||
                lower.contains("wine & beer") -> BarServiceStyle.BEER_AND_WINE
            else -> null
        }
    }

    private fun detectChafingStyle(text: String): ChafingCourseStyle? {
        val lower = text.lowercase()
        return when {
            lower.contains("banquet") || lower.contains("3 course") || lower.contains("plated") ->
                ChafingCourseStyle.FULL_BANQUET
            lower.contains("buffet") || lower.contains("entree") || lower.contains("entrée") ->
                ChafingCourseStyle.BUFFET_TWO_ENTREE
            lower.contains("appetizer") || lower.contains("passed") || lower.contains("cocktail hour") ->
                ChafingCourseStyle.PASSED_APPS
            else -> null
        }
    }

    private fun detectDietaryFlags(text: String): List<String> {
        val lower = text.lowercase()
        return buildList {
            if (lower.contains("gluten")) add("Gluten-Free Options")
            if (lower.contains("vegan")) add("Vegan Tray Split")
            if (lower.contains("nut")) add("Nut-Free Prep")
            if (lower.contains("mocktail") || lower.contains("non-alcoholic")) add("Zero-Proof Reserve")
            if (lower.contains("halal")) add("Halal Compliant")
            if (lower.contains("dairy")) add("Dairy-Free")
        }
    }

    private fun detectEventName(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("wedding") -> "Wedding Bar & Reception"
            lower.contains("corporate") || lower.contains("gala") -> "Corporate Gala Service"
            lower.contains("birthday") -> "Milestone Birthday Bar"
            lower.contains("graduation") -> "Graduation Celebration"
            lower.contains("rehearsal") -> "Rehearsal Dinner Bar"
            else -> "Client Inquiry Prep Plan"
        }
    }
}
