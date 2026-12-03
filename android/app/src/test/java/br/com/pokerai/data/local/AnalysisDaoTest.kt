package br.com.pokerai.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AnalysisDaoTest {

    private lateinit var db: PokerDatabase
    private lateinit var dao: AnalysisDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PokerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.analysisDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun emptyDatabase_emitsEmptyList() = runTest {
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun insert_returnsGeneratedId_andItemIsObserved() = runTest {
        val id = dao.insert(
            AnalysisEntity(createdAtMillis = 1_000L, title = "Mão 1", summary = "Resumo")
        )

        assertTrue(id > 0)
        val items = dao.observeAll().first()
        assertEquals(1, items.size)
        assertEquals(id, items[0].id)
        assertEquals("Mão 1", items[0].title)
        assertEquals("Resumo", items[0].summary)
        assertEquals(1_000L, items[0].createdAtMillis)
    }

    @Test
    fun observeAll_ordersNewestFirst() = runTest {
        dao.insert(AnalysisEntity(createdAtMillis = 1_000L, title = "Antiga", summary = ""))
        dao.insert(AnalysisEntity(createdAtMillis = 3_000L, title = "Recente", summary = ""))
        dao.insert(AnalysisEntity(createdAtMillis = 2_000L, title = "Meio", summary = ""))

        val titles = dao.observeAll().first().map { it.title }

        assertEquals(listOf("Recente", "Meio", "Antiga"), titles)
    }

    @Test
    fun getById_returnsItem_andNullForUnknownId() = runTest {
        val id = dao.insert(
            AnalysisEntity(createdAtMillis = 1_000L, title = "Mão 1", summary = "")
        )

        assertNotNull(dao.getById(id))
        assertNull(dao.getById(id + 999))
    }

    @Test
    fun deleteById_removesOnlyThatItem() = runTest {
        val keep = dao.insert(AnalysisEntity(createdAtMillis = 1_000L, title = "Fica", summary = ""))
        val drop = dao.insert(AnalysisEntity(createdAtMillis = 2_000L, title = "Sai", summary = ""))

        dao.deleteById(drop)

        val items = dao.observeAll().first()
        assertEquals(1, items.size)
        assertEquals(keep, items[0].id)
    }

    @Test
    fun deleteAll_emptiesTable() = runTest {
        dao.insert(AnalysisEntity(createdAtMillis = 1_000L, title = "A", summary = ""))
        dao.insert(AnalysisEntity(createdAtMillis = 2_000L, title = "B", summary = ""))

        dao.deleteAll()

        assertTrue(dao.observeAll().first().isEmpty())
    }
}
