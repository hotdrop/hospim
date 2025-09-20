package jp.hotdrop.hospim.repository.remote

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.repository.remote.entities.FirestoreHospital

@Reusable
class HospitalRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<Hospital> {
        // TODO Firestore からの取得を実装する
        return emptyList()
    }

    suspend fun fetch(id: Int): Hospital? {
        // TODO Firestore からの単体取得を実装する
        return null
    }

    suspend fun save(hospital: Hospital) {
        // TODO Firestore への保存を実装する
    }

    suspend fun delete(id: Int) {
        // TODO Firestore からの削除を実装する
    }

    private fun Hospital.toFirestore(): FirestoreHospital =
        FirestoreHospital(
            id = id,
            name = name,
            note = note,
            color = color
        )

    private fun FirestoreHospital.toModel(): Hospital =
        Hospital(
            id = id,
            name = name,
            note = note,
            color = color
        )
}
