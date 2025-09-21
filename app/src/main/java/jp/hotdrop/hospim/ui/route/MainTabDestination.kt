package jp.hotdrop.hospim.ui.route

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import jp.hotdrop.hospim.R

sealed interface MainTabDestination {
    val route: String
    @get:StringRes val labelResId: Int
    @get:StringRes val contentDescriptionResId: Int
    val icon: ImageVector

    companion object {
        val all: List<MainTabDestination> =
            listOf(CalendarDestination, GraphDestination, MilestoneDestination, SettingDestination)
    }
}

data object CalendarDestination : MainTabDestination {
    override val route = "calendar"
    override val labelResId = R.string.navigation_calendar
    override val contentDescriptionResId = R.string.navigation_calendar_content_description
    override val icon = Icons.Outlined.CalendarMonth
}

data object GraphDestination : MainTabDestination {
    override val route = "graph"
    override val labelResId = R.string.navigation_graph
    override val contentDescriptionResId = R.string.navigation_graph_content_description
    override val icon = Icons.Outlined.BarChart
}

data object MilestoneDestination : MainTabDestination {
    override val route = "milestone"
    override val labelResId = R.string.navigation_milestone
    override val contentDescriptionResId = R.string.navigation_milestone_content_description
    override val icon = Icons.Outlined.Flag
}

data object SettingDestination : MainTabDestination {
    override val route = "setting"
    override val labelResId = R.string.navigation_setting
    override val contentDescriptionResId = R.string.navigation_setting_content_description
    override val icon = Icons.Outlined.Settings
}