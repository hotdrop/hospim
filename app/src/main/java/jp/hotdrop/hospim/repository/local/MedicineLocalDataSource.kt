package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.local.dao.MedicineDao
import jp.hotdrop.hospim.repository.local.entities.MedicineEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Reusable
class MedicineLocalDataSource @Inject constructor(
    private val medicineDao: MedicineDao
) {
    suspend fun findAll(): List<Medicine> = medicineDao.findAll().map { it.toModel() }

    fun observeAll(): Flow<List<Medicine>> =
        medicineDao.observeAll().map { entities -> entities.map { it.toModel() } }

    suspend fun save(medicine: Medicine): Int {
        val entity = medicine.toEntity()
        val upsertId = medicineDao.upsert(entity)
        return if (upsertId == INVALID_ID_RESULT) {
            entity.id
        } else {
            upsertId.toInt()
        }
    }

    suspend fun saveAll(medicines: List<Medicine>) {
        if (medicines.isEmpty()) return
        medicineDao.upsertAll(medicines.map { it.toEntity() })
    }

    private fun MedicineEntity.toModel(): Medicine =
        Medicine(
            id = id,
            name = name,
            note = note,
            isActive = isActive
        )

    private fun Medicine.toEntity(): MedicineEntity =
        MedicineEntity(
            id = if (id > 0) id else 0,
            name = name,
            note = note,
            isActive = isActive
        )

    private companion object {
        const val INVALID_ID_RESULT = -1L
    }
}
