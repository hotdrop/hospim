package jp.hotdrop.hospim.ui.route

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import jp.hotdrop.hospim.ui.calendar.CalendarScreen
import jp.hotdrop.hospim.ui.graph.GraphScreen
import jp.hotdrop.hospim.ui.hospital.HospitalScreen
import jp.hotdrop.hospim.ui.medicine.MedicineScreen
import jp.hotdrop.hospim.ui.milestone.MilestoneScreen
import jp.hotdrop.hospim.ui.dailyrecord.DailyRecordNavArgs
import jp.hotdrop.hospim.ui.dailyrecord.DailyRecordScreen
import jp.hotdrop.hospim.ui.setting.SettingScreen
import jp.hotdrop.hospim.ui.setting.SettingViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect

@Composable
fun MainRoute() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val shouldShowBottomBar = currentDestination?.route != DailyRecordRoutePattern

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (shouldShowBottomBar) {
                NavigationBar(modifier = Modifier.testTag("BottomNavigation")) {
                    MainTabDestination.all.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.contentDescriptionResId)
                                )
                            },
                            label = { Text(text = stringResource(destination.labelResId)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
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
private fun MainNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = CalendarDestination.route,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
    ) {
        composable(CalendarDestination.route) {
            CalendarScreen(
                onEditRecord = { date ->
                    navController.navigate("$DailyRecordRoute/${date}")
                }
            )
        }
        composable(GraphDestination.route) { GraphScreen() }
        composable(MilestoneDestination.route) {
            MilestoneScreen(
                onNavigateToDailyRecord = { date ->
                    navController.navigate("$DailyRecordRoute/$date")
                }
            )
        }
        composable(SettingDestination.route) { backStackEntry ->
            val viewModel: SettingViewModel = hiltViewModel(backStackEntry)
            val medicineUpdated by backStackEntry.savedStateHandle
                .getStateFlow(MEDICINE_UPDATED_RESULT_KEY, false)
                .collectAsStateWithLifecycle()
            val hospitalUpdated by backStackEntry.savedStateHandle
                .getStateFlow(HOSPITAL_UPDATED_RESULT_KEY, false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(medicineUpdated, hospitalUpdated) {
                if (medicineUpdated || hospitalUpdated) {
                    viewModel.refreshMasterCounts()
                    if (medicineUpdated) {
                        backStackEntry.savedStateHandle[MEDICINE_UPDATED_RESULT_KEY] = false
                    }
                    if (hospitalUpdated) {
                        backStackEntry.savedStateHandle[HOSPITAL_UPDATED_RESULT_KEY] = false
                    }
                }
            }

            SettingScreen(
                onNavigateToMedicine = {
                    navController.navigate(MedicineRoute)
                },
                onNavigateToHospital = {
                    navController.navigate(HospitalRoute)
                },
                viewModel = viewModel
            )
        }
        composable(MedicineRoute) {
            MedicineScreen(
                onNavigateUp = { hasChanges ->
                    if (hasChanges) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            MEDICINE_UPDATED_RESULT_KEY,
                            true
                        )
                    }
                    navController.popBackStack()
                }
            )
        }
        composable(HospitalRoute) {
            HospitalScreen(
                onNavigateUp = { hasChanges ->
                    if (hasChanges) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            HOSPITAL_UPDATED_RESULT_KEY,
                            true
                        )
                    }
                    navController.popBackStack()
                }
            )
        }
        composable(
            route = DailyRecordRoutePattern,
            arguments = listOf(navArgument(DailyRecordNavArgs.Date) { type = NavType.StringType })
        ) {
            DailyRecordScreen(
                onNavigateUp = { navController.popBackStack() },
                onSaved = {
                    navController.popBackStack()
                }
            )
        }
    }
}

private const val MedicineRoute = "setting/medicine"
private const val HospitalRoute = "setting/hospital"
private const val MEDICINE_UPDATED_RESULT_KEY = "medicineUpdated"
private const val HOSPITAL_UPDATED_RESULT_KEY = "hospitalUpdated"
private const val DailyRecordRoute = "dailyRecord"
private const val DailyRecordRoutePattern = "$DailyRecordRoute/{${DailyRecordNavArgs.Date}}"
