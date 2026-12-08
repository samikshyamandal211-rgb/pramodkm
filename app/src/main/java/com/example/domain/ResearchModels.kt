package com.example.domain

data class MasterNumberView(
    val mainNumber: Int,
    val sourceStatus: String,
    val verificationStatus: String,
    val originalWheel: List<Int>,
    val originalBoard: List<Int>,
    val originalExtra: List<Int>,
    val originalFamily: List<Int>,
    val verifiedWheel: List<Int>,
    val verifiedBoard: List<Int>,
    val verifiedExtra: List<Int>,
    val verifiedFamily: List<Int>,
    val lastVerifiedAt: Long?
) {
    /**
     * Deduplicated calculation dataset filtered strictly to valid roulette pockets (0..36).
     */
    fun calcWheel(): List<Int> = verifiedWheel.filter { it in 0..36 }.distinct()
    fun calcBoard(): List<Int> = verifiedBoard.filter { it in 0..36 }.distinct()
    fun calcExtra(): List<Int> = verifiedExtra.filter { it in 0..36 }.distinct()
    fun calcFamily(): List<Int> = verifiedFamily.filter { it in 0..36 }.distinct()
}

data class TransformRuleView(
    val id: Long,
    val source: List<Int>,
    val target: List<Int>,
    val type: String,
    val description: String,
    val isDefaultPreloaded: Boolean
)

data class FlashCellSummary(
    val id: String,
    val methodIndex: Int,
    val title: String,
    val sampleSize: Int,
    val primaryMetric: String,
    val secondaryMetric: String,
    val status: String,
    val coveragePct: Double,
    val lastUpdated: Long,
    val suggestedNumbers: List<Int>,
    val explanation: String
)

data class ProbabilityCellSummary(
    val id: String,
    val title: String,
    val theoreticalProbPct: Double,
    val observedFreqPct: Double,
    val deltaPct: Double,
    val sampleSize: Int,
    val observedCount: Int,
    val simulationFreqPct: Double?,
    val explanation: String,
    val futureResearchNumbers: List<Int>
)

data class FrequencyRow(
    val label: String,
    val count: Int,
    val observedPct: Double,
    val theoreticalPct: Double
)

data class AnalysisMethodResult(
    val methodId: Int,
    val key: String,
    val title: String,
    val definition: String,
    val calculationRules: String,
    val sampleSize: Int,
    val coveragePct: Double,
    val frequencyTable: List<FrequencyRow>,
    val explanation: String,
    val candidateNumbers: List<Int>
)

data class CandidateWindowResult(
    val windowId: Int,
    val windowName: String,
    val candidates: List<Int>, // Strictly 0..36
    val supportingPattern: String,
    val sourceFamily: String,
    val historicalOccurrences: Int,
    val patternFrequency: Double,
    val previousTestSummary: String,
    val sampleSize: Int,
    val hitRatePct: Double?,
    val lastUpdated: Long,
    val hasSufficientEvidence: Boolean
)

data class AccuracyMethodSummary(
    val key: String,
    val displayName: String,
    val category: String,
    val totalTests: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val accuracyPct: Double?,
    val sampleSize: Int,
    val ciLowPct: Double,
    val ciHighPct: Double,
    val baselinePct: Double,
    val last20Pct: Double?,
    val last50Pct: Double?,
    val last100Pct: Double?,
    val isEvaluated: Boolean,
    val insufficientSampleWarning: Boolean
)

data class WalkForwardRecordModel(
    val key: String,
    val category: String,
    val spinIndex: Int,
    val predictedNumbers: List<Int>,
    val actualNumber: Int,
    val isCorrect: Boolean
)

data class SimulationReport(
    val sampleSize: Int,
    val counts: List<Int>, // size 37
    val chiSquare: Double,
    val maxDeviationPct: Double,
    val redCount: Int,
    val blackCount: Int,
    val zeroCount: Int,
    val evenCount: Int,
    val oddCount: Int,
    val lowCount: Int,
    val highCount: Int,
    val dozenCounts: List<Int>, // 1st, 2nd, 3rd
    val timestamp: Long
)

data class PatternDiscoverySummary(
    val repeatedPairs: List<Pair<List<Int>, Int>>,
    val repeatedTriples: List<Pair<List<Int>, Int>>,
    val repeatedQuads: List<Pair<List<Int>, Int>>,
    val activeTransformMatches: List<String>,
    val gapLeaders: List<Pair<Int, Int>> // number to spins since last seen
)

data class MasterVerificationSummary(
    val totalMasterRecords: Int,
    val totalMirrorAndTransformRules: Int,
    val totalSequenceRules: Int,
    val totalCombinedRules: Int,
    val totalAnalyticalWindows: Int,
    val verifiedRecords: Int,
    val pendingVerificationRecords: Int,
    val dbInitialized: Boolean
)
