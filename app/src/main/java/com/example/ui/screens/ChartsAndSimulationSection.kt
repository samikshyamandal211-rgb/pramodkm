package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.FrequencyRow
import com.example.domain.RouletteColor
import com.example.domain.RouletteConstants
import com.example.domain.StatisticalEngine
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.charts.ChartCard
import com.example.ui.charts.EuropeanWheelDistributionChart
import com.example.ui.charts.PocketBarChart
import com.example.ui.charts.TheoreticalVsObservedChart
import com.example.ui.charts.TrendLineChart
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400
import kotlinx.coroutines.launch

@Composable
fun ChartsAndReportsContent(
    state: ResearchUiState,
    viewModel: ResearchViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spins = state.spinNumbers
    val counts = remember(spins) { StatisticalEngine.pocketFrequencies(spins) }
    val gaps = remember(spins) { StatisticalEngine.pocketGaps(spins) }
    val n = spins.size

    fun pct(c: Int) = if (n > 0) c * 100.0 / n else 0.0

    val dozenRows = remember(spins) {
        listOf(
            FrequencyRow("1st Dozen (1–12)", spins.count { it in 1..12 }, pct(spins.count { it in 1..12 }), 1200.0 / 37.0),
            FrequencyRow("2nd Dozen (13–24)", spins.count { it in 13..24 }, pct(spins.count { it in 13..24 }), 1200.0 / 37.0),
            FrequencyRow("3rd Dozen (25–36)", spins.count { it in 25..36 }, pct(spins.count { it in 25..36 }), 1200.0 / 37.0),
            FrequencyRow("Zero (0)", counts[0], pct(counts[0]), 100.0 / 37.0)
        )
    }
    val rbRows = remember(spins) {
        val r = spins.count { RouletteConstants.colorOf(it) == RouletteColor.RED }
        val b = spins.count { RouletteConstants.colorOf(it) == RouletteColor.BLACK }
        listOf(
            FrequencyRow("Red (18)", r, pct(r), 1800.0 / 37.0),
            FrequencyRow("Black (18)", b, pct(b), 1800.0 / 37.0),
            FrequencyRow("Zero (1)", counts[0], pct(counts[0]), 100.0 / 37.0)
        )
    }
    val eoRows = remember(spins) {
        val e = spins.count { RouletteConstants.isEven(it) }
        val o = spins.count { RouletteConstants.isOdd(it) }
        listOf(
            FrequencyRow("Even (18)", e, pct(e), 1800.0 / 37.0),
            FrequencyRow("Odd (18)", o, pct(o), 1800.0 / 37.0),
            FrequencyRow("Zero (1)", counts[0], pct(counts[0]), 100.0 / 37.0)
        )
    }
    val hlRows = remember(spins) {
        val l = spins.count { RouletteConstants.isLow(it) }
        val h = spins.count { RouletteConstants.isHigh(it) }
        listOf(
            FrequencyRow("Low (1–18)", l, pct(l), 1800.0 / 37.0),
            FrequencyRow("High (19–36)", h, pct(h), 1800.0 / 37.0),
            FrequencyRow("Zero (1)", counts[0], pct(counts[0]), 100.0 / 37.0)
        )
    }
    val probCompareRows = remember(state.probabilityCells) {
        state.probabilityCells.map {
            FrequencyRow(it.title, it.observedCount, it.observedFreqPct, it.theoreticalProbPct)
        }
    }
    val accuracySeries = remember(state.walkForwardTrend) {
        var hits = 0
        state.walkForwardTrend.filter { it.key == "window_12" }.mapIndexed { idx, rec ->
            if (rec.isCorrect) hits++
            (hits * 100f) / (idx + 1)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Charts & Visual Reports (10 Charts)",
            subtitle = "All charts update automatically whenever spins change",
            actionText = "Export PDF",
            onAction = {
                scope.launch {
                    val file = viewModel.generatePdfReport(context)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Research PDF"))
                }
            }
        )

        ChartCard("1. 0–36 Frequency Bar Chart", "Dashed gold line = theoretical expectation (n/37)") {
            PocketBarChart(
                values = counts.toList(),
                referenceValue = if (n > 0) n / 37f else null
            )
        }

        ChartCard("2. European Wheel Distribution Chart", "Radial density around 37-pocket wheel (0,32,15,...,26)") {
            EuropeanWheelDistributionChart(pocketCounts = counts)
        }

        ChartCard("3. Dozen Distribution Chart", "Teal = Observed % | Gold = Theoretical % (32.43%)") {
            TheoreticalVsObservedChart(rows = dozenRows)
        }

        ChartCard("4. Red / Black / Zero Distribution", "Zero isolated at 2.70% theoretical baseline") {
            TheoreticalVsObservedChart(rows = rbRows)
        }

        ChartCard("5. Even / Odd Distribution", "Zero excluded from parity") {
            TheoreticalVsObservedChart(rows = eoRows)
        }

        ChartCard("6. High (19–36) / Low (1–18) Distribution", "Zero isolated from halves") {
            TheoreticalVsObservedChart(rows = hlRows)
        }

        ChartCard("7. Gap Distribution Chart (0–36)", "Spins elapsed since each pocket last appeared") {
            PocketBarChart(values = gaps.toList(), highlightGold = true)
        }

        ChartCard("8. Historical Spin Trend Chart", "Chronological pocket value trajectory (0–36)") {
            TrendLineChart(
                series = spins.takeLast(60).map { it.toFloat() },
                maxY = 36f,
                baselineY = 18f,
                lineColor = Teal400
            )
        }

        ChartCard("9. Accuracy Over Time Chart (W12)", "Cumulative walk-forward hit rate vs 24.3% 9-pocket baseline") {
            TrendLineChart(
                series = accuracySeries,
                maxY = 100f,
                baselineY = 24.32f,
                lineColor = Gold500
            )
        }

        ChartCard("10. Theoretical vs Observed Probability Chart", "All 9 core probability categories compared") {
            TheoreticalVsObservedChart(rows = probCompareRows)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulationLabContent(
    state: ResearchUiState,
    viewModel: ResearchViewModel
) {
    val strings = state.strings
    var selectedSampleSize by remember { mutableIntStateOf(1000) }
    val sizes = listOf(100, 500, 1000, 5000, 10000, 50000)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Educational Simulation Lab",
            subtitle = "Independent uniform random outcomes (1/37 per pocket) — no betting signals"
        )
        DisclaimerBanner(text = strings.independentDisclaimer)

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Simulation Sample Size:", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sizes.forEach { sz ->
                        FilterChip(
                            selected = selectedSampleSize == sz,
                            onClick = { selectedSampleSize = sz },
                            label = { Text(sz.toString()) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.runSimulation(selectedSampleSize) },
                        modifier = Modifier.testTag("run_simulation_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.runSimulation)
                    }
                    OutlinedButton(onClick = { viewModel.resetSimulation() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.resetSimulation)
                    }
                }
            }
        }

        val sim = state.latestSimulation
        if (sim != null) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Simulation Results (n = ${sim.sampleSize})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Chi-Square (df=36): ${"%.2f".format(sim.chiSquare)} • Max Pocket Deviation: ±${"%.3f".format(sim.maxDeviationPct)}%", style = MaterialTheme.typography.bodySmall, color = Gold500)
                    Text(
                        "Red: ${"%.2f".format(sim.redCount * 100.0 / sim.sampleSize)}% | Black: ${"%.2f".format(sim.blackCount * 100.0 / sim.sampleSize)}% | Zero: ${"%.2f".format(sim.zeroCount * 100.0 / sim.sampleSize)}%",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Even: ${"%.2f".format(sim.evenCount * 100.0 / sim.sampleSize)}% | Odd: ${"%.2f".format(sim.oddCount * 100.0 / sim.sampleSize)}% | Low: ${"%.2f".format(sim.lowCount * 100.0 / sim.sampleSize)}% | High: ${"%.2f".format(sim.highCount * 100.0 / sim.sampleSize)}%",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))
                    PocketBarChart(
                        values = sim.counts,
                        referenceValue = sim.sampleSize / 37f
                    )
                }
            }
        } else {
            Text(
                text = "Tap 'Run Independent Simulation' above to generate random European roulette outcomes and inspect convergence toward 1/37 = 2.7027%.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
