package jp.hotdrop.hospim.repository.remote.entities

data class FirestoreHospital(
    val id: Int,
    val name: String,
    val note: String?,
    val color: String  // wireが入る
) {
    companion object {
        const val COLLECTION = "hospitals"
        const val FIELD_NAME = "name"
        const val FIELD_NOTE = "note"
        const val FIELD_COLOR = "color"
    }
}
