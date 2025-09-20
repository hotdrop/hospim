package jp.hotdrop.hospim.repository.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import jp.hotdrop.hospim.repository.local.entities.HospitalEntity
import jp.hotdrop.hospim.repository.local.entities.MedicineEntity

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY id ASC")
    suspend fun findAll(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun find(id: Int): MedicineEntity?

    @Upsert
    suspend fun upsert(entity: MedicineEntity): Long
}
