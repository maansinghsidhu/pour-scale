package com.northfield.pourscale.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EventPlanEntity::class,
        VendorPriceEntity::class,
        DrinkPresetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PourScaleDatabase : RoomDatabase() {
    abstract fun eventPlanDao(): EventPlanDao
    abstract fun vendorPriceDao(): VendorPriceDao
    abstract fun drinkPresetDao(): DrinkPresetDao

    companion object {
        @Volatile
        private var instance: PourScaleDatabase? = null

        fun getInstance(context: Context): PourScaleDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PourScaleDatabase::class.java,
                "pourscale.db",
            ).build().also { instance = it }
        }
    }
}
