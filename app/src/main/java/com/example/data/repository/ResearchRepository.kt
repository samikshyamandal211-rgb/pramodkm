package com.example.data.repository

import com.example.data.local.AccuracyRecordEntity
import com.example.data.local.AdditionalIndicatorEntity
import com.example.data.local.AnalysisHistoryEntity
import com.example.data.local.BoardNeighbourEntity
import com.example.data.local.CandidateWindowEntity
import com.example.data.local.DataVerificationLogEntity
import com.example.data.local.FinalFamilyNumberEntity
import com.example.data.local.HistoricalResultEntity
import com.example.data.local.MasterNumberEntity
import com.example.data.local.MirrorRuleEntity
import com.example.data.local.ResearchDatabase
import com.example.data.local.SequenceRuleEntity
import com.example.data.local.SimulationRecordEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.local.WheelNeighbourEntity
import com.example.data.local.parseIntListJson
import com.example.data.local.toIntListJson
import com.example.domain.CandidateWindowEngine
import com.example.domain.CandidateWindowResult
import com.example.domain.MasterNumberView
import com.example.domain.MasterReferenceSeedData
import com.example.domain.RouletteConstants
import com.example.domain.SimulationReport
import com.example.domain.StatisticalEngine
import com.example.domain.TransformRuleView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ResearchRepository(private val db: ResearchDatabase) {

    private val masterDao = db.masterDataDao()
    private val historicalDao = db.historicalDataDao()
    private val engineDao = db.researchEngineDao()

    val spinsFlow: Flow<List<HistoricalResultEntity>> = historicalDao.observeAllSpinsChronological()

    val masterNumbersFlow: Flow<List<MasterNumberView>> = masterDao.observeMasterNumbers().map { list ->
        list.map { it.toView() }
    }

    val mirrorRulesFlow: Flow<List<TransformRuleView>> = masterDao.observeMirrorRules().map { list ->
        list.map {
            TransformRuleView(
                id = it.id,
                source = it.sourceNumbersJson.parseIntListJson(),
                target = it.targetNumbersJson.parseIntListJson(),
                type = it.ruleType,
                description = it.description,
                isDefaultPreloaded = it.isDefaultPreloaded
            )
        }
    }

    val sequenceRulesFlow: Flow<List<TransformRuleView>> = masterDao.observeSequenceRules().map { list ->
        list.map {
            TransformRuleView(
                id = it.id,
                source = it.sourceSequenceJson.parseIntListJson(),
                target = it.targetSequenceJson.parseIntListJson(),
                type = it.ruleType,
                description = it.description,
                isDefaultPreloaded = it.isDefaultPreloaded
            )
        }
    }

    val verificationLogsFlow: Flow<List<DataVerificationLogEntity>> = masterDao.observeVerificationLogs()
    val candidateWindowsFlow: Flow<List<CandidateWindowEntity>> = engineDao.observeCandidateWindows()
    val accuracyRecordsFlow: Flow<List<AccuracyRecordEntity>> = engineDao.observeAccuracyRecords()
    val simulationRecordsFlow: Flow<List<SimulationRecordEntity>> = engineDao.observeSimulationRecords()
    val userSettingsFlow: Flow<UserSettingsEntity> = engineDao.observeUserSettings().map { it ?: UserSettingsEntity() }
    val analysisHistoryFlow: Flow<List<AnalysisHistoryEntity>> = engineDao.observeAnalysisHistory()

    suspend fun ensureInitialized() {
        ResearchDatabase.ensurePreloaded(db)
        recalculateEngineSnapshots()
    }

    suspend fun addSpin(number: Int, note: String = "", source: String = "MANUAL"): Long {
        if (!RouletteConstants.isValidRouletteNumber(number)) return -1L
        val settings = engineDao.getUserSettings() ?: UserSettingsEntity()
        val id = historicalDao.insertSpin(
            HistoricalResultEntity(
                spinNumber = number,
                timestamp = System.currentTimeMillis(),
                datasetVersion = settings.datasetVersion,
                source = source,
                note = note
            )
        )
        // Resolve any pending pre-outcome manual tests for the newly entered spin
        resolvePendingPreOutcomeTests(number)
        recalculateEngineSnapshots(triggerSpinId = id)
        return id
    }

    suspend fun addBulkSpins(numbers: List<Int>, source: String = "BULK"): Int {
        val valid = numbers.filter { RouletteConstants.isValidRouletteNumber(it) }
        if (valid.isEmpty()) return 0
        val settings = engineDao.getUserSettings() ?: UserSettingsEntity()
        val now = System.currentTimeMillis()
        val entities = valid.mapIndexed { idx, n ->
            HistoricalResultEntity(
                spinNumber = n,
                timestamp = now + idx,
                datasetVersion = settings.datasetVersion,
                source = source
            )
        }
        val ids = historicalDao.insertSpins(entities)
        resolvePendingPreOutcomeTests(valid.last())
        recalculateEngineSnapshots(triggerSpinId = ids.lastOrNull() ?: 0L)
        return valid.size
    }

    suspend fun updateSpin(entity: HistoricalResultEntity) {
        if (!RouletteConstants.isValidRouletteNumber(entity.spinNumber)) return
        historicalDao.updateSpin(entity)
        recalculateEngineSnapshots()
    }

    suspend fun deleteSpin(id: Long) {
        historicalDao.deleteSpinById(id)
        recalculateEngineSnapshots()
    }

    suspend fun undoLastSpin(): HistoricalResultEntity? {
        val latest = historicalDao.getLatestSpin() ?: return null
        historicalDao.deleteSpinById(latest.id)
        recalculateEngineSnapshots()
        return latest
    }

    suspend fun clearAllSpins() {
        historicalDao.clearAllSpins()
        engineDao.clearEvaluatedWalkForwardRecords()
        recalculateEngineSnapshots()
    }

    suspend fun restoreSpinsFromImport(spins: List<HistoricalResultEntity>, replaceExisting: Boolean) {
        if (replaceExisting) {
            historicalDao.clearAllSpins()
            engineDao.clearEvaluatedWalkForwardRecords()
        }
        val valid = spins.filter { RouletteConstants.isValidRouletteNumber(it.spinNumber) }
        if (valid.isNotEmpty()) {
            historicalDao.insertSpins(valid)
        }
        recalculateEngineSnapshots()
    }

    suspend fun recordPreOutcomeTest(
        methodOrWindowKey: String,
        predictedNumbers: List<Int>
    ): Boolean {
        val clean = MasterReferenceSeedData.filterValidPocketNumbers(predictedNumbers)
        if (clean.isEmpty()) return false
        val spins = historicalDao.getAllSpinsChronological()
        val settings = engineDao.getUserSettings() ?: UserSettingsEntity()
        val nextIndex = spins.size
        val insertedId = engineDao.insertAccuracyRecordIgnore(
            AccuracyRecordEntity(
                methodOrWindowKey = methodOrWindowKey,
                category = "MANUAL_PRE_OUTCOME",
                predictedNumbersJson = clean.toIntListJson(),
                actualNumber = null,
                isCorrect = null,
                datasetVersion = settings.datasetVersion,
                spinIndex = nextIndex,
                timestamp = System.currentTimeMillis()
            )
        )
        return insertedId != -1L
    }

    private suspend fun resolvePendingPreOutcomeTests(actualOutcome: Int) {
        val all = engineDao.getAllAccuracyRecords()
        all.filter { it.category == "MANUAL_PRE_OUTCOME" && it.actualNumber == null }.forEach { pending ->
            val preds = pending.predictedNumbersJson.parseIntListJson()
            engineDao.updateAccuracyRecord(
                pending.copy(
                    actualNumber = actualOutcome,
                    isCorrect = actualOutcome in preds
                )
            )
        }
    }

    suspend fun runAndPersistWalkForwardBacktest(): Int {
        val spins = historicalDao.getAllSpinsChronological().map { it.spinNumber }
        if (spins.size < 2) return 0
        val masters = masterDao.getAllMasterNumbers().associate { it.mainNumber to it.toView() }
        val mirrors = masterDao.getAllMirrorRules().map {
            TransformRuleView(it.id, it.sourceNumbersJson.parseIntListJson(), it.targetNumbersJson.parseIntListJson(), it.ruleType, it.description, it.isDefaultPreloaded)
        }
        val seqs = masterDao.getAllSequenceRules().map {
            TransformRuleView(it.id, it.sourceSequenceJson.parseIntListJson(), it.targetSequenceJson.parseIntListJson(), it.ruleType, it.description, it.isDefaultPreloaded)
        }
        val settings = engineDao.getUserSettings() ?: UserSettingsEntity()
        val evaluated = CandidateWindowEngine.runWalkForwardBacktest(spins, masters, mirrors, seqs)
        val entities = evaluated.map {
            AccuracyRecordEntity(
                methodOrWindowKey = it.key,
                category = it.category,
                predictedNumbersJson = it.predictedNumbers.toIntListJson(),
                actualNumber = it.actualNumber,
                isCorrect = it.isCorrect,
                datasetVersion = settings.datasetVersion,
                spinIndex = it.spinIndex,
                timestamp = System.currentTimeMillis()
            )
        }
        engineDao.insertAccuracyRecordsIgnore(entities)
        recalculateEngineSnapshots()
        return entities.size
    }

    suspend fun saveMasterVerificationEdit(
        mainNumber: Int,
        newWheel: List<Int>,
        newBoard: List<Int>,
        newExtra: List<Int>,
        newFamily: List<Int>,
        markVerified: Boolean,
        reason: String
    ) {
        val current = masterDao.getMasterNumber(mainNumber) ?: return
        val wClean = newWheel.filter { it in 0..36 }
        val bClean = newBoard.filter { it in 0..36 }
        val eClean = newExtra.filter { it in 0..36 }
        val fClean = newFamily.filter { it in 0..36 }
        val now = System.currentTimeMillis()

        val logs = mutableListOf<DataVerificationLogEntity>()
        if (current.verifiedWheelJson != wClean.toIntListJson()) {
            logs.add(DataVerificationLogEntity(mainNumber = mainNumber, fieldName = "wheel_neighbours", oldValueJson = current.verifiedWheelJson, newValueJson = wClean.toIntListJson(), reason = reason, timestamp = now))
        }
        if (current.verifiedBoardJson != bClean.toIntListJson()) {
            logs.add(DataVerificationLogEntity(mainNumber = mainNumber, fieldName = "board_neighbours", oldValueJson = current.verifiedBoardJson, newValueJson = bClean.toIntListJson(), reason = reason, timestamp = now))
        }
        if (current.verifiedExtraJson != eClean.toIntListJson()) {
            logs.add(DataVerificationLogEntity(mainNumber = mainNumber, fieldName = "additional_indicators", oldValueJson = current.verifiedExtraJson, newValueJson = eClean.toIntListJson(), reason = reason, timestamp = now))
        }
        if (current.verifiedFamilyJson != fClean.toIntListJson()) {
            logs.add(DataVerificationLogEntity(mainNumber = mainNumber, fieldName = "final_family_numbers", oldValueJson = current.verifiedFamilyJson, newValueJson = fClean.toIntListJson(), reason = reason, timestamp = now))
        }
        if (markVerified && current.verificationStatus != MasterReferenceSeedData.VERIFICATION_VERIFIED) {
            logs.add(DataVerificationLogEntity(mainNumber = mainNumber, fieldName = "verification_status", oldValueJson = current.verificationStatus, newValueJson = MasterReferenceSeedData.VERIFICATION_VERIFIED, reason = reason.ifBlank { "Visual verification confirmed" }, timestamp = now))
        }
        logs.forEach { masterDao.insertVerificationLog(it) }

        val updated = current.copy(
            verificationStatus = if (markVerified) MasterReferenceSeedData.VERIFICATION_VERIFIED else current.verificationStatus,
            verifiedWheelJson = wClean.toIntListJson(),
            verifiedBoardJson = bClean.toIntListJson(),
            verifiedExtraJson = eClean.toIntListJson(),
            verifiedFamilyJson = fClean.toIntListJson(),
            lastVerifiedAt = if (markVerified) now else current.lastVerifiedAt
        )
        masterDao.updateMasterNumber(updated)

        // Update normalized verified relational tables while keeping Original rows intact
        masterDao.deleteVerifiedWheelNeighbours(mainNumber)
        masterDao.insertWheelNeighbours(wClean.mapIndexed { idx, v -> WheelNeighbourEntity(mainNumber = mainNumber, neighbourNumber = v, positionOrder = idx, isVerifiedData = true) })
        masterDao.deleteVerifiedBoardNeighbours(mainNumber)
        masterDao.insertBoardNeighbours(bClean.mapIndexed { idx, v -> BoardNeighbourEntity(mainNumber = mainNumber, neighbourNumber = v, positionOrder = idx, isVerifiedData = true) })
        masterDao.deleteVerifiedAdditionalIndicators(mainNumber)
        masterDao.insertAdditionalIndicators(eClean.mapIndexed { idx, v -> AdditionalIndicatorEntity(mainNumber = mainNumber, indicatorNumber = v, positionOrder = idx, isVerifiedData = true) })
        masterDao.deleteVerifiedFinalFamilyNumbers(mainNumber)
        masterDao.insertFinalFamilyNumbers(fClean.mapIndexed { idx, v -> FinalFamilyNumberEntity(mainNumber = mainNumber, familyNumber = v, positionOrder = idx, isVerifiedData = true) })

        recalculateEngineSnapshots()
    }

    suspend fun addCustomRule(source: List<Int>, target: List<Int>, ruleType: String, description: String) {
        if (source.isEmpty() || target.isEmpty()) return
        if (ruleType == "sequence") {
            masterDao.insertSequenceRule(
                SequenceRuleEntity(
                    sourceSequenceJson = source.toIntListJson(),
                    targetSequenceJson = target.toIntListJson(),
                    ruleType = "sequence",
                    description = description,
                    isDefaultPreloaded = false
                )
            )
        } else {
            masterDao.insertMirrorRule(
                MirrorRuleEntity(
                    sourceNumbersJson = source.toIntListJson(),
                    targetNumbersJson = target.toIntListJson(),
                    ruleType = ruleType,
                    description = description,
                    isDefaultPreloaded = false
                )
            )
        }
        recalculateEngineSnapshots()
    }

    suspend fun deleteCustomRule(id: Long, isSequence: Boolean) {
        if (isSequence) masterDao.deleteCustomSequenceRule(id) else masterDao.deleteCustomMirrorRule(id)
        recalculateEngineSnapshots()
    }

    suspend fun saveSimulationReport(report: SimulationReport) {
        engineDao.insertSimulationRecord(
            SimulationRecordEntity(
                sampleSize = report.sampleSize,
                frequenciesJson = report.counts.toIntListJson(),
                chiSquare = report.chiSquare,
                maxDeviationPct = report.maxDeviationPct,
                timestamp = report.timestamp
            )
        )
    }

    suspend fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        val current = engineDao.getUserSettings() ?: UserSettingsEntity()
        engineDao.upsertUserSettings(transform(current))
    }

    suspend fun getAllSpinsOnce(): List<HistoricalResultEntity> = historicalDao.getAllSpinsChronological()
    suspend fun getAllMastersOnce(): List<MasterNumberEntity> = masterDao.getAllMasterNumbers()
    suspend fun getAllMirrorRulesOnce(): List<MirrorRuleEntity> = masterDao.getAllMirrorRules()
    suspend fun getAllSequenceRulesOnce(): List<SequenceRuleEntity> = masterDao.getAllSequenceRules()

    private suspend fun recalculateEngineSnapshots(triggerSpinId: Long = 0L) {
        val spins = historicalDao.getAllSpinsChronological().map { it.spinNumber }
        val masters = masterDao.getAllMasterNumbers().associate { it.mainNumber to it.toView() }
        val mirrors = masterDao.getAllMirrorRules().map {
            TransformRuleView(it.id, it.sourceNumbersJson.parseIntListJson(), it.targetNumbersJson.parseIntListJson(), it.ruleType, it.description, it.isDefaultPreloaded)
        }
        val seqs = masterDao.getAllSequenceRules().map {
            TransformRuleView(it.id, it.sourceSequenceJson.parseIntListJson(), it.targetSequenceJson.parseIntListJson(), it.ruleType, it.description, it.isDefaultPreloaded)
        }
        val now = System.currentTimeMillis()
        val windows: List<CandidateWindowResult> = CandidateWindowEngine.evaluateAll12Windows(
            spins = spins,
            masterMap = masters,
            mirrorRules = mirrors,
            sequenceRules = seqs,
            now = now
        )
        engineDao.upsertCandidateWindows(
            windows.map { w ->
                CandidateWindowEntity(
                    windowId = w.windowId,
                    windowName = w.windowName,
                    candidateNumbersJson = w.candidates.toIntListJson(),
                    supportingPattern = w.supportingPattern,
                    sourceFamily = w.sourceFamily,
                    historicalOccurrences = w.historicalOccurrences,
                    patternFrequency = w.patternFrequency,
                    sampleSize = w.sampleSize,
                    hitRate = w.hitRatePct ?: 0.0,
                    lastUpdated = now
                )
            }
        )
        if (triggerSpinId > 0L && spins.isNotEmpty()) {
            val top9 = StatisticalEngine.computeTop9ResearchNumbers(spins, masters)
            val summary = windows.joinToString(" | ") { "W%02d:%d".format(it.windowId, it.candidates.size) }
            engineDao.insertAnalysisHistory(
                AnalysisHistoryEntity(
                    triggerSpinId = triggerSpinId,
                    latestNumber = spins.last(),
                    totalSpinsAtEval = spins.size,
                    suggested9Json = top9.toIntListJson(),
                    windowSummariesJson = summary,
                    timestamp = now
                )
            )
        }
    }

    private fun MasterNumberEntity.toView(): MasterNumberView = MasterNumberView(
        mainNumber = mainNumber,
        sourceStatus = sourceStatus,
        verificationStatus = verificationStatus,
        originalWheel = originalWheelJson.parseIntListJson(),
        originalBoard = originalBoardJson.parseIntListJson(),
        originalExtra = originalExtraJson.parseIntListJson(),
        originalFamily = originalFamilyJson.parseIntListJson(),
        verifiedWheel = verifiedWheelJson.parseIntListJson(),
        verifiedBoard = verifiedBoardJson.parseIntListJson(),
        verifiedExtra = verifiedExtraJson.parseIntListJson(),
        verifiedFamily = verifiedFamilyJson.parseIntListJson(),
        lastVerifiedAt = lastVerifiedAt
    )
}
