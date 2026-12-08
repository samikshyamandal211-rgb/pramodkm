package com.example.domain

object CandidateWindowEngine {

    private fun sanitize(values: List<Int>): List<Int> =
        MasterReferenceSeedData.filterValidPocketNumbers(values)

    private fun reverseTwoDigit(n: Int): Int? {
        if (n !in 0..36) return null
        val rev = if (n < 10) n * 10 else (n % 10) * 10 + (n / 10)
        return if (rev in 0..36 && rev != n) rev else null
    }

    /**
     * Evaluates all 12 Independent Candidate Windows using ONLY the provided chronological [spins].
     * Does NOT force candidates when evidence is insufficient.
     * Transformation codes (61-63, 51-53, 41-43) are strictly excluded from candidate outputs.
     */
    fun evaluateAll12Windows(
        spins: List<Int>,
        masterMap: Map<Int, MasterNumberView>,
        mirrorRules: List<TransformRuleView>,
        sequenceRules: List<TransformRuleView>,
        previousAccuracy: Map<String, AccuracyMethodSummary> = emptyMap(),
        now: Long = System.currentTimeMillis()
    ): List<CandidateWindowResult> {
        val n = spins.size
        val latest = spins.lastOrNull()
        val counts = StatisticalEngine.pocketFrequencies(spins)

        fun prevSummary(windowId: Int): Pair<String, Double?> {
            val key = "window_%02d".format(windowId)
            val acc = previousAccuracy[key]
            return if (acc != null && acc.totalTests > 0) {
                "${acc.correctCount}/${acc.totalTests} hits (${"%.1f".format(acc.accuracyPct ?: 0.0)}%)" to acc.accuracyPct
            } else {
                "Not Evaluated" to null
            }
        }

        // Window 01: Final Family Analysis
        val w1Candidates = if (latest != null) {
            sanitize(masterMap[latest]?.calcFamily().orEmpty())
                .sortedByDescending { counts[it] }
                .take(9)
        } else emptyList()
        val w1Occ = if (latest != null && n > 1) {
            val fam = masterMap[latest]?.calcFamily()?.toSet().orEmpty()
            spins.dropLast(1).count { it in fam }
        } else 0
        val (w1Prev, w1Hit) = prevSummary(1)

        // Window 02: Wheel Neighbour Analysis
        val w2Candidates = if (latest != null) {
            val masterW = masterMap[latest]?.calcWheel().orEmpty()
            val stdW = RouletteConstants.wheelNeighboursStandard(latest, 2)
            sanitize(masterW + stdW).take(9)
        } else emptyList()
        val w2Occ = if (latest != null && n > 1) {
            val set = w2Candidates.toSet()
            spins.dropLast(1).count { it in set }
        } else 0
        val (w2Prev, w2Hit) = prevSummary(2)

        // Window 03: Board Neighbour Analysis
        val w3Candidates = if (latest != null) {
            val masterB = masterMap[latest]?.calcBoard().orEmpty()
            val stdB = RouletteConstants.boardNeighboursStandard(latest)
            sanitize(masterB + stdB).take(9)
        } else emptyList()
        val w3Occ = if (latest != null && n > 1) {
            val set = w3Candidates.toSet()
            spins.dropLast(1).count { it in set }
        } else 0
        val (w3Prev, w3Hit) = prevSummary(3)

        // Window 04: Direct Mirror Analysis
        val w4Matches = if (latest != null) {
            val directRules = mirrorRules.filter { rule ->
                rule.type != "transformation_code" && (latest in rule.source || latest in rule.target)
            }
            val directTargets = directRules.flatMap { rule ->
                if (latest in rule.source) rule.target else rule.source
            }
            // Also check if trailing 3 numbers match any transformation_code rule (for pattern visibility only; codes filtered out!)
            val tail3 = if (n >= 3) spins.takeLast(3) else emptyList()
            val codeTriggered = mirrorRules.filter { it.type == "transformation_code" && it.source == tail3 }
            val extraFromCodeSource = codeTriggered.flatMap { it.source }.flatMap { masterMap[it]?.calcWheel().orEmpty() }
            sanitize(directTargets + extraFromCodeSource).filter { it != latest }.take(9)
        } else emptyList()
        val w4Pattern = if (latest == null) "No spins" else if (w4Matches.isEmpty()) "No mirror rule match for #$latest" else "Mirror rule triggered from #$latest"
        val (w4Prev, w4Hit) = prevSummary(4)

        // Window 05: Reverse Digit Analysis
        val w5Candidates = if (latest != null) {
            val rev = reverseTwoDigit(latest)
            if (rev != null) {
                val revFamily = masterMap[rev]?.calcWheel().orEmpty()
                sanitize(listOf(rev) + revFamily).take(9)
            } else emptyList()
        } else emptyList()
        val w5Pattern = if (latest == null) "No spins" else {
            val rev = reverseTwoDigit(latest)
            if (rev != null) "Digit reversal $latest → $rev" else "No valid 0–36 digit reversal for #$latest"
        }
        val (w5Prev, w5Hit) = prevSummary(5)

        // Window 06: Repeated Sequence Analysis (2-element tail or matching sequence rules)
        val w6Follows = if (n >= 4) {
            val tail2 = spins.takeLast(2)
            val nexts = mutableListOf<Int>()
            for (i in 0..(n - 4)) {
                if (spins[i] == tail2[0] && spins[i + 1] == tail2[1]) {
                    nexts.add(spins[i + 2])
                }
            }
            sanitize(nexts)
        } else emptyList()
        val w6SeqMatches = if (n >= 3) {
            val tail3 = spins.takeLast(3)
            sequenceRules.filter { it.source == tail3 }.flatMap { sanitize(it.target) }
        } else emptyList()
        val w6Candidates = sanitize(w6SeqMatches + w6Follows).take(9)
        val (w6Prev, w6Hit) = prevSummary(6)

        // Window 07: Three-Number Pattern Analysis
        val w7Candidates = if (n >= 5) {
            val tail3 = spins.takeLast(3)
            val nexts = mutableListOf<Int>()
            for (i in 0..(n - 5)) {
                if (spins[i] == tail3[0] && spins[i + 1] == tail3[1] && spins[i + 2] == tail3[2]) {
                    nexts.add(spins[i + 3])
                }
            }
            val ruleTargets = sequenceRules.filter { it.source.size == 3 && it.source == tail3 }
                .flatMap { sanitize(it.target) }
            sanitize(ruleTargets + nexts).take(9)
        } else if (n >= 3) {
            val tail3 = spins.takeLast(3)
            sanitize(sequenceRules.filter { it.source == tail3 }.flatMap { it.target }).take(9)
        } else emptyList()
        val (w7Prev, w7Hit) = prevSummary(7)

        // Window 08: Four-Number Pattern Analysis
        val w8Candidates = if (n >= 6) {
            val tail4 = spins.takeLast(4)
            val nexts = mutableListOf<Int>()
            for (i in 0..(n - 6)) {
                if (spins[i] == tail4[0] && spins[i + 1] == tail4[1] && spins[i + 2] == tail4[2] && spins[i + 3] == tail4[3]) {
                    nexts.add(spins[i + 4])
                }
            }
            sanitize(nexts).take(9)
        } else emptyList()
        val (w8Prev, w8Hit) = prevSummary(8)

        // Window 09: Family Intersection Analysis (common members across last 2 or 3 spins)
        val w9Candidates = if (n >= 2) {
            val recent = spins.takeLast(minOf(3, n))
            val sets = recent.mapNotNull { masterMap[it]?.calcFamily()?.toSet() }
            if (sets.size >= 2) {
                val intersected = sets.reduce { acc, s -> acc.intersect(s) }
                sanitize(intersected.sortedByDescending { counts[it] }).take(9)
            } else emptyList()
        } else emptyList()
        val (w9Prev, w9Hit) = prevSummary(9)

        // Window 10: Historical Frequency Analysis
        val w10Candidates = if (n >= 5) {
            (0..36).filter { counts[it] > 0 }
                .sortedWith(compareByDescending<Int> { counts[it] }.thenBy { it })
                .take(9)
        } else emptyList()
        val (w10Prev, w10Hit) = prevSummary(10)

        // Window 11: Cross-Pattern Relationship Analysis (Wheel ∩ Family ∪ Extra)
        val w11Candidates = if (latest != null && n >= 2) {
            val rec = masterMap[latest]
            val wSet = rec?.calcWheel()?.toSet().orEmpty()
            val bSet = rec?.calcBoard()?.toSet().orEmpty()
            val eSet = rec?.calcExtra()?.toSet().orEmpty()
            val fSet = rec?.calcFamily()?.toSet().orEmpty()
            val cross = (wSet.intersect(fSet) + bSet.intersect(fSet) + eSet.intersect(fSet)).toList()
            sanitize(cross).sortedByDescending { counts[it] }.take(9)
        } else emptyList()
        val (w11Prev, w11Hit) = prevSummary(11)

        val first11 = listOf(
            CandidateWindowResult(1, "Final Family Analysis", w1Candidates, if (latest != null) "Master Family of #$latest" else "No spins", "Master Final Family DB", w1Occ, if (n > 0) w1Occ * 100.0 / n else 0.0, w1Prev, n, w1Hit, now, w1Candidates.isNotEmpty()),
            CandidateWindowResult(2, "Wheel Neighbour Analysis", w2Candidates, if (latest != null) "Wheel neighbours of #$latest" else "No spins", "Master + European Wheel", w2Occ, if (n > 0) w2Occ * 100.0 / n else 0.0, w2Prev, n, w2Hit, now, w2Candidates.isNotEmpty()),
            CandidateWindowResult(3, "Board Neighbour Analysis", w3Candidates, if (latest != null) "Board neighbours of #$latest" else "No spins", "Master + Table Layout", w3Occ, if (n > 0) w3Occ * 100.0 / n else 0.0, w3Prev, n, w3Hit, now, w3Candidates.isNotEmpty()),
            CandidateWindowResult(4, "Direct Mirror Analysis", w4Matches, w4Pattern, "Mirror Rules DB", w4Matches.sumOf { counts[it] }, if (n > 0) w4Matches.sumOf { counts[it] } * 100.0 / n else 0.0, w4Prev, n, w4Hit, now, w4Matches.isNotEmpty()),
            CandidateWindowResult(5, "Reverse Digit Analysis", w5Candidates, w5Pattern, "Digit Reversal + Wheel", w5Candidates.sumOf { counts[it] }, if (n > 0) w5Candidates.sumOf { counts[it] } * 100.0 / n else 0.0, w5Prev, n, w5Hit, now, w5Candidates.isNotEmpty()),
            CandidateWindowResult(6, "Repeated Sequence Analysis", w6Candidates, if (w6Candidates.isEmpty()) "No repeated 2-spin or rule sequence" else "Matched historical 2-spin tail", "Sequence & History", w6Candidates.size, if (n > 0) w6Candidates.size * 100.0 / n else 0.0, w6Prev, n, w6Hit, now, w6Candidates.isNotEmpty()),
            CandidateWindowResult(7, "Three-Number Pattern Analysis", w7Candidates, if (w7Candidates.isEmpty()) "Insufficient or unmatched 3-spin pattern" else "Matched 3-spin historical / rule pattern", "3-Spin Sliding Window", w7Candidates.size, if (n > 0) w7Candidates.size * 100.0 / n else 0.0, w7Prev, n, w7Hit, now, w7Candidates.isNotEmpty()),
            CandidateWindowResult(8, "Four-Number Pattern Analysis", w8Candidates, if (w8Candidates.isEmpty()) "Insufficient or unmatched 4-spin pattern" else "Matched 4-spin historical pattern", "4-Spin Sliding Window", w8Candidates.size, if (n > 0) w8Candidates.size * 100.0 / n else 0.0, w8Prev, n, w8Hit, now, w8Candidates.isNotEmpty()),
            CandidateWindowResult(9, "Family Intersection Analysis", w9Candidates, if (w9Candidates.isEmpty()) "Need ≥2 spins with shared family members" else "Common family members of last ${minOf(3, n)} spins", "Multi-Spin Family ∩", w9Candidates.size, if (n > 0) w9Candidates.size * 100.0 / n else 0.0, w9Prev, n, w9Hit, now, w9Candidates.isNotEmpty()),
            CandidateWindowResult(10, "Historical Frequency Analysis", w10Candidates, if (w10Candidates.isEmpty()) "Need ≥5 spins for frequency ranking" else "Top observed empirical frequencies", "Observed Spin Counts", w10Candidates.sumOf { counts[it] }, if (n > 0) w10Candidates.sumOf { counts[it] } * 100.0 / n else 0.0, w10Prev, n, w10Hit, now, w10Candidates.isNotEmpty()),
            CandidateWindowResult(11, "Cross-Pattern Relationship Analysis", w11Candidates, if (w11Candidates.isEmpty()) "Need ≥2 spins for cross-layer overlap" else "Wheel ∩ Board ∩ Extra ∩ Family", "Cross-Layer Synthesis", w11Candidates.size, if (n > 0) w11Candidates.size * 100.0 / n else 0.0, w11Prev, n, w11Hit, now, w11Candidates.isNotEmpty())
        )

        // Window 12: Combined Independent Research Analysis (votes across active windows 01..11)
        val voteMap = mutableMapOf<Int, Int>()
        first11.filter { it.hasSufficientEvidence }.forEach { w ->
            w.candidates.forEach { c ->
                voteMap[c] = (voteMap[c] ?: 0) + 1
            }
        }
        val w12Candidates = if (n >= 2 && voteMap.isNotEmpty()) {
            voteMap.entries
                .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenByDescending { counts[it.key] }.thenBy { it.key })
                .take(9)
                .map { it.key }
        } else emptyList()
        val (w12Prev, w12Hit) = prevSummary(12)

