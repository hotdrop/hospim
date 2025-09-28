package jp.hotdrop.hospim.usecase

import dagger.Reusable
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.MedicineRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

@Reusable
class MedicineUseCase @Inject constructor(
    private val repository: MedicineRepository
) {
    suspend fun findAll(): AppResult<List<Medicine>> {
        return repository.findAll()
    }

    fun observeAll(): Flow<AppResult<List<Medicine>>> {
        return repository.observeAll()
    }

    suspend fun save(medicine: Medicine): AppCompletable {
        return repository.save(medicine)
    }
}
