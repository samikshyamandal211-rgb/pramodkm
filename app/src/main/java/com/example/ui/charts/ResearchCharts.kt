package com.example.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FrequencyRow
import com.example.domain.RouletteColor
import com.example.domain.RouletteConstants
import com.example.ui.theme.Gold500
import com.example.ui.theme.RouletteBlack
import com.example.ui.theme.RouletteRed
import com.example.ui.theme.RouletteZero
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal500
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChartCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

/**
 * 1. 0–36 Frequency Bar Chart (or Gap Distribution Bar Chart) with theoretical reference line.
 */
@Composable
fun PocketBarChart(
    values: List<Int>,
    highlightGold: Boolean = false,
    referenceValue: Float? = null,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        val count = values.size.coerceAtLeast(1)
        val gap = 2.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)

        // Baseline
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )

        values.forEachIndexed { idx, v ->
            val ratio = (v.toFloat() / maxVal).coerceIn(0f, 1f)
            val barH = ratio * (size.height - 10.dp.toPx())
            val left = idx * (barWidth + gap)
            val color = if (highlightGold) {
                Gold500
            } else when (RouletteConstants.colorOf(idx)) {
                RouletteColor.ZERO -> RouletteZero
                RouletteColor.RED -> RouletteRed
                RouletteColor.BLACK -> Teal500
            }
            drawRect(
                color = color,
                topLeft = Offset(left, size.height - barH),
                size = Size(barWidth, barH)
            )
        }

        if (referenceValue != null && maxVal > 0) {
            val refRatio = (referenceValue / maxVal).coerceIn(0f, 1f)
            val refY = size.height - refRatio * (size.height - 10.dp.toPx())
            drawLine(
                color = Gold500,
                start = Offset(0f, refY),
                end = Offset(size.width, refY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }
    }
}

/**
 * 2. Circular European Wheel Distribution Chart (37 pockets in authentic wheel order).
 */
@Composable
fun EuropeanWheelDistributionChart(
    pocketCounts: IntArray,
    modifier: Modifier = Modifier
) {
    val maxCount = (pocketCounts.maxOrNull() ?: 1).coerceAtLeast(1)
    val ringColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val radius = (minOf(size.width, size.height) / 2f) - 12.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val innerR = radius * 0.35f

        drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(1.dp.toPx()))
        drawCircle(color = ringColor, radius = innerR, center = center, style = Stroke(1.dp.toPx()))

        val order = RouletteConstants.EUROPEAN_WHEEL_ORDER
        val stepRad = (2.0 * PI) / order.size

        order.forEachIndexed { i, pocket ->
            val angle = -PI / 2.0 + i * stepRad
            val freqRatio = (pocketCounts[pocket].toFloat() / maxCount).coerceIn(0.08f, 1f)
            val outerR = innerR + (radius - innerR) * freqRatio

            val start = Offset(
                center.x + (innerR * cos(angle)).toFloat(),
                center.y + (innerR * sin(angle)).toFloat()
            )
            val end = Offset(
                center.x + (outerR * cos(angle)).toFloat(),
                center.y + (outerR * sin(angle)).toFloat()
            )
            val col = when (RouletteConstants.colorOf(pocket)) {
                RouletteColor.ZERO -> RouletteZero
                RouletteColor.RED -> RouletteRed
                RouletteColor.BLACK -> Teal400
            }
            drawLine(
                color = col,
                start = start,
                end = end,
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 3. Grouped Observed vs Theoretical Percentage Chart (Dozens, Red/Black, Even/Odd, High/Low, Lines).
 */
@Composable
fun TheoreticalVsObservedChart(
    rows: List<FrequencyRow>,
    modifier: Modifier = Modifier
) {
    val maxPct = (rows.maxOfOrNull { maxOf(it.observedPct, it.theoreticalPct) } ?: 50.0)
        .coerceAtLeast(10.0)
    val obsColor = Teal500
    val theoColor = Gold500

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.take(12).forEach { row ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = row.label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Obs ${"%.1f".format(row.observedPct)}% (${row.count}) | Theo ${"%.1f".format(row.theoreticalPct)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    val obsW = ((row.observedPct / maxPct).toFloat().coerceIn(0f, 1f)) * size.width
                    val theoW = ((row.theoreticalPct / maxPct).toFloat().coerceIn(0f, 1f)) * size.width
                    drawRect(
                        color = obsColor,
                        topLeft = Offset(0f, 0f),
                        size = Size(obsW, 5.dp.toPx())
                    )
                    drawRect(
                        color = theoColor,
                        topLeft = Offset(0f, 6.dp.toPx()),
                        size = Size(theoW, 4.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * 4. Historical Trend & Accuracy Over Time Line Chart.
 */
@Composable
fun TrendLineChart(
    series: List<Float>,
    maxY: Float,
    baselineY: Float? = null,
    lineColor: Color = Teal400,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        drawLine(gridColor, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx())

        if (baselineY != null && maxY > 0f) {
            val by = size.height - (baselineY / maxY).coerceIn(0f, 1f) * size.height
            drawLine(
                color = Gold500,
                start = Offset(0f, by),
                end = Offset(size.width, by),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
        }

        if (series.size >= 2 && maxY > 0f) {
            val path = Path()
            val stepX = size.width / (series.size - 1).coerceAtLeast(1)
            series.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - (v / maxY).coerceIn(0f, 1f) * size.height
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        } else if (series.size == 1 && maxY > 0f) {
            val y = size.height - (series.first() / maxY).coerceIn(0f, 1f) * size.height
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(size.width / 2f, y))
        }
    }
}
