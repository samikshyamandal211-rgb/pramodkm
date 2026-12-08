package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.MasterReferenceSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MasterNumberEntity::class,
        WheelNeighbourEntity::class,
        BoardNeighbourEntity::class,
        AdditionalIndicatorEntity::class,
        FinalFamilyNumberEntity::class,
        MirrorRuleEntity::class,
        SequenceRuleEntity::class,
        HistoricalResultEntity::class,
        CandidateWindowEntity::class,
        AnalysisHistoryEntity::class,
        AccuracyRecordEntity::class,
        DataVerificationLogEntity::class,
        SimulationRecordEntity::class,
        UserSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ResearchDatabase : RoomDatabase() {
    abstract fun masterDataDao(): MasterDataDao
    abstract fun historicalDataDao(): HistoricalDataDao
    abstract fun researchEngineDao(): ResearchEngineDao

    companion object {
        @Volatile
        private var INSTANCE: ResearchDatabase? = null

        /**
         * Non-destructive migration from schema v1 (v3.0 core) to v2 (v4.1 Master Upgrade).
         * Preserves all existing historical_results, accuracy_records, simulation_records, and user_settings.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `master_numbers` (
                        `main_number` INTEGER NOT NULL,
                        `source_status` TEXT NOT NULL,
                        `verification_status` TEXT NOT NULL,
                        `original_wheel_json` TEXT NOT NULL,
                        `original_board_json` TEXT NOT NULL,
                        `original_extra_json` TEXT NOT NULL,
                        `original_family_json` TEXT NOT NULL,
                        `verified_wheel_json` TEXT NOT NULL,
                        `verified_board_json` TEXT NOT NULL,
                        `verified_extra_json` TEXT NOT NULL,
                        `verified_family_json` TEXT NOT NULL,
                        `last_verified_at` INTEGER,
                        PRIMARY KEY(`main_number`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `candidate_windows` (
                        `window_id` INTEGER NOT NULL,
                        `window_name` TEXT NOT NULL,
                        `candidate_numbers_json` TEXT NOT NULL,
                        `supporting_pattern` TEXT NOT NULL,
                        `source_family` TEXT NOT NULL,
                        `historical_occurrences` INTEGER NOT NULL,
                        `pattern_frequency` REAL NOT NULL,
                        `sample_size` INTEGER NOT NULL,
                        `hit_rate` REAL NOT NULL,
                        `last_updated` INTEGER NOT NULL,
                        PRIMARY KEY(`window_id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ResearchDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ResearchDatabase::class.java,
                    "research_flash_ai_v4.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { ensurePreloaded(it) }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun createInMemory(context: Context): ResearchDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                ResearchDatabase::class.java
            ).allowMainThreadQueries().build()
        }

        suspend fun ensurePreloaded(database: ResearchDatabase) {
            val masterDao = database.masterDataDao()
            val engineDao = database.researchEngineDao()

            if (masterDao.getMasterCount() < 37) {
                val now = System.currentTimeMillis()
                val masterEntities = MasterReferenceSeedData.MASTER_RECORDS.map { rec ->
                    val wheelJson = rec.wheel.joinToString(",", "[", "]")
                    val boardJson = rec.board.joinToString(",", "[", "]")
                    val extraJson = rec.extra.joinToString(",", "[", "]")
                    val familyJson = rec.family.joinToString(",", "[", "]")
                    MasterNumberEntity(
                        mainNumber = rec.n,
                        sourceStatus = MasterReferenceSeedData.SOURCE_STATUS_ORIGINAL,
                        verificationStatus = MasterReferenceSeedData.VERIFICATION_PENDING,
                        originalWheelJson = wheelJson,
                        originalBoardJson = boardJson,
                        originalExtraJson = extraJson,
                        originalFamilyJson = familyJson,
                        verifiedWheelJson = wheelJson,
                        verifiedBoardJson = boardJson,
                        verifiedExtraJson = extraJson,
                        verifiedFamilyJson = familyJson,
                        lastVerifiedAt = null
                    )
                }
                masterDao.insertMasterNumbersIgnore(masterEntities)

                val wheelRows = mutableListOf<WheelNeighbourEntity>()
                val boardRows = mutableListOf<BoardNeighbourEntity>()
                val extraRows = mutableListOf<AdditionalIndicatorEntity>()
                val familyRows = mutableListOf<FinalFamilyNumberEntity>()

                MasterReferenceSeedData.MASTER_RECORDS.forEach { rec ->
                    rec.wheel.forEachIndexed { idx, v ->
                        wheelRows.add(WheelNeighbourEntity(mainNumber = rec.n, neighbourNumber = v, positionOrder = idx, isVerifiedData = false))
                        wheelRows.add(WheelNeighbourEntity(mainNumber = rec.n, neighbourNumber = v, positionOrder = idx, isVerifiedData = true))
                    }
                    rec.board.forEachIndexed { idx, v ->
                        boardRows.add(BoardNeighbourEntity(mainNumber = rec.n, neighbourNumber = v, positionOrder = idx, isVerifiedData = false))
                        boardRows.add(BoardNeighbourEntity(mainNumber = rec.n, neighbourNumber = v, positionOrder = idx, isVerifiedData = true))
                    }
                    rec.extra.forEachIndexed { idx, v ->
                        extraRows.add(AdditionalIndicatorEntity(mainNumber = rec.n, indicatorNumber = v, positionOrder = idx, isVerifiedData = false))
                        extraRows.add(AdditionalIndicatorEntity(mainNumber = rec.n, indicatorNumber = v, positionOrder = idx, isVerifiedData = true))
                    }
                    rec.family.forEachIndexed { idx, v ->
                        familyRows.add(FinalFamilyNumberEntity(mainNumber = rec.n, familyNumber = v, positionOrder = idx, isVerifiedData = false))
                        familyRows.add(FinalFamilyNumberEntity(mainNumber = rec.n, familyNumber = v, positionOrder = idx, isVerifiedData = true))
                    }
                }
                if (masterDao.getWheelNeighbours(0, false).isEmpty()) {
                    masterDao.insertWheelNeighbours(wheelRows)
                    masterDao.insertBoardNeighbours(boardRows)
                    masterDao.insertAdditionalIndicators(extraRows)
                    masterDao.insertFinalFamilyNumbers(familyRows)
                }
                if (engineDao.getUserSettings() == null) {
                    engineDao.upsertUserSettings(UserSettingsEntity(id = 1, lastIntegrityCheckAt = now))
                }
            }

            if (masterDao.getMirrorRuleCount() == 0) {
                val mirrorEntities = MasterReferenceSeedData.MIRROR_AND_TRANSFORM_CODES.map { rule ->
                    MirrorRuleEntity(
                        sourceNumbersJson = rule.source.joinToString(",", "[", "]"),
                        targetNumbersJson = rule.target.joinToString(",", "[", "]"),
                        ruleType = rule.type,
                        description = rule.description,
                        isDefaultPreloaded = true
                    )
                }
                masterDao.insertMirrorRules(mirrorEntities)
            }

            if (masterDao.getSequenceRuleCount() == 0) {
                val seqEntities = MasterReferenceSeedData.SEQUENCE_RULES.map { rule ->
                    SequenceRuleEntity(
                        sourceSequenceJson = rule.source.joinToString(",", "[", "]"),
                        targetSequenceJson = rule.target.joinToString(",", "[", "]"),
                        ruleType = rule.type,
                        description = rule.description,
                        isDefaultPreloaded = true
                    )
                }
                masterDao.insertSequenceRules(seqEntities)
            }

            if (engineDao.getUserSettings() == null) {
                engineDao.upsertUserSettings(UserSettingsEntity(id = 1))
            }
        }
    }
}

fun String.parseIntListJson(): List<Int> {
    return this.removePrefix("[").removeSuffix("]")
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
}

fun List<Int>.toIntListJson(): String = this.joinToString(",", "[", "]")
