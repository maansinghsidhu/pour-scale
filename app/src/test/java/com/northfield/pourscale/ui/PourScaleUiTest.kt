package com.northfield.pourscale.ui

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.pourscale.data.EventRepository
import com.northfield.pourscale.data.ai.MenuPrepAiRepository
import com.northfield.pourscale.data.billing.AppTier
import com.northfield.pourscale.data.billing.BillingProductId
import com.northfield.pourscale.data.billing.EntitlementRepository
import com.northfield.pourscale.data.billing.EntitlementState
import com.northfield.pourscale.data.local.PourScaleDatabase
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import com.northfield.pourscale.data.sync.CloudSyncRepository
import com.northfield.pourscale.ui.components.ScalerStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private class UiTestEntitlementRepo : EntitlementRepository {
    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state

    override fun initialize() = Unit
    override fun refreshPurchases() = Unit
    override fun launchPurchase(activity: android.app.Activity, productId: BillingProductId) = Unit
    override fun restorePurchases() = Unit
    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    override suspend fun setDebugPreviewPro(enabled: Boolean) {
        _state.value = _state.value.copy(
            tier = if (enabled) AppTier.PRO else AppTier.FREE,
            debugPreviewProEnabled = enabled,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class PourScaleUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var db: PourScaleDatabase
    private lateinit var store: ViewModelStore
    private lateinit var viewModel: PourScaleViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PourScaleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefsFile = File(tempFolder.newFolder(), "ui_test.preferences_pb")
        store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PourScaleViewModel(
                eventRepo = EventRepository(db),
                prefsRepo = AppPreferencesRepository.createInTempFile(prefsFile, Dispatchers.IO),
                entitlementRepo = UiTestEntitlementRepo(),
                aiRepo = MenuPrepAiRepository(context, ioDispatcher = Dispatchers.Main.immediate),
                syncRepo = CloudSyncRepository(context),
            ) as T
        }
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
        viewModel = ViewModelProvider(owner, factory)[PourScaleViewModel::class.java]
        runBlocking {
            withTimeout(5000) {
                while (viewModel.uiState.value.isLoading) {
                    delay(10)
                }
            }
        }
    }

    @After
    fun teardown() {
        store.clear()
        db.close()
    }

    @Test
    fun stepperWalksAllThreeStagesAndUpdatesCanvasAndQuote() {
        composeRule.setContent {
            PourScaleAppRoot(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cooler_packing_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("guest_plus_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("guest_count_value").assertTextContains("130")

        composeRule.onNodeWithTag("stage_tab_matrix").performClick()
        composeRule.waitForIdle()
        assertEquals(ScalerStage.MATRIX, viewModel.uiState.value.currentStage)
        composeRule.onNodeWithTag("depletion_timeline_canvas").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("stage_tab_quote").performClick()
        composeRule.waitForIdle()
        assertEquals(ScalerStage.QUOTE, viewModel.uiState.value.currentStage)
        composeRule.onNodeWithTag("proposal_total_quote").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("total_ice_metric").assertIsDisplayed()
    }

    @Test
    fun inquiryParserUpdatesHeadcountFromPastedEmail() {
        composeRule.setContent {
            PourScaleAppRoot(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ai_inquiry_input")
            .performScrollTo()
            .performTextReplacement("Outdoor reception for 210 guests, 4 hours, beer and wine.")
        composeRule.waitForIdle()
        assertEquals(
            "Outdoor reception for 210 guests, 4 hours, beer and wine.",
            viewModel.uiState.value.inquiryText,
        )
        composeRule.onNodeWithTag("ai_parse_button")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(
            "Inquiry did not parse to 210; banner=${viewModel.uiState.value.statusBanner}, " +
                "parsed=${viewModel.uiState.value.lastParsedInquiry}",
            210,
            viewModel.uiState.value.activeInput.guestCount,
        )
        composeRule.onNodeWithTag("guest_count_value").performScrollTo().assertTextContains("210")
    }
}
