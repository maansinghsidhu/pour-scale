package com.northfield.pourscale.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventScalerEngineTest {

    @Test
    fun `calculate scales bottles ice and racks deterministically for 120 guests`() {
        val input = EventScalerInput(
            guestCount = 120,
            durationHours = 4.0,
            weatherCondition = WeatherCondition.INDOOR_AC,
            barServiceStyle = BarServiceStyle.FULL_OPEN_BAR,
            spillageBufferPercent = 7.0,
            glasswareBufferPercent = 15.0,
        )

        val result = EventScalerEngine.calculate(input)

        // (2.0 + 3 * 0.9) * 1.0 * 1.18 = 4.7 * 1.18 = 5.546 drinks/guest
        assertEquals(5.546, result.drinksPerGuest, 0.001)
        assertTrue(result.bufferedTotalPours > result.rawTotalPours)
        assertEquals(
            (120 * 1.5 * 1.0).toInt() + (120 * 0.5 * 1.0).toInt(),
            result.equipment.totalIceLbs,
        )
        assertEquals(180, result.equipment.chillingIceLbs)
        assertEquals(60, result.equipment.servingIceLbs)
        assertEquals(240, result.equipment.totalIceLbs)
        assertTrue(result.equipment.wineBottles750ml > 0)
        assertTrue(result.equipment.spiritBottles750ml > 0)
        assertTrue(result.equipment.glasswareRacks25 > 0)
    }

    @Test
    fun `heatwave outdoor multiplier increases ice weight and drink demand`() {
        val indoor = EventScalerEngine.calculate(
            EventScalerInput(guestCount = 100, weatherCondition = WeatherCondition.INDOOR_AC),
        )
        val heatwave = EventScalerEngine.calculate(
            EventScalerInput(guestCount = 100, weatherCondition = WeatherCondition.HUMID_HEATWAVE),
        )

        assertTrue(heatwave.equipment.totalIceLbs > indoor.equipment.totalIceLbs)
        assertTrue(heatwave.drinksPerGuest > indoor.drinksPerGuest)
        assertTrue(heatwave.equipment.coolers60Qt >= indoor.equipment.coolers60Qt)
    }

    @Test
    fun `zero proof bar produces zero alcohol bottles and positive mixer bottles`() {
        val result = EventScalerEngine.calculate(
            EventScalerInput(
                guestCount = 80,
                barServiceStyle = BarServiceStyle.ZERO_PROOF,
                drinkMix = BarServiceStyle.ZERO_PROOF.defaultMix,
            ),
        )

        assertEquals(0, result.equipment.wineBottles750ml)
        assertEquals(0, result.equipment.spiritBottles750ml)
        assertEquals(0, result.equipment.beerCans12Oz)
        assertTrue(result.equipment.mixerTwoLiterBottles > 0)
    }

    @Test
    fun `boundary guest counts clamp safely and hourly depletion sums to buffered pours`() {
        val result = EventScalerEngine.calculate(
            EventScalerInput(guestCount = 0, durationHours = 5.0),
        )
        assertEquals(1, result.input.guestCount)
        assertEquals(5, result.hourlyDepletion.size)
        assertEquals(result.bufferedTotalPours, result.hourlyDepletion.sumOf { it.poursThisHour })
        assertTrue(result.hourlyDepletion.first().poursThisHour >= result.hourlyDepletion.last().poursThisHour)
    }

    @Test
    fun `vendor comparison marks lowest wholesale option as best value`() {
        val result = EventScalerEngine.calculate(EventScalerInput(guestCount = 150))
        val vendors = listOf(
            VendorOption("a", "Expensive Co", 200.0, 35.0, 40.0, 200.0, 80.0),
            VendorOption("b", "Value Wholesale", 110.0, 20.0, 22.0, 140.0, 15.0),
        )
        val ranked = EventScalerEngine.compareVendors(result, vendors)
        assertEquals("b", ranked.first().vendor.id)
        assertTrue(ranked.first().isBestValue)
        assertTrue(ranked[0].estimatedTotalUsd < ranked[1].estimatedTotalUsd)
    }
}
