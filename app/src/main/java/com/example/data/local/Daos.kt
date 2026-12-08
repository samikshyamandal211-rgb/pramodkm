package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterDataDao {
    @Query("SELECT * FROM master_numbers ORDER BY main_number ASC")
    fun observeMasterNumbers(): Flow<List<MasterNumberEntity>>

    @Query("SELECT * FROM master_numbers ORDER BY main_number ASC")
    suspend fun getAllMasterNumbers(): List<MasterNumberEntity>

    @Query("SELECT COUNT(*) FROM master_numbers")
    suspend fun getMasterCount(): Int

    @Query("SELECT * FROM master_numbers WHERE main_number = :number LIMIT 1")
    suspend fun getMasterNumber(number: Int): MasterNumberEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMasterNumbersIgnore(items: List<MasterNumberEntity>)

    @Update
    suspend fun updateMasterNumber(item: MasterNumberEntity)

    @Query("SELECT * FROM wheel_neighbours WHERE main_number = :number AND is_verified_data = :verified ORDER BY position_order ASC")
    suspend fun getWheelNeighbours(number: Int, verified: Boolean): List<WheelNeighbourEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWheelNeighbours(items: List<WheelNeighbourEntity>)

    @Query("DELETE FROM wheel_neighbours WHERE main_number = :number AND is_verified_data = 1")
    suspend fun deleteVerifiedWheelNeighbours(number: Int)

    @Query("SELECT * FROM board_neighbours WHERE main_number = :number AND is_verified_data = :verified ORDER BY position_order ASC")
    suspend fun getBoardNeighbours(number: Int, verified: Boolean): List<BoardNeighbourEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoardNeighbours(items: List<BoardNeighbourEntity>)

    @Query("DELETE FROM board_neighbours WHERE main_number = :number AND is_verified_data = 1")
    suspend fun deleteVerifiedBoardNeighbours(number: Int)

    @Query("SELECT * FROM additional_indicators WHERE main_number = :number AND is_verified_data = :verified ORDER BY position_order ASC")
    suspend fun getAdditionalIndicators(number: Int, verified: Boolean): List<AdditionalIndicatorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdditionalIndicators(items: List<AdditionalIndicatorEntity>)

    @Query("DELETE FROM additional_indicators WHERE main_number = :number AND is_verified_data = 1")
    suspend fun deleteVerifiedAdditionalIndicators(number: Int)

    @Query("SELECT * FROM final_family_numbers WHERE main_number = :number AND is_verified_data = :verified ORDER BY position_order ASC")
    suspend fun getFinalFamilyNumbers(number: Int, verified: Boolean): List<FinalFamilyNumberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinalFamilyNumbers(items: List<FinalFamilyNumberEntity>)

    @Query("DELETE FROM final_family_numbers WHERE main_number = :number AND is_verified_data = 1")
    suspend fun deleteVerifiedFinalFamilyNumbers(number: Int)

    @Query("SELECT * FROM mirror_rules ORDER BY id ASC")
    fun observeMirrorRules(): Flow<List<MirrorRuleEntity>>

    @Query("SELECT * FROM mirror_rules ORDER BY id ASC")
    suspend fun getAllMirrorRules(): List<MirrorRuleEntity>

    @Query("SELECT COUNT(*) FROM mirror_rules")
    suspend fun getMirrorRuleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMirrorRules(items: List<MirrorRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMirrorRule(item: MirrorRuleEntity): Long

    @Query("DELETE FROM mirror_rules WHERE id = :id AND is_default_preloaded = 0")
    suspend fun deleteCustomMirrorRule(id: Long)

    @Query("SELECT * FROM sequence_rules ORDER BY id ASC")
    fun observeSequenceRules(): Flow<List<SequenceRuleEntity>>

    @Query("SELECT * FROM sequence_rules ORDER BY id ASC")
    suspend fun getAllSequenceRules(): List<SequenceRuleEntity>

    @Query("SELECT COUNT(*) FROM sequence_rules")
    suspend fun getSequenceRuleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSequenceRules(items: List<SequenceRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSequenceRule(item: SequenceRuleEntity): Long

    @Query("DELETE FROM sequence_rules WHERE id = :id AND is_default_preloaded = 0")
    suspend fun deleteCustomSequenceRule(id: Long)

    @Query("SELECT * FROM data_verification_log ORDER BY timestamp DESC")
    fun observeVerificationLogs(): Flow<List<DataVerificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerificationLog(log: DataVerificationLogEntity)
}

@Dao
interface HistoricalDataDao {
    @Query("SELECT * FROM historical_results ORDER BY timestamp ASC, id ASC")
    fun observeAllSpinsChronological(): Flow<List<HistoricalResultEntity>>

    @Query("SELECT * FROM historical_results ORDER BY timestamp ASC, id ASC")
    suspend fun getAllSpinsChronological(): List<HistoricalResultEntity>

    @Query("SELECT * FROM historical_results ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun getLatestSpin(): HistoricalResultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpin(spin: HistoricalResultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpins(spins: List<HistoricalResultEntity>): List<Long>

    @Update
    suspend fun updateSpin(spin: HistoricalResultEntity)

    @Query("DELETE FROM historical_results WHERE id = :id")
    suspend fun deleteSpinById(id: Long)

    @Query("DELETE FROM historical_results")
    suspend fun clearAllSpins()
}

@Dao
interface ResearchEngineDao {
    @Query("SELECT * FROM candidate_windows ORDER BY window_id ASC")
    fun observeCandidateWindows(): Flow<List<CandidateWindowEntity>>

    @Query("SELECT * FROM candidate_windows ORDER BY window_id ASC")
    suspend fun getAllCandidateWindows(): List<CandidateWindowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCandidateWindows(windows: List<CandidateWindowEntity>)

    @Query("SELECT * FROM analysis_history ORDER BY timestamp DESC LIMIT 50")
    fun observeAnalysisHistory(): Flow<List<AnalysisHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysisHistory(entry: AnalysisHistoryEntity)

    @Query("SELECT * FROM accuracy_records ORDER BY timestamp DESC, id DESC")
    fun observeAccuracyRecords(): Flow<List<AccuracyRecordEntity>>

    @Query("SELECT * FROM accuracy_records ORDER BY spin_index ASC, id ASC")
    suspend fun getAllAccuracyRecords(): List<AccuracyRecordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccuracyRecordsIgnore(records: List<AccuracyRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccuracyRecordIgnore(record: AccuracyRecordEntity): Long

    @Update
    suspend fun updateAccuracyRecord(record: AccuracyRecordEntity)

    @Query("DELETE FROM accuracy_records WHERE category != 'MANUAL_PRE_OUTCOME'")
    suspend fun clearEvaluatedWalkForwardRecords()

    @Query("DELETE FROM accuracy_records")
    suspend fun clearAllAccuracyRecords()

    @Query("SELECT * FROM simulation_records ORDER BY timestamp DESC LIMIT 20")
    fun observeSimulationRecords(): Flow<List<SimulationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSimulationRecord(record: SimulationRecordEntity)

    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun observeUserSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getUserSettings(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserSettings(settings: UserSettingsEntity)
}
