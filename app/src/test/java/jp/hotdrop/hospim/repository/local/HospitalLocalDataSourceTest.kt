package jp.hotdrop.hospim.repository.local

import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.repository.local.dao.HospitalDao
import jp.hotdrop.hospim.repository.local.entities.HospitalEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HospitalLocalDataSourceTest {
    @Test
    fun `findAll converts entities`() = runTest {
        val dao = object : HospitalDao {
            override suspend fun findAll(): List<HospitalEntity> = listOf(
                HospitalEntity(id = 1, name = "Hospital A", note = "memo", color = "Blue"),
                HospitalEntity(id = 2, name = "Hospital B", note = null, color = "Green")
            )

            override suspend fun find(id: Int): HospitalEntity? = error("not used")

            override suspend fun upsert(entity: HospitalEntity): Long = error("not used")
        }

        val dataSource = HospitalLocalDataSource(dao)

        val result = dataSource.findAll()

        assertEquals(
            listOf(
                Hospital(id = 1, name = "Hospital A", note = "memo", color = HospitalColor.Blue),
                Hospital(id = 2, name = "Hospital B", note = null, color = HospitalColor.Green)
            ),
            result
        )
    }

    @Test
    fun `find returns null when dao returns null`() = runTest {
        val dao = object : HospitalDao {
            override suspend fun findAll(): List<HospitalEntity> = emptyList()

            override suspend fun find(id: Int): HospitalEntity? = null

            override suspend fun upsert(entity: HospitalEntity): Long = error("not used")
        }

        val dataSource = HospitalLocalDataSource(dao)

        val result = dataSource.find(99)

        assertNull(result)
    }

    @Test
    fun `save returns generated id`() = runTest {
        var captured: HospitalEntity? = null
        val dao = object : HospitalDao {
            override suspend fun findAll(): List<HospitalEntity> = emptyList()

            override suspend fun find(id: Int): HospitalEntity? = null

            override suspend fun upsert(entity: HospitalEntity): Long {
                captured = entity
                return 8L
            }
        }

        val dataSource = HospitalLocalDataSource(dao)

        val resultId = dataSource.save(
            Hospital(id = 0, name = "Hospital C", note = null, color = HospitalColor.Red)
        )

        assertEquals(8, resultId)
        assertEquals(0, captured?.id)
    }
}
