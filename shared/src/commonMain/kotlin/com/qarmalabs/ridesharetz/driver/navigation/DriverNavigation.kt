package com.qarmalabs.ridesaretz.driver.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.qarmalabs.ridesaretz.driver.dashboard.DashboardScreen
import com.qarmalabs.ridesaretz.driver.dashboard.DashboardViewModel
import com.qarmalabs.ridesaretz.driver.earnings.EarningsScreen
import com.qarmalabs.ridesaretz.driver.earnings.EarningsViewModel
import com.qarmalabs.ridesaretz.driver.history.HistoryScreen
import com.qarmalabs.ridesaretz.driver.history.HistoryViewModel
import com.qarmalabs.ridesaretz.driver.onboarding.OnboardingScreen
import com.qarmalabs.ridesaretz.driver.onboarding.OnboardingViewModel
import com.qarmalabs.ridesaretz.driver.profile.ProfileScreen
import com.qarmalabs.ridesaretz.driver.profile.ProfileViewModel
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestScreen
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestViewModel
import com.qarmalabs.ridesaretz.driver.settings.SettingsScreen
import com.qarmalabs.ridesaretz.driver.settings.SettingsViewModel
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripScreen
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripViewModel

/** Route constants — single source of truth for the driver navigation graph. */
object DriverRoutes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val EARNINGS = "earnings"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    /** Bottom-bar tabs; request/trip are fullscreen overlays without tabs. */
    val TABS = listOf(DASHBOARD, EARNINGS, HISTORY, PROFILE, SETTINGS)

    fun incomingRequest(requestId: String) = "request/$requestId"
    fun activeTrip(tripId: String) = "trip/$tripId"
}

@Composable
fun DriverAppRoot() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = DriverRoutes.ONBOARDING,
    ) {
        composable(DriverRoutes.ONBOARDING) {
            OnboardingScreen(
                viewModel = OnboardingViewModel(),
                onNavigateToDashboard = {
                    navController.navigate(DriverRoutes.DASHBOARD) {
                        popUpTo(DriverRoutes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        // Main tab container (dashboard + static screens share the bottom bar).
        composable(DriverRoutes.DASHBOARD) {
            MainTabs(navController, initialTab = DriverRoutes.DASHBOARD)
        }
        composable(DriverRoutes.EARNINGS) {
            MainTabs(navController, initialTab = DriverRoutes.EARNINGS)
        }
        composable(DriverRoutes.HISTORY) {
            MainTabs(navController, initialTab = DriverRoutes.HISTORY)
        }
        composable(DriverRoutes.PROFILE) {
            MainTabs(navController, initialTab = DriverRoutes.PROFILE)
        }
        composable(DriverRoutes.SETTINGS) {
            MainTabs(navController, initialTab = DriverRoutes.SETTINGS)
        }

        composable(
            route = "request/{requestId}",
            arguments = listOf(navArgument("requestId") { type = NavType.StringType }),
        ) { entry ->
            val requestId = entry.arguments?.getString("requestId").orEmpty()
            IncomingRequestScreen(
                viewModel = IncomingRequestViewModel(),
                requestId = requestId,
                onNavigateToActiveTrip = { tripId ->
                    navigateToActiveTrip(navController, tripId)
                },
                onCloseToDashboard = { navController.popBackStack() },
            )
        }

        composable(
            route = "trip/{tripId}",
            arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { entry ->
            val tripId = entry.arguments?.getString("tripId").orEmpty()
            ActiveTripScreen(
                viewModel = ActiveTripViewModel(),
                tripId = tripId,
                onCloseToDashboard = { backToDashboard(navController) },
            )
        }
    }
}

@Composable
private fun MainTabs(navController: NavHostController, initialTab: String) {
    Column(Modifier.background(RSColor.Background)) {
        Row(Modifier.weight(1f)) {
            when (initialTab) {
                DriverRoutes.DASHBOARD -> {
                    DashboardScreen(
                        viewModel = DashboardViewModel(),
                        onOpenIncomingRequest = { requestId ->
                            navController.navigate(DriverRoutes.incomingRequest(requestId)) {
                                launchSingleTop = true // no duplicate request screens
                            }
                        },
                        onOpenActiveTrip = { tripId: String ->
                            navigateToActiveTrip(navController, tripId)
                        },
                    )
                }
                DriverRoutes.EARNINGS -> EarningsScreen(viewModel = EarningsViewModel())
                DriverRoutes.HISTORY -> HistoryScreen(viewModel = HistoryViewModel())
                DriverRoutes.PROFILE -> ProfileScreen(viewModel = ProfileViewModel())
                DriverRoutes.SETTINGS -> SettingsScreen(
                    viewModel = SettingsViewModel(),
                    onLoggedOut = {
                        navController.navigate(DriverRoutes.ONBOARDING) {
                            popUpTo(0) { inclusive = true } // clear entire stack
                        }
                    },
                )
            }
        }
        BottomBar(navController)
    }
}

/** Guarded navigation to the active trip: only reachable with a real trip id. */
private fun navigateToActiveTrip(navController: NavHostController, tripId: String) {
    if (tripId.isBlank()) return
    navController.navigate(DriverRoutes.activeTrip(tripId)) {
        // Request screen is never part of the back stack after acceptance.
        popUpTo(DriverRoutes.DASHBOARD)
        launchSingleTop = true
    }
}

private fun backToDashboard(navController: NavHostController) {
    navController.popBackStack(DriverRoutes.DASHBOARD, inclusive = false)
}

@Composable
private fun BottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RSColor.Surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DriverRoutes.TABS.forEach { route ->
            val selected = currentRoute == route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        if (!selected) {
                            navController.navigate(route) {
                                popUpTo(DriverRoutes.DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                    .padding(vertical = RSSpacing.M),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tabLabel(route),
                    style = RSType.Pill.copy(
                        color = if (selected) RSColor.Primary else RSColor.TextSecondary,
                    ),
                )
            }
        }
    }
}

private fun tabLabel(route: String): String = when (route) {
    DriverRoutes.DASHBOARD -> "Nyumbani"
    DriverRoutes.EARNINGS -> "Mapato"
    DriverRoutes.HISTORY -> "Historia"
    DriverRoutes.PROFILE -> "Wasifu"
    DriverRoutes.SETTINGS -> "Mipangilio"
    else -> route
}
