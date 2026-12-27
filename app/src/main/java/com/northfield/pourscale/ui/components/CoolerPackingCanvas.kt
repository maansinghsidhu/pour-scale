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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoolerPackingCanvas(
    result: EventScalerResult,
    modifier: Modifier = Modifier,
) {
    val eq = result.equipment
    val haptics = LocalHapticFeedback.current
    var selectedSegment by remember { mutableStateOf(CoolerSegment.WINE) }

    val totalBevUnits = max(
        1f,
        (eq.wineBottles750ml + eq.spiritBottles750ml + (eq.beerCases24 * 6) + eq.mixerTwoLiterBottles).toFloat(),
    )
    val wineRatio by animateFloatAsState(
        targetValue = eq.wineBottles750ml / totalBevUnits,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wineRatio",
    )
    val spiritRatio by animateFloatAsState(
        targetValue = eq.spiritBottles750ml / totalBevUnits,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "spiritRatio",
    )
    val beerRatio by animateFloatAsState(
        targetValue = (eq.beerCases24 * 6) / totalBevUnits,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "beerRatio",
    )
    val mixerRatio by animateFloatAsState(
        targetValue = eq.mixerTwoLiterBottles / totalBevUnits,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mixerRatio",
    )

    val totalIceAndRacks = max(1f, (eq.totalIceLbs + (eq.glasswareRacks25 * 10)).toFloat())
    val chillRatio by animateFloatAsState(
        targetValue = eq.chillingIceLbs / totalIceAndRacks,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chillRatio",
    )
    val serveRatio by animateFloatAsState(
        targetValue = eq.servingIceLbs / totalIceAndRacks,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "serveRatio",
    )
    val rackRatio by animateFloatAsState(
        targetValue = (eq.glasswareRacks25 * 10) / totalIceAndRacks,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rackRatio",
    )

    val borderStrokeColor = MaterialTheme.colorScheme.outlineVariant
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.onSurface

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
                .border(1.dp, borderStrokeColor, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                    text = "${eq.coolers60Qt} coolers",
                    style = PourNumericText.CompactMetric,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Top Stacked Bar: Bottles, Cases & Kegs
            Text(
                text = "BEVERAGE CRATES · ${eq.totalBottles750ml} btls · ${eq.beerCases24} beer cs (${eq.halfBarrelKegs} kegs)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(wineRatio, spiritRatio, beerRatio, mixerRatio) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val picked = when {
                                frac < wineRatio -> CoolerSegment.WINE
                                frac < wineRatio + spiritRatio -> CoolerSegment.SPIRITS
                                frac < wineRatio + spiritRatio + beerRatio -> CoolerSegment.BEER
                                else -> CoolerSegment.MIXERS
                            }
                            selectedSegment = picked
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
            ) {
                drawRect(color = trackBg, size = size)
                val segments = listOf(
                    Triple(CoolerSegment.WINE, wineRatio, CanvasCopperWine),
                    Triple(CoolerSegment.SPIRITS, spiritRatio, CanvasAmberSpirit),
                    Triple(CoolerSegment.BEER, beerRatio, CanvasSageBeer),
                    Triple(CoolerSegment.MIXERS, mixerRatio, CanvasSoftMixer),
                )
                var xCursor = 0f
                segments.forEach { (seg, ratio, segColor) ->
                    val segWidth = size.width * ratio
                    if (segWidth > 1f) {
                        drawRoundRect(
                            color = segColor,
                            topLeft = Offset(xCursor + 1.5f, 2f),
                            size = Size((segWidth - 3f).coerceAtLeast(2f), size.height - 4f),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                        if (selectedSegment == seg) {
                            drawRoundRect(
                                color = highlightColor,
                                topLeft = Offset(xCursor + 1.5f, 2f),
                                size = Size((segWidth - 3f).coerceAtLeast(2f), size.height - 4f),
                                cornerRadius = CornerRadius(8f, 8f),
                                style = Stroke(width = 3f),
                            )
                        }
                        xCursor += segWidth
                    }
                }
            }

            // Bottom Stacked Bar: Chilling Ice + Serving Ice + Glassware Racks
            Text(
                text = "ICE WELL & RACKS · ${eq.totalIceLbs} lb ice (${eq.iceBags10Lb} bags) · ${eq.glasswareRacks25} racks",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(chillRatio, serveRatio, rackRatio) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val picked = when {
                                frac < chillRatio -> CoolerSegment.CHILL_ICE
                                frac < chillRatio + serveRatio -> CoolerSegment.SERVE_ICE
                                else -> CoolerSegment.RACKS
                            }
                            selectedSegment = picked
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
            ) {
                drawRect(color = trackBg, size = size)
                val iceSegments = listOf(
                    Triple(CoolerSegment.CHILL_ICE, chillRatio, CanvasChillIce),
                    Triple(CoolerSegment.SERVE_ICE, serveRatio, CanvasServeIce),
                    Triple(CoolerSegment.RACKS, rackRatio, CanvasPewterRack),
                )
                var xCursor = 0f
                iceSegments.forEach { (seg, ratio, segColor) ->
                    val segWidth = size.width * ratio
                    if (segWidth > 1f) {
                        drawRoundRect(
                            color = segColor,
                            topLeft = Offset(xCursor + 1.5f, 2f),
                            size = Size((segWidth - 3f).coerceAtLeast(2f), size.height - 4f),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                        if (selectedSegment == seg) {
                            drawRoundRect(
                                color = highlightColor,
                                topLeft = Offset(xCursor + 1.5f, 2f),
                                size = Size((segWidth - 3f).coerceAtLeast(2f), size.height - 4f),
                                cornerRadius = CornerRadius(8f, 8f),
                                style = Stroke(width = 3f),
                            )
                        }
                        xCursor += segWidth
                    }
                }
            }

            // Interactive Inspector Callout
            val calloutText = when (selectedSegment) {
                CoolerSegment.WINE -> "${eq.wineBottles750ml} wine bottles (${eq.wineCases12} × 12-btl cases)"
                CoolerSegment.SPIRITS -> "${eq.spiritBottles750ml} spirit bottles (${eq.spiritCases12} × 12-btl cases)"
                CoolerSegment.BEER -> "${eq.beerCans12Oz} cans (${eq.beerCases24} cases or ${eq.halfBarrelKegs} half-kegs)"
                CoolerSegment.MIXERS -> "${eq.mixerTwoLiterBottles} × 2L mixer & zero-proof bottles"
                CoolerSegment.CHILL_ICE -> "${eq.chillingIceLbs} lbs cube chilling ice (${eq.coolers60Qt} × 60-qt coolers)"
                CoolerSegment.SERVE_ICE -> "${eq.servingIceLbs} lbs crushed serving ice (${eq.iceBags10Lb} total 10-lb bags)"
                CoolerSegment.RACKS -> "${eq.glasswareRacks25} camracks (${eq.totalGlasses} glasses)"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = "${selectedSegment.title}: $calloutText",
                    style = PourNumericText.CompactMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LegendChip("Wine", CanvasCopperWine)
                LegendChip("Spirits", CanvasAmberSpirit)
                LegendChip("Beer", CanvasSageBeer)
                LegendChip("Mixers", CanvasSoftMixer)
                LegendChip("Chill Ice", CanvasChillIce)
                LegendChip("Serve Ice", CanvasServeIce)
                LegendChip("Racks", CanvasPewterRack)
            }
        }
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
