package com.northfield.pourscale.domain

import kotlinx.serialization.Serializable

@Serializable
enum class WeatherCondition(
    val label: String,
    val tempFactor: Double,
    val outdoorHeatMult: Double,
) {
    INDOOR_AC("Indoor A/C", tempFactor = 1.00, outdoorHeatMult = 1.00),
    MILD_OUTDOOR("Mild Patio", tempFactor = 1.08, outdoorHeatMult = 1.18),
    HOT_OUTDOOR("Hot Outdoor", tempFactor = 1.22, outdoorHeatMult = 1.40),
    HUMID_HEATWAVE("Heatwave", tempFactor = 1.35, outdoorHeatMult = 1.65),
}

@Serializable
enum class BarServiceStyle(
    val label: String,
    val barWeight: Double,
    val glassesPerGuest: Double,
    val defaultMix: DrinkMixRatios,
) {
    BEER_AND_WINE(
        label = "Beer & Wine",
        barWeight = 0.92,
        glassesPerGuest = 1.6,
        defaultMix = DrinkMixRatios(beer = 45, wine = 40, spirits = 0, zeroProof = 15),
    ),
    SIGNATURE_COCKTAILS(
        label = "Signature Cocktails",
        barWeight = 1.06,
        glassesPerGuest = 2.1,
        defaultMix = DrinkMixRatios(beer = 20, wine = 25, spirits = 40, zeroProof = 15),
    ),
    FULL_OPEN_BAR(
        label = "Full Open Bar",
        barWeight = 1.18,
        glassesPerGuest = 2.4,
        defaultMix = DrinkMixRatios(beer = 25, wine = 28, spirits = 35, zeroProof = 12),
    ),
    ZERO_PROOF(
        label = "Zero-Proof",
        barWeight = 0.88,
        glassesPerGuest = 1.8,
        defaultMix = DrinkMixRatios(beer = 0, wine = 0, spirits = 0, zeroProof = 100),
    ),
}

@Serializable
enum class ChafingCourseStyle(
    val label: String,
    val fullPansPer25Guests: Double,
    val halfPansPer50Guests: Double,
) {
    PASSED_APPS("Passed Apps", fullPansPer25Guests = 1.0, halfPansPer50Guests = 1.2),
    BUFFET_TWO_ENTREE("2-Entrée Buffet", fullPansPer25Guests = 2.0, halfPansPer50Guests = 2.0),
    FULL_BANQUET("3-Course Banquet", fullPansPer25Guests = 2.6, halfPansPer50Guests = 3.0),
}

@Serializable
data class DrinkMixRatios(
    val beer: Int,
    val wine: Int,
    val spirits: Int,
    val zeroProof: Int,
) {
    fun normalized(): NormalizedMix {
        val safeBeer = beer.coerceAtLeast(0)
        val safeWine = wine.coerceAtLeast(0)
        val safeSpirits = spirits.coerceAtLeast(0)
        val safeZero = zeroProof.coerceAtLeast(0)
        val total = safeBeer + safeWine + safeSpirits + safeZero
        if (total == 0) {
            return NormalizedMix(0.25, 0.25, 0.25, 0.25)
        }
        return NormalizedMix(
            beerFraction = safeBeer.toDouble() / total,
            wineFraction = safeWine.toDouble() / total,
            spiritFraction = safeSpirits.toDouble() / total,
            zeroProofFraction = safeZero.toDouble() / total,
        )
    }
}

data class NormalizedMix(
    val beerFraction: Double,
    val wineFraction: Double,
    val spiritFraction: Double,
    val zeroProofFraction: Double,
)

