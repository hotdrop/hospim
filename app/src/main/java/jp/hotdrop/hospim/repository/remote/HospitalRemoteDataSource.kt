package jp.hotdrop.hospim.repository.remote

import android.util.Log
import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.Hospital
import jp.hotdrop.hospim.model.HospitalColor
import jp.hotdrop.hospim.repository.remote.entities.FirestoreHospital

@Reusable
class HospitalRemoteDataSource @Inject constructor(
    // TODO Firestore の依存を追加する
) {
    suspend fun fetchAll(): List<Hospital> {
        // TODO Firestore からの取得を実装する
        Log.d("デバッグ", "Firestoreからデータをすべて取得する")
        return emptyList()
    }

    suspend fun fetch(id: Int): Hospital? {
        // TODO Firestore からの単体取得を実装する
        Log.d("デバッグ", "Firestoreからid=$id のデータをすべて取得する")
        return null
    }

    suspend fun save(hospital: Hospital) {
        // TODO Firestore への保存を実装する
        Log.d("デバッグ", "Firestoreにデータを保存する")
    }

    private fun Hospital.toFirestore(): FirestoreHospital =
        FirestoreHospital(
            id = id,
            name = name,
            note = note,
            color = color.wire
        )

    private fun FirestoreHospital.toModel(): Hospital =
        Hospital(
            id = id,
            name = name,
            note = note,
            color = HospitalColor.fromWire(color)
        )
}
