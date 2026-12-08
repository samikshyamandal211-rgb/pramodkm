package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AccuracyMethodSummary
import com.example.domain.FrequencyRow
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.charts.ChartCard
import com.example.ui.charts.TheoreticalVsObservedChart
import com.example.ui.charts.TrendLineChart
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal500

@Composable
fun AccuracyScreen(
    state: ResearchUiState,
    viewModel: ResearchViewModel
) {
    val strings = state.strings
    val evaluated = state.accuracySummaries.filter { it.isEvaluated }
    val totalTests = evaluated.sumOf { it.totalTests }
    val totalCorrect = evaluated.sumOf { it.correctCount }
    val totalIncorrect = evaluated.sumOf { it.incorrectCount }
    val overallPct = if (totalTests > 0) totalCorrect * 100.0 / totalTests else null

    val w12Trend = state.walkForwardTrend.filter { it.key == "window_12" }.let { list ->
        var hits = 0
        list.mapIndexed { idx, rec ->
            if (rec.isCorrect) hits++
            (hits * 100f) / (idx + 1)
        }
    }

    val comparisonRows = evaluated.take(10).map { acc ->
        FrequencyRow(
            label = acc.displayName,
            count = acc.correctCount,
            observedPct = acc.accuracyPct ?: 0.0,
            theoreticalPct = acc.baselinePct
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "HISTORICAL ACCURACY TEST LAB",
                subtitle = "Strict chronological walk-forward testing • Zero look-ahead bias"
            )
        }

        item {
            DisclaimerBanner(
                text = "Accuracy % = (Correct Tests / Total Valid Tests) × 100. Historical accuracy never guarantees future roulette outcomes."
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard(
                    label = "Completed Tests",
                    value = totalTests.toString(),
                    subValue = "${state.pendingManualTestsCount} pending",
                    accentColor = Teal500,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    label = "Correct / Miss",
                    value = "$totalCorrect / $totalIncorrect",
                    subValue = "Aggregated valid",
                    accentColor = Gold500,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    label = "Overall Accuracy",
                    value = overallPct?.let { "${"%.1f".format(it)}%" } ?: "N/E",
                    subValue = "Baseline ~24.3%",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.runWalkForwardBacktest() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_backtest_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.runBacktest)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.lockPreOutcomeTest("flash_9_combined", state.top9ResearchNumbers)
                    },
                    enabled = state.top9ResearchNumbers.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.recordPreTest)
                }
            }
        }

        if (w12Trend.isNotEmpty()) {
            item {
                ChartCard(
                    title = "Performance Over Time (Window 12)",
                    subtitle = "Cumulative hit rate (%) vs 9-pocket random baseline (24.32%)"
                ) {
                    TrendLineChart(series = w12Trend, maxY = 100f, baselineY = 24.32f, lineColor = Teal400)
                }
            }
        }

        if (comparisonRows.isNotEmpty()) {
            item {
                ChartCard(
                    title = "Method-Wise Comparison vs Random Baseline",
                    subtitle = "Teal = Observed Hit Rate % | Gold = Random Pocket-Count Baseline %"
                ) {
                    TheoreticalVsObservedChart(rows = comparisonRows)
                }
            }
        }

        items(state.accuracySummaries, key = { it.key }) { summary ->
            AccuracyMethodCard(summary = summary)
        }
    }
}

@Composable
private fun AccuracyMethodCard(summary: AccuracyMethodSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = summary.accuracyPct?.let { "${"%.1f".format(it)}%" } ?: "Not Evaluated",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (summary.isEvaluated) Teal400 else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            if (summary.isEvaluated) {
                Text(
                    text = "Hits: ${summary.correctCount}/${summary.totalTests} (Misses: ${summary.incorrectCount}) • Sample n=${summary.sampleSize}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "95% Wilson CI: [${"%.1f".format(summary.ciLowPct)}%, ${"%.1f".format(summary.ciHighPct)}%] • Theoretical Baseline: ${"%.1f".format(summary.baselinePct)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold500
                )
                val l20 = summary.last20Pct?.let { "${"%.1f".format(it)}%" } ?: "—"
                val l50 = summary.last50Pct?.let { "${"%.1f".format(it)}%" } ?: "—"
                val l100 = summary.last100Pct?.let { "${"%.1f".format(it)}%" } ?: "—"
                Text(
                    text = "Last 20: $l20 | Last 50: $l50 | Last 100: $l100",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (summary.insufficientSampleWarning) {
                    Text(
                        text = "⚠ Insufficient sample warning (n < 30). Wide confidence interval.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarning
                    )
                }
            } else {
                Text(
                    text = "Not Evaluated — add ≥ 2 spins & run Walk-Forward Backtest or lock a Pre-Outcome Test.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
