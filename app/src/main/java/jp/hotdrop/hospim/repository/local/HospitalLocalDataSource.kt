package jp.hotdrop.hospim.repository.local

import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Hospital

@Reusable
class HospitalLocalDataSource @Inject constructor(
    // TODO Room の DAO や Database を注入する
) {
    /**
     * 病院情報を全て取得する
     */
    suspend fun findAll(): List<Hospital> {
        TODO("Room からの取得を実装する")
    }

    /**
     * 指定したidの病院情報を取得する
     */
    suspend fun find(id: Int): Hospital? {
        TODO("Room からの単体取得を実装する")
    }

    /**
     * 病院情報を登録・更新する
     */
    suspend fun save(hospital: Hospital): Int {
        TODO("Room への保存を実装する")
    }
}
