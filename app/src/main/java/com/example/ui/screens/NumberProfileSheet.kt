package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RouletteConstants
import com.example.domain.StatisticalEngine
import com.example.ui.ResearchUiState
import com.example.ui.components.NumberChipFlow
import com.example.ui.components.RouletteNumberChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumberProfileBottomSheet(
    number: Int,
    state: ResearchUiState,
    onSelectNumber: (Int) -> Unit,
    onOpenVerificationEditor: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val master = state.masterMap[number]
    val counts = StatisticalEngine.pocketFrequencies(state.spinNumbers)
    val gaps = StatisticalEngine.pocketGaps(state.spinNumbers)
    val obsCount = counts.getOrElse(number) { 0 }
    val obsPct = if (state.totalSpins > 0) obsCount * 100.0 / state.totalSpins else 0.0
    val gap = gaps.getOrElse(number) { 0 }

    val matchingMirrors = state.mirrorRules.filter { number in it.source || number in it.target }
    val matchingSeqs = state.sequenceRules.filter { number in it.source || number in it.target }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RouletteNumberChip(number = number, size = 50.dp, highlighted = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pocket #$number Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${RouletteConstants.colorOf(number).name} • ${
                            if (number == 0) "Zero" else if (number % 2 == 0) "Even" else "Odd"
                        } • ${RouletteConstants.dozenOf(number).label} • Col ${RouletteConstants.columnOf(number)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Observed: $obsCount/${state.totalSpins} (${"%.2f".format(obsPct)}%)", style = MaterialTheme.typography.labelLarge)
                Text("Current Gap: $gap spins", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            Text(
                text = "Classic Sector: ${RouletteConstants.classicFamilyName(number)} • Wheel Opposites: ${RouletteConstants.wheelOpposites(number)} • Board Complement: ${RouletteConstants.boardComplement(number)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            if (master != null) {
                Text(
                    text = "Master DB Status: ${master.verificationStatus} (${master.sourceStatus})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("Wheel Neighbours (Verified / Calc)", style = MaterialTheme.typography.titleSmall)
                NumberChipFlow(numbers = master.calcWheel(), onNumberClick = onSelectNumber)

                Text("Board Neighbours (Verified / Calc)", style = MaterialTheme.typography.titleSmall)
                NumberChipFlow(numbers = master.calcBoard(), onNumberClick = onSelectNumber)

                Text("Additional Indicators (Extra)", style = MaterialTheme.typography.titleSmall)
                NumberChipFlow(numbers = master.calcExtra(), onNumberClick = onSelectNumber, emptyLabel = "None in reference")

                Text("Final Family Numbers (Deduplicated 0–36)", style = MaterialTheme.typography.titleSmall)
                NumberChipFlow(numbers = master.calcFamily(), onNumberClick = onSelectNumber)

                if (master.originalFamily.size != master.calcFamily().size) {
                    Text(
                        text = "Original Source Family (duplicates preserved): ${master.originalFamily}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (matchingMirrors.isNotEmpty() || matchingSeqs.isNotEmpty()) {
                HorizontalDivider()
                Text("Mirror & Sequence Rules Involving #$number", style = MaterialTheme.typography.titleSmall)
                (matchingMirrors + matchingSeqs).forEach { rule ->
                    Text(
                        text = "• [${rule.type}] ${rule.source} → ${rule.target} (${rule.description})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenVerificationEditor(number) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Verify / Edit Master Record")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
