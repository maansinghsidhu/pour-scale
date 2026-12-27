package com.northfield.pourscale.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.EquipmentBreakdown
import com.northfield.pourscale.domain.EventScalerResult
import com.northfield.pourscale.ui.theme.CanvasAmberSpirit
import com.northfield.pourscale.ui.theme.CanvasChillIce
import com.northfield.pourscale.ui.theme.CanvasCopperWine
import com.northfield.pourscale.ui.theme.CanvasPewterRack
import com.northfield.pourscale.ui.theme.CanvasSageBeer
import com.northfield.pourscale.ui.theme.CanvasServeIce
import com.northfield.pourscale.ui.theme.CanvasSoftMixer
import com.northfield.pourscale.ui.theme.PourNumericText
import kotlin.math.max

private enum class CoolerSegment(val title: String) {
    WINE("Wine Cases"),
    SPIRITS("Spirit Bottles"),
    BEER("Beer Cases & Kegs"),
    MIXERS("Mixers"),
    CHILL_ICE("Chilling Ice"),
    SERVE_ICE("Serving Ice"),
    RACKS("Glass Racks"),
}

private data class BarSlice(
    val segment: CoolerSegment,
    val ratio: Float,
    val color: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoolerPackingCanvas(
    result: EventScalerResult,
    modifier: Modifier = Modifier,
) {
    val eq = result.equipment
    val haptics = LocalHapticFeedback.current
    var selectedSegment by remember { mutableStateOf(CoolerSegment.WINE) }

    val bevSlices = rememberBeverageSlices(eq)
    val iceSlices = rememberIceSlices(eq)
    val summaryDescription = "Stacked bottle and ice cooler packing bar: " +
        "${eq.wineCases12} wine cases, ${eq.spiritBottles750ml} spirit bottles, " +
        "${eq.beerCases24} beer cases, ${eq.totalIceLbs} pounds of ice."

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cooler_packing_canvas")
            .semantics { contentDescription = summaryDescription },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CanvasHeader(coolers = eq.coolers60Qt)
            Text(
                text = "BEVERAGES · ${eq.totalBottles750ml} btls · " +
                    "${eq.beerCases24} cs (${eq.halfBarrelKegs} kegs)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StackedBarCanvas(
                slices = bevSlices,
                selected = selectedSegment,
                barHeight = 34.dp,
                onSelect = {
                    selectedSegment = it
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
            Text(
                text = "ICE & RACKS · ${eq.totalIceLbs} lb (${eq.iceBags10Lb} bags) · " +
                    "${eq.glasswareRacks25} racks",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StackedBarCanvas(
                slices = iceSlices,
                selected = selectedSegment,
                barHeight = 30.dp,
                onSelect = {
                    selectedSegment = it
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
            SegmentCalloutPill(segment = selectedSegment, eq = eq)
            LegendWrapRow()
        }
    }
}

@Composable
private fun rememberBeverageSlices(eq: EquipmentBreakdown): List<BarSlice> {
    val total = max(
        1f,
        (eq.wineBottles750ml + eq.spiritBottles750ml + (eq.beerCases24 * 6) + eq.mixerTwoLiterBottles).toFloat(),
    )
    val springSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val wine by animateFloatAsState(eq.wineBottles750ml / total, springSpec, label = "wine")
    val spirit by animateFloatAsState(eq.spiritBottles750ml / total, springSpec, label = "spirit")
    val beer by animateFloatAsState((eq.beerCases24 * 6) / total, springSpec, label = "beer")
    val mixer by animateFloatAsState(eq.mixerTwoLiterBottles / total, springSpec, label = "mixer")
    return listOf(
        BarSlice(CoolerSegment.WINE, wine, CanvasCopperWine),
        BarSlice(CoolerSegment.SPIRITS, spirit, CanvasAmberSpirit),
        BarSlice(CoolerSegment.BEER, beer, CanvasSageBeer),
        BarSlice(CoolerSegment.MIXERS, mixer, CanvasSoftMixer),
    )
}

@Composable
private fun rememberIceSlices(eq: EquipmentBreakdown): List<BarSlice> {
    val total = max(1f, (eq.totalIceLbs + (eq.glasswareRacks25 * 10)).toFloat())
    val springSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val chill by animateFloatAsState(eq.chillingIceLbs / total, springSpec, label = "chill")
    val serve by animateFloatAsState(eq.servingIceLbs / total, springSpec, label = "serve")
    val rack by animateFloatAsState((eq.glasswareRacks25 * 10) / total, springSpec, label = "rack")
    return listOf(
        BarSlice(CoolerSegment.CHILL_ICE, chill, CanvasChillIce),
        BarSlice(CoolerSegment.SERVE_ICE, serve, CanvasServeIce),
        BarSlice(CoolerSegment.RACKS, rack, CanvasPewterRack),
    )
}

@Composable
private fun CanvasHeader(coolers: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.cooler_canvas_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.cooler_canvas_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "$coolers coolers",
            style = PourNumericText.CompactMetric,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun StackedBarCanvas(
    slices: List<BarSlice>,
    selected: CoolerSegment,
    barHeight: Dp,
    onSelect: (CoolerSegment) -> Unit,
) {
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(slices) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSelect(pickSlice(slices, frac))
                }
            },
    ) {
        drawRect(color = trackBg, size = size)
        var xCursor = 0f
        slices.forEach { slice ->
            val segWidth = size.width * slice.ratio
            if (segWidth > 1f) {
                val rectSize = Size((segWidth - 3f).coerceAtLeast(2f), size.height - 4f)
                drawRoundRect(
                    color = slice.color,
                    topLeft = Offset(xCursor + 1.5f, 2f),
                    size = rectSize,
                    cornerRadius = CornerRadius(8f, 8f),
                )
                if (selected == slice.segment) {
                    drawRoundRect(
                        color = highlightColor,
                        topLeft = Offset(xCursor + 1.5f, 2f),
                        size = rectSize,
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 3f),
                    )
                }
                xCursor += segWidth
            }
        }
    }
}

private fun pickSlice(slices: List<BarSlice>, frac: Float): CoolerSegment {
    var running = 0f
    slices.forEach { slice ->
        running += slice.ratio
        if (frac <= running) return slice.segment
    }
    return slices.last().segment
}

@Composable
private fun SegmentCalloutPill(segment: CoolerSegment, eq: EquipmentBreakdown) {
    val detail = when (segment) {
        CoolerSegment.WINE -> "${eq.wineBottles750ml} wine btls (${eq.wineCases12} × 12-btl cases)"
        CoolerSegment.SPIRITS -> "${eq.spiritBottles750ml} spirit btls (${eq.spiritCases12} cases)"
        CoolerSegment.BEER -> "${eq.beerCans12Oz} cans (${eq.beerCases24} cs / ${eq.halfBarrelKegs} kegs)"
        CoolerSegment.MIXERS -> "${eq.mixerTwoLiterBottles} × 2L mixer & zero-proof bottles"
        CoolerSegment.CHILL_ICE -> "${eq.chillingIceLbs} lb cube chill ice (${eq.coolers60Qt} coolers)"
        CoolerSegment.SERVE_ICE -> "${eq.servingIceLbs} lb crushed serve ice (${eq.iceBags10Lb} bags)"
        CoolerSegment.RACKS -> "${eq.glasswareRacks25} camracks (${eq.totalGlasses} glasses)"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Text(
            text = "${segment.title}: $detail",
            style = PourNumericText.CompactMetric,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendWrapRow() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LegendChip(stringResource(R.string.legend_wine), CanvasCopperWine)
        LegendChip(stringResource(R.string.legend_spirits), CanvasAmberSpirit)
        LegendChip(stringResource(R.string.legend_beer), CanvasSageBeer)
        LegendChip(stringResource(R.string.legend_mixers), CanvasSoftMixer)
        LegendChip(stringResource(R.string.legend_chill_ice), CanvasChillIce)
        LegendChip(stringResource(R.string.legend_serve_ice), CanvasServeIce)
        LegendChip(stringResource(R.string.legend_racks), CanvasPewterRack)
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
