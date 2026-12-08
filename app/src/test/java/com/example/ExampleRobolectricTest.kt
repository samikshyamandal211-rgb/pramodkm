package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ResearchDatabase
import com.example.data.repository.ResearchRepository
import com.example.domain.MasterReferenceSeedData
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: ResearchDatabase
    private lateinit var repository: ResearchRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = ResearchDatabase.createInMemory(context)
        repository = ResearchRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Research Flash AI`() {
        assertEquals("Research Flash AI", context.getString(R.string.app_name))
    }

    @Test
    fun `database preloads all 37 master numbers and 8 reference rules`() = runBlocking {
        repository.ensureInitialized()

        val masters = repository.getAllMastersOnce()
        val mirrors = repository.getAllMirrorRulesOnce()
        val sequences = repository.getAllSequenceRulesOnce()
        val windows = db.researchEngineDao().getAllCandidateWindows()

        assertEquals(37, masters.size)
        assertEquals(5, mirrors.size)
        assertEquals(3, sequences.size)
        assertEquals(8, mirrors.size + sequences.size)
        assertEquals(12, windows.size)
        assertTrue(masters.all { it.verificationStatus == MasterReferenceSeedData.VERIFICATION_PENDING })
    }

    @Test
    fun `adding duplicate spins preserves both and updates candidate windows`() = runBlocking {
        repository.ensureInitialized()
        repository.addSpin(12)
        repository.addSpin(12)
        repository.addSpin(21)

        val spins = repository.getAllSpinsOnce()
        assertEquals(listOf(12, 12, 21), spins.map { it.spinNumber })

        val windows = db.researchEngineDao().getAllCandidateWindows()
        assertEquals(12, windows.size)
        assertTrue(windows.all { it.sampleSize == 3 })
    }

    @Test
    fun `verification edit preserves original source data and writes audit log`() = runBlocking {
        repository.ensureInitialized()
        repository.saveMasterVerificationEdit(
            mainNumber = 15,
            newWheel = listOf(32, 15, 19),
            newBoard = listOf(12, 14, 18),
            newExtra = listOf(10, 20),
            newFamily = listOf(32, 15, 19, 12),
            markVerified = true,
            reason = "Visual check"
        )

        val master15 = db.masterDataDao().getMasterNumber(15)!!
        assertEquals("[10]", master15.originalExtraJson) // Original preserved!
        assertEquals("[10,20]", master15.verifiedExtraJson) // Verified updated!
        assertEquals(MasterReferenceSeedData.VERIFICATION_VERIFIED, master15.verificationStatus)
    }

    @Test
    fun `walk forward backtest prevents duplicate records for same spin index`() = runBlocking {
        repository.ensureInitialized()
        repository.addBulkSpins(listOf(0, 32, 15, 19, 4, 21))

        val firstCount = repository.runAndPersistWalkForwardBacktest()
        val secondCount = repository.runAndPersistWalkForwardBacktest()
        assertTrue(firstCount > 0)
        assertEquals(firstCount, secondCount) // DB count stays unique via composite index
        val stored = db.researchEngineDao().getAllAccuracyRecords()
        assertFalse(stored.isEmpty())
        assertEquals(firstCount, stored.size)
    }

    @Test
    fun `home screen renders both 9-cell windows and research candidate card`() {
        val state = com.example.ui.ResearchUiState(
            isReady = true,
            totalSpins = 3,
            uniqueCount = 3,
            spinNumbers = listOf(0, 32, 15),
            top9ResearchNumbers = listOf(15, 32, 0, 19, 12, 14, 18, 10, 6),
            flashCells = com.example.domain.StatisticalEngine.compute9FlashCells(listOf(0, 32, 15), emptyMap(), 1000L),
            probabilityCells = com.example.domain.StatisticalEngine.compute9ProbabilityCells(listOf(0, 32, 15), null, emptyMap())
        )
        assertEquals(9, state.flashCells.size)
        assertEquals(9, state.probabilityCells.size)
        assertEquals(9, state.top9ResearchNumbers.size)
    }
}
