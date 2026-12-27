package com.northfield.pourscale.data

import com.northfield.pourscale.data.local.DrinkPresetEntity
import com.northfield.pourscale.data.local.EventPlanEntity
import com.northfield.pourscale.data.local.PourScaleDatabase
import com.northfield.pourscale.data.local.VendorPriceEntity
import com.northfield.pourscale.domain.BarServiceStyle
import com.northfield.pourscale.domain.DrinkMixRatios
import com.northfield.pourscale.domain.DrinkPreset
import com.northfield.pourscale.domain.EventScalerInput
import com.northfield.pourscale.domain.VendorOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class EventRepository(
    private val database: PourScaleDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val eventDao = database.eventPlanDao()
    private val vendorDao = database.vendorPriceDao()
    private val presetDao = database.drinkPresetDao()

    val eventsFlow: Flow<List<EventScalerInput>> = eventDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val vendorsFlow: Flow<List<VendorOption>> = vendorDao.observeAll().map { list ->
        list.map {
            VendorOption(
                id = it.id,
                vendorName = it.vendorName,
                wineCasePriceUsd = it.wineCasePriceUsd,
                spiritBottlePriceUsd = it.spiritBottlePriceUsd,
                beerCasePriceUsd = it.beerCasePriceUsd,
                kegHalfPriceUsd = it.kegHalfPriceUsd,
                deliveryFeeUsd = it.deliveryFeeUsd,
            )
        }
    }

    val presetsFlow: Flow<List<DrinkPreset>> = presetDao.observeAll().map { list ->
        list.map {
            DrinkPreset(
                id = it.id,
                name = it.name,
                barStyle = BarServiceStyle.entries.firstOrNull { style -> style.name == it.barStyle }
                    ?: BarServiceStyle.FULL_OPEN_BAR,
                mix = DrinkMixRatios(it.mixBeer, it.mixWine, it.mixSpirits, it.mixZeroProof),
                winePourOz = it.winePourOz,
                spiritPourOz = it.spiritPourOz,
                notes = it.notes,
            )
        }
    }

    suspend fun ensureSeedData() = withContext(ioDispatcher) {
        if (eventDao.count() == 0) {
            eventDao.upsert(
                EventPlanEntity.fromDomain(
                    EventScalerInput(
                        id = "active-event",
                        eventName = "Courtyard Wedding Reception",
                        guestCount = 120,
                        durationHours = 4.0,
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                ),
            )
        }
        if (vendorDao.count() == 0) {
            vendorDao.upsertAll(defaultVendors())
        }
        if (presetDao.count() == 0) {
            presetDao.upsertAll(defaultPresets())
        }
    }

    suspend fun saveEvent(input: EventScalerInput) = withContext(ioDispatcher) {
        eventDao.upsert(
            EventPlanEntity.fromDomain(
                input.copy(updatedAtEpochMs = System.currentTimeMillis()),
            ),
        )
    }

    suspend fun importEvents(inputs: List<EventScalerInput>) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        eventDao.upsertAll(
            inputs.mapIndexed { idx, item ->
                EventPlanEntity.fromDomain(item.copy(updatedAtEpochMs = now - idx))
            },
        )
    }

    suspend fun deleteEvent(id: String) = withContext(ioDispatcher) {
        eventDao.deleteById(id)
    }

    suspend fun getEventById(id: String): EventScalerInput? = withContext(ioDispatcher) {
        eventDao.getById(id)?.toDomain()
    }

    suspend fun getAllEventsSnapshot(): List<EventScalerInput> = withContext(ioDispatcher) {
        eventDao.getAll().map { it.toDomain() }
    }

    suspend fun savePreset(preset: DrinkPreset) = withContext(ioDispatcher) {
        presetDao.upsert(
            DrinkPresetEntity(
                id = preset.id,
                name = preset.name,
                barStyle = preset.barStyle.name,
                mixBeer = preset.mix.beer,
                mixWine = preset.mix.wine,
                mixSpirits = preset.mix.spirits,
                mixZeroProof = preset.mix.zeroProof,
                winePourOz = preset.winePourOz,
                spiritPourOz = preset.spiritPourOz,
                notes = preset.notes,
            ),
        )
    }

    private fun defaultVendors(): List<VendorPriceEntity> = listOf(
        VendorPriceEntity(
            id = "vendor-cellar",
            vendorName = "CellarDirect Wholesale",
            wineCasePriceUsd = 132.0,
            spiritBottlePriceUsd = 24.50,
            beerCasePriceUsd = 27.0,
            kegHalfPriceUsd = 168.0,
            deliveryFeeUsd = 35.0,
        ),
        VendorPriceEntity(
            id = "vendor-metro",
            vendorName = "Metro Beverage Depot",
            wineCasePriceUsd = 144.0,
            spiritBottlePriceUsd = 22.00,
            beerCasePriceUsd = 25.50,
            kegHalfPriceUsd = 158.0,
            deliveryFeeUsd = 50.0,
        ),
        VendorPriceEntity(
            id = "vendor-local",
            vendorName = "Heritage Craft Distributors",
            wineCasePriceUsd = 138.0,
            spiritBottlePriceUsd = 26.00,
            beerCasePriceUsd = 29.00,
            kegHalfPriceUsd = 172.0,
            deliveryFeeUsd = 0.0,
        ),
    )

    private fun defaultPresets(): List<DrinkPresetEntity> = listOf(
        DrinkPresetEntity(
            id = "preset-garden-wedding",
            name = "Summer Garden Wedding",
            barStyle = BarServiceStyle.SIGNATURE_COCKTAILS.name,
            mixBeer = 20,
            mixWine = 35,
            mixSpirits = 30,
            mixZeroProof = 15,
            winePourOz = 5.0,
            spiritPourOz = 1.5,
            notes = "Crisp Sauvignon Blanc, Spritz & 2 signature gin cocktails",
        ),
        DrinkPresetEntity(
            id = "preset-corporate-mixer",
            name = "Corporate Mixer (Beer & Wine)",
            barStyle = BarServiceStyle.BEER_AND_WINE.name,
            mixBeer = 45,
            mixWine = 40,
            mixSpirits = 0,
            mixZeroProof = 15,
            winePourOz = 5.0,
            spiritPourOz = 1.5,
            notes = "Fast-pour cans, Pinot Noir, Chardonnay & sparkling botanicals",
        ),
        DrinkPresetEntity(
            id = "preset-zero-proof",
            name = "Botanical Zero-Proof Bar",
            barStyle = BarServiceStyle.ZERO_PROOF.name,
            mixBeer = 0,
            mixWine = 0,
            mixSpirits = 0,
            mixZeroProof = 100,
            winePourOz = 5.0,
            spiritPourOz = 1.5,
            notes = "Citrus shrub spritz, ginger mule & cold-brew tonic",
        ),
    )
}
