package com.northfield.pourscale.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.northfield.pourscale.data.EventRepository
import com.northfield.pourscale.data.ai.MenuPrepAiRepository
import com.northfield.pourscale.data.billing.BillingProductId
import com.northfield.pourscale.data.billing.EntitlementRepository
import com.northfield.pourscale.data.billing.EntitlementState
import com.northfield.pourscale.data.preferences.AppPreferences
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import com.northfield.pourscale.data.sync.CloudSyncRepository
import com.northfield.pourscale.data.sync.CloudSyncState
import com.northfield.pourscale.domain.BarServiceStyle
import com.northfield.pourscale.domain.ChafingCourseStyle
import com.northfield.pourscale.domain.DrinkMixRatios
import com.northfield.pourscale.domain.DrinkPreset
import com.northfield.pourscale.domain.EventScalerEngine
import com.northfield.pourscale.domain.EventScalerInput
import com.northfield.pourscale.domain.EventScalerResult
import com.northfield.pourscale.domain.ExportCodec
import com.northfield.pourscale.domain.ParsedInquiryResult
import com.northfield.pourscale.domain.PdfProposalWriter
import com.northfield.pourscale.domain.VendorCostComparison
import com.northfield.pourscale.domain.VendorOption
import com.northfield.pourscale.domain.WeatherCondition
import com.northfield.pourscale.ui.components.ScalerStage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class PourSheet {
    HISTORY_AND_VENDORS,
    SUBSCRIPTION,
    SETTINGS,
}

data class PourScaleUiState(
    val currentStage: ScalerStage = ScalerStage.PROFILE,
    val activeInput: EventScalerInput = EventScalerInput(),
    val result: EventScalerResult = EventScalerEngine.calculate(EventScalerInput()),
    val savedEvents: List<EventScalerInput> = emptyList(),
    val vendors: List<VendorOption> = emptyList(),
    val vendorComparisons: List<VendorCostComparison> = emptyList(),
    val presets: List<DrinkPreset> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val inquiryText: String = "",
    val isParsingInquiry: Boolean = false,
    val lastParsedInquiry: ParsedInquiryResult? = null,
    val activeSheet: PourSheet? = null,
    val statusBanner: String? = null,
    val isLoading: Boolean = true,
)

