package jp.hotdrop.hospim.repository.remote

import android.util.Log
import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.remote.entities.FirestoreMedicine

@Reusable
class MedicineRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<Medicine> {
        // TODO Firestore からの取得を実装する
        Log.d("デバッグ", "Firestoreからデータをすべて取得する")
        return emptyList()
    }

    suspend fun save(medicine: Medicine) {
        // TODO Firestore への保存を実装する
        Log.d("デバッグ", "Firestoreにデータを保存する")
    }

    private fun Medicine.toFirestore(): FirestoreMedicine =
        FirestoreMedicine(
            id = id,
            name = name,
            note = note,
            isActive = isActive
        )

    private fun FirestoreMedicine.toModel(): Medicine =
        Medicine(
            id = id,
            name = name,
            note = note,
            isActive = isActive
        )
}
