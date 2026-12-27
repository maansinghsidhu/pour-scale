package com.northfield.pourscale.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.pourscale.R
import com.northfield.pourscale.domain.HourlyDepletionPoint
import com.northfield.pourscale.ui.theme.CanvasChillIce
import com.northfield.pourscale.ui.theme.CanvasCopperWine
import com.northfield.pourscale.ui.theme.PourNumericText
import kotlin.math.max

@Composable
fun DepletionTimelineCanvas(
    points: List<HourlyDepletionPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("depletion_timeline_canvas"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, gridColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.depletion_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.depletion_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DepletionCanvasPlot(points = points)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEach { pt ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${pt.poursThisHour}",
                            style = PourNumericText.CompactMetric,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "H${pt.hourIndex}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DepletionCanvasPlot(points: List<HourlyDepletionPoint>) {
    val maxPours = max(1, points.maxOf { it.poursThisHour })
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp),
    ) {
        val slotWidth = size.width / points.size.coerceAtLeast(1)
        val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
        val icePath = Path()

        points.forEachIndexed { idx, pt ->
            val barHeight = (pt.poursThisHour.toFloat() / maxPours) * (size.height - 16f)
            val x = (idx * slotWidth) + (slotWidth - barWidth) / 2f
            val y = size.height - barHeight
            drawRoundRect(
                color = if (idx == 0) CanvasCopperWine else CanvasCopperWine.copy(alpha = 0.65f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(6f, 6f),
            )
            val centerX = (idx * slotWidth) + (slotWidth / 2f)
            val iceY = size.height - ((pt.iceRemainingPercent / 100f) * (size.height - 16f))
            if (idx == 0) icePath.moveTo(centerX, iceY) else icePath.lineTo(centerX, iceY)
            drawCircle(color = CanvasChillIce, radius = 4.dp.toPx(), center = Offset(centerX, iceY))
        }

        drawPath(
            path = icePath,
            color = CanvasChillIce,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
