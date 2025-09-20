package jp.hotdrop.hospim.repository.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import jp.hotdrop.hospim.repository.local.entities.HospitalEntity

@Dao
interface HospitalDao {
    @Query("SELECT * FROM hospitals ORDER BY id ASC")
    suspend fun findAll(): List<HospitalEntity>

    @Query("SELECT * FROM hospitals WHERE id = :id LIMIT 1")
    suspend fun find(id: Int): HospitalEntity?

    @Upsert
    suspend fun upsert(entity: HospitalEntity): Long
}
