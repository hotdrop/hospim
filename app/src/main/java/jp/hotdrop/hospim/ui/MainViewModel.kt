package jp.hotdrop.hospim.ui

import androidx.annotation.StringRes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import jp.hotdrop.hospim.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class MainViewModel @Inject constructor() : BaseViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun onDestinationSelected(route: String) {
        _uiState.update { state ->
            if (state.selectedRoute == route) state else state.copy(selectedRoute = route)
        }
    }

    fun onDestinationChanged(route: String?) {
        val normalizedRoute = route ?: MainRouteConstants.CALENDAR_ROUTE
        if (_uiState.value.selectedRoute != normalizedRoute) {
            _uiState.update { it.copy(selectedRoute = normalizedRoute) }
        }
    }
}

data class MainUiState(
    val destinations: List<MainTabDestination> = MainTabDestination.entries.toList(),
    val selectedRoute: String = MainRouteConstants.CALENDAR_ROUTE
)

enum class MainTabDestination(
    val route: String,
    @field:StringRes val labelResId: Int,
    @field:StringRes val contentDescriptionResId: Int
) {
    Calendar(
        route = MainRouteConstants.CALENDAR_ROUTE,
        labelResId = R.string.navigation_calendar,
        contentDescriptionResId = R.string.navigation_calendar_content_description
    ),
    Graph(
        route = MainRouteConstants.GRAPH_ROUTE,
        labelResId = R.string.navigation_graph,
        contentDescriptionResId = R.string.navigation_graph_content_description
    ),
    Milestone(
        route = MainRouteConstants.MILESTONE_ROUTE,
        labelResId = R.string.navigation_milestone,
        contentDescriptionResId = R.string.navigation_milestone_content_description
    ),
    Setting(
        route = MainRouteConstants.SETTING_ROUTE,
        labelResId = R.string.navigation_setting,
        contentDescriptionResId = R.string.navigation_setting_content_description
    )
}

object MainRouteConstants {
    const val CALENDAR_ROUTE = "calendar"
    const val GRAPH_ROUTE = "graph"
    const val MILESTONE_ROUTE = "milestone"
    const val SETTING_ROUTE = "setting"
}
