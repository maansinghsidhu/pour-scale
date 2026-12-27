package com.northfield.pourscale.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.northfield.pourscale.domain.BarServiceStyle
import com.northfield.pourscale.domain.ChafingCourseStyle
import com.northfield.pourscale.domain.DrinkMixRatios
import com.northfield.pourscale.domain.EventScalerInput
import com.northfield.pourscale.domain.WeatherCondition

@Entity(tableName = "event_plans")
data class EventPlanEntity(
    @PrimaryKey val id: String,
    val eventName: String,
    val clientName: String,
    val guestCount: Int,
    val durationHours: Double,
    val weatherCondition: String,
    val barServiceStyle: String,
    val chafingCourseStyle: String,
    val winePourOz: Double,
    val spiritPourOz: Double,
    val beerPourOz: Double,
    val spillageBufferPercent: Double,
    val glasswareBufferPercent: Double,
    val baseFirstHourRate: Double,
    val hourlyDecayRate: Double,
    val mixBeer: Int,
    val mixWine: Int,
    val mixSpirits: Int,
    val mixZeroProof: Int,
    val dietaryNotes: String,
    val serviceFeePerGuestUsd: Double,
    val iceBagRateUsd: Double,
    val glassRackRateUsd: Double,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(): EventScalerInput = EventScalerInput(
        id = id,
        eventName = eventName,
        clientName = clientName,
        guestCount = guestCount,
        durationHours = durationHours,
        weatherCondition = WeatherCondition.entries.firstOrNull { it.name == weatherCondition }
            ?: WeatherCondition.MILD_OUTDOOR,
        barServiceStyle = BarServiceStyle.entries.firstOrNull { it.name == barServiceStyle }
            ?: BarServiceStyle.FULL_OPEN_BAR,
        chafingCourseStyle = ChafingCourseStyle.entries.firstOrNull { it.name == chafingCourseStyle }
            ?: ChafingCourseStyle.BUFFET_TWO_ENTREE,
        winePourOz = winePourOz,
        spiritPourOz = spiritPourOz,
        beerPourOz = beerPourOz,
        spillageBufferPercent = spillageBufferPercent,
        glasswareBufferPercent = glasswareBufferPercent,
        baseFirstHourRate = baseFirstHourRate,
        hourlyDecayRate = hourlyDecayRate,
        drinkMix = DrinkMixRatios(mixBeer, mixWine, mixSpirits, mixZeroProof),
        dietaryNotes = dietaryNotes,
        serviceFeePerGuestUsd = serviceFeePerGuestUsd,
        iceBagRateUsd = iceBagRateUsd,
        glassRackRateUsd = glassRackRateUsd,
        updatedAtEpochMs = updatedAtEpochMs,
    )

    companion object {
        fun fromDomain(input: EventScalerInput): EventPlanEntity = EventPlanEntity(
            id = input.id,
            eventName = input.eventName,
            clientName = input.clientName,
            guestCount = input.guestCount,
            durationHours = input.durationHours,
            weatherCondition = input.weatherCondition.name,
            barServiceStyle = input.barServiceStyle.name,
            chafingCourseStyle = input.chafingCourseStyle.name,
            winePourOz = input.winePourOz,
            spiritPourOz = input.spiritPourOz,
            beerPourOz = input.beerPourOz,
            spillageBufferPercent = input.spillageBufferPercent,
            glasswareBufferPercent = input.glasswareBufferPercent,
            baseFirstHourRate = input.baseFirstHourRate,
            hourlyDecayRate = input.hourlyDecayRate,
            mixBeer = input.drinkMix.beer,
            mixWine = input.drinkMix.wine,
            mixSpirits = input.drinkMix.spirits,
            mixZeroProof = input.drinkMix.zeroProof,
            dietaryNotes = input.dietaryNotes,
            serviceFeePerGuestUsd = input.serviceFeePerGuestUsd,
            iceBagRateUsd = input.iceBagRateUsd,
            glassRackRateUsd = input.glassRackRateUsd,
            updatedAtEpochMs = input.updatedAtEpochMs,
        )
    }
}

@Entity(tableName = "vendor_prices")
data class VendorPriceEntity(
    @PrimaryKey val id: String,
    val vendorName: String,
    val wineCasePriceUsd: Double,
    val spiritBottlePriceUsd: Double,
    val beerCasePriceUsd: Double,
    val kegHalfPriceUsd: Double,
    val deliveryFeeUsd: Double,
)

@Entity(tableName = "drink_presets")
data class DrinkPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val barStyle: String,
    val mixBeer: Int,
    val mixWine: Int,
    val mixSpirits: Int,
    val mixZeroProof: Int,
    val winePourOz: Double,
    val spiritPourOz: Double,
    val notes: String,
)
