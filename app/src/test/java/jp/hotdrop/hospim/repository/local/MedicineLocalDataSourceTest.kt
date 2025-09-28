package jp.hotdrop.hospim.repository.local

import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.local.dao.MedicineDao
import jp.hotdrop.hospim.repository.local.entities.MedicineEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MedicineLocalDataSourceTest {
    @Test
    fun `findAll maps entities to model`() = runTest {
        val dao = object : MedicineDao {
            override suspend fun findAll(): List<MedicineEntity> = listOf(
                MedicineEntity(id = 1, name = "A", note = "memo", isActive = true),
                MedicineEntity(id = 2, name = "B", note = null, isActive = false)
            )

            override fun observeAll(): Flow<List<MedicineEntity>> = flowOf(emptyList())

            override suspend fun upsert(entity: MedicineEntity): Long = error("not used")
        }
        val dataSource = MedicineLocalDataSource(dao)

        val result = dataSource.findAll()

        assertEquals(
            listOf(
                Medicine(id = 1, name = "A", note = "memo", isActive = true),
                Medicine(id = 2, name = "B", note = null, isActive = false)
            ),
            result
        )
    }

    @Test
    fun `save returns generated id for new entity`() = runTest {
        var captured: MedicineEntity? = null
        val dao = object : MedicineDao {
            override suspend fun findAll(): List<MedicineEntity> = emptyList()

            override fun observeAll(): Flow<List<MedicineEntity>> = flowOf(emptyList())

            override suspend fun upsert(entity: MedicineEntity): Long {
                captured = entity
                return 5L
            }
        }
        val dataSource = MedicineLocalDataSource(dao)

        val generatedId = dataSource.save(
            Medicine(id = 0, name = "C", note = null, isActive = true)
        )

        assertEquals(5, generatedId)
        assertEquals(0, captured?.id)
    }

    @Test
    fun `save keeps original id when updating`() = runTest {
        var captured: MedicineEntity? = null
        val dao = object : MedicineDao {
            override suspend fun findAll(): List<MedicineEntity> = emptyList()

            override fun observeAll(): Flow<List<MedicineEntity>> = flowOf(emptyList())

            override suspend fun upsert(entity: MedicineEntity): Long {
                captured = entity
                return -1L
            }
        }
        val dataSource = MedicineLocalDataSource(dao)

        val resultId = dataSource.save(
            Medicine(id = 4, name = "D", note = "memo", isActive = false)
        )

        assertEquals(4, resultId)
        assertEquals(4, captured?.id)
    }
}
