package com.northfield.pourscale.ui

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.northfield.pourscale.data.EventRepository
import com.northfield.pourscale.data.ai.MenuPrepAiRepository
import com.northfield.pourscale.data.billing.AppTier
import com.northfield.pourscale.data.billing.BillingProductId
import com.northfield.pourscale.data.billing.EntitlementRepository
import com.northfield.pourscale.data.billing.EntitlementState
import com.northfield.pourscale.data.local.PourScaleDatabase
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import com.northfield.pourscale.data.sync.CloudSyncRepository
import com.northfield.pourscale.domain.WeatherCondition
import com.northfield.pourscale.ui.components.ScalerStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

private class FakeEntitlementRepository : EntitlementRepository {
    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state

    override fun initialize() = Unit
    override fun refreshPurchases() = Unit
    override fun launchPurchase(activity: Activity, productId: BillingProductId) = Unit
    override fun restorePurchases() = Unit
    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    override suspend fun setDebugPreviewPro(enabled: Boolean) {
        _state.value = _state.value.copy(
            tier = if (enabled) AppTier.PRO else AppTier.FREE,
            debugPreviewProEnabled = enabled,
            activeProductId = if (enabled) "preview_pro" else null,
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PourScaleViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var db: PourScaleDatabase
    private lateinit var store: ViewModelStore
    private lateinit var viewModel: PourScaleViewModel
    private lateinit var fakeEntitlement: FakeEntitlementRepository

    @get:org.junit.Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PourScaleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeEntitlement = FakeEntitlementRepository()
        val prefsFile = File(tempFolder.newFolder(), "pourscale_test.preferences_pb")
        store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T = PourScaleViewModel(
                eventRepo = EventRepository(db, ioDispatcher = testDispatcher),
                prefsRepo = AppPreferencesRepository.createInTempFile(prefsFile, testDispatcher),
                entitlementRepo = fakeEntitlement,
                aiRepo = MenuPrepAiRepository(context, ioDispatcher = testDispatcher),
                syncRepo = CloudSyncRepository(context),
            ) as T
        }
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
        viewModel = ViewModelProvider(owner, factory)[PourScaleViewModel::class.java]
    }

    @After
    fun teardown() {
        store.clear()
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun awaitLoaded() {
        withContext(Dispatchers.Default) {
            withTimeout(5000) {
                while (viewModel.uiState.value.isLoading) {
                    delay(10)
                }
            }
        }
    }

    @Test
    fun `updating guest count and weather recalculates state flow and navigates stages`() = runTest(testDispatcher) {
        awaitLoaded()
        advanceUntilIdle()
        viewModel.uiState.test {
            val initial = awaitItem()
            assertFalse(initial.isLoading)

            viewModel.updateGuestCount(200)
            val updatedGuests = awaitItem()
            assertEquals(200, updatedGuests.activeInput.guestCount)

            viewModel.updateWeather(WeatherCondition.HOT_OUTDOOR)
            val updatedWeather = awaitItem()
            assertEquals(WeatherCondition.HOT_OUTDOOR, updatedWeather.activeInput.weatherCondition)
            assertEquals(560, updatedWeather.result.equipment.totalIceLbs)

            viewModel.nextStage()
            assertEquals(ScalerStage.MATRIX, awaitItem().currentStage)
            viewModel.nextStage()
            assertEquals(ScalerStage.QUOTE, awaitItem().currentStage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `free tier blocks second event and pro preview unlocks multi event and pdf`() = runTest(testDispatcher) {
        awaitLoaded()
        advanceUntilIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()

        viewModel.createNewEvent()
        advanceUntilIdle()
        assertEquals(PourSheet.SUBSCRIPTION, viewModel.uiState.value.activeSheet)
        assertEquals(null, viewModel.generateProposalPdf(context))

        viewModel.setDebugPreviewPro(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.entitlement.isPro)

        viewModel.createNewEvent()
        withContext(Dispatchers.Default) {
            withTimeout(5000) {
                while (viewModel.uiState.value.savedEvents.size < 2) {
                    delay(10)
                }
            }
        }
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.savedEvents.size)
        val pdfFile = viewModel.generateProposalPdf(context)
        assertTrue(pdfFile != null && pdfFile.exists())
    }

    @Test
    fun `share intent text auto scales headcount and duration`() = runTest(testDispatcher) {
        awaitLoaded()
        advanceUntilIdle()
        viewModel.handleIncomingShareText("Need bar for 180 guests, 5 hours outdoor patio corporate gala.")
        withContext(Dispatchers.Default) {
            withTimeout(5000) {
                while (viewModel.uiState.value.activeInput.guestCount != 180) {
                    delay(10)
                }
            }
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(180, state.activeInput.guestCount)
        assertEquals(5.0, state.activeInput.durationHours, 0.01)
        assertEquals(WeatherCondition.MILD_OUTDOOR, state.activeInput.weatherCondition)
    }
}
