package com.northfield.pourscale.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.pourscale.BuildConfig
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayBillingEntitlementRepository(
    context: Context,
    private val prefsRepo: AppPreferencesRepository,
) : EntitlementRepository, PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var playOwnedProductId: String? = null
    private var hasPendingPlayPurchase: Boolean = false

    private val billingClient: BillingClient by lazy {
        val pendingParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .enablePrepaidPlans()
            .build()
        BillingClient.newBuilder(appContext)
            .enablePendingPurchases(pendingParams)
            .enableAutoServiceReconnection()
            .setListener(this)
            .build()
    }

    init {
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                recomputeTier(debugPreview = prefs.debugPreviewPro)
            }
        }
    }

    override fun initialize() {
        if (billingClient.isReady) {
            queryCatalogAndOwned()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ready = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _state.update { it.copy(isBillingConnected = ready) }
                        if (ready) {
                            queryCatalogAndOwned()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isBillingConnected = false) }
                    }
                },
            )
        }.onFailure {
            _state.update { it.copy(isBillingConnected = false, isBillingLive = false) }
        }
    }

    override fun refreshPurchases() {
        if (!billingClient.isReady) {
            initialize()
            return
        }
        queryOwnedPurchases(showMessage = false)
    }

    override fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update {
                it.copy(statusMessage = "Google Play Billing is offline; check Play Store sign-in and retry.")
            }
            initialize()
            return
        }
        queryOwnedPurchases(showMessage = true)
    }

    override fun launchPurchase(activity: Activity, productId: BillingProductId) {
        val details = productDetailsMap[productId.id]
        if (!billingClient.isReady || details == null) {
            val fallbackHint = if (BuildConfig.DEBUG) {
                "Play catalog is unavailable on this device. Use Preview Pro Mode (Offline QA) " +
                    "or test with Google Play Billing."
            } else {
                "Google Play Billing is unavailable on this device. Verify Google Play Store " +
                    "sign-in and try again."
            }
            _state.update { it.copy(statusMessage = fallbackHint) }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (productId.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            _state.update {
                it.copy(statusMessage = "Purchase could not start (${result.debugMessage}).")
            }
        }
    }

    override suspend fun setDebugPreviewPro(enabled: Boolean) {
        prefsRepo.setDebugPreviewPro(enabled)
        _state.update {
            it.copy(
                statusMessage = if (enabled) {
                    "Preview Pro enabled for local testing."
                } else {
                    "Preview Pro disabled."
                },
            )
        }
    }

    override fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    processPurchaseList(purchases, showMessage = true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryOwnedPurchases(showMessage = true)
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = "Billing notice: ${billingResult.debugMessage}")
                }
            }
        }
    }

    private fun queryCatalogAndOwned() {
        queryProductsByType(
            productIds = BillingProductId.entries.filter { it.isSubscription }.map { it.id },
            productType = BillingClient.ProductType.SUBS,
        )
        queryProductsByType(
            productIds = BillingProductId.entries.filterNot { it.isSubscription }.map { it.id },
            productType = BillingClient.ProductType.INAPP,
        )
        queryOwnedPurchases(showMessage = false)
    }

    private fun queryProductsByType(productIds: List<String>, productType: String) {
        if (productIds.isEmpty()) return
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = detailsResult.productDetailsList
                synchronized(productDetailsMap) {
                    list.forEach { productDetailsMap[it.productId] = it }
                }
                refreshOffersFromCatalog()
            }
        }
    }

    private fun refreshOffersFromCatalog() {
        val updatedOffers = synchronized(productDetailsMap) {
            BillingProductId.entries.map { item ->
                val details = productDetailsMap[item.id]
                val price = if (item.isSubscription) {
                    details?.subscriptionOfferDetails?.firstOrNull()
                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                } else {
                    details?.oneTimePurchaseOfferDetails?.formattedPrice
                }
                BillingProductOffer(
                    product = item,
                    formattedPrice = price ?: item.fallbackPrice,
                    isPlayCatalogLoaded = details != null,
                )
            }
        }
        val live = updatedOffers.any { it.isPlayCatalogLoaded }
        _state.update { it.copy(offers = updatedOffers, isBillingLive = live) }
    }

    private fun queryOwnedPurchases(showMessage: Boolean) {
        val collected = mutableListOf<Purchase>()
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { subsRes, subsList ->
            if (subsRes.responseCode == BillingClient.BillingResponseCode.OK) {
                collected.addAll(subsList)
            }
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            billingClient.queryPurchasesAsync(inAppParams) { inAppRes, inAppList ->
                if (inAppRes.responseCode == BillingClient.BillingResponseCode.OK) {
                    collected.addAll(inAppList)
                }
                processPurchaseList(collected, showMessage)
            }
        }
    }

    private fun processPurchaseList(purchases: List<Purchase>, showMessage: Boolean) {
        val validIds = BillingProductId.entries.map { it.id }.toSet()
        var ownedId: String? = null
        var pendingFound = false

        for (purchase in purchases) {
            val matchingProduct = purchase.products.firstOrNull { it in validIds } ?: continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    ownedId = matchingProduct
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    pendingFound = true
                }
            }
        }

        playOwnedProductId = ownedId
        hasPendingPlayPurchase = pendingFound
        scope.launch {
            val debugPreview = prefsRepo.getSnapshot().debugPreviewPro
            recomputeTier(debugPreview)
            if (showMessage) {
                val msg = when {
                    ownedId != null -> "PourScale Pro restored and active."
                    pendingFound -> "Purchase is pending payment confirmation."
                    else -> "No active Play purchases found."
                }
                _state.update { it.copy(statusMessage = msg) }
            }
        }
    }

    private fun recomputeTier(debugPreview: Boolean) {
        val effectivePreview = BuildConfig.DEBUG && debugPreview
        val proActive = playOwnedProductId != null || effectivePreview
        _state.update { current ->
            current.copy(
                tier = if (proActive) AppTier.PRO else AppTier.FREE,
                activeProductId = playOwnedProductId ?: if (effectivePreview) "preview_pro" else null,
                isPendingPurchase = hasPendingPlayPurchase,
                debugPreviewProEnabled = effectivePreview,
            )
        }
    }
}
