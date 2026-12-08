package com.example

import com.example.data.local.HistoricalResultEntity
import com.example.data.local.MasterNumberEntity
import com.example.data.local.MirrorRuleEntity
import com.example.data.local.SequenceRuleEntity
import com.example.domain.CandidateWindowEngine
import com.example.domain.ExportImportManager
import com.example.domain.MasterNumberView
import com.example.domain.MasterReferenceSeedData
import com.example.domain.RouletteColor
import com.example.domain.RouletteConstants
import com.example.domain.StatisticalEngine
import com.example.domain.TransformRuleView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ResearchEngineUnitTest {

    private fun buildMasterMap(): Map<Int, MasterNumberView> =
        MasterReferenceSeedData.MASTER_RECORDS.associate { rec ->
            rec.n to MasterNumberView(
                mainNumber = rec.n,
                sourceStatus = MasterReferenceSeedData.SOURCE_STATUS_ORIGINAL,
                verificationStatus = MasterReferenceSeedData.VERIFICATION_PENDING,
                originalWheel = rec.wheel,
                originalBoard = rec.board,
                originalExtra = rec.extra,
                originalFamily = rec.family,
                verifiedWheel = rec.wheel,
                verifiedBoard = rec.board,
                verifiedExtra = rec.extra,
                verifiedFamily = rec.family,
                lastVerifiedAt = null
            )
        }

    private val mirrorRules = MasterReferenceSeedData.MIRROR_AND_TRANSFORM_CODES.map {
        TransformRuleView(it.id.toLong(), it.source, it.target, it.type, it.description, true)
    }

    private val sequenceRules = MasterReferenceSeedData.SEQUENCE_RULES.map {
        TransformRuleView(it.id.toLong(), it.source, it.target, it.type, it.description, true)
    }

    @Test
    fun `all 37 master records and 8 reference rules exist with valid ranges`() {
        assertEquals(37, MasterReferenceSeedData.MASTER_RECORDS.size)
        assertEquals((0..36).toList(), MasterReferenceSeedData.MASTER_RECORDS.map { it.n })
        assertEquals(8, MasterReferenceSeedData.TRANSFORM_RULES.size)
        assertEquals(37, RouletteConstants.EUROPEAN_WHEEL_ORDER.distinct().size)

        // Record #15 preserves duplicate 15 in originalFamily, deduplicates in calculation view
        val rec15 = MasterReferenceSeedData.byNumber(15)!!
        assertEquals(2, rec15.family.count { it == 15 })
        assertEquals(1, rec15.deduplicatedFamily().count { it == 15 })
    }

    @Test
    fun `input validation accepts 0 to 36 preserves duplicates and rejects invalid tokens`() {
        val allValid = (0..36).joinToString(",")
        val parsedAll = RouletteConstants.parseSpinInput(allValid)
        assertEquals(37, parsedAll.validNumbers.size)
        assertTrue(parsedAll.invalidTokens.isEmpty())

        val bulkWithDuplicates = RouletteConstants.parseSpinInput("0, 15, 15, 36, -1, 37, abc, 0")
        assertEquals(listOf(0, 15, 15, 36, 0), bulkWithDuplicates.validNumbers)
        assertEquals(listOf("-1", "37", "abc"), bulkWithDuplicates.invalidTokens)
    }

    @Test
    fun `zero is isolated from red black even odd and high low`() {
        assertEquals(RouletteColor.ZERO, RouletteConstants.colorOf(0))
        assertFalse(RouletteConstants.isEven(0))
        assertFalse(RouletteConstants.isOdd(0))
        assertFalse(RouletteConstants.isLow(0))
        assertFalse(RouletteConstants.isHigh(0))

        val prob9 = StatisticalEngine.compute9ProbabilityCells(listOf(0, 0, 1, 2), null, buildMasterMap())
        val zeroCell = prob9.first { it.id == "prob_zero" }
        val redCell = prob9.first { it.id == "prob_red" }
        val evenCell = prob9.first { it.id == "prob_even" }
        assertEquals(2, zeroCell.observedCount)
        assertEquals(1, redCell.observedCount)
        assertEquals(1, evenCell.observedCount)
    }

    @Test
    fun `nine flash cells and fifteen analysis methods compute deterministically`() {
        val spins = listOf(0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 15, 19)
        val masterMap = buildMasterMap()
        val flash9 = StatisticalEngine.compute9FlashCells(spins, masterMap, 1000L)
        val methods15 = StatisticalEngine.compute15AnalysisMethods(spins, masterMap)

        assertEquals(9, flash9.size)
        assertEquals(15, methods15.size)
        assertTrue(flash9.all { it.sampleSize == spins.size })
        assertTrue(methods15.all { it.sampleSize == spins.size })
    }

    @Test
    fun `twelve candidate windows exclude transformation codes and gate on evidence`() {
        // Empty spins -> should not force candidates
        val emptyWindows = CandidateWindowEngine.evaluateAll12Windows(emptyList(), buildMasterMap(), mirrorRules, sequenceRules)
        assertEquals(12, emptyWindows.size)
        assertTrue(emptyWindows.all { it.candidates.isEmpty() && !it.hasSufficientEvidence })

        // Trigger transformation_code source [16, 26, 36] -> codes 61, 62, 63 must NEVER appear in candidates
        val spins = listOf(12, 31, 14, 16, 26, 36)
        val activeWindows = CandidateWindowEngine.evaluateAll12Windows(spins, buildMasterMap(), mirrorRules, sequenceRules)
        assertEquals(12, activeWindows.size)
        activeWindows.forEach { w ->
            assertTrue(w.candidates.all { it in 0..36 })
            assertTrue(w.candidates.none { it in MasterReferenceSeedData.TRANSFORMATION_CODES_NON_POCKETS })
        }
    }

    @Test
    fun `walk forward chronological backtest avoids look ahead bias and computes confidence interval`() {
        val spins = listOf(12, 21, 13, 31, 15, 32, 0, 26, 3, 35, 12, 28)
        val records = CandidateWindowEngine.runWalkForwardBacktest(spins, buildMasterMap(), mirrorRules, sequenceRules)
        assertTrue(records.isNotEmpty())
        assertTrue(records.all { it.spinIndex in 1 until spins.size })

        val summaries = CandidateWindowEngine.summarizeAccuracy(records, CandidateWindowEngine.DEFAULT_ACCURACY_DISPLAY_NAMES)
        val flashSummary = summaries.first { it.key == "flash_9_combined" }
        assertEquals(spins.size - 1, flashSummary.totalTests)
        assertTrue(flashSummary.ciLowPct <= (flashSummary.accuracyPct ?: 0.0))
        assertTrue(flashSummary.ciHighPct >= (flashSummary.accuracyPct ?: 0.0))
    }

    @Test
    fun `independent simulation produces exact sample size and valid statistics`() {
        val report = StatisticalEngine.runIndependentSimulation(1000, Random(42))
        assertEquals(1000, report.sampleSize)
        assertEquals(1000, report.counts.sum())
        assertEquals(1000, report.redCount + report.blackCount + report.zeroCount)
        assertTrue(report.chiSquare >= 0.0)
    }

    @Test
    fun `csv and json export import preserve repeated numbers`() {
        val spins = listOf(
            HistoricalResultEntity(1, 0, 100L, 1, "MANUAL", ""),
            HistoricalResultEntity(2, 15, 200L, 1, "MANUAL", "dup1"),
            HistoricalResultEntity(3, 15, 300L, 1, "MANUAL", "dup2")
        )
        val csv = ExportImportManager.exportSpinsToCsv(spins)
        val imported = ExportImportManager.importSpinsFromCsv(csv)
        assertEquals(listOf(0, 15, 15), imported.validSpins.map { it.spinNumber })

        val json = ExportImportManager.exportFullBackupJson(
            datasetVersion = 1,
            spins = spins,
            mirrorRules = listOf(MirrorRuleEntity(1, "[14]", "[24]", "custom_mirror", "test", false)),
            sequenceRules = listOf(SequenceRuleEntity(1, "[1,2]", "[3,4]", "sequence", "test", false)),
            masters = listOf(
                MasterNumberEntity(0, "ORIGINAL_IMAGE_DATA", "VERIFIED", "[26,0,32]", "[1,2,3]", "[5]", "[0,1]", "[26,0,32]", "[1,2,3]", "[5]", "[0,1]", 500L)
            )
        )
        val parsed = ExportImportManager.parseFullBackupJson(json)
        assertNotNull(parsed)
        assertEquals(listOf(0, 15, 15), parsed!!.spins.map { it.spinNumber })
        assertEquals(1, parsed.customMirrorRules.size)
        assertEquals(1, parsed.verifiedMasterOverrides.size)
    }
}
