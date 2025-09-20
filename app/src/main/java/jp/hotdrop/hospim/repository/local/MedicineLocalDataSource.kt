package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import jp.hotdrop.hospim.model.Medicine
import kotlinx.coroutines.flow.Flow

@Reusable
class MedicineLocalDataSource(
    // TODO Roomのアクセスに必要な情報
) {
    /**
     * お薬情報を全て取得する
     */
    suspend fun findAll(): List<Medicine> {
        TODO()
    }

    /**
     * お薬情報を登録・更新する
     */
    suspend fun save(medicine: Medicine): Int {
        TODO()
    }
}
