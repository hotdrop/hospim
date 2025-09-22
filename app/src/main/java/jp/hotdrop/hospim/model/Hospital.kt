package jp.hotdrop.hospim.model

import androidx.compose.ui.graphics.Color
import jp.hotdrop.hospim.ui.theme.HospitalColorBlue
import jp.hotdrop.hospim.ui.theme.HospitalColorGreen
import jp.hotdrop.hospim.ui.theme.HospitalColorPurple
import jp.hotdrop.hospim.ui.theme.HospitalColorRed
import jp.hotdrop.hospim.ui.theme.HospitalColorYellow

data class Hospital(
    val id: Int,
    val name: String,
    val note: String?,
    val color: HospitalColor
)

enum class HospitalColor(val wire: String) {
    Blue("blue"),
    Green("green"),
    Red("red"),
    Yellow("yellow"),
    Purple("purple");

    companion object {
        fun fromWire(value: String): HospitalColor =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown color: $value")
    }
}

fun HospitalColor.toComposeColor(): Color = when (this) {
    HospitalColor.Blue -> HospitalColorBlue
    HospitalColor.Green -> HospitalColorGreen
    HospitalColor.Red -> HospitalColorRed
    HospitalColor.Yellow -> HospitalColorYellow
    HospitalColor.Purple -> HospitalColorPurple
}
