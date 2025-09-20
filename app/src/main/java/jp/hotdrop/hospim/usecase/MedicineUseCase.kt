package jp.hotdrop.hospim.usecase

import dagger.Reusable
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.MedicineRepository
import javax.inject.Inject

@Reusable
class MedicineUseCase @Inject constructor(
    private val repository: MedicineRepository
) {
    suspend fun findAll(): AppResult<List<Medicine>> {
        return repository.findAll()
    }

    suspend fun find(id: Int): AppResult<Medicine?> {
        return repository.find(id)
    }

    suspend fun save(medicine: Medicine): AppCompletable {
        return repository.save(medicine)
    }
}