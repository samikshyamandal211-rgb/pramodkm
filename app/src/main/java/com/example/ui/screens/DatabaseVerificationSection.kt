package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.domain.MasterNumberView
import com.example.domain.MasterReferenceSeedData
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.components.RouletteNumberChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortTimestamp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400

@Composable
fun DatabaseVerificationContent(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    initialEditNumber: Int? = null,
    onClearInitialEdit: () -> Unit = {}
) {
    val report = state.verificationSummary
    var editingRecord by remember(initialEditNumber, state.masterMap) {
        mutableStateOf(initialEditNumber?.let { state.masterMap[it] })
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Database Verification & Correction",
            subtitle = "Original image-transcribed data is preserved separately from verified edits"
        )

        // Acceptance Verification Report Card (Part 9)
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Teal400.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Database Acceptance Verification Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Teal400)
                Text("Total main records: ${report.totalMasterRecords} / 37", style = MaterialTheme.typography.bodySmall)
                Text("Total mirror/transform + sequence rules: ${report.totalCombinedRules} (8 reference)", style = MaterialTheme.typography.bodySmall)
                Text("Total analytical windows: ${report.totalAnalyticalWindows} / 12", style = MaterialTheme.typography.bodySmall)
                Text("Verified records: ${report.verifiedRecords}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                Text("Pending visual verification records: ${report.pendingVerificationRecords}", style = MaterialTheme.typography.bodySmall, color = Gold500)
                Text(
                    text = "Database initialization status: ${if (report.dbInitialized) "READY & PRELOADED" else "INITIALIZING"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (report.dbInitialized) EmeraldSuccess else Gold500
                )
            }
        }

        if (state.verificationLogs.isNotEmpty()) {
            Card(
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Recent Verification Change Log (${state.verificationLogs.size})", style = MaterialTheme.typography.titleSmall)
                    state.verificationLogs.take(5).forEach { log ->
                        Text(
                            text = "#${log.mainNumber} [${log.fieldName}] ${log.oldValueJson} → ${log.newValueJson} (${log.reason})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        state.masterNumbers.forEach { rec ->
            val isVerified = rec.verificationStatus == MasterReferenceSeedData.VERIFICATION_VERIFIED
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingRecord = rec },
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RouletteNumberChip(number = rec.mainNumber, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Number #${rec.mainNumber} • ${if (isVerified) "VERIFIED" else "PENDING VISUAL VERIFICATION"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isVerified) EmeraldSuccess else Gold500
                        )
                        Text(
                            text = "Orig Family (${rec.originalFamily.size}) | Calc Deduplicated (${rec.calcFamily().size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        rec.lastVerifiedAt?.let {
                            Text("Verified: ${formatShortTimestamp(it)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Edit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    editingRecord?.let { rec ->
        MasterVerificationDialog(
            rec = rec,
            onSave = { w, b, e, f, verified, reason ->
                viewModel.saveMasterVerification(rec.mainNumber, w, b, e, f, verified, reason)
                editingRecord = null
                onClearInitialEdit()
            },
            onDismiss = {
                editingRecord = null
                onClearInitialEdit()
            }
        )
    }
}

@Composable
private fun MasterVerificationDialog(
    rec: MasterNumberView,
    onSave: (String, String, String, String, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var wheelText by remember(rec.mainNumber) { mutableStateOf(rec.verifiedWheel.joinToString(", ")) }
    var boardText by remember(rec.mainNumber) { mutableStateOf(rec.verifiedBoard.joinToString(", ")) }
    var extraText by remember(rec.mainNumber) { mutableStateOf(rec.verifiedExtra.joinToString(", ")) }
    var familyText by remember(rec.mainNumber) { mutableStateOf(rec.verifiedFamily.joinToString(", ")) }
    var markVerified by remember(rec.mainNumber) { mutableStateOf(true) }
    var reason by remember(rec.mainNumber) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Master Record #${rec.mainNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Original Source Family (preserved): ${rec.originalFamily}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(value = wheelText, onValueChange = { wheelText = it }, label = { Text("Verified Wheel Neighbours") }, singleLine = true)
                OutlinedTextField(value = boardText, onValueChange = { boardText = it }, label = { Text("Verified Board Neighbours") }, singleLine = true)
                OutlinedTextField(value = extraText, onValueChange = { extraText = it }, label = { Text("Verified Additional Indicators") }, singleLine = true)
                OutlinedTextField(value = familyText, onValueChange = { familyText = it }, label = { Text("Verified Final Family (0–36)") }, maxLines = 2)
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Verification / Correction Note") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = markVerified, onCheckedChange = { markVerified = it })
                    Text("Mark as Verified", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(wheelText, boardText, extraText, familyText, markVerified, reason) }) {
                Text("Save & Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
