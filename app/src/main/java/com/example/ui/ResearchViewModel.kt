package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantService
import com.example.ai.AiUiState
import com.example.data.local.AnalysisHistoryEntity
import com.example.data.local.DataVerificationLogEntity
import com.example.data.local.HistoricalResultEntity
import com.example.data.local.ResearchDatabase
import com.example.data.local.SimulationRecordEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.local.parseIntListJson
import com.example.data.repository.ResearchRepository
import com.example.domain.AccuracyMethodSummary
import com.example.domain.AnalysisMethodResult
import com.example.domain.AppStrings
import com.example.domain.CandidateWindowEngine
import com.example.domain.CandidateWindowResult
import com.example.domain.ExportImportManager
import com.example.domain.FlashCellSummary
import com.example.domain.LocalizationProvider
import com.example.domain.MasterNumberView
import com.example.domain.MasterReferenceSeedData
import com.example.domain.MasterVerificationSummary
import com.example.domain.PatternDiscoverySummary
import com.example.domain.PdfReportGenerator
import com.example.domain.ProbabilityCellSummary
import com.example.domain.RouletteConstants
import com.example.domain.SimulationReport
import com.example.domain.StatisticalEngine
import com.example.domain.TransformRuleView
import com.example.domain.WalkForwardRecordModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ResearchUiState(
    val isReady: Boolean = false,
    val spins: List<HistoricalResultEntity> = emptyList(),
    val spinNumbers: List<Int> = emptyList(),
    val totalSpins: Int = 0,
    val uniqueCount: Int = 0,
    val lastUpdatedTimestamp: Long = 0L,
    val top9ResearchNumbers: List<Int> = emptyList(),
    val flashCells: List<FlashCellSummary> = emptyList(),
    val probabilityCells: List<ProbabilityCellSummary> = emptyList(),
    val analysisMethods15: List<AnalysisMethodResult> = emptyList(),
    val candidateWindows12: List<CandidateWindowResult> = emptyList(),
    val masterNumbers: List<MasterNumberView> = emptyList(),
    val masterMap: Map<Int, MasterNumberView> = emptyMap(),
    val mirrorRules: List<TransformRuleView> = emptyList(),
    val sequenceRules: List<TransformRuleView> = emptyList(),
    val patternDiscovery: PatternDiscoverySummary = PatternDiscoverySummary(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val accuracySummaries: List<AccuracyMethodSummary> = emptyList(),
    val walkForwardTrend: List<WalkForwardRecordModel> = emptyList(),
    val pendingManualTestsCount: Int = 0,
    val verificationLogs: List<DataVerificationLogEntity> = emptyList(),
    val verificationSummary: MasterVerificationSummary = MasterVerificationSummary(0, 0, 0, 0, 12, 0, 0, false),
    val latestSimulation: SimulationReport? = null,
    val savedSimulations: List<SimulationRecordEntity> = emptyList(),
    val analysisHistory: List<AnalysisHistoryEntity> = emptyList(),
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val strings: AppStrings = LocalizationProvider.ENGLISH
)

class ResearchViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ResearchDatabase.getInstance(application)
    private val repository = ResearchRepository(db)
    private val aiService = AiAssistantService()

    private val _latestSimulation = MutableStateFlow<SimulationReport?>(null)
    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedProfileNumber = MutableStateFlow<Int?>(null)
    val selectedProfileNumber: StateFlow<Int?> = _selectedProfileNumber.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureInitialized()
        }
    }

    private data class CoreDataBundle(
        val spins: List<HistoricalResultEntity>,
        val masters: List<MasterNumberView>,
        val mirrors: List<TransformRuleView>,
        val sequences: List<TransformRuleView>,
        val settings: UserSettingsEntity
    )

    private val coreBundleFlow = combine(
        repository.spinsFlow,
        repository.masterNumbersFlow,
        repository.mirrorRulesFlow,
        repository.sequenceRulesFlow,
        repository.userSettingsFlow
    ) { spins, masters, mirrors, seqs, settings ->
        CoreDataBundle(spins, masters, mirrors, seqs, settings)
    }

    private val metaBundleFlow = combine(
        repository.accuracyRecordsFlow,
        repository.verificationLogsFlow,
        repository.simulationRecordsFlow,
        repository.analysisHistoryFlow,
        _latestSimulation
    ) { acc, logs, sims, hist, latestSim ->
        MetaDataBundle(acc, logs, sims, hist, latestSim)
    }

    private data class MetaDataBundle(
        val accuracyRecords: List<com.example.data.local.AccuracyRecordEntity>,
        val logs: List<DataVerificationLogEntity>,
        val savedSims: List<SimulationRecordEntity>,
        val history: List<AnalysisHistoryEntity>,
        val activeSim: SimulationReport?
    )

    val uiState: StateFlow<ResearchUiState> = combine(coreBundleFlow, metaBundleFlow) { core, meta ->
        val spinNums = core.spins.map { it.spinNumber }
        val masterMap = core.masters.associateBy { it.mainNumber }
        val now = core.spins.lastOrNull()?.timestamp ?: System.currentTimeMillis()
        val counts = StatisticalEngine.pocketFrequencies(spinNums)
        val uniqueCount = counts.count { it > 0 }

        val evaluatedModels = meta.accuracyRecords
            .filter { it.actualNumber != null && it.isCorrect != null }
            .map {
                WalkForwardRecordModel(
                    key = it.methodOrWindowKey,
                    category = it.category,
                    spinIndex = it.spinIndex,
                    predictedNumbers = it.predictedNumbersJson.parseIntListJson(),
                    actualNumber = it.actualNumber!!,
                    isCorrect = it.isCorrect!!
                )
            }
        val accuracySummaries = CandidateWindowEngine.summarizeAccuracy(
            evaluatedModels,
            CandidateWindowEngine.DEFAULT_ACCURACY_DISPLAY_NAMES
        )
        val accMap = accuracySummaries.associateBy { it.key }

        val windows12 = CandidateWindowEngine.evaluateAll12Windows(
            spins = spinNums,
            masterMap = masterMap,
            mirrorRules = core.mirrors,
            sequenceRules = core.sequences,
            previousAccuracy = accMap,
            now = now
        )
        val flash9 = StatisticalEngine.compute9FlashCells(spinNums, masterMap, now)
        val prob9 = StatisticalEngine.compute9ProbabilityCells(spinNums, meta.activeSim, masterMap)
        val methods15 = StatisticalEngine.compute15AnalysisMethods(spinNums, masterMap)
        val top9 = StatisticalEngine.computeTop9ResearchNumbers(spinNums, masterMap)
        val patternDiscovery = CandidateWindowEngine.discoverPatterns(spinNums, core.mirrors, core.sequences)

        val verifiedCount = core.masters.count { it.verificationStatus == MasterReferenceSeedData.VERIFICATION_VERIFIED }
        val pendingCount = core.masters.count { it.verificationStatus == MasterReferenceSeedData.VERIFICATION_PENDING }

        val verificationSummary = MasterVerificationSummary(
            totalMasterRecords = core.masters.size,
            totalMirrorAndTransformRules = core.mirrors.size,
            totalSequenceRules = core.sequences.size,
            totalCombinedRules = core.mirrors.size + core.sequences.size,
            totalAnalyticalWindows = windows12.size,
            verifiedRecords = verifiedCount,
            pendingVerificationRecords = pendingCount,
            dbInitialized = core.masters.size == 37 && (core.mirrors.size + core.sequences.size) >= 8
        )

        ResearchUiState(
            isReady = core.masters.isNotEmpty(),
            spins = core.spins,
            spinNumbers = spinNums,
            totalSpins = spinNums.size,
            uniqueCount = uniqueCount,
            lastUpdatedTimestamp = now,
            top9ResearchNumbers = top9,
            flashCells = flash9,
            probabilityCells = prob9,
            analysisMethods15 = methods15,
            candidateWindows12 = windows12,
            masterNumbers = core.masters,
            masterMap = masterMap,
            mirrorRules = core.mirrors,
            sequenceRules = core.sequences,
            patternDiscovery = patternDiscovery,
            accuracySummaries = accuracySummaries,
            walkForwardTrend = evaluatedModels.filter { it.key == "window_12" || it.key == "flash_9_combined" },
            pendingManualTestsCount = meta.accuracyRecords.count { it.actualNumber == null },
            verificationLogs = meta.logs,
            verificationSummary = verificationSummary,
            latestSimulation = meta.activeSim,
            savedSimulations = meta.savedSims,
            analysisHistory = meta.history,
            settings = core.settings,
            strings = LocalizationProvider.forCode(core.settings.languageCode)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResearchUiState()
    )

    fun openNumberProfile(number: Int) {
        if (number in 0..36) _selectedProfileNumber.value = number
    }

    fun closeNumberProfile() {
        _selectedProfileNumber.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun addSingleSpin(rawInput: String, note: String = "") {
        val trimmed = rawInput.trim()
        val parsed = trimmed.toIntOrNull()
        if (parsed == null || !RouletteConstants.isValidRouletteNumber(parsed)) {
            _statusMessage.value = "Invalid number '$trimmed'. Must be 0–36."
            return
        }
        addDirectSpin(parsed, note)
    }

    fun addDirectSpin(number: Int, note: String = "") {
        if (!RouletteConstants.isValidRouletteNumber(number)) {
            _statusMessage.value = "Number must be between 0 and 36."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSpin(number, note)
            _statusMessage.value = "Recorded spin #$number (recalculated all windows)"
        }
    }

    fun addBulkSpins(rawInput: String) {
        val result = RouletteConstants.parseSpinInput(rawInput)
        if (result.validNumbers.isEmpty()) {
            _statusMessage.value = "No valid 0–36 numbers found."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.addBulkSpins(result.validNumbers)
            val rejectedMsg = if (result.invalidTokens.isNotEmpty()) {
                " (${result.invalidTokens.size} invalid tokens rejected)"
            } else ""
            _statusMessage.value = "Added $count spins (duplicates preserved)$rejectedMsg"
        }
    }

    fun updateSpin(entity: HistoricalResultEntity, newNumberStr: String, newNote: String) {
        val num = newNumberStr.trim().toIntOrNull()
        if (num == null || !RouletteConstants.isValidRouletteNumber(num)) {
            _statusMessage.value = "Invalid number. Enter 0–36."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSpin(entity.copy(spinNumber = num, note = newNote))
            _statusMessage.value = "Updated spin record #${entity.id}"
        }
    }

    fun deleteSpin(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSpin(id)
            _statusMessage.value = "Deleted spin record."
        }
    }

    fun undoLastSpin() {
        viewModelScope.launch(Dispatchers.IO) {
            val removed = repository.undoLastSpin()
            _statusMessage.value = if (removed != null) {
                "Removed last spin (#${removed.spinNumber})"
            } else {
                "No spins to undo."
            }
        }
    }

    fun clearAllSpins() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllSpins()
            _statusMessage.value = "Cleared all historical spins."
        }
    }

    fun importCsv(csvContent: String, replaceExisting: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = ExportImportManager.importSpinsFromCsv(csvContent, uiState.value.settings.datasetVersion)
            if (parsed.validSpins.isEmpty()) {
                _statusMessage.value = "CSV contained no valid 0–36 spins."
                return@launch
            }
            repository.restoreSpinsFromImport(parsed.validSpins, replaceExisting)
            _statusMessage.value = "Imported ${parsed.validSpins.size} spins (${parsed.rejectedRows} invalid rows skipped)."
        }
    }

    suspend fun exportCsvText(): String = withContext(Dispatchers.IO) {
        ExportImportManager.exportSpinsToCsv(repository.getAllSpinsOnce())
    }

    suspend fun exportBackupJsonText(): String = withContext(Dispatchers.IO) {
        val settings = uiState.value.settings
        ExportImportManager.exportFullBackupJson(
            datasetVersion = settings.datasetVersion,
            spins = repository.getAllSpinsOnce(),
            mirrorRules = repository.getAllMirrorRulesOnce(),
            sequenceRules = repository.getAllSequenceRulesOnce(),
            masters = repository.getAllMastersOnce()
        )
    }

    fun restoreFromBackupJson(jsonContent: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val payload = ExportImportManager.parseFullBackupJson(jsonContent)
            if (payload == null) {
                _statusMessage.value = "Invalid JSON backup file."
                return@launch
            }
            val spinEntities = payload.spins.map {
                HistoricalResultEntity(
                    spinNumber = it.spinNumber,
                    timestamp = it.timestamp,
                    datasetVersion = it.datasetVersion,
                    source = it.source,
                    note = it.note
                )
            }
            repository.restoreSpinsFromImport(spinEntities, replaceExisting = true)
            payload.customMirrorRules.forEach {
                repository.addCustomRule(it.source, it.target, it.ruleType, it.description)
            }
            payload.customSequenceRules.forEach {
                repository.addCustomRule(it.source, it.target, "sequence", it.description)
            }
            payload.verifiedMasterOverrides.forEach { ov ->
                repository.saveMasterVerificationEdit(
                    mainNumber = ov.mainNumber,
                    newWheel = ov.verifiedWheel,
                    newBoard = ov.verifiedBoard,
                    newExtra = ov.verifiedExtra,
                    newFamily = ov.verifiedFamily,
                    markVerified = ov.verificationStatus == MasterReferenceSeedData.VERIFICATION_VERIFIED,
                    reason = "Restored from JSON backup"
                )
            }
            _statusMessage.value = "Restored ${spinEntities.size} spins and ${payload.verifiedMasterOverrides.size} master overrides."
        }
    }

    suspend fun generatePdfReport(context: Context): File = withContext(Dispatchers.IO) {
        val state = uiState.value
        PdfReportGenerator.generateResearchPdf(
            context = context,
            totalSpins = state.totalSpins,
            uniqueCount = state.uniqueCount,
            flashCells = state.flashCells,
            probabilityCells = state.probabilityCells,
            candidateWindows = state.candidateWindows12,
            accuracySummaries = state.accuracySummaries,
            verificationSummary = state.verificationSummary
        )
    }

    suspend fun writeResearchZipBundle(context: Context, outputStream: java.io.OutputStream) = withContext(Dispatchers.IO) {
        val csvBytes = exportCsvText().toByteArray()
        val jsonBytes = exportBackupJsonText().toByteArray()
        val pdfFile = generatePdfReport(context)
        java.util.zip.ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("research_flash_spins.csv"))
            zip.write(csvBytes)
            zip.closeEntry()

            zip.putNextEntry(java.util.zip.ZipEntry("research_flash_backup.json"))
            zip.write(jsonBytes)
            zip.closeEntry()

            zip.putNextEntry(java.util.zip.ZipEntry("research_flash_report.pdf"))
            pdfFile.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        _statusMessage.value = "Saved ZIP research bundle (CSV + JSON + PDF)."
    }

    fun notifyExportSuccess(label: String) {
        _statusMessage.value = "Exported $label successfully."
    }

    fun runWalkForwardBacktest() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.runAndPersistWalkForwardBacktest()
            _statusMessage.value = if (count > 0) {
                "Walk-forward backtest evaluated $count chronological predictions."
            } else {
                "Need at least 2 historical spins for walk-forward testing."
            }
        }
    }

    fun lockPreOutcomeTest(key: String, candidates: List<Int>) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repository.recordPreOutcomeTest(key, candidates)
            _statusMessage.value = if (ok) {
                "Locked pre-outcome test for $key. Enter next spin in DATA to evaluate."
            } else {
                "Could not lock test (no valid candidates or duplicate index)."
            }
        }
    }

    fun runSimulation(sampleSize: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val report = StatisticalEngine.runIndependentSimulation(sampleSize)
            _latestSimulation.value = report
            repository.saveSimulationReport(report)
            _statusMessage.value = "Completed independent simulation of $sampleSize spins."
        }
    }

    fun resetSimulation() {
        _latestSimulation.value = null
    }

    fun saveMasterVerification(
        mainNumber: Int,
        wheelRaw: String,
        boardRaw: String,
        extraRaw: String,
        familyRaw: String,
        markVerified: Boolean,
        reason: String
    ) {
        val w = RouletteConstants.parseSpinInput(wheelRaw)
        val b = RouletteConstants.parseSpinInput(boardRaw)
        val e = RouletteConstants.parseSpinInput(extraRaw)
        val f = RouletteConstants.parseSpinInput(familyRaw)
        if (w.invalidTokens.isNotEmpty() || b.invalidTokens.isNotEmpty() || e.invalidTokens.isNotEmpty() || f.invalidTokens.isNotEmpty()) {
            _statusMessage.value = "All master fields must contain valid 0–36 integers."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMasterVerificationEdit(
                mainNumber = mainNumber,
                newWheel = w.validNumbers,
                newBoard = b.validNumbers,
                newExtra = e.validNumbers,
                newFamily = f.validNumbers,
                markVerified = markVerified,
                reason = reason.ifBlank { "Manual visual verification update" }
            )
            _statusMessage.value = "Saved verification record for #$mainNumber (change logged)."
        }
    }

    fun addCustomRule(sourceRaw: String, targetRaw: String, ruleType: String, description: String) {
        val src = sourceRaw.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }
        val tgt = targetRaw.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }
        if (src.isEmpty() || tgt.isEmpty()) {
            _statusMessage.value = "Enter valid comma-separated integers for source and target."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addCustomRule(src, tgt, ruleType, description.ifBlank { "Custom $ruleType rule" })
            _statusMessage.value = "Added custom $ruleType rule."
        }
    }

    fun deleteCustomRule(id: Long, isSequence: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomRule(id, isSequence)
            _statusMessage.value = "Deleted custom rule."
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettings { it.copy(darkMode = enabled) }
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettings { it.copy(languageCode = code) }
        }
    }

    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettings { it.copy(aiEnabled = enabled) }
        }
    }

    fun askAiAssistant(question: String, includeContext: Boolean) {
        val state = uiState.value
        if (!state.settings.aiEnabled) {
            _aiState.value = AiUiState.Error("Enable AI Research Assistant in Settings before sending queries.")
            return
        }
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return

        val prompt = if (includeContext) {
            val top9 = state.top9ResearchNumbers.joinToString(", ")
            val accSummary = state.accuracySummaries.filter { it.isEvaluated }.take(5).joinToString("; ") {
                "${it.displayName}: ${"%.1f".format(it.accuracyPct ?: 0.0)}% (n=${it.totalTests}, CI ${"%.1f".format(it.ciLowPct)}-${"%.1f".format(it.ciHighPct)}%)"
            }
            """
            Context from Research Flash AI (European Roulette 0-36):
            Total Historical Spins: ${state.totalSpins}
            Unique Pockets Covered: ${state.uniqueCount}/37
            Top 9 Historical Research Candidates: [$top9]
            Walk-Forward Accuracy Summary: ${accSummary.ifBlank { "Not yet evaluated" }}
            
            User Research Question: $cleanQ
            """.trimIndent()
        } else {
            cleanQ
        }

        viewModelScope.launch {
            aiService.askStream(prompt).collect { next ->
                _aiState.value = next
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiUiState.Idle
    }
}
