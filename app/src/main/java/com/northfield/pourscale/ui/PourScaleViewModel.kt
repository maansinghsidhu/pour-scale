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
                RepoBundle(events, vendors, presets, prefs)
            }.collect { bundle ->
                _uiState.update { current ->
                    current.copy(
                        savedEvents = bundle.events,
                        vendors = bundle.vendors,
                        vendorComparisons = EventScalerEngine.compareVendors(current.result, bundle.vendors),
                        presets = bundle.presets,
                        preferences = bundle.prefs,
                    )
                }
            }
        }

        viewModelScope.launch {
            entitlementRepo.state.collect { ent -> _uiState.update { it.copy(entitlement = ent) } }
        }
        viewModelScope.launch {
            syncRepo.state.collect { sync -> _uiState.update { it.copy(cloudSync = sync) } }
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

    fun updateGuestCount(guests: Int) {
        updateInput { it.copy(guestCount = guests.coerceIn(1, 5000)) }
    }

    fun updateWeather(weather: WeatherCondition) {
        updateInput { it.copy(weatherCondition = weather) }
    }

    fun updateInput(transform: (EventScalerInput) -> EventScalerInput) {
        applyActiveInput(transform(_uiState.value.activeInput), persist = true)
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
            if (remaining.isEmpty()) eventRepo.saveEvent(fallback)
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

    fun exportPayload(format: String): String = when (format) {
        "csv" -> ExportCodec.toCsvShoppingList(_uiState.value.result)
        "json" -> ExportCodec.toJsonBackup(_uiState.value.savedEvents)
        else -> ExportCodec.toPlainTextPrepList(_uiState.value.result)
    }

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

    fun updateSettings(dynamicColor: Boolean? = null, brandName: String? = null) {
        viewModelScope.launch {
            dynamicColor?.let { prefsRepo.setUseDynamicColor(it) }
            brandName?.let { prefsRepo.setCompanyBrandName(it) }
        }
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        viewModelScope.launch { entitlementRepo.setDebugPreviewPro(enabled) }
    }

    fun handleBillingAction(
        action: String,
        activity: Activity? = null,
        productId: BillingProductId? = null,
    ) {
        when (action) {
            "purchase" -> if (activity != null && productId != null) {
                entitlementRepo.launchPurchase(activity, productId)
            }
            "restore" -> entitlementRepo.restorePurchases()
            "resume" -> entitlementRepo.refreshPurchases()
        }
    }

    fun handleCloudAction(action: String, activity: Activity? = null) {
        viewModelScope.launch {
            when (action) {
                "sign_in" -> if (activity != null) syncRepo.signInWithGoogle(activity)
                "sign_out" -> syncRepo.signOut()
                "sync" -> {
                    if (!_uiState.value.entitlement.isPro) {
                        _uiState.update {
                            it.copy(
                                statusBanner = "Cloud Sync is a Pro feature.",
                                activeSheet = PourSheet.SUBSCRIPTION,
                            )
                        }
                        return@launch
                    }
                    val state = _uiState.value
                    syncRepo.syncEventsAndPresets(
                        events = state.savedEvents,
                        presets = state.presets,
                        brandName = state.preferences.companyBrandName,
                    )
                }
            }
        }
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

    private data class RepoBundle(
        val events: List<EventScalerInput>,
        val vendors: List<VendorOption>,
        val presets: List<DrinkPreset>,
        val prefs: AppPreferences,
    )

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
