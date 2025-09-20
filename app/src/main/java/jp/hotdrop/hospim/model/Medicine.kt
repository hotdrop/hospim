package jp.hotdrop.hospim.model

data class Medicine(
    val id: Int,
    val name: String,
    val note: String?,
    val isActive: Boolean
)
