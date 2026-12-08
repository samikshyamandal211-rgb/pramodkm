package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FlashCellSummary
import com.example.domain.ProbabilityCellSummary
import com.example.ui.ResearchUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.KpiStatCard
import com.example.ui.components.NumberChipFlow
import com.example.ui.components.RouletteNumberChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortTimestamp
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal500

@Composable
fun HomeScreen(
    state: ResearchUiState,
    onNumberClick: (Int) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenAnalysisSection: (Int) -> Unit, // 0=15 methods, 1=12 windows, 2=master, 3=charts, 4=simulation
    onOpenFlashMethodDetail: (Int) -> Unit,
    onOpenSettingsSection: (String) -> Unit
) {
    val strings = state.strings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. App Header & Logo
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Navy950)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_research_wheel_1796733319226),
                    contentDescription = "European Roulette Research Blueprint",
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Navy950.copy(alpha = 0.92f),
                                    Navy900.copy(alpha = 0.65f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.appSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Teal400
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Gold500.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "v4.1 • 37/37 DB",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.spinNumbers.isNotEmpty()) {
                            Text(
                                text = "Latest:",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                            state.spinNumbers.takeLast(5).reversed().forEachIndexed { idx, num ->
                                RouletteNumberChip(
                                    number = num,
                                    size = if (idx == 0) 34.dp else 28.dp,
                                    highlighted = idx == 0,
                                    onClick = { onNumberClick(num) }
                                )
                            }
                        } else {
                            Text(
                                text = "Offline-First Engine Ready • Tap DATA to enter spins (0–36)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Total Historical Spins, Unique Numbers, Last Updated Info
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiStatCard(
                    label = strings.totalSpins,
                    value = state.totalSpins.toString(),
                    subValue = "Duplicates preserved",
                    accentColor = Teal500,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    label = strings.uniqueNumbers,
                    value = "${state.uniqueCount}/37",
                    subValue = "${"%.1f".format(state.uniqueCount * 100.0 / 37.0)}% coverage",
                    accentColor = Gold500,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    label = strings.lastUpdated,
                    value = if (state.totalSpins > 0) formatShortTimestamp(state.lastUpdatedTimestamp).substringAfter(", ") else "Init",
                    subValue = if (state.totalSpins > 0) formatShortTimestamp(state.lastUpdatedTimestamp).substringBefore(",") else "Preloaded",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. HISTORICAL RESEARCH FLASH WINDOW – EXACTLY 9 CELLS (3x3)
        item {
            SectionHeader(
                title = strings.flashWindowTitle,
                subtitle = "3×3 Historical Matrix • Tap any cell for detailed analysis"
            )
            Spacer(modifier = Modifier.height(8.dp))
            ThreeByThreeGrid(items = state.flashCells) { cell ->
                FlashWindowCellCard(
                    cell = cell,
                    onOpenDetails = { onOpenFlashMethodDetail(cell.methodIndex) },
                    onNumberClick = onNumberClick
                )
            }
        }

        // 4. NINE-CELL PROBABILITY & SIMULATION WINDOW (3x3)
        item {
            SectionHeader(
                title = strings.probabilityWindowTitle,
                subtitle = "Exact 37-pocket constants vs observed & simulated data"
            )
            Spacer(modifier = Modifier.height(8.dp))
            ThreeByThreeGrid(items = state.probabilityCells) { pCell ->
                ProbabilityWindowCellCard(
                    cell = pCell,
                    onNumberClick = onNumberClick
                )
            }
        }

        // 5. Quick Dashboard Hub Cards (Accuracy Lab, 15 Methods, 12 Windows, Data, Charts, DB, AI)
        item {
            SectionHeader(
                title = "RESEARCH MODULES & TOOLS",
                subtitle = "Complete v3.0 + v4.1 Mirror/Family/Sequence Engine"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Default.CheckCircle,
                        title = "Accuracy Test Lab",
                        subtitle = "Walk-forward CI & baseline",
                        onClick = { onNavigateTab("accuracy") },
                        modifier = Modifier.weight(1f)
                    )
                    HubActionCard(
                        icon = Icons.Default.GridView,
                        title = "12 Candidate Windows",
                        subtitle = "${state.candidateWindows12.count { it.hasSufficientEvidence }}/12 active",
                        onClick = { onOpenAnalysisSection(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Default.Analytics,
                        title = "15 Analysis Methods",
                        subtitle = "Wheel, Board, Lines, Streets",
                        onClick = { onOpenAnalysisSection(0) },
                        modifier = Modifier.weight(1f)
                    )
                    HubActionCard(
                        icon = Icons.Default.Dataset,
                        title = "37-Number Master DB",
                        subtitle = "Family, Mirror & Sequence",
                        onClick = { onOpenAnalysisSection(2) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Default.BarChart,
                        title = "Charts & Reports",
                        subtitle = "10 charts + PDF/CSV export",
                        onClick = { onOpenAnalysisSection(3) },
                        modifier = Modifier.weight(1f)
                    )
                    HubActionCard(
                        icon = Icons.Default.Science,
                        title = "Simulation Lab",
                        subtitle = "Independent Monte Carlo",
                        onClick = { onOpenAnalysisSection(4) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Default.Storage,
                        title = "Historical Data Entry",
                        subtitle = "Single, Bulk, CSV/JSON",
                        onClick = { onNavigateTab("data") },
                        modifier = Modifier.weight(1f)
                    )
                    HubActionCard(
                        icon = Icons.Default.AutoAwesome,
                        title = "Settings & AI Assistant",
                        subtitle = "Verification, Language, AI",
                        onClick = { onOpenSettingsSection("ai") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. 9 Next Probable Research Numbers (Bottom Section per Home Layout Order)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("next_9_numbers_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.next9Title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Gold500,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Derived from frequency, gap, and preloaded master family links (0–36)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Research candidate set",
                            tint = Gold500
                        )
                    }

                    NumberChipFlow(
                        numbers = state.top9ResearchNumbers,
                        onNumberClick = onNumberClick,
                        chipSize = 38.dp,
                        emptyLabel = "Enter at least 1 spin in DATA to compute historical research candidates."
                    )

                    DisclaimerBanner(text = strings.independentDisclaimer)
                }
            }
        }
    }
}

@Composable
private fun <T> ThreeByThreeGrid(
    items: List<T>,
    cellContent: @Composable (T) -> Unit
) {
    val rows = items.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        cellContent(item)
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FlashWindowCellCard(
    cell: FlashCellSummary,
    onOpenDetails: () -> Unit,
    onNumberClick: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() },
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = cell.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Text(
                text = cell.primaryMetric,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "n=${cell.sampleSize} • ${"%.0f".format(cell.coveragePct)}% cov",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = cell.status,
                style = MaterialTheme.typography.labelSmall,
                color = Gold500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (cell.suggestedNumbers.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    cell.suggestedNumbers.take(3).forEach { n ->
                        RouletteNumberChip(
                            number = n,
                            size = 20.dp,
                            onClick = { onNumberClick(n) }
                        )
                    }
                    if (cell.suggestedNumbers.size > 3) {
                        Text(
                            text = "+${cell.suggestedNumbers.size - 3}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            } else {
                Text(
                    text = "9-set: —",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onOpenDetails,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("Details", style = MaterialTheme.typography.labelSmall, color = Teal400)
            }
        }
    }
}

@Composable
private fun ProbabilityWindowCellCard(
    cell: ProbabilityCellSummary,
    onNumberClick: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = cell.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Text(
                text = "Theo: ${"%.2f".format(cell.theoreticalProbPct)}%",
                style = MaterialTheme.typography.labelSmall,
                color = Gold500
            )
            Text(
                text = "Obs: ${"%.2f".format(cell.observedFreqPct)}% (${cell.observedCount}/${cell.sampleSize})",
                style = MaterialTheme.typography.labelSmall,
                color = Teal400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val simText = cell.simulationFreqPct?.let { "Sim: ${"%.2f".format(it)}%" } ?: "Sim: Ready"
            Text(
                text = simText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = cell.explanation,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (cell.futureResearchNumbers.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    cell.futureResearchNumbers.take(3).forEach { n ->
                        RouletteNumberChip(number = n, size = 20.dp, onClick = { onNumberClick(n) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HubActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
