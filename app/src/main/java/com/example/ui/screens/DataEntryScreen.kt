package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.HistoricalResultEntity
import com.example.domain.RouletteConstants
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.components.RouletteNumberChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortTimestamp
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DataEntryScreen(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    onNumberClick: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = state.strings

    var singleInput by remember { mutableStateOf("") }
    var bulkInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var editingSpin by remember { mutableStateOf<HistoricalResultEntity?>(null) }
    var deletingSpin by remember { mutableStateOf<HistoricalResultEntity?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.exportCsvText()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray())
                }
            }
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) viewModel.importCsv(text, replaceExisting = false)
            }
        }
    }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJsonText()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray())
                }
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) viewModel.restoreFromBackupJson(text)
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val file = viewModel.generatePdfReport(context)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                viewModel.notifyExportSuccess("PDF Report")
            }
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    viewModel.writeResearchZipBundle(context, out)
                }
            }
        }
    }

    val filteredSpins = remember(state.spins, searchQuery) {
        val reversed = state.spins.reversed()
        if (searchQuery.isBlank()) reversed
        else reversed.filter {
            it.spinNumber.toString().contains(searchQuery.trim()) ||
                it.note.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Historical Data Entry (0–36)",
                subtitle = "Repeated numbers are valid observations & preserved permanently in Room"
            )
        }

        // Single Entry + Quick Keypad
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = singleInput,
                            onValueChange = { singleInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text(strings.addSpinLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("single_spin_input")
                        )
                        Button(
                            onClick = {
                                viewModel.addSingleSpin(singleInput)
                                singleInput = ""
                            },
                            modifier = Modifier.testTag("add_spin_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add spin")
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                        OutlinedButton(
                            onClick = { viewModel.undoLastSpin() },
                            modifier = Modifier.testTag("undo_spin_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undoLast)
                        }
                    }

                    Text(
                        text = "Quick Tap European Board (0–36):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (0..36).forEach { n ->
                            RouletteNumberChip(
                                number = n,
                                size = 34.dp,
                                onClick = { viewModel.addDirectSpin(n) }
                            )
                        }
                    }
                }
            }
        }

        // Bulk Paste
        item {
            val preview = remember(bulkInput) { RouletteConstants.parseSpinInput(bulkInput) }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.bulkPasteLabel, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = bulkInput,
                        onValueChange = { bulkInput = it },
                        placeholder = { Text("e.g. 0, 32, 15, 19, 15, 4, 21") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_spin_input")
                    )
                    if (bulkInput.isNotBlank()) {
                        Text(
                            text = "Valid: ${preview.validNumbers.size} • Invalid rejected: ${preview.invalidTokens.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (preview.invalidTokens.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.addBulkSpins(bulkInput)
                                bulkInput = ""
                            },
                            enabled = preview.validNumbers.isNotEmpty(),
                            modifier = Modifier.testTag("bulk_import_button")
                        ) {
                            Text("Add ${preview.validNumbers.size} Spins")
                        }
                        if (bulkInput.isNotBlank()) {
                            TextButton(onClick = { bulkInput = "" }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        // Import / Export / PDF / Backup
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Import, Export, PDF & Backup", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { csvExportLauncher.launch("research_flash_spins.csv") }) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.exportCsv)
                        }
                        OutlinedButton(onClick = { csvImportLauncher.launch(arrayOf("text/csv", "text/plain", "*/*")) }) {
                            Icon(Icons.Default.FileUpload, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.importCsv)
                        }
                        Button(onClick = { pdfExportLauncher.launch("research_flash_report.pdf") }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.exportPdf)
                        }
                        Button(onClick = { zipExportLauncher.launch("research_flash_bundle.zip") }) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Export ZIP")
                        }
                        OutlinedButton(onClick = { jsonBackupLauncher.launch("research_flash_backup.json") }) {
                            Text(strings.backupJson)
                        }
                        OutlinedButton(onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) }) {
                            Text(strings.restoreJson)
                        }
                        if (state.totalSpins > 0) {
                            TextButton(onClick = { showClearConfirm = true }) {
                                Text("Clear All Spins", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Search & List
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                label = { Text("Search spin number or note (${filteredSpins.size})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredSpins.isEmpty()) {
            item {
                Text(
                    text = "No historical spins recorded yet. Tap any pocket 0–36 or paste numbers above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredSpins, key = { it.id }) { item ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RouletteNumberChip(
                            number = item.spinNumber,
                            size = 36.dp,
                            onClick = { onNumberClick(item.spinNumber) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pocket #${item.spinNumber} • ${RouletteConstants.colorOf(item.spinNumber).name}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatShortTimestamp(item.timestamp)} • ${item.source}${if (item.note.isNotBlank()) " • ${item.note}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingSpin = item }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit spin")
                        }
                        IconButton(onClick = { deletingSpin = item }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete spin", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    editingSpin?.let { target ->
        var editNum by remember(target.id) { mutableStateOf(target.spinNumber.toString()) }
        var editNote by remember(target.id) { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { editingSpin = null },
            title = { Text("Edit Spin #${target.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editNum,
                        onValueChange = { editNum = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Spin Number (0–36)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text("Note") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSpin(target, editNum, editNote)
                    editingSpin = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSpin = null }) { Text("Cancel") }
            }
        )
    }

    deletingSpin?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingSpin = null },
            title = { Text("Confirm Deletion") },
            text = { Text("Permanently remove spin #${target.spinNumber} recorded at ${formatShortTimestamp(target.timestamp)}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteSpin(target.id)
                    deletingSpin = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpin = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Historical Spins?") },
            text = { Text("This permanently deletes all ${state.totalSpins} historical spin records from the Room database. Master 37-number reference data and rules will remain intact.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearAllSpins()
                    showClearConfirm = false
                }) { Text("Confirm Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
