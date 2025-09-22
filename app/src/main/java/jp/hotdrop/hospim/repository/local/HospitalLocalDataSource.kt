package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.repository.local.dao.HospitalDao
import jp.hotdrop.hospim.repository.local.entities.HospitalEntity

@Reusable
class HospitalLocalDataSource @Inject constructor(
    private val hospitalDao: HospitalDao
) {
    suspend fun findAll(): List<Hospital> = hospitalDao.findAll().map { it.toModel() }

    suspend fun find(id: Int): Hospital? = hospitalDao.find(id)?.toModel()

    suspend fun save(hospital: Hospital): Int {
        val entity = hospital.toEntity()
        val upsertId = hospitalDao.upsert(entity)
        return if (upsertId == INVALID_ID_RESULT) {
            entity.id
        } else {
            upsertId.toInt()
        }
    }

    private fun Hospital.toEntity(): HospitalEntity =
        HospitalEntity(
            id = if (id > 0) id else 0,
            name = name,
            note = note,
            color = color.wire
        )

    private fun HospitalEntity.toModel(): Hospital =
        Hospital(
            id = id,
            name = name,
            note = note,
            color = HospitalColor.fromWire(color)
        )

    private companion object {
        const val INVALID_ID_RESULT = -1L
    }
}
