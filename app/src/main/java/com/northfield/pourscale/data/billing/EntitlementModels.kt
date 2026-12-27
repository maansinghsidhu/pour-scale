package com.northfield.pourscale.data.billing

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class BillingProductId(
    val id: String,
    val title: String,
    val fallbackPrice: String,
    val cadenceLabel: String,
    val isSubscription: Boolean,
    val badge: String?,
) {
    MONTHLY(
        id = "pourscale_pro_monthly",
        title = "Monthly Pro",
        fallbackPrice = "$4.99",
        cadenceLabel = "/ month",
        isSubscription = true,
        badge = null,
    ),
    YEARLY(
        id = "pourscale_pro_yearly",
        title = "Annual Pro",
        fallbackPrice = "$34.99",
        cadenceLabel = "/ year",
        isSubscription = true,
        badge = "Best Value · Save 42%",
    ),
    LIFETIME(
        id = "pourscale_pro_lifetime",
        title = "Lifetime Unlock",
        fallbackPrice = "$59.99",
        cadenceLabel = "one-time",
        isSubscription = false,
        badge = "Own Forever",
    ),
}

data class BillingProductOffer(
    val product: BillingProductId,
    val formattedPrice: String,
    val isPlayCatalogLoaded: Boolean,
)

data class EntitlementState(
    val tier: AppTier = AppTier.FREE,
    val activeProductId: String? = null,
    val isPendingPurchase: Boolean = false,
    val isBillingConnected: Boolean = false,
    val isBillingLive: Boolean = false,
    val debugPreviewProEnabled: Boolean = false,
    val offers: List<BillingProductOffer> = BillingProductId.entries.map {
        BillingProductOffer(
            product = it,
            formattedPrice = it.fallbackPrice,
            isPlayCatalogLoaded = false,
        )
    },
    val statusMessage: String? = null,
) {
    val isPro: Boolean
        get() = tier == AppTier.PRO
}

interface EntitlementRepository {
    val state: StateFlow<EntitlementState>
    fun initialize()
    fun refreshPurchases()
    fun launchPurchase(activity: Activity, productId: BillingProductId)
    fun restorePurchases()
    suspend fun setDebugPreviewPro(enabled: Boolean)
    fun clearStatusMessage()
}
