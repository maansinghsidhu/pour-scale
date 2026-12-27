package com.northfield.pourscale.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object EventScalerEngine {
    private const val BOTTLE_750ML_OZ = 25.36
    private const val HALF_BARREL_KEG_POURS_12OZ = 165.0
    private const val SIXTH_BARREL_KEG_POURS_12OZ = 55.0
    private const val COOLER_60QT_ICE_CAPACITY_LBS = 55.0
    private const val GLASSWARE_RACK_CAPACITY = 25.0
    private const val STERNO_UNIT_PRICE_USD = 2.75
    private const val CHAFING_PAN_RENTAL_USD = 18.0

    fun calculate(rawInput: EventScalerInput): EventScalerResult {
        val input = sanitizeInput(rawInput)
        val hoursAfterFirst = max(0.0, input.durationHours - 1.0)
        val baseDrinks = input.baseFirstHourRate + (hoursAfterFirst * input.hourlyDecayRate)
        val drinksPerGuest = baseDrinks * input.weatherCondition.tempFactor * input.barServiceStyle.barWeight

        val rawTotalPours = (input.guestCount * drinksPerGuest).roundToInt()
        val spillageMultiplier = 1.0 + (input.spillageBufferPercent / 100.0)
        val bufferedTotalPours = ceil(input.guestCount * drinksPerGuest * spillageMultiplier).toInt()

        val mix = input.drinkMix.normalized()
        val winePours = (bufferedTotalPours * mix.wineFraction).roundToInt()
        val beerPours = (bufferedTotalPours * mix.beerFraction).roundToInt()
        val spiritPours = (bufferedTotalPours * mix.spiritFraction).roundToInt()
        val zeroProofPours = max(0, bufferedTotalPours - winePours - beerPours - spiritPours)

        val wineBottles = if (winePours == 0) {
            0
        } else {
            ceil((winePours * input.winePourOz) / BOTTLE_750ML_OZ).toInt()
        }
        val spiritBottles = if (spiritPours == 0) {
            0
        } else {
            ceil((spiritPours * input.spiritPourOz) / BOTTLE_750ML_OZ).toInt()
        }
        val beerCans = if (beerPours == 0) {
            0
        } else {
            ceil(beerPours * (input.beerPourOz / 12.0)).toInt()
        }
        val mixerTwoLiters = if (zeroProofPours + spiritPours == 0) {
            0
        } else {
            val totalMixerOz = (zeroProofPours * 10.0) + (spiritPours * 4.5)
            ceil(totalMixerOz / 67.6).toInt()
        }

        val chillingIceLbs = ceil(input.guestCount * 1.5 * input.weatherCondition.outdoorHeatMult).toInt()
        val servingIceLbs = ceil(input.guestCount * 0.5 * input.weatherCondition.outdoorHeatMult).toInt()
        val totalIceLbs = chillingIceLbs + servingIceLbs

        val fullPans = ceil((input.guestCount / 25.0) * input.chafingCourseStyle.fullPansPer25Guests).toInt()
        val halfPans = ceil((input.guestCount / 50.0) * input.chafingCourseStyle.halfPansPer50Guests).toInt()
        val sternosPerPan = if (input.durationHours > 4.0) 3 else 2
        val sternoCans = (fullPans * sternosPerPan) + halfPans

        val totalGlasses = ceil(
            input.guestCount * input.barServiceStyle.glassesPerGuest * (1.0 + input.glasswareBufferPercent / 100.0),
        ).toInt()
        val glasswareRacks = ceil(totalGlasses / GLASSWARE_RACK_CAPACITY).toInt()

        val equipment = EquipmentBreakdown(
            wineBottles750ml = wineBottles,
            wineCases12 = ceil(wineBottles / 12.0).toInt(),
            spiritBottles750ml = spiritBottles,
            spiritCases12 = ceil(spiritBottles / 12.0).toInt(),
            beerCans12Oz = beerCans,
            beerCases24 = ceil(beerCans / 24.0).toInt(),
            halfBarrelKegs = if (beerPours == 0) 0 else ceil(beerPours / HALF_BARREL_KEG_POURS_12OZ).toInt(),
            sixthBarrelKegs = if (beerPours == 0) 0 else ceil(beerPours / SIXTH_BARREL_KEG_POURS_12OZ).toInt(),
            mixerTwoLiterBottles = mixerTwoLiters,
            chillingIceLbs = chillingIceLbs,
            servingIceLbs = servingIceLbs,
            totalIceLbs = totalIceLbs,
            iceBags10Lb = ceil(totalIceLbs / 10.0).toInt(),
            iceBags20Lb = ceil(totalIceLbs / 20.0).toInt(),
            coolers60Qt = ceil(totalIceLbs / COOLER_60QT_ICE_CAPACITY_LBS).toInt(),
            fullChafingPans = fullPans,
            halfChafingPans = halfPans,
            sternoCans = sternoCans,
            totalGlasses = totalGlasses,
            glasswareRacks25 = glasswareRacks,
        )

        val quote = buildQuote(input, equipment)
        val timeline = buildHourlyTimeline(input, bufferedTotalPours)

        return EventScalerResult(
            input = input,
            drinksPerGuest = drinksPerGuest,
            rawTotalPours = rawTotalPours,
            bufferedTotalPours = bufferedTotalPours,
            winePours = winePours,
            beerPours = beerPours,
            spiritPours = spiritPours,
            zeroProofPours = zeroProofPours,
            equipment = equipment,
            quote = quote,
            hourlyDepletion = timeline,
        )
    }

    fun compareVendors(
        result: EventScalerResult,
        vendors: List<VendorOption>,
    ): List<VendorCostComparison> {
        if (vendors.isEmpty()) return emptyList()
        val totals = vendors.map { vendor ->
            val wineCost = result.equipment.wineCases12 * vendor.wineCasePriceUsd
            val spiritCost = result.equipment.spiritBottles750ml * vendor.spiritBottlePriceUsd
            val beerCost = result.equipment.beerCases24 * vendor.beerCasePriceUsd
            val total = wineCost + spiritCost + beerCost + vendor.deliveryFeeUsd
            vendor to total
        }
        val minTotal = totals.minOf { it.second }
        return totals
            .sortedBy { it.second }
            .map { (vendor, total) ->
                VendorCostComparison(
                    vendor = vendor,
                    estimatedTotalUsd = total,
                    isBestValue = total == minTotal,
                )
            }
    }

    private fun sanitizeInput(raw: EventScalerInput): EventScalerInput = raw.copy(
        guestCount = raw.guestCount.coerceIn(1, 5000),
        durationHours = raw.durationHours.coerceIn(1.0, 12.0),
        winePourOz = raw.winePourOz.coerceIn(3.0, 9.0),
        spiritPourOz = raw.spiritPourOz.coerceIn(1.0, 3.0),
        beerPourOz = raw.beerPourOz.coerceIn(8.0, 16.0),
        spillageBufferPercent = raw.spillageBufferPercent.coerceIn(0.0, 25.0),
        glasswareBufferPercent = raw.glasswareBufferPercent.coerceIn(0.0, 50.0),
        baseFirstHourRate = raw.baseFirstHourRate.coerceIn(0.5, 4.0),
        hourlyDecayRate = raw.hourlyDecayRate.coerceIn(0.3, 2.0),
        serviceFeePerGuestUsd = raw.serviceFeePerGuestUsd.coerceAtLeast(0.0),
        iceBagRateUsd = raw.iceBagRateUsd.coerceAtLeast(0.0),
        glassRackRateUsd = raw.glassRackRateUsd.coerceAtLeast(0.0),
    )

    private fun buildQuote(
        input: EventScalerInput,
        equipment: EquipmentBreakdown,
    ): ProposalQuote {
        val serviceFee = input.guestCount * input.serviceFeePerGuestUsd
        val iceCost = equipment.iceBags10Lb * input.iceBagRateUsd
        val glassCost = equipment.glasswareRacks25 * input.glassRackRateUsd
        val chafingCost = ((equipment.fullChafingPans + equipment.halfChafingPans) * CHAFING_PAN_RENTAL_USD) +
            (equipment.sternoCans * STERNO_UNIT_PRICE_USD)
        val total = serviceFee + iceCost + glassCost + chafingCost
        return ProposalQuote(
            beverageServiceFeeUsd = serviceFee,
            iceSupplyUsd = iceCost,
            glasswareRentalUsd = glassCost,
            chafingFuelUsd = chafingCost,
            totalQuoteUsd = total,
        )
    }

    private fun buildHourlyTimeline(
        input: EventScalerInput,
        bufferedTotalPours: Int,
    ): List<HourlyDepletionPoint> {
        val wholeHours = ceil(input.durationHours).toInt().coerceIn(1, 12)
        val weights = (1..wholeHours).map { hr ->
            if (hr == 1) {
                input.baseFirstHourRate
            } else {
                val lateNightTapering = 1.0 - ((hr - 2) * 0.08).coerceAtMost(0.42)
                input.hourlyDecayRate * lateNightTapering
            }
        }
        val weightSum = weights.sum().coerceAtLeast(1.0)

        var runningPours = 0
        return weights.mapIndexed { index, weight ->
            val hr = index + 1
            val pours = if (hr == wholeHours) {
                max(0, bufferedTotalPours - runningPours)
            } else {
                ((bufferedTotalPours * weight) / weightSum).roundToInt()
            }
            runningPours += pours
            val bottlesEquiv = ceil(runningPours / 7.5).toInt()
            val iceRemaining = max(12, 100 - ((hr * 85) / wholeHours))
            HourlyDepletionPoint(
                hourIndex = hr,
                label = if (hr == 1) "Hr 1 Peak" else "Hr $hr",
                poursThisHour = pours,
                cumulativePours = runningPours,
                cumulativeBottlesEquiv = bottlesEquiv,
                iceRemainingPercent = iceRemaining,
            )
        }
    }
}
