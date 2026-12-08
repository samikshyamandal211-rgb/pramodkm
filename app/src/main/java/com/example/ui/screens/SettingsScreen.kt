package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiUiState
import com.example.ui.ResearchUiState
import com.example.ui.ResearchViewModel
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Gold500
import com.example.ui.theme.Teal400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: ResearchUiState,
    viewModel: ResearchViewModel,
    activeSubPage: String,
    onSelectSubPage: (String) -> Unit,
    initialVerifyNumber: Int? = null,
    onClearInitialVerify: () -> Unit = {}
) {
    val strings = state.strings
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    if (activeSubPage != "main") {
        BackHandler { onSelectSubPage("main") }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeSubPage == "main",
                    onClick = { onSelectSubPage("main") },
                    label = { Text("Preferences") }
                )
                FilterChip(
                    selected = activeSubPage == "verify",
                    onClick = { onSelectSubPage("verify") },
                    label = { Text("DB Verification") }
                )
                FilterChip(
                    selected = activeSubPage == "ai",
                    onClick = { onSelectSubPage("ai") },
                    label = { Text("AI Assistant") }
                )
            }
        }

        when (activeSubPage) {
            "verify" -> {
                item {
                    DatabaseVerificationContent(
                        state = state,
                        viewModel = viewModel,
                        initialEditNumber = initialVerifyNumber,
                        onClearInitialEdit = onClearInitialVerify
                    )
                }
            }

            "ai" -> {
                item {
                    AiAssistantSection(
                        state = state,
                        aiState = aiState,
                        viewModel = viewModel
                    )
                }
            }

            else -> {
                item {
                    SectionHeader(
                        title = "Settings & App Information",
                        subtitle = "Research Flash AI v4.1 • Offline-First Room Architecture"
                    )
                }

                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.darkModeLabel, style = MaterialTheme.typography.titleSmall)
                                    Text("Dark Navy & Teal default research palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.settings.darkMode,
                                    onCheckedChange = { viewModel.setDarkMode(it) },
                                    modifier = Modifier.testTag("theme_switch")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = state.settings.languageCode == "en",
                                        onClick = { viewModel.setLanguage("en") },
                                        label = { Text("English") }
                                    )
                                    FilterChip(
                                        selected = state.settings.languageCode == "ne",
                                        onClick = { viewModel.setLanguage("ne") },
                                        label = { Text("नेपाली (Nepali)") }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Research Flash AI — Documentation & Schema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("• Version: 4.1 (includes full v3.0 Core + Master Mirror/Family/Sequence Engine)", style = MaterialTheme.typography.bodySmall)
                            Text("• Storage: Local SQLite via Room (14 tables, Migration 1→2 non-destructive)", style = MaterialTheme.typography.bodySmall)
                            Text("• Master Database: 37/37 pockets preloaded, 8 reference rules, 12 analytical windows", style = MaterialTheme.typography.bodySmall)
                            Text("• Statistical Integrity: Walk-forward chronological backtesting prevents look-ahead bias; transformation codes (41–43, 51–53, 61–63) excluded from 0–36 candidate outputs.", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSelectSubPage("verify") }) {
                                    Text("Open DB Verification Report")
                                }
                                OutlinedButton(onClick = { onSelectSubPage("ai") }) {
                                    Text("Open AI Assistant")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAssistantSection(
    state: ResearchUiState,
    aiState: AiUiState,
    viewModel: ResearchViewModel
) {
    var question by remember { mutableStateOf("") }
    var includeContext by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = state.strings.aiAssistantTitle,
            subtitle = "Secured via Firebase AI Logic & App Check (zero embedded API keys)"
        )
        DisclaimerBanner(
            text = "Optional AI Assistant explains historical statistics, confidence intervals, and method differences. It cannot predict independent roulette outcomes or issue betting advice."
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable AI Connection", style = MaterialTheme.typography.titleSmall)
                        Text("User-controlled opt-in before sending research summaries", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.settings.aiEnabled,
                        onCheckedChange = { viewModel.setAiEnabled(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include anonymized summary stats", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = includeContext,
                        onCheckedChange = { includeContext = it },
                        enabled = state.settings.aiEnabled
                    )
                }

                Text("Quick Research Prompts:", style = MaterialTheme.typography.labelMedium, color = Gold500)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Explain my 95% Wilson confidence intervals",
                        "Compare Wheel Neighbour vs Final Family methods",
                        "Why can historical accuracy exceed or trail 24.3%?",
                        "Summarize my current historical spin dataset"
                    ).forEach { prompt ->
                        FilterChip(
                            selected = question == prompt,
                            onClick = { question = prompt },
                            label = { Text(prompt, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Ask a statistical or probability question") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.settings.aiEnabled
                )

                Button(
                    onClick = { viewModel.askAiAssistant(question, includeContext) },
                    enabled = state.settings.aiEnabled && question.isNotBlank() && aiState !is AiUiState.Loading
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Statistical Assistant")
                }
            }
        }

        when (aiState) {
            AiUiState.Idle -> Unit
            AiUiState.Loading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(10.dp))
                    Text("Analyzing statistical summary...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiUiState.Streaming -> {
                Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Teal400)
                            Spacer(Modifier.width(6.dp))
                            Text("AI Research Explanation (Streaming...)", style = MaterialTheme.typography.titleSmall, color = Teal400)
                        }
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is AiUiState.Success -> {
                Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Teal400)
                            Spacer(Modifier.width(6.dp))
                            Text("AI Research Explanation", style = MaterialTheme.typography.titleSmall, color = Teal400)
                        }
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is AiUiState.Error -> {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
