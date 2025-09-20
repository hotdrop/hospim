package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import jp.hotdrop.hospim.model.Hospital
import javax.inject.Inject
import jp.hotdrop.hospim.model.Medicine

@Reusable
class MedicineLocalDataSource @Inject constructor(
    // TODO Room の DAO や Database を注入する
) {
    /**
     * お薬情報を全て取得する
     */
    suspend fun findAll(): List<Medicine> {
        TODO("Room からの取得を実装する")
    }

    /**
     * 指定したidのお薬情報を取得する
     */
    suspend fun find(id: Int): Hospital? {
        TODO("Room からの単体取得を実装する")
    }

    /**
     * お薬情報を登録・更新する
     */
    suspend fun save(medicine: Medicine): Int {
        TODO("Room への保存を実装する")
    }
}
