package com.northfield.pourscale.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventPlanDao {
    @Query("SELECT * FROM event_plans ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<EventPlanEntity>>

    @Query("SELECT * FROM event_plans ORDER BY updatedAtEpochMs DESC")
    suspend fun getAll(): List<EventPlanEntity>

    @Query("SELECT * FROM event_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EventPlanEntity>)

    @Query("DELETE FROM event_plans WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM event_plans")
    suspend fun count(): Int
}

@Dao
interface VendorPriceDao {
    @Query("SELECT * FROM vendor_prices ORDER BY vendorName ASC")
    fun observeAll(): Flow<List<VendorPriceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VendorPriceEntity>)

    @Query("SELECT COUNT(*) FROM vendor_prices")
    suspend fun count(): Int
}

@Dao
interface DrinkPresetDao {
    @Query("SELECT * FROM drink_presets ORDER BY name ASC")
    fun observeAll(): Flow<List<DrinkPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DrinkPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DrinkPresetEntity>)

    @Query("DELETE FROM drink_presets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM drink_presets")
    suspend fun count(): Int
}
