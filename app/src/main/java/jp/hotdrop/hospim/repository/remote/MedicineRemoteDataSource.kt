package jp.hotdrop.hospim.repository.remote

import dagger.Reusable
import jp.hotdrop.hospim.model.Medicine

@Reusable
class MedicineRemoteDataSource(
    // TODO Firestoreのインスタンス？
) {
    /**
     * Firestoreからお薬情報を全て取得する
     */
    suspend fun fetchAll(): List<Medicine> {
       TODO()
    }

    /**
     * Firestoreにお薬情報を保存する
     */
    suspend fun save(medicine: Medicine) {
        TODO()
    }
}
