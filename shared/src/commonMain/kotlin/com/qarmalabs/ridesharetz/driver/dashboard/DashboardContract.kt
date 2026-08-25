package com.qarmalabs.ridesaretz.driver.dashboard

import com.qarmalabs.ridesaretz.driver.core.MviEffect
import com.qarmalabs.ridesaretz.driver.core.MviIntent
import com.qarmalabs.ridesaretz.driver.core.MviState
import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.DriverLocation
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus

data class DashboardState(
    val driverName: String = "",
    val driverInitials: String = "",
    val vehicleLabel: String = "",
    val isOnline: Boolean = false,
    /** True while an online/offline transition is being confirmed with the backend. */
    val isTogglingAvailability: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val locationPermission: LocationPermissionStatus = LocationPermissionStatus.UNKNOWN,
    val location: DriverLocation? = null,
    val todayEarningsTzs: Long = 0,
    val tripsToday: Int = 0,
    val rating: Double = 0.0,
    /** Seconds spent online this session. */
    val onlineSeconds: Long = 0,
    val isLoadingStats: Boolean = false,
    val errorMessage: String? = null,
) : MviState {
    val isConnectedToDispatch: Boolean get() = connectionState == ConnectionState.CONNECTED
}

sealed interface DashboardIntent : MviIntent {
    data object Load : DashboardIntent
    data object ToggleAvailability : DashboardIntent
    data object RetryConnection : DashboardIntent
    data object DismissError : DashboardIntent
}

sealed interface DashboardEffect : MviEffect {
    data class OpenIncomingRequest(val requestId: String) : DashboardEffect
    data class OpenActiveTrip(val tripId: String) : DashboardEffect
}
