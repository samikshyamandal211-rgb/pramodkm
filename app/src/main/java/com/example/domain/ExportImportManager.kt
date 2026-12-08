package com.example.domain

import com.example.data.local.HistoricalResultEntity
import com.example.data.local.MasterNumberEntity
import com.example.data.local.MirrorRuleEntity
import com.example.data.local.SequenceRuleEntity
import com.example.data.local.parseIntListJson
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class FullBackupPayload(
    val formatVersion: Int = 4,
    val exportedAt: Long,
    val datasetVersion: Int,
    val spins: List<BackupSpinItem>,
    val customMirrorRules: List<BackupMirrorRule>,
    val customSequenceRules: List<BackupSequenceRule>,
    val verifiedMasterOverrides: List<BackupMasterOverride>
)

data class BackupSpinItem(
    val spinNumber: Int,
    val timestamp: Long,
    val datasetVersion: Int,
    val source: String,
    val note: String
)

data class BackupMirrorRule(
    val source: List<Int>,
    val target: List<Int>,
    val ruleType: String,
    val description: String
)

data class BackupSequenceRule(
    val source: List<Int>,
    val target: List<Int>,
    val description: String
)

data class BackupMasterOverride(
    val mainNumber: Int,
    val verificationStatus: String,
    val verifiedWheel: List<Int>,
    val verifiedBoard: List<Int>,
    val verifiedExtra: List<Int>,
    val verifiedFamily: List<Int>,
    val lastVerifiedAt: Long?
)

object ExportImportManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(FullBackupPayload::class.java).indent("  ")

    fun exportSpinsToCsv(spins: List<HistoricalResultEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("id,spin_number,timestamp,dataset_version,source,note")
        for (s in spins) {
            val safeNote = s.note.replace("\"", "\"\"")
            sb.appendLine("${s.id},${s.spinNumber},${s.timestamp},${s.datasetVersion},${s.source},\"$safeNote\"")
        }
        return sb.toString()
    }

    data class CsvImportResult(
        val validSpins: List<HistoricalResultEntity>,
        val rejectedRows: Int
    )

    fun importSpinsFromCsv(csvContent: String, defaultDatasetVersion: Int = 1): CsvImportResult {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return CsvImportResult(emptyList(), 0)
        val valid = mutableListOf<HistoricalResultEntity>()
        var rejected = 0
        for ((index, line) in lines.withIndex()) {
            if (index == 0 && line.lowercase().contains("spin_number")) continue
            val cols = line.split(',')
            val numCandidate = if (cols.size >= 2) {
                cols[1].trim().toIntOrNull() ?: cols[0].trim().toIntOrNull()
            } else {
                cols.firstOrNull()?.trim()?.toIntOrNull()
            }
            if (numCandidate != null && RouletteConstants.isValidRouletteNumber(numCandidate)) {
                val ts = cols.getOrNull(2)?.trim()?.toLongOrNull() ?: System.currentTimeMillis()
                val dv = cols.getOrNull(3)?.trim()?.toIntOrNull() ?: defaultDatasetVersion
                val src = cols.getOrNull(4)?.trim()?.takeIf { it.isNotEmpty() } ?: "CSV_IMPORT"
                val note = cols.getOrNull(5)?.trim()?.trim('"') ?: ""
                valid.add(
                    HistoricalResultEntity(
                        spinNumber = numCandidate,
                        timestamp = ts,
                        datasetVersion = dv,
                        source = src,
                        note = note
                    )
                )
            } else {
                // Also support bulk numbers inside single line
                val parsed = RouletteConstants.parseSpinInput(line)
                if (parsed.validNumbers.isNotEmpty()) {
                    parsed.validNumbers.forEach { v ->
                        valid.add(HistoricalResultEntity(spinNumber = v, datasetVersion = defaultDatasetVersion, source = "CSV_IMPORT"))
                    }
                    rejected += parsed.invalidTokens.size
                } else {
                    rejected++
                }
            }
        }
        return CsvImportResult(valid, rejected)
    }

    fun exportFullBackupJson(
        datasetVersion: Int,
        spins: List<HistoricalResultEntity>,
        mirrorRules: List<MirrorRuleEntity>,
        sequenceRules: List<SequenceRuleEntity>,
        masters: List<MasterNumberEntity>
    ): String {
        val payload = FullBackupPayload(
            exportedAt = System.currentTimeMillis(),
            datasetVersion = datasetVersion,
            spins = spins.map {
                BackupSpinItem(it.spinNumber, it.timestamp, it.datasetVersion, it.source, it.note)
            },
            customMirrorRules = mirrorRules.filter { !it.isDefaultPreloaded }.map {
                BackupMirrorRule(
                    it.sourceNumbersJson.parseIntListJson(),
                    it.targetNumbersJson.parseIntListJson(),
                    it.ruleType,
                    it.description
                )
            },
            customSequenceRules = sequenceRules.filter { !it.isDefaultPreloaded }.map {
                BackupSequenceRule(
                    it.sourceSequenceJson.parseIntListJson(),
                    it.targetSequenceJson.parseIntListJson(),
                    it.description
                )
            },
            verifiedMasterOverrides = masters.filter {
                it.verificationStatus == MasterReferenceSeedData.VERIFICATION_VERIFIED
            }.map {
                BackupMasterOverride(
                    it.mainNumber,
                    it.verificationStatus,
                    it.verifiedWheelJson.parseIntListJson(),
                    it.verifiedBoardJson.parseIntListJson(),
                    it.verifiedExtraJson.parseIntListJson(),
                    it.verifiedFamilyJson.parseIntListJson(),
                    it.lastVerifiedAt
                )
            }
        )
        return backupAdapter.toJson(payload)
    }

    fun parseFullBackupJson(json: String): FullBackupPayload? {
        return try {
            backupAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
    }
}
