package jp.hotdrop.hospim.repository.remote

import com.google.firebase.firestore.FirebaseFirestore
import dagger.Reusable
import jp.hotdrop.hospim.model.Medicine
import jp.hotdrop.hospim.repository.remote.entities.FirestoreMedicine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@Reusable
class MedicineRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun fetchAll(): List<Medicine> {
        val snapshot = firestore.collection(FirestoreMedicine.COLLECTION).get().await()
        return snapshot.documents.mapNotNull { document ->
            document.toFirestoreMedicineOrNull()?.toModel()
        }.sortedBy { it.id }
    }

    suspend fun save(medicine: Medicine) {
        require(medicine.id > 0) { "Firestoreに保存するには正のIDが必要です" }

        firestore.collection(FirestoreMedicine.COLLECTION)
            .document(medicine.id.toString())
            .set(medicine.toFirestore().toDocument())
            .await()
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

    private fun FirestoreMedicine.toDocument(): Map<String, Any?> = mapOf(
        FirestoreMedicine.FIELD_NAME to name,
        FirestoreMedicine.FIELD_NOTE to note,
        FirestoreMedicine.FIELD_IS_ACTIVE to isActive
    )

    private fun com.google.firebase.firestore.DocumentSnapshot.toFirestoreMedicineOrNull(): FirestoreMedicine? {
        val rawId = runCatching { id.toInt() }.getOrNull() ?: return null
        val name = getString(FirestoreMedicine.FIELD_NAME) ?: return null
        val note = getString(FirestoreMedicine.FIELD_NOTE)
        val isActive = getBoolean(FirestoreMedicine.FIELD_IS_ACTIVE) ?: false

        return FirestoreMedicine(
            id = rawId,
            name = name,
            note = note,
            isActive = isActive
        )
    }
}
