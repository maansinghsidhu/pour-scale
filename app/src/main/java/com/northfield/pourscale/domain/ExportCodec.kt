package com.northfield.pourscale.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

object ExportCodec {
    private const val MAX_IMPORT_BYTES = 512 * 1024
    private const val MAX_IMPORT_RECORDS = 200
    private val formulaPrefixes = charArrayOf('=', '+', '-', '@', '\t', '\r')

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun sanitizeCsvCell(raw: String): String {
        val trimmed = raw.replace("\r\n", " ").replace('\n', ' ')
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in formulaPrefixes) {
            "'$trimmed"
        } else {
            trimmed
        }
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.startsWith("'")
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun toCsvShoppingList(result: EventScalerResult): String {
        val e = result.equipment
        val i = result.input
        val rows = listOf(
            listOf("Category", "Item", "Quantity", "Unit", "Notes"),
            listOf("Event", i.eventName, i.guestCount.toString(), "Guests", i.weatherCondition.label),
            listOf("Wine", "750ml Wine Bottles", e.wineBottles750ml.toString(), "Bottles", "${e.wineCases12} cases"),
            listOf(
                "Spirits",
                "750ml Spirit Bottles",
                e.spiritBottles750ml.toString(),
                "Bottles",
                "${e.spiritCases12} x 12-btl cases",
            ),
            listOf(
                "Beer",
                "12oz Cans/Bottles",
                e.beerCans12Oz.toString(),
                "Cans",
                "${e.beerCases24} cases or ${e.halfBarrelKegs} half-kegs",
            ),
            listOf(
                "Mixers",
                "Mixers & Zero-Proof",
                e.mixerTwoLiterBottles.toString(),
                "2L Bottles",
                "${result.zeroProofPours} pours",
            ),
            listOf("Ice", "Chilling Ice", e.chillingIceLbs.toString(), "lbs", "1.5 lb/guest base"),
            listOf("Ice", "Serving Ice", e.servingIceLbs.toString(), "lbs", "0.5 lb/guest base"),
            listOf(
                "Ice Logistics",
                "Total Ice & Coolers",
                e.totalIceLbs.toString(),
                "lbs",
                "${e.iceBags10Lb} x 10lb bags / ${e.coolers60Qt} coolers",
            ),
            listOf(
                "Glassware",
                "Racks (25-comp)",
                e.glasswareRacks25.toString(),
                "Racks",
                "${e.totalGlasses} glasses incl. ${i.glasswareBufferPercent.toInt()}% buffer",
            ),
            listOf(
                "Catering",
                "Full Chafing Pans",
                e.fullChafingPans.toString(),
                "Full Pans",
                "${e.halfChafingPans} half pans, ${e.sternoCans} Sternos",
            ),
            listOf(
                "Quote",
                "Estimated Total",
                String.format(Locale.US, "%.2f", result.quote.totalQuoteUsd),
                "USD",
                "Service + Ice + Rentals",
            ),
        )
        return rows.joinToString("\n") { cols ->
            cols.joinToString(",") { sanitizeCsvCell(it) }
        }
    }

    fun toPlainTextPrepList(result: EventScalerResult): String {
        val e = result.equipment
        val i = result.input
        return buildString {
            appendLine("POURSCALE PREP & LIQUOR PICKLIST")
            appendLine("Event: ${i.eventName} (${i.guestCount} guests · ${i.durationHours} hrs)")
            appendLine(
                "Profile: ${i.weatherCondition.label} · ${i.barServiceStyle.label} · " +
                    "${i.spillageBufferPercent.toInt()}% spillage buffer",
            )
            if (i.dietaryNotes.isNotBlank()) {
                appendLine("Dietary / Notes: ${i.dietaryNotes}")
            }
            appendLine()
            appendLine("BEVERAGES (${result.bufferedTotalPours} total pours)")
            appendLine("- Wine: ${e.wineBottles750ml} bottles (${e.wineCases12} cases of 12)")
            appendLine("- Spirits: ${e.spiritBottles750ml} bottles (${e.spiritCases12} cases of 12)")
            appendLine(
                "- Beer: ${e.beerCans12Oz} cans (${e.beerCases24} cases | ${e.halfBarrelKegs} half-kegs)",
            )
            appendLine("- Mixers & Zero-Proof: ${e.mixerTwoLiterBottles} x 2L bottles")
            appendLine()
            appendLine("ICE, GLASSWARE & TRAYS")
            appendLine("- Total Ice: ${e.totalIceLbs} lbs (${e.chillingIceLbs} chill + ${e.servingIceLbs} serve)")
            appendLine("- Bags / Coolers: ${e.iceBags10Lb} x 10lb bags (${e.coolers60Qt} x 60-qt coolers)")
            appendLine("- Glassware: ${e.glasswareRacks25} racks (${e.totalGlasses} glasses)")
            appendLine(
                "- Chafing: ${e.fullChafingPans} full pans, ${e.halfChafingPans} half, ${e.sternoCans} Sternos",
            )
            appendLine()
            appendLine(String.format(Locale.US, "ESTIMATED PROPOSAL QUOTE: $%.2f", result.quote.totalQuoteUsd))
        }
    }

    fun toJsonBackup(records: List<EventScalerInput>): String {
        val bounded = records.take(MAX_IMPORT_RECORDS)
        return json.encodeToString(bounded)
    }

    fun parseJsonBackup(rawJson: String): List<EventScalerInput> {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_IMPORT_BYTES) {
            "Backup file exceeds 512 KB limit."
        }
        val decoded = json.decodeFromString<List<EventScalerInput>>(rawJson)
        require(decoded.size <= MAX_IMPORT_RECORDS) {
            "Backup contains more than $MAX_IMPORT_RECORDS events."
        }
        return decoded
    }
}
