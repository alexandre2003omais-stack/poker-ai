package br.com.pokerai.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pokerai.data.local.PokerDatabase
import br.com.pokerai.domain.model.AnalysisRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AnalysisRepositoryTest {

    private lateinit var db: PokerDatabase
    private lateinit var repository: AnalysisRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PokerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnalysisRepository(db.analysisDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun add_storesRecord_andExposesItAsDomainModel() = runTest {
        val id = repository.add("Mão 1", "Resumo", createdAtMillis = 5_000L)

        val records = repository.records.first()

        assertEquals(listOf(AnalysisRecord(id, 5_000L, "Mão 1", "Resumo")), records)
    }

    @Test
    fun add_trimsTitleAndSummary() = runTest {
        val id = repository.add("  Mão 2  ", "  Resumo  ", createdAtMillis = 1L)

        val record = repository.get(id)

        assertEquals("Mão 2", record?.title)
        assertEquals("Resumo", record?.summary)
    }

    @Test
    fun add_blankTitle_throwsIllegalArgument() = runTest {
        try {
            repository.add("   ", "qualquer")
            fail("Era esperado IllegalArgumentException para título vazio")
        } catch (expected: IllegalArgumentException) {
            // comportamento esperado
        }
        assertTrue(repository.records.first().isEmpty())
    }

    @Test
    fun get_returnsNullForUnknownId() = runTest {
        assertNull(repository.get(12345L))
    }

    @Test
    fun remove_deletesOnlyThatRecord() = runTest {
        val keep = repository.add("Fica", "", createdAtMillis = 1L)
        val drop = repository.add("Sai", "", createdAtMillis = 2L)

        repository.remove(drop)

        assertEquals(listOf(keep), repository.records.first().map { it.id })
    }

    @Test
    fun clear_removesEverything() = runTest {
        repository.add("A", "", createdAtMillis = 1L)
        repository.add("B", "", createdAtMillis = 2L)

        repository.clear()

        assertTrue(repository.records.first().isEmpty())
    }
}
