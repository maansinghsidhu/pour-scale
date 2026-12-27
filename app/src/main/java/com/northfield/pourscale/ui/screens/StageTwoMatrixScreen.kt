package com.northfield.pourscale.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.ChafingCourseStyle
import com.northfield.pourscale.domain.DrinkMixRatios
import com.northfield.pourscale.domain.EventScalerResult
import com.northfield.pourscale.ui.PourScaleUiState
import com.northfield.pourscale.ui.components.DepletionTimelineCanvas
import com.northfield.pourscale.ui.theme.PourNumericText
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StageTwoMatrixScreen(
    state: PourScaleUiState,
    onMixChange: (DrinkMixRatios) -> Unit,
    onWinePourOzChange: (Double) -> Unit,
    onSpiritPourOzChange: (Double) -> Unit,
    onSpillageChange: (Double) -> Unit,
    onChafingStyleSelect: (ChafingCourseStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DrinkMixMatrixCard(
            mix = state.activeInput.drinkMix,
            result = result,
            onMixChange = onMixChange,
        )

        PourAndSpillageCard(
            winePourOz = state.activeInput.winePourOz,
            spiritPourOz = state.activeInput.spiritPourOz,
            spillagePercent = state.activeInput.spillageBufferPercent,
            onWinePourOzChange = onWinePourOzChange,
            onSpiritPourOzChange = onSpiritPourOzChange,
            onSpillageChange = onSpillageChange,
        )

        ChafingAndInventoryCard(
            selectedCourse = state.activeInput.chafingCourseStyle,
            result = result,
            onChafingStyleSelect = onChafingStyleSelect,
        )

        DepletionTimelineCanvas(points = result.hourlyDepletion)
    }
}

@Composable
private fun DrinkMixMatrixCard(
    mix: DrinkMixRatios,
    result: EventScalerResult,
    onMixChange: (DrinkMixRatios) -> Unit,
) {
    val norm = mix.normalized()
    val eq = result.equipment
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
                text = stringResource(R.string.mix_matrix_title, result.bufferedTotalPours),
                style = MaterialTheme.typography.titleMedium,
            )
            MixSliderRow(
                label = "Wine (${(norm.wineFraction * 100).roundToInt()}% · ${eq.wineBottles750ml} btls)",
                value = mix.wine,
                tag = "mix_wine_slider",
                onValueChange = { onMixChange(mix.copy(wine = it)) },
            )
            MixSliderRow(
                label = "Spirits (${(norm.spiritFraction * 100).roundToInt()}% · ${eq.spiritBottles750ml} btls)",
                value = mix.spirits,
                tag = "mix_spirits_slider",
                onValueChange = { onMixChange(mix.copy(spirits = it)) },
            )
            MixSliderRow(
                label = "Beer (${(norm.beerFraction * 100).roundToInt()}% · ${eq.beerCases24} cs)",
                value = mix.beer,
                tag = "mix_beer_slider",
                onValueChange = { onMixChange(mix.copy(beer = it)) },
            )
            val zeroPct = (norm.zeroProofFraction * 100).roundToInt()
            MixSliderRow(
                label = "Zero-Proof ($zeroPct% · ${eq.mixerTwoLiterBottles}×2L)",
                value = mix.zeroProof,
                tag = "mix_zero_slider",
                onValueChange = { onMixChange(mix.copy(zeroProof = it)) },
            )
        }
    }
}

@Composable
private fun MixSliderRow(
    label: String,
    value: Int,
    tag: String,
    onValueChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = PourNumericText.CompactMetric,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = value.coerceIn(0, 100).toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..100f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag),
        )
    }
}

@Composable
private fun PourAndSpillageCard(
    winePourOz: Double,
    spiritPourOz: Double,
    spillagePercent: Double,
    onWinePourOzChange: (Double) -> Unit,
    onSpiritPourOzChange: (Double) -> Unit,
    onSpillageChange: (Double) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.pour_calibration_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = String.format(Locale.US, "Wine Pour: %.1f oz per glass", winePourOz),
                style = PourNumericText.CompactMetric,
            )
            Slider(
                value = winePourOz.toFloat(),
                onValueChange = { onWinePourOzChange((it * 2f).roundToInt() / 2.0) },
                valueRange = 3.5f..8.0f,
                modifier = Modifier.testTag("wine_pour_slider"),
            )

            Text(
                text = String.format(Locale.US, "Spirit Pour: %.2f oz per cocktail", spiritPourOz),
                style = PourNumericText.CompactMetric,
            )
            Slider(
                value = spiritPourOz.toFloat(),
                onValueChange = { onSpiritPourOzChange((it * 4f).roundToInt() / 4.0) },
                valueRange = 1.0f..2.5f,
                modifier = Modifier.testTag("spirit_pour_slider"),
            )

            Text(
                text = "Spillage & Over-Pour Buffer: ${spillagePercent.roundToInt()}%",
                style = PourNumericText.CompactMetric,
                color = MaterialTheme.colorScheme.primary,
            )
            Slider(
                value = spillagePercent.toFloat(),
                onValueChange = { onSpillageChange(it.roundToInt().toDouble()) },
                valueRange = 0f..20f,
                modifier = Modifier.testTag("spillage_slider"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChafingAndInventoryCard(
    selectedCourse: ChafingCourseStyle,
    result: EventScalerResult,
    onChafingStyleSelect: (ChafingCourseStyle) -> Unit,
) {
    val eq = result.equipment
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
                text = stringResource(R.string.food_trays_title),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChafingCourseStyle.entries.forEach { course ->
                    FilterChip(
                        selected = course == selectedCourse,
                        onClick = { onChafingStyleSelect(course) },
                        label = { Text(course.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("course_${course.name.lowercase()}"),
                    )
                }
            }

            HorizontalDivider()
            LedgerRow(
                stringResource(R.string.ledger_wine_label),
                "${eq.wineBottles750ml} btls · ${eq.wineCases12} cases",
            )
            LedgerRow(
                stringResource(R.string.ledger_spirits_label),
                "${eq.spiritBottles750ml} btls · ${eq.spiritCases12} cases",
            )
            LedgerRow(
                stringResource(R.string.ledger_beer_label),
                "${eq.beerCans12Oz} cans · ${eq.beerCases24} cs / ${eq.halfBarrelKegs} kegs",
            )
            LedgerRow(
                stringResource(R.string.ledger_chafing_label),
                "${eq.fullChafingPans} full · ${eq.halfChafingPans} half · ${eq.sternoCans} Sternos",
            )
        }
    }
}

@Composable
private fun LedgerRow(label: String, value: String) {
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
            text = value,
            style = PourNumericText.CompactMetric,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
