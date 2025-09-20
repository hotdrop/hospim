package jp.hotdrop.hospim.repository.remote

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Medicine

@Reusable
class MedicineRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    /**
     * Firestoreからお薬情報を全て取得する
     */
    suspend fun fetchAll(): List<Medicine> {
        TODO("Firestore からの取得を実装する")
    }

    /**
     * Firestoreにお薬情報を保存する
     */
    suspend fun save(medicine: Medicine) {
        TODO("Firestore への保存を実装する")
    }
}
