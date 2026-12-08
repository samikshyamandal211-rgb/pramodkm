package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RouletteConstants
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.components.NumberChipFlow
import com.example.ui.components.RouletteNumberChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterExplorersContent(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    onNumberClick: (Int) -> Unit
) {
    var explorerMode by remember { mutableIntStateOf(0) }
    val modes = listOf("37 Master DB", "Wheel Family", "Board Family", "Final Family", "Mirror & Seq", "Patterns")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modes.forEachIndexed { idx, label ->
                FilterChip(
                    selected = explorerMode == idx,
                    onClick = { explorerMode = idx },
                    label = { Text(label) }
                )
            }
        }

        when (explorerMode) {
            0 -> {
                SectionHeader(
                    title = "37-Number Master Database (0–36)",
                    subtitle = "Tap any pocket to open its full relationship profile"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0..36).forEach { n ->
                        RouletteNumberChip(number = n, size = 42.dp, onClick = { onNumberClick(n) })
                    }
                }
                state.masterNumbers.forEach { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNumberClick(rec.mainNumber) },
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RouletteNumberChip(number = rec.mainNumber, size = 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "#${rec.mainNumber} • ${rec.verificationStatus}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("Wheel: ${rec.originalWheel} | Board: ${rec.originalBoard} | Extra: ${rec.originalExtra}", style = MaterialTheme.typography.bodySmall)
                            Text("Family (${rec.calcFamily().size} unique): ${rec.calcFamily()}", style = MaterialTheme.typography.bodySmall, color = Teal400)
                        }
                    }
                }
            }

            1 -> {
                SectionHeader(
                    title = "Wheel Family Explorer",
                    subtitle = "European wheel order + Master wheel neighbours"
                )
                Text(
                    text = "Wheel Order: ${RouletteConstants.EUROPEAN_WHEEL_ORDER.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                state.masterNumbers.forEach { rec ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Main #${rec.mainNumber} — Master Wheel Neighbours", style = MaterialTheme.typography.titleSmall)
                            NumberChipFlow(numbers = rec.calcWheel(), onNumberClick = onNumberClick)
                        }
                    }
                }
            }

            2 -> {
                SectionHeader(
                    title = "Board Family Explorer",
                    subtitle = "Classic European sectors & preloaded table neighbours"
                )
                listOf(
                    "Voisins du Zéro (17)" to RouletteConstants.VOISINS_DU_ZERO,
                    "Tiers du Cylindre (12)" to RouletteConstants.TIERS_DU_CYLINDRE,
                    "Orphelins (8)" to RouletteConstants.ORPHELINS,
                    "Jeu Zéro (7)" to RouletteConstants.JEU_ZERO
                ).forEach { (sector, nums) ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(sector, style = MaterialTheme.typography.titleSmall, color = Gold500)
                            NumberChipFlow(numbers = nums, onNumberClick = onNumberClick)
                        }
                    }
                }
            }

            3 -> {
                SectionHeader(
                    title = "Final Family Explorer",
                    subtitle = "Deduplicated calculation families vs original source records"
                )
                state.masterNumbers.forEach { rec ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Pocket #${rec.mainNumber} Final Family (${rec.calcFamily().size} pockets)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            NumberChipFlow(numbers = rec.calcFamily(), onNumberClick = onNumberClick)
                        }
                    }
                }
            }

            4 -> {
                MirrorSequenceExplorerContent(state, viewModel, onNumberClick)
            }

            5 -> {
                PatternDiscoveryContent(state, onNumberClick)
            }
        }
    }
}

