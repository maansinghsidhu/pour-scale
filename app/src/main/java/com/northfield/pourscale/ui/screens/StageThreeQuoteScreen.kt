package com.northfield.pourscale.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.EventScalerResult
import com.northfield.pourscale.ui.PourScaleUiState
import com.northfield.pourscale.ui.theme.PourNumericText
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StageThreeQuoteScreen(
    state: PourScaleUiState,
    onGlasswareBufferChange: (Double) -> Unit,
    onRatesChange: (Double, Double, Double) -> Unit,
    onSharePlainText: () -> Unit,
    onShareCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenVendorMatrix: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IceAndGlasswareCard(
            result = result,
            onGlasswareBufferChange = onGlasswareBufferChange,
        )

        ProposalQuoteCard(
            result = result,
            onRatesChange = onRatesChange,
        )

        ExportActionsCard(
            isPro = state.entitlement.isPro,
            onSharePlainText = onSharePlainText,
            onShareCsv = onShareCsv,
            onExportPdf = onExportPdf,
            onOpenVendorMatrix = onOpenVendorMatrix,
        )
    }
}

@Composable
private fun IceAndGlasswareCard(
    result: EventScalerResult,
    onGlasswareBufferChange: (Double) -> Unit,
) {
    val eq = result.equipment
    val bufferPct = result.input.glasswareBufferPercent
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.ice_logistics_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricBox(
                    title = stringResource(R.string.metric_total_ice),
                    value = "${eq.totalIceLbs} lb",
                    sub = "${eq.chillingIceLbs} chill + ${eq.servingIceLbs} serve",
                    tag = "total_ice_metric",
                    modifier = Modifier.weight(1f),
                )
                MetricBox(
                    title = stringResource(R.string.metric_coolers_bags),
                    value = "${eq.iceBags10Lb} bags",
                    sub = "${eq.coolers60Qt} × 60-qt coolers",
                    tag = "coolers_metric",
                    modifier = Modifier.weight(1f),
                )
                MetricBox(
                    title = stringResource(R.string.metric_glass_racks),
                    value = "${eq.glasswareRacks25}",
                    sub = "${eq.totalGlasses} glasses",
                    tag = "glass_racks_metric",
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Glassware Breakage & Wash Buffer: ${bufferPct.roundToInt()}%",
                style = PourNumericText.CompactMetric,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Slider(
                value = bufferPct.toFloat(),
                onValueChange = { onGlasswareBufferChange(it.roundToInt().toDouble()) },
                valueRange = 0f..50f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("glassware_buffer_slider"),
            )
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    sub: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(end = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = PourNumericText.CardMetric,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag(tag),
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProposalQuoteCard(
    result: EventScalerResult,
    onRatesChange: (Double, Double, Double) -> Unit,
) {
    val input = result.input
    val q = result.quote
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.client_proposal_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = String.format(Locale.US, "$%.2f", q.totalQuoteUsd),
                    style = PourNumericText.HeroMetric,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("proposal_total_quote"),
                )
            }

            OutlinedTextField(
                value = input.serviceFeePerGuestUsd.toInt().toString(),
                onValueChange = { raw ->
                    raw.toDoubleOrNull()?.let { onRatesChange(it, input.iceBagRateUsd, input.glassRackRateUsd) }
                },
                label = { Text(stringResource(R.string.rate_guest_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rate_per_guest_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = String.format(Locale.US, "%.1f", input.iceBagRateUsd),
                    onValueChange = { raw ->
                        raw.toDoubleOrNull()?.let {
                            onRatesChange(input.serviceFeePerGuestUsd, it, input.glassRackRateUsd)
                        }
                    },
                    label = { Text(stringResource(R.string.rate_ice_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = input.glassRackRateUsd.toInt().toString(),
                    onValueChange = { raw ->
                        raw.toDoubleOrNull()?.let {
                            onRatesChange(input.serviceFeePerGuestUsd, input.iceBagRateUsd, it)
                        }
                    },
                    label = { Text(stringResource(R.string.rate_rack_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider()
            QuoteLine(stringResource(R.string.quote_beverage_service), q.beverageServiceFeeUsd)
            QuoteLine(stringResource(R.string.quote_ice_supply), q.iceSupplyUsd)
            QuoteLine(stringResource(R.string.quote_glassware_rental), q.glasswareRentalUsd)
            QuoteLine(stringResource(R.string.quote_chafing_fuel), q.chafingFuelUsd)
        }
    }
}

@Composable
private fun QuoteLine(label: String, usd: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = String.format(Locale.US, "$%.2f", usd),
            style = PourNumericText.CompactMetric,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ExportActionsCard(
    isPro: Boolean,
    onSharePlainText: () -> Unit,
    onShareCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenVendorMatrix: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.export_actions_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onSharePlainText,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_text_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.action_share_list))
                }
                OutlinedButton(
                    onClick = onShareCsv,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_csv_button"),
                ) {
                    Icon(
                        Icons.Outlined.TableChart,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Text(stringResource(R.string.action_export_csv))
                }
            }

            Button(
                onClick = onExportPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("export_pdf_button"),
            ) {
                Icon(
                    if (isPro) Icons.Outlined.PictureAsPdf else Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(stringResource(if (isPro) R.string.action_export_pdf_pro else R.string.action_export_pdf_locked))
            }

            OutlinedButton(
                onClick = onOpenVendorMatrix,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_vendor_matrix_button"),
            ) {
                Text(
                    stringResource(
                        if (isPro) {
                            R.string.action_vendor_matrix_pro
                        } else {
                            R.string.action_vendor_matrix_locked
                        },
                    ),
                )
            }
        }
    }
}
