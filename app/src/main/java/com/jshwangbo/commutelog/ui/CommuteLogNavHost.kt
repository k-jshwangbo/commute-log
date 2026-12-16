package com.jshwangbo.commutelog.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.ui.car.CarPickerScreen
import com.jshwangbo.commutelog.ui.onboarding.OnboardingScreen
import com.jshwangbo.commutelog.ui.place.PlacePickerScreen
import com.jshwangbo.commutelog.ui.place.PlacePickerViewModel
import com.jshwangbo.commutelog.ui.home.HomeScreen
import com.jshwangbo.commutelog.ui.settings.SettingsScreen
import com.jshwangbo.commutelog.ui.stats.StatsScreen
import com.jshwangbo.commutelog.ui.trips.TripDetailScreen
import com.jshwangbo.commutelog.ui.trips.TripDetailViewModel
import com.jshwangbo.commutelog.ui.trips.TripsScreen

private enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home),
    TRIPS("trips", R.string.nav_trips, Icons.Filled.DateRange),
    STATS("stats", R.string.nav_stats, Icons.Filled.Info),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings),
}

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_CAR_PICKER = "car-picker"
private const val ROUTE_PLACE_PICKER = "place-picker"
private const val ROUTE_TRIP = "trip"

@Composable
fun CommuteLogNavHost(viewModel: MainViewModel = hiltViewModel()) {
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    // 저장된 값을 읽기 전에는 시작 화면을 정할 수 없다.
    val done = onboardingDone ?: return
    // 온보딩을 마친 뒤에는 직접 이동하므로, 시작 화면은 처음 값으로 고정한다.
    val startDestination = remember {
        if (done) TopLevelDestination.HOME.route else ROUTE_ONBOARDING
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentDestination?.route }
    val pickPlace: (PlaceType) -> Unit = { navController.navigate("$ROUTE_PLACE_PICKER/${it.name}") }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy
                                ?.any { it.route == destination.route } == true,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(TopLevelDestination.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(stringResource(destination.labelRes)) },
                        )
                    }
                }
            }
        },
        // 전체 화면(온보딩, 위치 지정 등)은 자체 Scaffold가 시스템 바 여백을 처리한다.
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ROUTE_ONBOARDING) {
                OnboardingScreen(
                    onPickPlace = pickPlace,
                    onFinished = {
                        navController.navigate(TopLevelDestination.HOME.route) {
                            popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }
            composable(TopLevelDestination.HOME.route) {
                TopLevel {
                    HomeScreen(onOpenTrip = { navController.navigate("$ROUTE_TRIP/$it") })
                }
            }
            composable(TopLevelDestination.TRIPS.route) {
                TopLevel {
                    TripsScreen(onOpenTrip = { navController.navigate("$ROUTE_TRIP/$it") })
                }
            }
            composable(
                route = "$ROUTE_TRIP/{${TripDetailViewModel.ARG_TRIP_ID}}",
                arguments = listOf(
                    navArgument(TripDetailViewModel.ARG_TRIP_ID) { type = NavType.LongType },
                ),
            ) {
                TripDetailScreen(onBack = { navController.popBackStack() })
            }
            composable(TopLevelDestination.STATS.route) { TopLevel { StatsScreen() } }
            composable(TopLevelDestination.SETTINGS.route) {
                TopLevel {
                    SettingsScreen(
                        onPickCar = { navController.navigate(ROUTE_CAR_PICKER) },
                        onPickPlace = pickPlace,
                    )
                }
            }
            composable(ROUTE_CAR_PICKER) {
                CarPickerScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = "$ROUTE_PLACE_PICKER/{${PlacePickerViewModel.ARG_TYPE}}",
                arguments = listOf(
                    navArgument(PlacePickerViewModel.ARG_TYPE) { type = NavType.StringType },
                ),
            ) {
                PlacePickerScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}

/** 하단 탭 화면은 상태 표시줄 여백만 직접 띄운다. */
@Composable
private fun TopLevel(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().statusBarsPadding()) { content() }
}
