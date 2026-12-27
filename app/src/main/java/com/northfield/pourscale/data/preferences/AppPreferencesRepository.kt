package com.northfield.pourscale.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.pourScaleDataStore: DataStore<Preferences> by preferencesDataStore(name = "pourscale_prefs")

data class AppPreferences(
    val useDynamicColor: Boolean = false,
    val debugPreviewPro: Boolean = false,
    val defaultWinePourOz: Double = 5.0,
    val defaultSpiritPourOz: Double = 1.5,
    val defaultSpillagePercent: Double = 7.0,
    val defaultGlasswareBufferPercent: Double = 15.0,
    val companyBrandName: String = "Northfield Bar & Catering",
    val activeEventId: String = "active-event",
    val tileChecklistPhase: Int = 0,
    val lastSyncedIso: String = "",
)

class AppPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    constructor(
        context: Context,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(context.applicationContext.pourScaleDataStore, ioDispatcher)

    private object Keys {
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DEBUG_PREVIEW_PRO = booleanPreferencesKey("debug_preview_pro")
        val DEFAULT_WINE_POUR_OZ = doublePreferencesKey("default_wine_pour_oz")
        val DEFAULT_SPIRIT_POUR_OZ = doublePreferencesKey("default_spirit_pour_oz")
        val DEFAULT_SPILLAGE_PCT = doublePreferencesKey("default_spillage_pct")
        val DEFAULT_GLASSWARE_PCT = doublePreferencesKey("default_glassware_pct")
        val COMPANY_BRAND = stringPreferencesKey("company_brand")
        val ACTIVE_EVENT_ID = stringPreferencesKey("active_event_id")
        val TILE_PHASE = intPreferencesKey("tile_phase")
        val LAST_SYNCED_ISO = stringPreferencesKey("last_synced_iso")
    }

    val preferencesFlow: Flow<AppPreferences> = dataStore.data.map { prefs ->
        AppPreferences(
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            debugPreviewPro = prefs[Keys.DEBUG_PREVIEW_PRO] ?: false,
            defaultWinePourOz = prefs[Keys.DEFAULT_WINE_POUR_OZ] ?: 5.0,
            defaultSpiritPourOz = prefs[Keys.DEFAULT_SPIRIT_POUR_OZ] ?: 1.5,
            defaultSpillagePercent = prefs[Keys.DEFAULT_SPILLAGE_PCT] ?: 7.0,
            defaultGlasswareBufferPercent = prefs[Keys.DEFAULT_GLASSWARE_PCT] ?: 15.0,
            companyBrandName = prefs[Keys.COMPANY_BRAND] ?: "Northfield Bar & Catering",
            activeEventId = prefs[Keys.ACTIVE_EVENT_ID] ?: "active-event",
            tileChecklistPhase = prefs[Keys.TILE_PHASE] ?: 0,
            lastSyncedIso = prefs[Keys.LAST_SYNCED_ISO] ?: "",
        )
    }

    suspend fun getSnapshot(): AppPreferences = withContext(ioDispatcher) {
        preferencesFlow.first()
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(ioDispatcher) {
            dataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setDebugPreviewPro(enabled: Boolean) {
        withContext(ioDispatcher) {
            dataStore.edit { it[Keys.DEBUG_PREVIEW_PRO] = enabled }
        }
    }

    suspend fun setCompanyBrandName(name: String) {
        withContext(ioDispatcher) {
            dataStore.edit { it[Keys.COMPANY_BRAND] = name.take(64) }
        }
    }

    suspend fun setActiveEventId(eventId: String) {
        withContext(ioDispatcher) {
            dataStore.edit { it[Keys.ACTIVE_EVENT_ID] = eventId }
        }
    }

    suspend fun setDefaultMultipliers(
        winePourOz: Double,
        spiritPourOz: Double,
        spillagePercent: Double,
        glasswareBufferPercent: Double,
    ) {
        withContext(ioDispatcher) {
            dataStore.edit {
                it[Keys.DEFAULT_WINE_POUR_OZ] = winePourOz.coerceIn(3.0, 9.0)
                it[Keys.DEFAULT_SPIRIT_POUR_OZ] = spiritPourOz.coerceIn(1.0, 3.0)
                it[Keys.DEFAULT_SPILLAGE_PCT] = spillagePercent.coerceIn(0.0, 25.0)
                it[Keys.DEFAULT_GLASSWARE_PCT] = glasswareBufferPercent.coerceIn(0.0, 50.0)
            }
        }
    }

    suspend fun cycleTilePhase(): Int = withContext(ioDispatcher) {
        var next = 0
        dataStore.edit {
            val current = it[Keys.TILE_PHASE] ?: 0
            next = (current + 1) % 3
            it[Keys.TILE_PHASE] = next
        }
        next
    }

    suspend fun setLastSyncedIso(iso: String) {
        withContext(ioDispatcher) {
            dataStore.edit { it[Keys.LAST_SYNCED_ISO] = iso }
        }
    }

    companion object {
        fun createInTempFile(file: File, ioDispatcher: CoroutineDispatcher): AppPreferencesRepository {
            val ds = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(SupervisorJob() + ioDispatcher),
                produceFile = { file },
            )
            return AppPreferencesRepository(dataStore = ds, ioDispatcher = ioDispatcher)
        }
    }
}
