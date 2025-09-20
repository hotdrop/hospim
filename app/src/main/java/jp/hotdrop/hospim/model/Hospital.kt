package jp.hotdrop.hospim.model

data class Hospital(
    val id: Int,
    val name: String,
    val note: String?,
    val color: String
) {
    init {
        require(color.matches(COLOR_PATTERN)) { "Hospital color must match #AARRGGBB format." }
    }

    companion object {
        private val COLOR_PATTERN = Regex("#([A-Fa-f0-9]{8})")
    }
}
