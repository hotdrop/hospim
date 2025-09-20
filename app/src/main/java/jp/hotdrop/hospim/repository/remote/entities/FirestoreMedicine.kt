package jp.hotdrop.hospim.repository.remote.entities

data class FirestoreMedicine(
    val id: Int,
    val name: String,
    val note: String?,
    val isActive: Boolean
) {
    companion object {
        const val COLLECTION = "medicines"
        const val FIELD_NAME = "name"
        const val FIELD_NOTE = "note"
        const val FIELD_IS_ACTIVE = "isActive"
    }
}
