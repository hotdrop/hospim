package jp.hotdrop.hospim.repository.remote

import android.util.Log
import dagger.Reusable
import java.time.LocalDate
import javax.inject.Inject
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord
import jp.hotdrop.hospim.repository.remote.entities.FirestoreSleepSession

@Reusable
class DailyRecordRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<DailyRecord> {
        // TODO Firestore からの取得を実装する
        Log.d("デバッグ", "Firestoreからデータをすべて取得する")
        return emptyList()
    }

    suspend fun fetch(date: LocalDate): DailyRecord? {
        // TODO Firestore からの日付指定取得を実装する
        Log.d("デバッグ", "Firestoreからid=$date のデータをすべて取得する")
        return null
    }

    suspend fun save(record: DailyRecord) {
        // TODO Firestore への保存を実装する
        Log.d("デバッグ", "Firestoreにデータを保存する")
    }

    private fun DailyRecord.toFirestore(): FirestoreDailyRecord =
        FirestoreDailyRecord(
            date = date,
            sleepSessions = sleepSessions.map { it.toFirestore() },
            medications = medications,
            takeSleepingPill = takeSleepingPill,
            takeABath = takeABath,
            hospitalMemo = hospitalMemo,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun FirestoreDailyRecord.toModel(): DailyRecord =
        DailyRecord(
            date = date,
            sleepSessions = sleepSessions.map { it.toModel() },
            medications = medications,
            takeSleepingPill = takeSleepingPill,
            takeABath = takeABath,
            hospitalMemo = hospitalMemo,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun SleepSession.toFirestore(): FirestoreSleepSession =
        FirestoreSleepSession(
            startHour = start.hour,
            startMinute = start.minute,
            endHour = end.hour,
            endMinute = end.minute
        )

    private fun FirestoreSleepSession.toModel(): SleepSession =
        SleepSession(
            start = SleepTime(startHour, startMinute),
            end = SleepTime(endHour, endMinute)
        )
}
