package jp.hotdrop.hospim.repository.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Reusable
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.model.SleepSession
import jp.hotdrop.hospim.model.SleepTime
import jp.hotdrop.hospim.repository.remote.entities.FirestoreDailyRecord
import jp.hotdrop.hospim.repository.remote.entities.FirestoreSleepSession
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

@Reusable
class DailyRecordRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun fetchAll(lastSyncedDate: Instant? = null): List<DailyRecord> {
        val baseQuery = firestore.collection(FirestoreDailyRecord.COLLECTION)
            .orderBy(FirestoreDailyRecord.FIELD_UPDATED_AT)

        val query = lastSyncedDate?.let { syncedDate ->
            baseQuery.startAfter(syncedDate.toTimestamp())
        } ?: baseQuery

        val snapshot = query.get().await()
        return snapshot.documents.mapNotNull { document ->
            document.data?.let { raw ->
                raw.toFirestoreDailyRecordOrNull()?.toModel()
            }
        }
    }

    suspend fun save(record: DailyRecord) {
        val collection = firestore.collection(FirestoreDailyRecord.COLLECTION)
        collection.document(record.date.toString())
            .set(record.toFirestore().toDocument())
            .await()
    }

    private fun Map<String, Any?>.toFirestoreDailyRecordOrNull(): FirestoreDailyRecord? {
        val date = (this[FirestoreDailyRecord.FIELD_DATE] as? String)?.let { value ->
            runCatching { LocalDate.parse(value) }.getOrNull()
        } ?: return null

        val sleepSessions = (this[FirestoreDailyRecord.FIELD_SLEEP_SESSIONS] as? List<*>)
            ?.mapNotNull { item -> item.toFirestoreSleepSessionOrNull() }
            ?: emptyList()

        val medications = (this[FirestoreDailyRecord.FIELD_MEDICATIONS] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?: emptyList()

        val createdAt = this[FirestoreDailyRecord.FIELD_CREATED_AT].toInstantOrNull() ?: return null
        val updatedAt = this[FirestoreDailyRecord.FIELD_UPDATED_AT].toInstantOrNull() ?: return null

        return FirestoreDailyRecord(
            date = date,
            sleepSessions = sleepSessions,
            medications = medications,
            takeSleepingPill = this[FirestoreDailyRecord.FIELD_SLEEPING_PILL] as? Boolean ?: false,
            takeABath = this[FirestoreDailyRecord.FIELD_TAKE_A_BATH] as? Boolean ?: false,
            hospitalMemo = this[FirestoreDailyRecord.FIELD_HOSPITAL_MEMO] as? String,
            note = this[FirestoreDailyRecord.FIELD_NOTE] as? String,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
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

    private fun FirestoreDailyRecord.toDocument(): Map<String, Any?> = mapOf(
        FirestoreDailyRecord.FIELD_DATE to date.toString(),
        FirestoreDailyRecord.FIELD_SLEEP_SESSIONS to sleepSessions.map { it.toDocument() },
        FirestoreDailyRecord.FIELD_MEDICATIONS to medications,
        FirestoreDailyRecord.FIELD_SLEEPING_PILL to takeSleepingPill,
        FirestoreDailyRecord.FIELD_TAKE_A_BATH to takeABath,
        FirestoreDailyRecord.FIELD_HOSPITAL_MEMO to hospitalMemo,
        FirestoreDailyRecord.FIELD_NOTE to note,
        FirestoreDailyRecord.FIELD_CREATED_AT to createdAt.toTimestamp(),
        FirestoreDailyRecord.FIELD_UPDATED_AT to updatedAt.toTimestamp()
    )

    private fun FirestoreSleepSession.toDocument(): Map<String, Any> = mapOf(
        FIELD_START_HOUR to startHour,
        FIELD_START_MINUTE to startMinute,
        FIELD_END_HOUR to endHour,
        FIELD_END_MINUTE to endMinute
    )

    private fun Any?.toFirestoreSleepSessionOrNull(): FirestoreSleepSession? {
        val values = this as? Map<*, *> ?: return null
        val startHour = (values[FIELD_START_HOUR] as? Number)?.toInt() ?: return null
        val startMinute = (values[FIELD_START_MINUTE] as? Number)?.toInt() ?: return null
        val endHour = (values[FIELD_END_HOUR] as? Number)?.toInt() ?: return null
        val endMinute = (values[FIELD_END_MINUTE] as? Number)?.toInt() ?: return null

        return FirestoreSleepSession(
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute
        )
    }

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

    private fun Any?.toInstantOrNull(): Instant? = when (this) {
        is Timestamp -> Instant.ofEpochSecond(seconds, nanoseconds.toLong())
        is java.util.Date -> toInstant()
        else -> null
    }

    private fun Instant.toTimestamp(): Timestamp = Timestamp(epochSecond, nano)

    private companion object {
        const val FIELD_START_HOUR = "startHour"
        const val FIELD_START_MINUTE = "startMinute"
        const val FIELD_END_HOUR = "endHour"
        const val FIELD_END_MINUTE = "endMinute"
    }
}
