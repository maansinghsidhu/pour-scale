package com.northfield.pourscale.ui.screens

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.BuildConfig
import com.northfield.pourscale.data.billing.BillingProductId
import com.northfield.pourscale.data.billing.BillingProductOffer
import com.northfield.pourscale.data.billing.EntitlementState
import com.northfield.pourscale.ui.theme.PourNumericText

@Composable
fun SubscriptionScreen(
    entitlement: EntitlementState,
    onPurchase: (Activity, BillingProductId) -> Unit,
    onRestorePurchases: () -> Unit,
    onTogglePreviewPro: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalActivity.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SubscriptionHeaderCard(isPro = entitlement.isPro)

        if (entitlement.isPendingPurchase) {
            PendingPurchaseBanner()
        }

        ProFeatureListCard()

        entitlement.offers.forEach { offer ->
            OfferCard(
                offer = offer,
                isOwned = entitlement.activeProductId == offer.product.id,
                onSelect = {
                    if (activity != null) {
                        onPurchase(activity, offer.product)
                    }
                },
            )
        }

        OutlinedButton(
            onClick = onRestorePurchases,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("restore_purchases_button"),
        ) {
            Text("Restore Google Play Purchases")
        }

        Text(
            text = "Subscriptions auto-renew through Google Play unless canceled at least " +
                "24 hours before renewal in Google Play Subscriptions. " +
                "Lifetime Pass is a one-time purchase.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (BuildConfig.DEBUG) {
            PreviewProSwitchCard(
                checked = entitlement.debugPreviewProEnabled,
                onToggle = onTogglePreviewPro,
            )
        }
    }
}

@Composable
private fun SubscriptionHeaderCard(isPro: Boolean) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (isPro) "PourScale Pro Active" else "Upgrade to PourScale Pro",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = "Built for mobile bartenders, banquet captains & boutique caterers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun PendingPurchaseBanner() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Text(
            text = "A Play Store purchase is pending confirmation. Pro unlocks once payment clears.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun PreviewProSwitchCard(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Preview Pro Mode (Offline QA)", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Test Pro PDF proposals, Vendor Matrix & AI OCR without live Play Billing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("preview_pro_switch"),
            )
        }
    }
}

@Composable
private fun ProFeatureListCard() {
    val features = listOf(
        "Gemini 2.5 Flash menu-photo & email inquiry auto-scaler",
        "Branded offline PDF client bar & ice proposal export",
        "Unlimited multi-event calendar history & custom bar presets",
        "Liquor vendor wholesale cost-comparison matrix",
        "Optional multi-device Google Sign-In cloud backup",
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Included in Pro", style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            features.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun OfferCard(
    offer: BillingProductOffer,
    isOwned: Boolean,
    onSelect: () -> Unit,
) {
    val isBestValue = offer.product == BillingProductId.YEARLY
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isBestValue) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isBestValue) 2.dp else 1.dp,
            color = if (isBestValue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                offer.product.badge?.let { badge ->
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBestValue) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                    )
                }
                Text(
                    text = offer.product.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isBestValue) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = "${offer.formattedPrice} ${offer.product.cadenceLabel}",
                    style = PourNumericText.CardMetric,
                    color = if (isBestValue) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            Button(
                onClick = onSelect,
                enabled = !isOwned,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("buy_${offer.product.id}"),
            ) {
                Text(if (isOwned) "Active" else "Choose")
            }
        }
    }
}