@Serializable
data class EventScalerInput(
    val id: String = "active-event",
    val eventName: String = "Courtyard Wedding Reception",
    val clientName: String = "",
    val guestCount: Int = 120,
    val durationHours: Double = 4.0,
    val weatherCondition: WeatherCondition = WeatherCondition.MILD_OUTDOOR,
    val barServiceStyle: BarServiceStyle = BarServiceStyle.FULL_OPEN_BAR,
    val chafingCourseStyle: ChafingCourseStyle = ChafingCourseStyle.BUFFET_TWO_ENTREE,
    val winePourOz: Double = 5.0,
    val spiritPourOz: Double = 1.5,
    val beerPourOz: Double = 12.0,
    val spillageBufferPercent: Double = 7.0,
    val glasswareBufferPercent: Double = 15.0,
    val baseFirstHourRate: Double = 2.0,
    val hourlyDecayRate: Double = 0.90,
    val drinkMix: DrinkMixRatios = BarServiceStyle.FULL_OPEN_BAR.defaultMix,
    val dietaryNotes: String = "",
    val serviceFeePerGuestUsd: Double = 18.0,
    val iceBagRateUsd: Double = 4.50,
    val glassRackRateUsd: Double = 14.0,
    val updatedAtEpochMs: Long = 0L,
)

data class HourlyDepletionPoint(
    val hourIndex: Int,
    val label: String,
    val poursThisHour: Int,
    val cumulativePours: Int,
    val cumulativeBottlesEquiv: Int,
    val iceRemainingPercent: Int,
)

data class EquipmentBreakdown(
    val wineBottles750ml: Int,
    val wineCases12: Int,
    val spiritBottles750ml: Int,
    val spiritCases12: Int,
    val beerCans12Oz: Int,
    val beerCases24: Int,
    val halfBarrelKegs: Int,
    val sixthBarrelKegs: Int,
    val mixerTwoLiterBottles: Int,
    val chillingIceLbs: Int,
    val servingIceLbs: Int,
    val totalIceLbs: Int,
    val iceBags10Lb: Int,
    val iceBags20Lb: Int,
    val coolers60Qt: Int,
    val fullChafingPans: Int,
    val halfChafingPans: Int,
    val sternoCans: Int,
    val totalGlasses: Int,
    val glasswareRacks25: Int,
) {
    val totalBottles750ml: Int
        get() = wineBottles750ml + spiritBottles750ml
}

data class ProposalQuote(
    val beverageServiceFeeUsd: Double,
    val iceSupplyUsd: Double,
    val glasswareRentalUsd: Double,
    val chafingFuelUsd: Double,
    val totalQuoteUsd: Double,
)

data class EventScalerResult(
    val input: EventScalerInput,
    val drinksPerGuest: Double,
    val rawTotalPours: Int,
    val bufferedTotalPours: Int,
    val winePours: Int,
    val beerPours: Int,
    val spiritPours: Int,
    val zeroProofPours: Int,
    val equipment: EquipmentBreakdown,
    val quote: ProposalQuote,
    val hourlyDepletion: List<HourlyDepletionPoint>,
)

@Serializable
data class VendorOption(
    val id: String,
    val vendorName: String,
    val wineCasePriceUsd: Double,
    val spiritBottlePriceUsd: Double,
    val beerCasePriceUsd: Double,
    val kegHalfPriceUsd: Double,
    val deliveryFeeUsd: Double,
)

data class VendorCostComparison(
    val vendor: VendorOption,
    val estimatedTotalUsd: Double,
    val isBestValue: Boolean,
)

@Serializable
data class DrinkPreset(
    val id: String,
    val name: String,
    val barStyle: BarServiceStyle,
    val mix: DrinkMixRatios,
    val winePourOz: Double = 5.0,
    val spiritPourOz: Double = 1.5,
    val notes: String = "",
)

data class ParsedInquiryResult(
    val suggestedEventName: String,
    val clientName: String,
    val guestCount: Int?,
    val durationHours: Double?,
    val weatherCondition: WeatherCondition?,
    val barServiceStyle: BarServiceStyle?,
    val chafingCourseStyle: ChafingCourseStyle?,
    val dietaryFlags: List<String>,
    val confidenceSummary: String,
    val sourceEngine: String,
)
