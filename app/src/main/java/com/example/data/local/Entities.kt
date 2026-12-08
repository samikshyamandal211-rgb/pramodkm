package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "master_numbers")
data class MasterNumberEntity(
    @PrimaryKey
    @ColumnInfo(name = "main_number")
    val mainNumber: Int,
    @ColumnInfo(name = "source_status")
    val sourceStatus: String,
    @ColumnInfo(name = "verification_status")
    val verificationStatus: String,
    @ColumnInfo(name = "original_wheel_json")
    val originalWheelJson: String,
    @ColumnInfo(name = "original_board_json")
    val originalBoardJson: String,
    @ColumnInfo(name = "original_extra_json")
    val originalExtraJson: String,
    @ColumnInfo(name = "original_family_json")
    val originalFamilyJson: String,
    @ColumnInfo(name = "verified_wheel_json")
    val verifiedWheelJson: String,
    @ColumnInfo(name = "verified_board_json")
    val verifiedBoardJson: String,
    @ColumnInfo(name = "verified_extra_json")
    val verifiedExtraJson: String,
    @ColumnInfo(name = "verified_family_json")
    val verifiedFamilyJson: String,
    @ColumnInfo(name = "last_verified_at")
    val lastVerifiedAt: Long? = null
)

@Entity(
    tableName = "wheel_neighbours",
    indices = [Index(value = ["main_number"])]
)
data class WheelNeighbourEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "main_number") val mainNumber: Int,
    @ColumnInfo(name = "neighbour_number") val neighbourNumber: Int,
    @ColumnInfo(name = "position_order") val positionOrder: Int,
    @ColumnInfo(name = "is_verified_data") val isVerifiedData: Boolean = false
)

@Entity(
    tableName = "board_neighbours",
    indices = [Index(value = ["main_number"])]
)
data class BoardNeighbourEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "main_number") val mainNumber: Int,
    @ColumnInfo(name = "neighbour_number") val neighbourNumber: Int,
    @ColumnInfo(name = "position_order") val positionOrder: Int,
    @ColumnInfo(name = "is_verified_data") val isVerifiedData: Boolean = false
)

@Entity(
    tableName = "additional_indicators",
    indices = [Index(value = ["main_number"])]
)
data class AdditionalIndicatorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "main_number") val mainNumber: Int,
    @ColumnInfo(name = "indicator_number") val indicatorNumber: Int,
    @ColumnInfo(name = "position_order") val positionOrder: Int,
    @ColumnInfo(name = "is_verified_data") val isVerifiedData: Boolean = false
)

@Entity(
    tableName = "final_family_numbers",
    indices = [Index(value = ["main_number"])]
)
data class FinalFamilyNumberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "main_number") val mainNumber: Int,
    @ColumnInfo(name = "family_number") val familyNumber: Int,
    @ColumnInfo(name = "position_order") val positionOrder: Int,
    @ColumnInfo(name = "is_verified_data") val isVerifiedData: Boolean = false
)

@Entity(tableName = "mirror_rules")
data class MirrorRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "source_numbers_json") val sourceNumbersJson: String,
    @ColumnInfo(name = "target_numbers_json") val targetNumbersJson: String,
    @ColumnInfo(name = "rule_type") val ruleType: String, // "mirror", "transformation_code", "custom_mirror"
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "is_default_preloaded") val isDefaultPreloaded: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sequence_rules")
data class SequenceRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "source_sequence_json") val sourceSequenceJson: String,
    @ColumnInfo(name = "target_sequence_json") val targetSequenceJson: String,
    @ColumnInfo(name = "rule_type") val ruleType: String = "sequence",
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "is_default_preloaded") val isDefaultPreloaded: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "historical_results")
data class HistoricalResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "spin_number") val spinNumber: Int,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "dataset_version") val datasetVersion: Int = 1,
    @ColumnInfo(name = "source") val source: String = "MANUAL",
    @ColumnInfo(name = "note") val note: String = ""
)

@Entity(tableName = "candidate_windows")
data class CandidateWindowEntity(
    @PrimaryKey
    @ColumnInfo(name = "window_id") val windowId: Int,
    @ColumnInfo(name = "window_name") val windowName: String,
    @ColumnInfo(name = "candidate_numbers_json") val candidateNumbersJson: String,
    @ColumnInfo(name = "supporting_pattern") val supportingPattern: String,
    @ColumnInfo(name = "source_family") val sourceFamily: String,
    @ColumnInfo(name = "historical_occurrences") val historicalOccurrences: Int,
    @ColumnInfo(name = "pattern_frequency") val patternFrequency: Double,
    @ColumnInfo(name = "sample_size") val sampleSize: Int,
    @ColumnInfo(name = "hit_rate") val hitRate: Double,
    @ColumnInfo(name = "last_updated") val lastUpdated: Long
)

@Entity(tableName = "analysis_history")
data class AnalysisHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "trigger_spin_id") val triggerSpinId: Long,
    @ColumnInfo(name = "latest_number") val latestNumber: Int,
    @ColumnInfo(name = "total_spins_at_eval") val totalSpinsAtEval: Int,
    @ColumnInfo(name = "suggested_9_json") val suggested9Json: String,
    @ColumnInfo(name = "window_summaries_json") val windowSummariesJson: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "accuracy_records",
    indices = [Index(value = ["method_or_window_key", "spin_index", "dataset_version"], unique = true)]
)
data class AccuracyRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "method_or_window_key") val methodOrWindowKey: String,
    @ColumnInfo(name = "category") val category: String, // "FLASH_9", "METHOD_15", "WINDOW_12", "MANUAL_PRE_OUTCOME"
    @ColumnInfo(name = "predicted_numbers_json") val predictedNumbersJson: String,
    @ColumnInfo(name = "actual_number") val actualNumber: Int?, // null while pending actual outcome
    @ColumnInfo(name = "is_correct") val isCorrect: Boolean?,
    @ColumnInfo(name = "dataset_version") val datasetVersion: Int,
    @ColumnInfo(name = "spin_index") val spinIndex: Int,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "data_verification_log")
data class DataVerificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "main_number") val mainNumber: Int,
    @ColumnInfo(name = "field_name") val fieldName: String,
    @ColumnInfo(name = "old_value_json") val oldValueJson: String,
    @ColumnInfo(name = "new_value_json") val newValueJson: String,
    @ColumnInfo(name = "reason") val reason: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "simulation_records")
data class SimulationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "sample_size") val sampleSize: Int,
    @ColumnInfo(name = "frequencies_json") val frequenciesJson: String,
    @ColumnInfo(name = "chi_square") val chiSquare: Double,
    @ColumnInfo(name = "max_deviation_pct") val maxDeviationPct: Double,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "dark_mode") val darkMode: Boolean = true,
    @ColumnInfo(name = "language_code") val languageCode: String = "en", // "en" or "ne"
    @ColumnInfo(name = "ai_enabled") val aiEnabled: Boolean = false,
    @ColumnInfo(name = "dataset_version") val datasetVersion: Int = 1,
    @ColumnInfo(name = "last_integrity_check_at") val lastIntegrityCheckAt: Long = 0L
)