@Composable
private fun MirrorSequenceExplorerContent(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    onNumberClick: (Int) -> Unit
) {
    var srcInput by remember { mutableStateOf("") }
    var tgtInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("custom_mirror") }

    SectionHeader(
        title = "Mirror & Sequence Explorer",
        subtitle = "8 preloaded reference transformations + custom rule editor"
    )

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add Custom Mirror / Sequence Rule", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("custom_mirror" to "Mirror", "sequence" to "Sequence", "transformation_code" to "Transform Code").forEach { (typeKey, label) ->
                    FilterChip(
                        selected = selectedType == typeKey,
                        onClick = { selectedType = typeKey },
                        label = { Text(label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = srcInput,
                    onValueChange = { srcInput = it },
                    label = { Text("Source (e.g. 14,24)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = tgtInput,
                    onValueChange = { tgtInput = it },
                    label = { Text("Target (e.g. 24,14)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = descInput,
                onValueChange = { descInput = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(onClick = {
                viewModel.addCustomRule(srcInput, tgtInput, selectedType, descInput)
                srcInput = ""
                tgtInput = ""
                descInput = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Save Rule")
            }
        }
    }

    Text("Mirror & Transformation Code Rules (${state.mirrorRules.size})", style = MaterialTheme.typography.titleSmall, color = Gold500)
    state.mirrorRules.forEach { rule ->
        Card(
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("[${rule.type}] ${rule.source} → ${rule.target}", style = MaterialTheme.typography.titleSmall)
                    Text(rule.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (rule.type == "transformation_code") {
                        Text("Codes are symbolic only — excluded from 0–36 candidate outputs", style = MaterialTheme.typography.labelSmall, color = Gold500)
                    }
                }
                if (!rule.isDefaultPreloaded) {
                    IconButton(onClick = { viewModel.deleteCustomRule(rule.id, isSequence = false) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete custom mirror rule")
                    }
                }
            }
        }
    }

    Text("Sequence Rules (${state.sequenceRules.size})", style = MaterialTheme.typography.titleSmall, color = Teal400)
    state.sequenceRules.forEach { rule ->
        Card(
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("[${rule.type}] ${rule.source} → ${rule.target}", style = MaterialTheme.typography.titleSmall)
                    Text(rule.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    NumberChipFlow(
                        numbers = rule.target.filter { it in 0..36 },
                        onNumberClick = onNumberClick,
                        chipSize = 26.dp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (!rule.isDefaultPreloaded) {
                    IconButton(onClick = { viewModel.deleteCustomRule(rule.id, isSequence = true) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete custom sequence rule")
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternDiscoveryContent(
    state: ResearchUiState,
    onNumberClick: (Int) -> Unit
) {
    val pd = state.patternDiscovery
    SectionHeader(
        title = "Pattern Discovery",
        subtitle = "Repeated 2/3/4-spin historical patterns, active transform matches & lag leaders"
    )

    Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Active Rule Triggers (Latest Tail)", style = MaterialTheme.typography.titleSmall, color = Gold500)
            if (pd.activeTransformMatches.isEmpty()) {
                Text("No active mirror or 3-spin sequence trigger on latest spin tail.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                pd.activeTransformMatches.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }

    Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Repeated 2-Number & 3-Number Sequences", style = MaterialTheme.typography.titleSmall)
            if (pd.repeatedPairs.isEmpty() && pd.repeatedTriples.isEmpty()) {
                Text("Add more historical spins to detect repeated multi-spin sequences.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                pd.repeatedPairs.forEach { (seq, c) -> Text("Pair $seq repeated ${c}×", style = MaterialTheme.typography.bodySmall) }
                pd.repeatedTriples.forEach { (seq, c) -> Text("Triple $seq repeated ${c}×", style = MaterialTheme.typography.bodySmall, color = Teal400) }
                pd.repeatedQuads.forEach { (seq, c) -> Text("Quad $seq repeated ${c}×", style = MaterialTheme.typography.bodySmall, color = Gold500) }
            }
        }
    }

    Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Longest Absence Gaps (Lag Leaders)", style = MaterialTheme.typography.titleSmall)
            NumberChipFlow(numbers = pd.gapLeaders.map { it.first }, onNumberClick = onNumberClick)
            pd.gapLeaders.take(5).forEach { (num, gap) ->
                Text("Pocket #$num — $gap spins since last observed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
