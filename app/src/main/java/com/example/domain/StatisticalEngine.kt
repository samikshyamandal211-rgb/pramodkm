package com.example.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

object StatisticalEngine {

    /**
     * Exact per-pocket frequency map (0..36) from chronological spin list.
     */
    fun pocketFrequencies(spins: List<Int>): IntArray {
        val counts = IntArray(RouletteConstants.TOTAL_POCKETS)
        for (s in spins) {
            if (s in 0..36) counts[s]++
        }
        return counts
    }

    /**
     * Spins since each number (0..36) was last observed. Returns spins.size if never seen.
     */
    fun pocketGaps(spins: List<Int>): IntArray {
        val gaps = IntArray(RouletteConstants.TOTAL_POCKETS) { spins.size }
        for (i in spins.indices.reversed()) {
            val n = spins[i]
            if (n in 0..36 && gaps[n] == spins.size) {
                gaps[n] = (spins.size - 1) - i
            }
        }
        return gaps
    }

    /**
     * Computes deterministic top-9 research candidate numbers from historical observations and
     * master family links. Always strictly 0..36.
     */
    fun computeTop9ResearchNumbers(
        spins: List<Int>,
        masterMap: Map<Int, MasterNumberView>
    ): List<Int> {
        if (spins.isEmpty()) return emptyList()
        val counts = pocketFrequencies(spins)
        val gaps = pocketGaps(spins)
        val latest = spins.last()
        val masterRec = masterMap[latest]
        val familySet = masterRec?.calcFamily()?.toSet() ?: emptySet()
        val wheelSet = masterRec?.calcWheel()?.toSet() ?: RouletteConstants.wheelNeighboursStandard(latest, 2).toSet()
        val boardSet = masterRec?.calcBoard()?.toSet() ?: RouletteConstants.boardNeighboursStandard(latest).toSet()

        val scores = (0..36).map { n ->
            val freqScore = counts[n].toDouble() / spins.size.coerceAtLeast(1) * 40.0
            val gapScore = (gaps[n].coerceAtMost(74) / 37.0) * 15.0
            val familyBonus = if (n in familySet) 22.0 else 0.0
            val wheelBonus = if (n in wheelSet) 13.0 else 0.0
            val boardBonus = if (n in boardSet) 10.0 else 0.0
            n to (freqScore + gapScore + familyBonus + wheelBonus + boardBonus)
        }
        return scores.sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first })
            .take(9)
            .map { it.first }
    }

    fun compute9FlashCells(
        spins: List<Int>,
        masterMap: Map<Int, MasterNumberView>,
        now: Long
    ): List<FlashCellSummary> {
        val n = spins.size
        val counts = pocketFrequencies(spins)
        val gaps = pocketGaps(spins)
        val uniqueCount = counts.count { it > 0 }
        val coverage = (uniqueCount / 37.0) * 100.0
        val latest = spins.lastOrNull()
        val status = if (n == 0) "Awaiting Data" else if (n < 30) "Low Sample (n=$n)" else "Active (n=$n)"

        // 1. Wheel Neighbour Analysis
        val wheelCandidates = if (latest != null) {
            val base = masterMap[latest]?.calcWheel().orEmpty()
            val span2 = RouletteConstants.wheelNeighboursStandard(latest, 4)
            (base + span2).filter { it in 0..36 }.distinct().take(9)
        } else emptyList()
        val wheelHits = if (n >= 2) {
            (1 until n).count { i ->
                val prev = spins[i - 1]
                val neigh = (masterMap[prev]?.calcWheel().orEmpty() + RouletteConstants.wheelNeighboursStandard(prev, 2)).toSet()
                spins[i] in neigh
            }
        } else 0
        val wheelMetric = if (n >= 2) "${"%.1f".format(wheelHits * 100.0 / (n - 1))}% adj." else "—"

        // 2. Board Neighbour Analysis
        val boardCandidates = if (latest != null) {
            val base = masterMap[latest]?.calcBoard().orEmpty()
            val extended = base.flatMap { RouletteConstants.boardNeighboursStandard(it) }
            (base + extended).filter { it in 0..36 }.distinct().take(9)
        } else emptyList()
        val boardHits = if (n >= 2) {
            (1 until n).count { i ->
                val prev = spins[i - 1]
                val bNeigh = (masterMap[prev]?.calcBoard().orEmpty() + RouletteConstants.boardNeighboursStandard(prev)).toSet()
                spins[i] in bNeigh
            }
        } else 0
        val boardMetric = if (n >= 2) "${"%.1f".format(boardHits * 100.0 / (n - 1))}% adj." else "—"

        // 3. Board Family Analysis
        val familyCandidates = if (latest != null) {
            masterMap[latest]?.calcFamily().orEmpty().take(9)
        } else emptyList()
        val familyLabel = latest?.let { RouletteConstants.classicFamilyName(it) } ?: "No spin"

        // 4. Opposite Number Historical Analysis
        val oppositeCandidates = if (latest != null) {
            val opp = RouletteConstants.wheelOpposites(latest)
            val comp = RouletteConstants.boardComplement(latest)
            val oppNeigh = opp.flatMap { RouletteConstants.wheelNeighboursStandard(it, 1) }
            (opp + comp + oppNeigh).filter { it in 0..36 }.distinct().take(9)
        } else emptyList()
        val oppHits = if (n >= 2) {
            (1 until n).count { i ->
                val prev = spins[i - 1]
                val set = (RouletteConstants.wheelOpposites(prev) + RouletteConstants.boardComplement(prev)).toSet()
                spins[i] in set
            }
        } else 0
        val oppMetric = if (n >= 2) "$oppHits / ${n - 1} hits" else "—"

        // 5. Frequency Analysis
        val topFreq = (0..36).sortedWith(compareByDescending<Int> { counts[it] }.thenBy { it }).take(9)
        val topNum = topFreq.firstOrNull()
        val freqMetric = if (n > 0 && topNum != null) "#$topNum (${counts[topNum]}x)" else "—"

        // 6. Gap Analysis
        val topGaps = (0..36).sortedWith(compareByDescending<Int> { gaps[it] }.thenBy { it }).take(9)
        val maxGapNum = topGaps.firstOrNull()
        val gapMetric = if (n > 0 && maxGapNum != null) "#$maxGapNum (${gaps[maxGapNum]} lag)" else "—"

        // 7. Colour Distribution
        val redCount = spins.count { RouletteConstants.colorOf(it) == RouletteColor.RED }
        val blackCount = spins.count { RouletteConstants.colorOf(it) == RouletteColor.BLACK }
        val zeroCount = counts[0]
        val colorMetric = if (n > 0) "R:${"%.1f".format(redCount * 100.0 / n)}% B:${"%.1f".format(blackCount * 100.0 / n)}%" else "—"
        val colorCandidates = if (n == 0) emptyList() else {
            val underRepresentedColor = if (redCount <= blackCount) RouletteConstants.RED_NUMBERS else RouletteConstants.BLACK_NUMBERS
            underRepresentedColor.sortedByDescending { counts[it] }.take(9)
        }

        // 8. Even/Odd Distribution (Zero separate)
        val evenCount = spins.count { RouletteConstants.isEven(it) }
        val oddCount = spins.count { RouletteConstants.isOdd(it) }
        val eoMetric = if (n > 0) "E:${"%.1f".format(evenCount * 100.0 / n)}% O:${"%.1f".format(oddCount * 100.0 / n)}%" else "—"
        val eoCandidates = if (n == 0) emptyList() else {
            (1..36).filter { if (evenCount <= oddCount) it % 2 == 0 else it % 2 == 1 }
                .sortedByDescending { counts[it] }
                .take(9)
        }

        // 9. Dozen Distribution (Zero separate)
        val d1 = spins.count { it in 1..12 }
        val d2 = spins.count { it in 13..24 }
        val d3 = spins.count { it in 25..36 }
        val dozMetric = if (n > 0) "D1:$d1 D2:$d2 D3:$d3" else "—"
        val minDozenRange = when (minOf(d1, d2, d3)) {
            d1 -> 1..12
            d2 -> 13..24
            else -> 25..36
        }
        val dozCandidates = if (n == 0) emptyList() else {
            minDozenRange.sortedByDescending { counts[it] }.take(9)
        }

        return listOf(
            FlashCellSummary("flash_wheel_neighbour", 1, "Wheel Neighbour Analysis", n, wheelMetric, "37-pocket wheel span", status, coverage, now, wheelCandidates, "Evaluates wheel-adjacent transitions around recent pocket."),
            FlashCellSummary("flash_board_neighbour", 2, "Board Neighbour Analysis", n, boardMetric, "Table layout adjacency", status, coverage, now, boardCandidates, "Evaluates orthogonal table-grid neighbour transitions."),
            FlashCellSummary("flash_board_family", 3, "Board Family Analysis", n, familyLabel, "Voisins/Tiers/Orphelins + Master", status, coverage, now, familyCandidates, "Tracks classic wheel sectors and preloaded family sets."),
            FlashCellSummary("flash_opposite", 4, "Opposite Number Analysis", n, oppMetric, "Wheel +18/19 & 37−n", status, coverage, now, oppositeCandidates, "Evaluates diametrically opposite wheel & board complement pockets."),
            FlashCellSummary("flash_frequency", 5, "Frequency Analysis", n, freqMetric, "$uniqueCount/37 unique pockets", status, coverage, now, if (n > 0) topFreq else emptyList(), "Ranks pockets by observed historical occurrence counts."),
            FlashCellSummary("flash_gap", 6, "Gap Analysis", n, gapMetric, "Max spins since hit", status, coverage, now, if (n > 0) topGaps else emptyList(), "Measures absence intervals (lags) per pocket."),
            FlashCellSummary("flash_colour", 7, "Colour Distribution", n, colorMetric, "Zero: $zeroCount (${if (n > 0) "%.1f".format(zeroCount * 100.0 / n) else "0.0"}%)", status, coverage, now, colorCandidates, "Red (18), Black (18), Zero (1) tracked strictly separately."),
            FlashCellSummary("flash_even_odd", 8, "Even / Odd Distribution", n, eoMetric, "Zero excluded from parity", status, coverage, now, eoCandidates, "Parity balance across 1–36; 0 counted separately."),
            FlashCellSummary("flash_dozen", 9, "Dozen Distribution", n, dozMetric, "Zero: $zeroCount", status, coverage, now, dozCandidates, "Tracks 1–12, 13–24, and 25–36 dozen clusters.")
        )
    }

    fun compute9ProbabilityCells(
        spins: List<Int>,
        latestSim: SimulationReport?,
        masterMap: Map<Int, MasterNumberView>
    ): List<ProbabilityCellSummary> {
        val n = spins.size
        val counts = pocketFrequencies(spins)
        val simN = latestSim?.sampleSize ?: 0

        val topPocketCount = counts.maxOrNull() ?: 0
        val topPocket = counts.indices.firstOrNull { counts[it] == topPocketCount } ?: 0
        val topPocketObsPct = if (n > 0) topPocketCount * 100.0 / n else 0.0
        val topPocketSimPct = if (latestSim != null && simN > 0) (latestSim.counts.maxOrNull() ?: 0) * 100.0 / simN else null

        val zeroCount = counts[0]
        val redCount = spins.count { RouletteConstants.colorOf(it) == RouletteColor.RED }
        val blackCount = spins.count { RouletteConstants.colorOf(it) == RouletteColor.BLACK }
        val evenCount = spins.count { RouletteConstants.isEven(it) }
        val oddCount = spins.count { RouletteConstants.isOdd(it) }
        val lowCount = spins.count { RouletteConstants.isLow(it) }
        val highCount = spins.count { RouletteConstants.isHigh(it) }
        val d1Count = spins.count { it in 1..12 }
        val d2Count = spins.count { it in 13..24 }
        val d3Count = spins.count { it in 25..36 }

        val future9 = computeTop9ResearchNumbers(spins, masterMap)

        fun pct(c: Int): Double = if (n > 0) c * 100.0 / n else 0.0
        fun simPct(c: Int?): Double? = if (c != null && simN > 0) c * 100.0 / simN else null

        return listOf(
            ProbabilityCellSummary(
                id = "prob_single",
                title = "Single Pocket (1/37)",
                theoreticalProbPct = RouletteConstants.SINGLE_POCKET_PROB * 100.0,
                observedFreqPct = topPocketObsPct,
                deltaPct = if (n > 0) topPocketObsPct - RouletteConstants.SINGLE_POCKET_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = topPocketCount,
                simulationFreqPct = topPocketSimPct,
                explanation = "Exact theoretical chance per pocket is 1/37 = 2.7027%. Modal historical pocket: #$topPocket.",
                futureResearchNumbers = future9
            ),
            ProbabilityCellSummary(
                id = "prob_zero",
                title = "Zero Probability (0)",
                theoreticalProbPct = RouletteConstants.ZERO_PROB * 100.0,
                observedFreqPct = pct(zeroCount),
                deltaPct = if (n > 0) pct(zeroCount) - RouletteConstants.ZERO_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = zeroCount,
                simulationFreqPct = simPct(latestSim?.zeroCount),
                explanation = "Zero (1 pocket) is tracked separately from Red/Black, Even/Odd, and Low/High (house edge = 2.7027%).",
                futureResearchNumbers = listOf(0) + (masterMap[0]?.calcFamily().orEmpty().take(8))
            ),
            ProbabilityCellSummary(
                id = "prob_red",
                title = "Red Probability (18/37)",
                theoreticalProbPct = RouletteConstants.RED_BLACK_PROB * 100.0,
                observedFreqPct = pct(redCount),
                deltaPct = if (n > 0) pct(redCount) - RouletteConstants.RED_BLACK_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = redCount,
                simulationFreqPct = simPct(latestSim?.redCount),
                explanation = "18 Red pockets out of 37 = 48.6486% theoretical probability.",
                futureResearchNumbers = RouletteConstants.RED_NUMBERS.sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_black",
                title = "Black Probability (18/37)",
                theoreticalProbPct = RouletteConstants.RED_BLACK_PROB * 100.0,
                observedFreqPct = pct(blackCount),
                deltaPct = if (n > 0) pct(blackCount) - RouletteConstants.RED_BLACK_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = blackCount,
                simulationFreqPct = simPct(latestSim?.blackCount),
                explanation = "18 Black pockets out of 37 = 48.6486% theoretical probability.",
                futureResearchNumbers = RouletteConstants.BLACK_NUMBERS.sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_even",
                title = "Even Probability (18/37)",
                theoreticalProbPct = RouletteConstants.EVEN_ODD_PROB * 100.0,
                observedFreqPct = pct(evenCount),
                deltaPct = if (n > 0) pct(evenCount) - RouletteConstants.EVEN_ODD_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = evenCount,
                simulationFreqPct = simPct(latestSim?.evenCount),
                explanation = "18 Even pockets (2..36) out of 37 = 48.6486%; Zero excluded.",
                futureResearchNumbers = (2..36 step 2).sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_odd",
                title = "Odd Probability (18/37)",
                theoreticalProbPct = RouletteConstants.EVEN_ODD_PROB * 100.0,
                observedFreqPct = pct(oddCount),
                deltaPct = if (n > 0) pct(oddCount) - RouletteConstants.EVEN_ODD_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = oddCount,
                simulationFreqPct = simPct(latestSim?.oddCount),
                explanation = "18 Odd pockets (1..35) out of 37 = 48.6486%; Zero excluded.",
                futureResearchNumbers = (1..35 step 2).sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_low",
                title = "Low (1–18) Probability",
                theoreticalProbPct = RouletteConstants.LOW_HIGH_PROB * 100.0,
                observedFreqPct = pct(lowCount),
                deltaPct = if (n > 0) pct(lowCount) - RouletteConstants.LOW_HIGH_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = lowCount,
                simulationFreqPct = simPct(latestSim?.lowCount),
                explanation = "18 Low pockets (1–18) out of 37 = 48.6486%; Zero excluded.",
                futureResearchNumbers = (1..18).sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_high",
                title = "High (19–36) Probability",
                theoreticalProbPct = RouletteConstants.LOW_HIGH_PROB * 100.0,
                observedFreqPct = pct(highCount),
                deltaPct = if (n > 0) pct(highCount) - RouletteConstants.LOW_HIGH_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = highCount,
                simulationFreqPct = simPct(latestSim?.highCount),
                explanation = "18 High pockets (19–36) out of 37 = 48.6486%; Zero excluded.",
                futureResearchNumbers = (19..36).sortedByDescending { counts[it] }.take(9)
            ),
            ProbabilityCellSummary(
                id = "prob_dozen",
                title = "Dozen Distribution (12/37)",
                theoreticalProbPct = RouletteConstants.DOZEN_PROB * 100.0,
                observedFreqPct = pct(maxOf(d1Count, d2Count, d3Count)),
                deltaPct = if (n > 0) pct(maxOf(d1Count, d2Count, d3Count)) - RouletteConstants.DOZEN_PROB * 100.0 else 0.0,
                sampleSize = n,
                observedCount = maxOf(d1Count, d2Count, d3Count),
                simulationFreqPct = latestSim?.dozenCounts?.maxOrNull()?.let { simPct(it) },
                explanation = "Each dozen (12 pockets) has 12/37 = 32.4324% theoretical probability. Obs D1:$d1Count D2:$d2Count D3:$d3Count.",
                futureResearchNumbers = future9
            )
        )
    }

    fun compute15AnalysisMethods(
        spins: List<Int>,
        masterMap: Map<Int, MasterNumberView>
    ): List<AnalysisMethodResult> {
        val n = spins.size
        val counts = pocketFrequencies(spins)
        val gaps = pocketGaps(spins)
        val uniqueCovered = counts.count { it > 0 }
        val coverage = uniqueCovered * 100.0 / 37.0
        val latest = spins.lastOrNull()
        fun pct(c: Int) = if (n > 0) c * 100.0 / n else 0.0

        // 1. Wheel Neighbour
        val wheelRows = if (latest != null) {
            val neigh = (masterMap[latest]?.calcWheel().orEmpty() + RouletteConstants.wheelNeighboursStandard(latest, 2)).distinct()
            neigh.map { num -> FrequencyRow("Pocket #$num", counts[num], pct(counts[num]), 2.7027) }
        } else emptyList()

        // 2. Board Neighbour
        val boardRows = if (latest != null) {
            val neigh = (masterMap[latest]?.calcBoard().orEmpty() + RouletteConstants.boardNeighboursStandard(latest)).distinct()
            neigh.map { num -> FrequencyRow("Board #$num", counts[num], pct(counts[num]), 2.7027) }
        } else emptyList()

        // 3. Board Family
        val vCount = spins.count { it in RouletteConstants.VOISINS_DU_ZERO }
        val tCount = spins.count { it in RouletteConstants.TIERS_DU_CYLINDRE }
        val oCount = spins.count { it in RouletteConstants.ORPHELINS }
        val familyRows = listOf(
            FrequencyRow("Voisins du Zéro (17)", vCount, pct(vCount), 1700.0 / 37.0),
            FrequencyRow("Tiers du Cylindre (12)", tCount, pct(tCount), 1200.0 / 37.0),
            FrequencyRow("Orphelins (8)", oCount, pct(oCount), 800.0 / 37.0)
        )

        // 4. Opposite Number
        val oppRows = if (latest != null) {
            val opps = (RouletteConstants.wheelOpposites(latest) + RouletteConstants.boardComplement(latest)).distinct()
            opps.map { num -> FrequencyRow("Opposite #$num", counts[num], pct(counts[num]), 2.7027) }
        } else emptyList()

        // 5. Frequency Analysis
        val freqRows = (0..36).sortedWith(compareByDescending<Int> { counts[it] }.thenBy { it })
            .map { FrequencyRow("Pocket #$it", counts[it], pct(counts[it]), 2.7027) }

        // 6. Gap Analysis
        val gapRows = (0..36).sortedWith(compareByDescending<Int> { gaps[it] }.thenBy { it })
            .map { FrequencyRow("Pocket #$it (Gap ${gaps[it]})", counts[it], pct(counts[it]), 2.7027) }

        // 7. Red/Black
        val redC = spins.count { RouletteConstants.colorOf(it) == RouletteColor.RED }
        val blackC = spins.count { RouletteConstants.colorOf(it) == RouletteColor.BLACK }
        val zeroC = counts[0]
        val rbRows = listOf(
            FrequencyRow("Red (18)", redC, pct(redC), 1800.0 / 37.0),
            FrequencyRow("Black (18)", blackC, pct(blackC), 1800.0 / 37.0),
            FrequencyRow("Zero (1)", zeroC, pct(zeroC), 100.0 / 37.0)
        )

        // 8. Even/Odd
        val evenC = spins.count { RouletteConstants.isEven(it) }
        val oddC = spins.count { RouletteConstants.isOdd(it) }
        val eoRows = listOf(
            FrequencyRow("Even (18)", evenC, pct(evenC), 1800.0 / 37.0),
            FrequencyRow("Odd (18)", oddC, pct(oddC), 1800.0 / 37.0),
            FrequencyRow("Zero (1)", zeroC, pct(zeroC), 100.0 / 37.0)
        )

        // 9-11. First, Second, Third Dozen
        val d1C = spins.count { it in 1..12 }
        val d2C = spins.count { it in 13..24 }
        val d3C = spins.count { it in 25..36 }
        val d1Rows = (1..12).map { FrequencyRow("Pocket #$it", counts[it], pct(counts[it]), 2.7027) }
        val d2Rows = (13..24).map { FrequencyRow("Pocket #$it", counts[it], pct(counts[it]), 2.7027) }
        val d3Rows = (25..36).map { FrequencyRow("Pocket #$it", counts[it], pct(counts[it]), 2.7027) }

        // 12. Six-Number Line Distribution
        val lineRows = RouletteConstants.SIX_LINES.mapIndexed { idx, range ->
            val c = spins.count { it in range }
            FrequencyRow("Line ${idx + 1} (${range.first}–${range.last})", c, pct(c), 600.0 / 37.0)
        } + FrequencyRow("Zero (0)", zeroC, pct(zeroC), 100.0 / 37.0)

        // 13. Three-Number Street Distribution
        val streetRows = RouletteConstants.THREE_STREETS.mapIndexed { idx, range ->
            val c = spins.count { it in range }
            FrequencyRow("Street ${idx + 1} (${range.first}–${range.last})", c, pct(c), 300.0 / 37.0)
        } + FrequencyRow("Zero (0)", zeroC, pct(zeroC), 100.0 / 37.0)

        // 14. Column Distribution
        val col1C = spins.count { it in RouletteConstants.COLUMN_1 }
        val col2C = spins.count { it in RouletteConstants.COLUMN_2 }
        val col3C = spins.count { it in RouletteConstants.COLUMN_3 }
        val colRows = listOf(
            FrequencyRow("Column 1 (1,4..34)", col1C, pct(col1C), 1200.0 / 37.0),
            FrequencyRow("Column 2 (2,5..35)", col2C, pct(col2C), 1200.0 / 37.0),
            FrequencyRow("Column 3 (3,6..36)", col3C, pct(col3C), 1200.0 / 37.0),
            FrequencyRow("Zero (0)", zeroC, pct(zeroC), 100.0 / 37.0)
        )

        // 15. High/Low Distribution
        val lowC = spins.count { RouletteConstants.isLow(it) }
        val highC = spins.count { RouletteConstants.isHigh(it) }
        val hlRows = listOf(
            FrequencyRow("Low (1–18)", lowC, pct(lowC), 1800.0 / 37.0),
            FrequencyRow("High (19–36)", highC, pct(highC), 1800.0 / 37.0),
            FrequencyRow("Zero (0)", zeroC, pct(zeroC), 100.0 / 37.0)
        )

        return listOf(
            AnalysisMethodResult(1, "wheel_neighbour", "Wheel Neighbour", "Physical rotor adjacency on European wheel (0,32,15,...,26).", "Checks master wheel list + ±2 pockets on circular 37-pocket wheel.", n, coverage, wheelRows, "Measures whether subsequent spins cluster physically on the wheel.", wheelRows.mapNotNull { it.label.substringAfter("#").toIntOrNull() }.take(9)),
            AnalysisMethodResult(2, "board_neighbour", "Board Neighbour", "Orthogonal table-grid neighbour relationships (0–36).", "Checks master board list + documented 3-column table adjacency.", n, coverage, boardRows, "Measures table-layout proximity transitions in historical spins.", boardRows.mapNotNull { it.label.substringAfter("#").toIntOrNull() }.take(9)),
            AnalysisMethodResult(3, "board_family", "Board Family", "Classic European sectors: Voisins (17), Tiers (12), Orphelins (8).", "Maps every pocket to its documented European sector + master family.", n, coverage, familyRows, "Compares observed sector proportions against 45.95%, 32.43%, and 21.62%.", if (latest != null) masterMap[latest]?.calcFamily().orEmpty().take(9) else emptyList()),
            AnalysisMethodResult(4, "opposite_number", "Opposite Number", "Wheel opposite (+18/+19 indices) & board complement (37−n).", "Deterministic lookup across 37-pocket wheel diameter and arithmetic complement.", n, coverage, oppRows, "Evaluates opposing-sector transitions without look-ahead.", oppRows.mapNotNull { it.label.substringAfter("#").toIntOrNull() }.take(9)),
            AnalysisMethodResult(5, "frequency_analysis", "Frequency Analysis", "Full 0–36 empirical count & deviation from 2.7027%.", "Counts all historical occurrences without removing duplicates.", n, coverage, freqRows, "Displays observed vs expected frequency across all 37 pockets.", freqRows.take(9).mapNotNull { it.label.substringAfter("#").toIntOrNull() }),
            AnalysisMethodResult(6, "gap_analysis", "Gap Analysis", "Spins elapsed since each pocket (0–36) last appeared.", "Scans backwards from latest spin to compute absence lag.", n, coverage, gapRows, "Identifies longest-absent pockets; note independent spins have no memory.", (0..36).sortedByDescending { gaps[it] }.take(9)),
            AnalysisMethodResult(7, "red_black", "Red / Black Analysis", "Color distribution across Red (18), Black (18), Zero (1).", "Zero is strictly isolated from Red and Black totals.", n, coverage, rbRows, "Red and Black each carry 48.6486% theoretical probability.", RouletteConstants.RED_NUMBERS.take(9)),
            AnalysisMethodResult(8, "even_odd", "Even / Odd Analysis", "Parity distribution across Even (18), Odd (18), Zero (1).", "Zero is strictly excluded from Even and Odd parity sets.", n, coverage, eoRows, "Even and Odd each carry 48.6486% theoretical probability.", (2..18 step 2).toList()),
            AnalysisMethodResult(9, "first_dozen", "First Dozen (1–12)", "Observed frequency within pockets 1–12 (12/37 = 32.4324%).", "Counts pockets 1..12; total observed: $d1C (${"%.1f".format(pct(d1C))}%).", n, coverage, d1Rows, "First dozen internal pocket distribution.", (1..12).sortedByDescending { counts[it] }.take(9)),
            AnalysisMethodResult(10, "second_dozen", "Second Dozen (13–24)", "Observed frequency within pockets 13–24 (12/37 = 32.4324%).", "Counts pockets 13..24; total observed: $d2C (${"%.1f".format(pct(d2C))}%).", n, coverage, d2Rows, "Second dozen internal pocket distribution.", (13..24).sortedByDescending { counts[it] }.take(9)),
            AnalysisMethodResult(11, "third_dozen", "Third Dozen (25–36)", "Observed frequency within pockets 25–36 (12/37 = 32.4324%).", "Counts pockets 25..36; total observed: $d3C (${"%.1f".format(pct(d3C))}%).", n, coverage, d3Rows, "Third dozen internal pocket distribution.", (25..36).sortedByDescending { counts[it] }.take(9)),
            AnalysisMethodResult(12, "six_line", "Six-Number Line Distribution", "Six contiguous 6-number lines (1–6 .. 31–36) + Zero.", "Each 6-line has 6/37 = 16.2162% theoretical probability.", n, coverage, lineRows, "Tracks balance across the six double-street table segments.", (1..9).toList()),
            AnalysisMethodResult(13, "three_street", "Three-Number Street Distribution", "Twelve 3-number rows (1–3 .. 34–36) + Zero.", "Each street has 3/37 = 8.1081% theoretical probability.", n, coverage, streetRows, "Tracks row-level balance across the 12 table streets.", (1..9).toList()),
            AnalysisMethodResult(14, "column", "Column Distribution", "Three vertical columns (12 numbers each) + Zero.", "Each column has 12/37 = 32.4324% theoretical probability.", n, coverage, colRows, "Tracks Col 1, Col 2, and Col 3 empirical frequencies.", RouletteConstants.COLUMN_1.take(9)),
            AnalysisMethodResult(15, "high_low", "High / Low Distribution", "Low (1–18) vs High (19–36) + Zero isolated.", "Low and High each have 18/37 = 48.6486% theoretical probability.", n, coverage, hlRows, "Compares lower half vs upper half of the 1–36 layout.", (1..9).toList())
        )
    }

    /**
     * Wilson Score 95% Confidence Interval (returned in percentage 0..100).
     */
    fun wilsonConfidenceInterval(successes: Int, total: Int, z: Double = 1.96): Pair<Double, Double> {
        if (total <= 0) return 0.0 to 0.0
        val p = successes.toDouble() / total
        val z2 = z * z
        val denom = 1.0 + z2 / total
        val center = (p + z2 / (2.0 * total)) / denom
        val margin = (z * sqrt((p * (1.0 - p) + z2 / (4.0 * total)) / total)) / denom
        return ((center - margin).coerceIn(0.0, 1.0) * 100.0) to ((center + margin).coerceIn(0.0, 1.0) * 100.0)
    }

    /**
     * Independent uniform European Roulette simulation (0..36, 1/37 each).
     * Never produces betting recommendations or next-spin predictions.
     */
    fun runIndependentSimulation(sampleSize: Int, random: Random = Random.Default): SimulationReport {
        val safeSize = sampleSize.coerceIn(1, 500_000)
        val counts = IntArray(RouletteConstants.TOTAL_POCKETS)
        var red = 0
        var black = 0
        var zero = 0
        var even = 0
        var odd = 0
        var low = 0
        var high = 0
        var d1 = 0
        var d2 = 0
        var d3 = 0

        repeat(safeSize) {
            val outcome = random.nextInt(RouletteConstants.TOTAL_POCKETS)
            counts[outcome]++
            when (RouletteConstants.colorOf(outcome)) {
                RouletteColor.RED -> red++
                RouletteColor.BLACK -> black++
                RouletteColor.ZERO -> zero++
            }
            if (RouletteConstants.isEven(outcome)) even++
            if (RouletteConstants.isOdd(outcome)) odd++
            if (RouletteConstants.isLow(outcome)) low++
            if (RouletteConstants.isHigh(outcome)) high++
            when (outcome) {
                in 1..12 -> d1++
                in 13..24 -> d2++
                in 25..36 -> d3++
            }
        }

        val expected = safeSize.toDouble() / RouletteConstants.TOTAL_POCKETS
        var chiSquare = 0.0
        var maxDevPct = 0.0
        for (i in 0..36) {
            val diff = counts[i] - expected
            chiSquare += (diff * diff) / expected
            val devPct = abs((counts[i] * 100.0 / safeSize) - (RouletteConstants.SINGLE_POCKET_PROB * 100.0))
            if (devPct > maxDevPct) maxDevPct = devPct
        }

        return SimulationReport(
            sampleSize = safeSize,
            counts = counts.toList(),
            chiSquare = chiSquare,
            maxDeviationPct = maxDevPct,
            redCount = red,
            blackCount = black,
            zeroCount = zero,
            evenCount = even,
            oddCount = odd,
            lowCount = low,
            highCount = high,
            dozenCounts = listOf(d1, d2, d3),
            timestamp = System.currentTimeMillis()
        )
    }
}
