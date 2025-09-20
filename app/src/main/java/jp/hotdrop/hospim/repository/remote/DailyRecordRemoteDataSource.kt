package jp.hotdrop.hospim.repository.remote

import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.DailyRecordVisit
import jp.hotdrop.hospim.model.RecordLink
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord

@Reusable
class DailyRecordRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<DailyRecord> {
        // TODO Firestore からの取得を実装する
        return emptyList()
    }

    suspend fun fetch(date: LocalDate): DailyRecord? {
        // TODO Firestore からの日付指定取得を実装する
        return null
    }

    suspend fun save(record: DailyRecord) {
        // TODO Firestore への保存を実装する
    }

    suspend fun delete(date: LocalDate) {
        // TODO Firestore からの削除を実装する
    }

    suspend fun enqueue(date: LocalDate) {
        // TODO Firestore バックアップのキュー処理を実装する
    }

    private fun DailyRecord.toFirestore(): FirestoreDailyRecord =
        FirestoreDailyRecord(
            date = date,
            milestoneText = milestoneText,
            sleepMinutes = sleepMinutes,
            medications = medications,
            visits = visits.map { visit ->
                FirestoreDailyRecord.Visit(
                    hospitalId = visit.hospitalId,
                    note = visit.note
                )
            },
            note = note,
            link = link?.let {
                FirestoreDailyRecord.Link(
                    url = it.url,
                    description = it.description
                )
            },
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun FirestoreDailyRecord.toModel(): DailyRecord =
        DailyRecord(
            date = date,
            milestoneText = milestoneText,
            sleepMinutes = sleepMinutes,
            medications = medications,
            visits = visits.map { visit ->
                DailyRecordVisit(
                    hospitalId = visit.hospitalId,
                    note = visit.note
                )
            },
            note = note,
            link = link?.let {
                RecordLink(
                    url = it.url,
                    description = it.description
                )
            },
            createdAt = createdAt,
            updatedAt = updatedAt
        )
}
