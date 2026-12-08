package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AnalysisMethodResult
import com.example.domain.CandidateWindowResult
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.charts.TheoreticalVsObservedChart
import com.example.ui.components.NumberChipFlow
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortTimestamp
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400

@Composable
fun AnalysisScreen(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    selectedSection: Int,
    onSelectSection: (Int) -> Unit,
    initialMethodDetailId: Int?,
    onClearMethodDetail: () -> Unit,
    onNumberClick: (Int) -> Unit
) {
    val sections = listOf("15 Methods", "12 Windows", "Master DB", "10 Charts", "Simulation")
    var openedMethod by remember(initialMethodDetailId, state.analysisMethods15) {
        mutableStateOf(
            initialMethodDetailId?.let { id -> state.analysisMethods15.firstOrNull { it.methodId == id } }
        )
    }

    if (selectedSection != 0) {
        BackHandler { onSelectSection(0) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(sections) { idx, label ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { onSelectSection(idx) },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    SectionHeader(
                        title = "15 Historical Analysis Methods",
                        subtitle = "Independent statistical modules with documented European mappings"
                    )
                }
                state.analysisMethods15.forEach { method ->
                    item(key = method.key) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openedMethod = method },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${method.methodId}. ${method.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "n=${method.sampleSize}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Teal400
                                    )
                                }
                                Text(method.definition, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Rules: ${method.calculationRules}", style = MaterialTheme.typography.bodySmall)
                                NumberChipFlow(
                                    numbers = method.candidateNumbers.take(9),
                                    onNumberClick = onNumberClick,
                                    chipSize = 28.dp,
                                    emptyLabel = "Awaiting spins"
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    SectionHeader(
                        title = "12 Candidate Windows (v4.1 Engine)",
                        subtitle = "Independent analytical windows • Evidence-gated (0–36 only)"
                    )
                }
                state.candidateWindows12.forEach { w ->
                    item(key = w.windowId) {
                        CandidateWindowCard(window = w, onNumberClick = onNumberClick)
                    }
                }
            }

            2 -> {
                item {
                    MasterExplorersContent(
                        state = state,
                        viewModel = viewModel,
                        onNumberClick = onNumberClick
                    )
                }
            }

            3 -> {
                item {
                    ChartsAndReportsContent(state = state, viewModel = viewModel)
                }
            }

            4 -> {
                item {
                    SimulationLabContent(state = state, viewModel = viewModel)
                }
            }
        }
    }

    openedMethod?.let { method ->
        AlertDialog(
            onDismissRequest = {
                openedMethod = null
                onClearMethodDetail()
            },
            title = { Text("${method.methodId}. ${method.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Definition: ${method.definition}", style = MaterialTheme.typography.bodySmall)
                    Text("Rules: ${method.calculationRules}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Coverage: ${"%.1f".format(method.coveragePct)}% | Sample: ${method.sampleSize}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold500
                    )
                    Text(method.explanation, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    TheoreticalVsObservedChart(rows = method.frequencyTable.take(8))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    openedMethod = null
                    onClearMethodDetail()
                }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun CandidateWindowCard(
    window: CandidateWindowResult,
    onNumberClick: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (window.hasSufficientEvidence) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "W%02d: %s".format(window.windowId, window.windowName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = window.hitRatePct?.let { "Hit: ${"%.1f".format(it)}%" } ?: "Not Evaluated",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold500
                )
            }

            Text(
                text = "Pattern: ${window.supportingPattern} • Source: ${window.sourceFamily}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Occurrences: ${window.historicalOccurrences} (${"%.1f".format(window.patternFrequency)}%) • Previous: ${window.previousTestSummary} • n=${window.sampleSize}",
                style = MaterialTheme.typography.labelSmall,
                color = Teal400
            )
            NumberChipFlow(
                numbers = window.candidates,
                onNumberClick = onNumberClick,
                chipSize = 32.dp,
                emptyLabel = "Insufficient evidence — no candidate forced"
            )
            Text(
                text = "Updated: ${formatShortTimestamp(window.lastUpdated)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
