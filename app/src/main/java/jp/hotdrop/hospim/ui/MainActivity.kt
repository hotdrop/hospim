package jp.hotdrop.hospim.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import jp.hotdrop.hospim.ui.MainRouteConstants.CALENDAR_ROUTE
import jp.hotdrop.hospim.ui.MainRouteConstants.GRAPH_ROUTE
import jp.hotdrop.hospim.ui.MainRouteConstants.MILESTONE_ROUTE
import jp.hotdrop.hospim.ui.MainRouteConstants.SETTING_ROUTE
import jp.hotdrop.hospim.ui.calendar.CalendarScreen
import jp.hotdrop.hospim.ui.graph.GraphScreen
import jp.hotdrop.hospim.ui.milestone.MilestoneScreen
import jp.hotdrop.hospim.ui.setting.SettingScreen
import jp.hotdrop.hospim.ui.theme.HospimTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HospimTheme {
                MainRoute()
            }
        }
    }
}

@Composable
fun MainRoute(
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    LaunchedEffect(navController) {
        snapshotFlow { navController.currentBackStackEntry?.destination?.route }
            .distinctUntilChanged()
            .collectLatest { route ->
                viewModel.onDestinationChanged(route)
            }
    }

    MainScreen(
        uiState = uiState,
        onDestinationSelected = { destination ->
            if (destination.route != navController.currentDestination?.route) {
                viewModel.onDestinationSelected(destination.route)
                navController.navigate(destination.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    ) { contentPadding ->
        MainNavHost(
            navController = navController,
            contentPadding = contentPadding
        )
    }
}

@Composable
private fun MainScreen(
    uiState: MainUiState,
    onDestinationSelected: (MainTabDestination) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        bottomBar = {
            if (uiState.destinations.isNotEmpty()) {
                NavigationBar(modifier = Modifier.testTag("BottomNavigation")) {
                    uiState.destinations.forEach { destination ->
                        val selected = uiState.selectedRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onDestinationSelected(destination) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon(),
                                    contentDescription = stringResource(destination.contentDescriptionResId)
                                )
                            },
                            label = { Text(text = stringResource(destination.labelResId)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        content(innerPadding)
    }
}

@Composable
private fun MainNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = CALENDAR_ROUTE,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
    ) {
        composable(CALENDAR_ROUTE) {
            CalendarScreen()
        }
        composable(GRAPH_ROUTE) {
            GraphScreen()
        }
        composable(MILESTONE_ROUTE) {
            MilestoneScreen()
        }
        composable(SETTING_ROUTE) {
            SettingScreen()
        }
    }
}

private fun MainTabDestination.icon(): ImageVector = when (this) {
    MainTabDestination.Calendar -> Icons.Outlined.CalendarMonth
    MainTabDestination.Graph -> Icons.Outlined.BarChart
    MainTabDestination.Milestone -> Icons.Outlined.Flag
    MainTabDestination.Setting -> Icons.Outlined.Settings
}

@Preview(showBackground = true)
@Composable
private fun CalendarSelectedPreview() {
    HospimTheme {
        MainScreen(
            uiState = MainUiState(selectedRoute = CALENDAR_ROUTE),
            onDestinationSelected = {},
            // contentを自分で書くのはおかしいのでは・・・
            content = { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Calendar preview")
                }
            }
        )
    }
}