        val w12 = CandidateWindowResult(
            windowId = 12,
            windowName = "Combined Independent Research Analysis",
            candidates = w12Candidates,
            supportingPattern = if (w12Candidates.isEmpty()) "Insufficient multi-window consensus" else "Consensus across ${first11.count { it.hasSufficientEvidence }} active windows",
            sourceFamily = "Windows 01–11 Consensus",
            historicalOccurrences = w12Candidates.sumOf { counts[it] },
            patternFrequency = if (n > 0) w12Candidates.sumOf { counts[it] } * 100.0 / n else 0.0,
            previousTestSummary = w12Prev,
            sampleSize = n,
            hitRatePct = w12Hit,
            lastUpdated = now,
            hasSufficientEvidence = w12Candidates.isNotEmpty()
        )

        return first11 + w12
    }

    /**
     * Pattern Discovery helper for Pattern Discovery Explorer screen.
     */
    fun discoverPatterns(
        spins: List<Int>,
        mirrorRules: List<TransformRuleView>,
        sequenceRules: List<TransformRuleView>
    ): PatternDiscoverySummary {
        val pairs = mutableMapOf<List<Int>, Int>()
        val triples = mutableMapOf<List<Int>, Int>()
        val quads = mutableMapOf<List<Int>, Int>()

        for (i in 0 until spins.size - 1) {
            val p = listOf(spins[i], spins[i + 1])
            pairs[p] = (pairs[p] ?: 0) + 1
        }
        for (i in 0 until spins.size - 2) {
            val t = listOf(spins[i], spins[i + 1], spins[i + 2])
            triples[t] = (triples[t] ?: 0) + 1
        }
        for (i in 0 until spins.size - 3) {
            val q = listOf(spins[i], spins[i + 1], spins[i + 2], spins[i + 3])
            quads[q] = (quads[q] ?: 0) + 1
        }

        val activeMatches = mutableListOf<String>()
        if (spins.isNotEmpty()) {
            val last1 = spins.last()
            mirrorRules.filter { it.source == listOf(last1) || it.target == listOf(last1) }.forEach {
                activeMatches.add("Mirror Rule #${it.id}: ${it.source} → ${it.target} (${it.type})")
            }
        }
        if (spins.size >= 3) {
            val last3 = spins.takeLast(3)
            (mirrorRules + sequenceRules).filter { it.source == last3 }.forEach {
                activeMatches.add("3-Spin Rule #${it.id}: ${it.source} → ${it.target} (${it.type})")
            }
        }

        val gaps = StatisticalEngine.pocketGaps(spins)
        val gapLeaders = (0..36).map { it to gaps[it] }.sortedByDescending { it.second }.take(10)

        return PatternDiscoverySummary(
            repeatedPairs = pairs.entries.filter { it.value > 1 }.sortedByDescending { it.value }.take(10).map { it.key to it.value },
            repeatedTriples = triples.entries.filter { it.value > 1 }.sortedByDescending { it.value }.take(10).map { it.key to it.value },
            repeatedQuads = quads.entries.filter { it.value > 1 }.sortedByDescending { it.value }.take(10).map { it.key to it.value },
            activeTransformMatches = activeMatches,
            gapLeaders = gapLeaders
        )
    }

    /**
     * Chronological Walk-Forward Backtest (zero look-ahead bias!).
     * At step t (1 until spins.size), generates candidates strictly from spins[0 until t],
     * then checks spins[t] as the actual outcome.
     */
    fun runWalkForwardBacktest(
        spins: List<Int>,
        masterMap: Map<Int, MasterNumberView>,
        mirrorRules: List<TransformRuleView>,
        sequenceRules: List<TransformRuleView>
    ): List<WalkForwardRecordModel> {
        if (spins.size < 2) return emptyList()
        val results = mutableListOf<WalkForwardRecordModel>()
        for (t in 1 until spins.size) {
            val prefix = spins.subList(0, t)
            val actual = spins[t]
            val windows = evaluateAll12Windows(prefix, masterMap, mirrorRules, sequenceRules)
            windows.forEach { w ->
                if (w.hasSufficientEvidence && w.candidates.isNotEmpty()) {
                    results.add(
                        WalkForwardRecordModel(
                            key = "window_%02d".format(w.windowId),
                            category = "WINDOW_12",
                            spinIndex = t,
                            predictedNumbers = w.candidates,
                            actualNumber = actual,
                            isCorrect = actual in w.candidates
                        )
                    )
                }
            }
            val flash9 = StatisticalEngine.computeTop9ResearchNumbers(prefix, masterMap)
            if (flash9.isNotEmpty()) {
                results.add(
                    WalkForwardRecordModel(
                        key = "flash_9_combined",
                        category = "FLASH_9",
                        spinIndex = t,
                        predictedNumbers = flash9,
                        actualNumber = actual,
                        isCorrect = actual in flash9
                    )
                )
            }
        }
        return results
    }

    fun summarizeAccuracy(
        records: List<WalkForwardRecordModel>,
        displayNames: Map<String, String>
    ): List<AccuracyMethodSummary> {
        val grouped = records.groupBy { it.key }
        val allKeys = displayNames.keys.toList()
        return allKeys.map { key ->
            val list = grouped[key].orEmpty().sortedBy { it.spinIndex }
            val total = list.size
            if (total == 0) {
                AccuracyMethodSummary(
                    key = key,
                    displayName = displayNames[key] ?: key,
                    category = if (key.startsWith("window_")) "WINDOW_12" else "FLASH_9",
                    totalTests = 0,
                    correctCount = 0,
                    incorrectCount = 0,
                    accuracyPct = null,
                    sampleSize = 0,
                    ciLowPct = 0.0,
                    ciHighPct = 0.0,
                    baselinePct = 9.0 / 37.0 * 100.0,
                    last20Pct = null,
                    last50Pct = null,
                    last100Pct = null,
                    isEvaluated = false,
                    insufficientSampleWarning = true
                )
            } else {
                val hits = list.count { it.isCorrect }
                val misses = total - hits
                val accPct = hits * 100.0 / total
                val (ciLow, ciHigh) = StatisticalEngine.wilsonConfidenceInterval(hits, total)
                val avgSetSize = list.map { it.predictedNumbers.size }.average().coerceAtLeast(1.0)
                val baseline = (avgSetSize / 37.0) * 100.0
                val l20 = if (total >= 1) list.takeLast(20).let { sub -> sub.count { it.isCorrect } * 100.0 / sub.size } else null
                val l50 = if (total >= 20) list.takeLast(50).let { sub -> sub.count { it.isCorrect } * 100.0 / sub.size } else null
                val l100 = if (total >= 50) list.takeLast(100).let { sub -> sub.count { it.isCorrect } * 100.0 / sub.size } else null

                AccuracyMethodSummary(
                    key = key,
                    displayName = displayNames[key] ?: key,
                    category = list.first().category,
                    totalTests = total,
                    correctCount = hits,
                    incorrectCount = misses,
                    accuracyPct = accPct,
                    sampleSize = total,
                    ciLowPct = ciLow,
                    ciHighPct = ciHigh,
                    baselinePct = baseline,
                    last20Pct = l20,
                    last50Pct = l50,
                    last100Pct = l100,
                    isEvaluated = true,
                    insufficientSampleWarning = total < 30
                )
            }
        }
    }

    val DEFAULT_ACCURACY_DISPLAY_NAMES: LinkedHashMap<String, String> = linkedMapOf(
        "flash_9_combined" to "Flash-9 Combined Research",
        "window_01" to "W01: Final Family",
        "window_02" to "W02: Wheel Neighbour",
        "window_03" to "W03: Board Neighbour",
        "window_04" to "W04: Direct Mirror",
        "window_05" to "W05: Reverse Digit",
        "window_06" to "W06: Repeated Sequence",
        "window_07" to "W07: 3-Number Pattern",
        "window_08" to "W08: 4-Number Pattern",
        "window_09" to "W09: Family Intersection",
        "window_10" to "W10: Historical Frequency",
        "window_11" to "W11: Cross-Pattern",
        "window_12" to "W12: Combined Research"
    )
}
