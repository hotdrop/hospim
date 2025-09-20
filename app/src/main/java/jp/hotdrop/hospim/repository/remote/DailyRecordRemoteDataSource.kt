package jp.hotdrop.hospim.repository.remote

import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord

@Reusable
class DailyRecordRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<DailyRecord> {
        TODO("Firestore からの取得を実装する")
    }

    suspend fun fetch(date: LocalDate): DailyRecord? {
        TODO("Firestore からの日付指定取得を実装する")
    }

    suspend fun save(record: DailyRecord) {
        TODO("Firestore への保存を実装する")
    }

    suspend fun delete(date: LocalDate) {
        TODO("Firestore からの削除を実装する")
    }

    suspend fun enqueue(date: LocalDate) {
        TODO("Firestore バックアップのキュー処理を実装する")
    }
}
