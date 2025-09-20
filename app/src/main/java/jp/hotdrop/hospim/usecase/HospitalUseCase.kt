package jp.hotdrop.hospim.usecase

import dagger.Reusable
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.repository.HospitalRepository
import javax.inject.Inject

@Reusable
class HospitalUseCase @Inject constructor(
    private val repository: HospitalRepository
) {
    suspend fun findAll(): AppResult<List<Hospital>> {
        return repository.findAll()
    }

    suspend fun find(id: Int): AppResult<Hospital?> {
        return repository.find(id)
    }

    suspend fun save(hospital: Hospital): AppCompletable {
        return repository.save(hospital)
    }
}