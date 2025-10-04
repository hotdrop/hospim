package jp.hotdrop.hospim.repository.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import jp.hotdrop.hospim.repository.local.entities.MedicineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY id ASC")
    suspend fun findAll(): List<MedicineEntity>

    @Query("SELECT * FROM medicines ORDER BY id ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Upsert
    suspend fun upsert(entity: MedicineEntity): Long

    @Upsert
    suspend fun upsertAll(entities: List<MedicineEntity>)
}