class PourScaleViewModel(
    private val eventRepo: EventRepository,
    private val prefsRepo: AppPreferencesRepository,
    private val entitlementRepo: EntitlementRepository,
    private val aiRepo: MenuPrepAiRepository,
    private val syncRepo: CloudSyncRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PourScaleUiState())
    val uiState: StateFlow<PourScaleUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null

    init {
        entitlementRepo.initialize()
        viewModelScope.launch {
            eventRepo.ensureSeedData()
            val prefs = prefsRepo.getSnapshot()
            val initialEvent = eventRepo.getEventById(prefs.activeEventId)
                ?: eventRepo.getAllEventsSnapshot().firstOrNull()
                ?: EventScalerInput()
            applyActiveInput(initialEvent, persist = false)
            _uiState.update { it.copy(isLoading = false) }
        }

        viewModelScope.launch {
            combine(
                eventRepo.eventsFlow,
                eventRepo.vendorsFlow,
                eventRepo.presetsFlow,
                prefsRepo.preferencesFlow,
            ) { events, vendors, presets, prefs ->
                Quad(events, vendors, presets, prefs)
            }.collect { (events, vendors, presets, prefs) ->
                _uiState.update { current ->
                    val comparisons = EventScalerEngine.compareVendors(current.result, vendors)
                    current.copy(
                        savedEvents = events,
                        vendors = vendors,
                        vendorComparisons = comparisons,
                        presets = presets,
                        preferences = prefs,
                    )
                }
            }
        }

        viewModelScope.launch {
            entitlementRepo.state.collect { ent ->
                _uiState.update { it.copy(entitlement = ent) }
            }
        }

        viewModelScope.launch {
            syncRepo.state.collect { sync ->
                _uiState.update { it.copy(cloudSync = sync) }
            }
        }
    }

    fun selectStage(stage: ScalerStage) {
        _uiState.update { it.copy(currentStage = stage) }
    }

    fun nextStage() {
        val next = when (_uiState.value.currentStage) {
            ScalerStage.PROFILE -> ScalerStage.MATRIX
            ScalerStage.MATRIX -> ScalerStage.QUOTE
            ScalerStage.QUOTE -> ScalerStage.QUOTE
        }
        selectStage(next)
    }

    fun previousStage() {
        val prev = when (_uiState.value.currentStage) {
            ScalerStage.PROFILE -> ScalerStage.PROFILE
            ScalerStage.MATRIX -> ScalerStage.PROFILE
            ScalerStage.QUOTE -> ScalerStage.MATRIX
        }
        selectStage(prev)
    }

    fun openSheet(sheet: PourSheet?) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
        entitlementRepo.clearStatusMessage()
        syncRepo.clearStatusMessage()
    }

    fun updateEventName(name: String) {
        updateInput { it.copy(eventName = name.take(80)) }
    }

    fun updateGuestCount(guests: Int) {
        updateInput { it.copy(guestCount = guests.coerceIn(1, 5000)) }
    }

    fun updateDurationHours(hours: Double) {
        updateInput { it.copy(durationHours = hours.coerceIn(1.0, 12.0)) }
    }

    fun updateWeather(weather: WeatherCondition) {
        updateInput { it.copy(weatherCondition = weather) }
    }

    fun updateBarStyle(style: BarServiceStyle) {
        updateInput { it.copy(barServiceStyle = style, drinkMix = style.defaultMix) }
    }

    fun updateChafingStyle(style: ChafingCourseStyle) {
        updateInput { it.copy(chafingCourseStyle = style) }
    }

    fun updateDrinkMix(mix: DrinkMixRatios) {
        updateInput { it.copy(drinkMix = mix) }
    }

    fun updatePourAndBuffers(
        winePourOz: Double = _uiState.value.activeInput.winePourOz,
        spiritPourOz: Double = _uiState.value.activeInput.spiritPourOz,
        spillagePercent: Double = _uiState.value.activeInput.spillageBufferPercent,
        glasswarePercent: Double = _uiState.value.activeInput.glasswareBufferPercent,
    ) {
        updateInput {
            it.copy(
                winePourOz = winePourOz.coerceIn(3.0, 9.0),
                spiritPourOz = spiritPourOz.coerceIn(1.0, 3.0),
                spillageBufferPercent = spillagePercent.coerceIn(0.0, 25.0),
                glasswareBufferPercent = glasswarePercent.coerceIn(0.0, 50.0),
            )
        }
    }

    fun updateQuoteRates(
        serviceFeePerGuest: Double = _uiState.value.activeInput.serviceFeePerGuestUsd,
        iceBagRate: Double = _uiState.value.activeInput.iceBagRateUsd,
        glassRackRate: Double = _uiState.value.activeInput.glassRackRateUsd,
    ) {
        updateInput {
            it.copy(
                serviceFeePerGuestUsd = serviceFeePerGuest.coerceIn(0.0, 250.0),
                iceBagRateUsd = iceBagRate.coerceIn(0.0, 40.0),
                glassRackRateUsd = glassRackRate.coerceIn(0.0, 80.0),
            )
        }
    }

    fun updateDietaryNotes(notes: String) {
        updateInput { it.copy(dietaryNotes = notes.take(240)) }
    }

    fun updateInquiryText(text: String) {
        _uiState.update { it.copy(inquiryText = text.take(4000)) }
    }

    fun handleIncomingShareText(sharedText: String) {
        if (sharedText.isBlank()) return
        _uiState.update {
            it.copy(
                inquiryText = sharedText.take(4000),
                currentStage = ScalerStage.PROFILE,
                activeSheet = null,
            )
        }
        parseInquiry(menuPhoto = null)
    }

    fun parseInquiry(menuPhoto: Bitmap? = null) {
        val text = _uiState.value.inquiryText
        if (text.isBlank() && menuPhoto == null) {
            _uiState.update { it.copy(statusBanner = "Paste a client email/SMS or pick a menu photo first.") }
            return
        }
        if (menuPhoto != null && !_uiState.value.entitlement.isPro) {
            _uiState.update {
                it.copy(
                    statusBanner = "Handwritten menu photo OCR is a Pro feature. Upgrade or enable Preview Pro.",
                    activeSheet = PourSheet.SUBSCRIPTION,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isParsingInquiry = true) }
            val parsed = aiRepo.parseMenuOrInquiry(text, menuPhoto)
            _uiState.update {
                it.copy(
                    isParsingInquiry = false,
                    lastParsedInquiry = parsed,
                    statusBanner = "${parsed.sourceEngine}: ${parsed.confidenceSummary}",
                )
            }
            applyParsedInquiry(parsed)
        }
    }

    private fun applyParsedInquiry(parsed: ParsedInquiryResult) {
        updateInput { current ->
            val nextStyle = parsed.barServiceStyle ?: current.barServiceStyle
            current.copy(
                eventName = parsed.suggestedEventName.ifBlank { current.eventName },
                clientName = parsed.clientName.ifBlank { current.clientName },
                guestCount = parsed.guestCount ?: current.guestCount,
                durationHours = parsed.durationHours ?: current.durationHours,
                weatherCondition = parsed.weatherCondition ?: current.weatherCondition,
                barServiceStyle = nextStyle,
                drinkMix = if (parsed.barServiceStyle != null) nextStyle.defaultMix else current.drinkMix,
                chafingCourseStyle = parsed.chafingCourseStyle ?: current.chafingCourseStyle,
                dietaryNotes = parsed.dietaryFlags.joinToString(", ").ifBlank { current.dietaryNotes },
            )
        }
    }

    fun createNewEvent() {
        val state = _uiState.value
        if (!state.entitlement.isPro && state.savedEvents.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    statusBanner = "Free tier holds 1 active event. Upgrade to Pro for unlimited events.",
                    activeSheet = PourSheet.SUBSCRIPTION,
                )
            }
            return
        }
        val newEvent = EventScalerInput(
            id = "evt-${UUID.randomUUID().toString().take(8)}",
            eventName = "New Event #${state.savedEvents.size + 1}",
            guestCount = 80,
            durationHours = 4.0,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            eventRepo.saveEvent(newEvent)
            prefsRepo.setActiveEventId(newEvent.id)
            applyActiveInput(newEvent, persist = false)
            _uiState.update {
                it.copy(
                    activeSheet = null,
                    currentStage = ScalerStage.PROFILE,
                    statusBanner = "Created ${newEvent.eventName}.",
                )
            }
        }
    }

    fun selectSavedEvent(event: EventScalerInput) {
        viewModelScope.launch {
            prefsRepo.setActiveEventId(event.id)
            applyActiveInput(event, persist = false)
            _uiState.update { it.copy(activeSheet = null, statusBanner = "Loaded ${event.eventName}.") }
        }
    }

    fun deleteSavedEvent(eventId: String) {
        viewModelScope.launch {
            val remaining = _uiState.value.savedEvents.filterNot { it.id == eventId }
            eventRepo.deleteEvent(eventId)
            val fallback = remaining.firstOrNull() ?: EventScalerInput()
            if (remaining.isEmpty()) {
                eventRepo.saveEvent(fallback)
            }
            prefsRepo.setActiveEventId(fallback.id)
            applyActiveInput(fallback, persist = false)
        }
    }

    fun applyPreset(preset: DrinkPreset) {
        updateInput {
            it.copy(
                barServiceStyle = preset.barStyle,
                drinkMix = preset.mix,
                winePourOz = preset.winePourOz,
                spiritPourOz = preset.spiritPourOz,
            )
        }
        _uiState.update { it.copy(activeSheet = null, statusBanner = "Applied preset: ${preset.name}") }
    }

    fun exportCsvString(): String = ExportCodec.toCsvShoppingList(_uiState.value.result)

    fun exportPlainTextString(): String = ExportCodec.toPlainTextPrepList(_uiState.value.result)

    fun generateProposalPdf(context: Context): File? {
        if (!_uiState.value.entitlement.isPro) {
            _uiState.update {
                it.copy(
                    statusBanner = "Branded PDF Client Proposals are a Pro feature.",
                    activeSheet = PourSheet.SUBSCRIPTION,
                )
            }
            return null
        }
        return runCatching {
            PdfProposalWriter.writeProposalPdf(
                context = context,
                companyBrand = _uiState.value.preferences.companyBrandName,
                result = _uiState.value.result,
            )
        }.onFailure { err ->
            _uiState.update { it.copy(statusBanner = "PDF export failed: ${err.message}") }
        }.getOrNull()
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val parsed = ExportCodec.parseJsonBackup(rawJson)
                val toImport = if (_uiState.value.entitlement.isPro) parsed else parsed.take(1)
                eventRepo.importEvents(toImport)
                toImport.firstOrNull()?.let { first ->
                    prefsRepo.setActiveEventId(first.id)
                    applyActiveInput(first, persist = false)
                }
                _uiState.update { it.copy(statusBanner = "Imported ${toImport.size} event plan(s).") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusBanner = "Import rejected: ${err.message}") }
            }
        }
    }

    fun exportJsonBackup(): String = ExportCodec.toJsonBackup(_uiState.value.savedEvents)

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUseDynamicColor(enabled) }
    }

    fun setCompanyBrandName(name: String) {
        viewModelScope.launch { prefsRepo.setCompanyBrandName(name) }
    }

    fun setDefaultMultipliers(
        winePourOz: Double,
        spiritPourOz: Double,
        spillagePercent: Double,
        glasswarePercent: Double,
    ) {
        viewModelScope.launch {
            prefsRepo.setDefaultMultipliers(winePourOz, spiritPourOz, spillagePercent, glasswarePercent)
            _uiState.update { it.copy(statusBanner = "Saved default bar multipliers.") }
        }
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        viewModelScope.launch { entitlementRepo.setDebugPreviewPro(enabled) }
    }

    fun launchPurchase(activity: Activity, productId: BillingProductId) {
        entitlementRepo.launchPurchase(activity, productId)
    }

    fun restorePurchases() {
        entitlementRepo.restorePurchases()
    }

    fun refreshPurchasesOnResume() {
        entitlementRepo.refreshPurchases()
    }

    fun signInGoogle(activity: Activity) {
        viewModelScope.launch { syncRepo.signInWithGoogle(activity) }
    }

    fun signOutGoogle() {
        viewModelScope.launch { syncRepo.signOut() }
    }

    fun syncNow() {
        if (!_uiState.value.entitlement.isPro) {
            _uiState.update {
                it.copy(
                    statusBanner = "Cloud Sync is a Pro feature.",
                    activeSheet = PourSheet.SUBSCRIPTION,
                )
            }
            return
        }
        viewModelScope.launch {
            val state = _uiState.value
            syncRepo.syncEventsAndPresets(
                events = state.savedEvents,
                presets = state.presets,
                brandName = state.preferences.companyBrandName,
            )
        }
    }

    private fun updateInput(transform: (EventScalerInput) -> EventScalerInput) {
        val updated = transform(_uiState.value.activeInput)
        applyActiveInput(updated, persist = true)
    }

    private fun applyActiveInput(input: EventScalerInput, persist: Boolean) {
        val calc = EventScalerEngine.calculate(input)
        _uiState.update { current ->
            current.copy(
                activeInput = calc.input,
                result = calc,
                vendorComparisons = EventScalerEngine.compareVendors(calc, current.vendors),
            )
        }
        if (persist) {
            saveJob?.cancel()
            saveJob = viewModelScope.launch {
                delay(250)
                eventRepo.saveEvent(calc.input)
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appCtx = context.applicationContext
            val db = com.northfield.pourscale.data.local.PourScaleDatabase.getInstance(appCtx)
            val prefs = AppPreferencesRepository(appCtx)
            val billing = com.northfield.pourscale.data.billing.PlayBillingEntitlementRepository(appCtx, prefs)
            val ai = MenuPrepAiRepository(appCtx)
            val sync = CloudSyncRepository(appCtx)
            val events = EventRepository(db)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = PourScaleViewModel(
                    eventRepo = events,
                    prefsRepo = prefs,
                    entitlementRepo = billing,
                    aiRepo = ai,
                    syncRepo = sync,
                ) as T
            }
        }
    }
}
