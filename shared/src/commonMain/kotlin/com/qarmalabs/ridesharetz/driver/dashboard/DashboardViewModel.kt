package com.qarmalabs.ridesaretz.driver.dashboard

import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.core.MviViewModel
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.DriverEvent
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Dashboard MVI ViewModel.
 *
 * OWNS the lifecycle of:
 * - the realtime (WebSocket) connection,
 * - the location update stream,
 * - the online-time ticker.
 *
 * Streams are launched once in [init]/[goOnline] and cancelled symmetrically —
 * never from recomposition. Compose only collects [state] and dispatches intents.
 */
class DashboardViewModel(
    private val driverRepository: com.qarmalabs.ridesaretz.driver.data.DriverRepository = DriverAppGraph.driverRepository,
    private val rideRepository: com.qarmalabs.ridesaretz.driver.data.RideRepository = DriverAppGraph.rideRepository,
    private val realtimeRepository: com.qarmalabs.ridesaretz.driver.data.DriverRealtimeRepository = DriverAppGraph.realtimeRepository,
    private val locationRepository: com.qarmalabs.ridesaretz.driver.data.LocationRepository = DriverAppGraph.locationRepository,
) : MviViewModel<DashboardState, DashboardIntent, DashboardEffect>(
    initialState = DashboardState(isLoadingStats = true),
) {

    private var onlineTimerJob: Job? = null
    private var navigatedToTripForTripId: String? = null

    init {
        // Single collection point for dispatch events for the whole app session.
        viewModelScope.launch {
            realtimeRepository.events.collect { event -> handleRealtimeEvent(event) }
        }
        viewModelScope.launch {
            realtimeRepository.connectionState.collect { connection ->
                setState { copy(connectionState = connection) }
            }
        }
        viewModelScope.launch {
            locationRepository.permissionStatus.collect { status ->
                setState { copy(locationPermission = status) }
            }
        }
        // Only one location collector exists; started/stopped with availability.
        viewModelScope.launch {
            locationRepository.locationUpdates.collect { location ->
                setState { copy(location = location) }
            }
        }
        // Resume support: if an active trip already exists (process restart),
        // surface it exactly once per trip id.
        viewModelScope.launch {
            rideRepository.activeTrip.collect { trip ->
                if (trip != null && navigatedToTripForTripId != trip.id) {
                    navigatedToTripForTripId = trip.id
                    emitEffect(DashboardEffect.OpenActiveTrip(trip.id))
                } else if (trip == null && navigatedToTripForTripId != null) {
                    navigatedToTripForTripId = null
                    refreshStats()
                }
            }
        }
    }

    override suspend fun handleIntent(intent: DashboardIntent) {
        when (intent) {
            DashboardIntent.Load -> load()
            DashboardIntent.ToggleAvailability -> toggleAvailability()
            DashboardIntent.RetryConnection -> retryConnection()
            DashboardIntent.DismissError -> setState { copy(errorMessage = null) }
        }
    }

    private suspend fun load() {
        val profile = driverRepository.profile.value
        setState {
            copy(
                driverName = profile.fullName.split(" ").first(),
                driverInitials = profile.initials,
                vehicleLabel = profile.vehicleType.name.lowercase().replace("_", " "),
                rating = profile.rating,
            )
        }
        refreshStats()
    }

    private suspend fun refreshStats() {
        setState { copy(isLoadingStats = true) }
        runCatching { rideRepository.loadEarnings() }
            .onFailure { setState { copy(errorMessage = "Imeshindikana kupata takwimu") } }
        val earnings = rideRepository.earnings.value
        setState {
            copy(
                isLoadingStats = false,
                todayEarningsTzs = earnings.todayTzs,
                tripsToday = earnings.tripsToday,
            )
        }
    }

    private suspend fun toggleAvailability() {
        if (currentState.isTogglingAvailability) return // race guard: single transition at a time
        val target = !currentState.isOnline
        setState { copy(isTogglingAvailability = true) }

        driverRepository.setOnline(target)
            .onSuccess {
                realtimeRepository.setAvailability(target)
                if (target) {
                    goOnline()
                } else {
                    goOffline()
                }
            }
            .onFailure {
                // Backend rejected / network failed: driver stays offline-of-record.
                setState {
                    copy(
                        isOnline = false,
                        isTogglingAvailability = false,
                        errorMessage = "Imeshindikana kubadilisha hali. Jaribu tena.",
                    )
                }
            }
    }

    private suspend fun goOnline() {
        when (currentState.locationPermission) {
            LocationPermissionStatus.GRANTED -> locationRepository.startUpdates()
            else -> locationRepository.refreshPermissionStatus()
        }
        realtimeRepository.connect() // no-op when already connected (single connection)
        startOnlineTimer()
        setState { copy(isOnline = true, isTogglingAvailability = false) }
    }

    private fun goOffline() {
        onlineTimerJob?.cancel()
        onlineTimerJob = null
        locationRepository.stopUpdates()
        setState { copy(isOnline = false, isTogglingAvailability = false, onlineSeconds = 0) }
        // Keep the socket alive but marked unavailable; backend stops offering rides.
    }

    private suspend fun retryConnection() {
        if (!currentState.isOnline) return
        setState { copy(connectionState = ConnectionState.CONNECTING) }
        realtimeRepository.connect()
    }

    private fun startOnlineTimer() {
        if (onlineTimerJob?.isActive == true) return
        onlineTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                setState { copy(onlineSeconds = onlineSeconds + 1) }
            }
        }
    }

    private suspend fun handleRealtimeEvent(event: DriverEvent) {
        when (event) {
            is DriverEvent.RideRequestReceived -> {
                rideRepository.stageRequest(event.request)
                setState { copy(errorMessage = null) }
                emitEffect(DashboardEffect.OpenIncomingRequest(event.request.id))
            }
            DriverEvent.ConnectionEstablished -> setState { copy(errorMessage = null) } // recovered
            DriverEvent.ConnectionLost -> {
                setState {
                    copy(
                        errorMessage = if (isOnline) {
                            "Muunganisho umepotea. Inajaribu kuunganisha tena..."
                        } else {
                            errorMessage
                        },
                    )
                }
            }
            is DriverEvent.TripUpdated, is DriverEvent.TripCancelled -> Unit // trip screen owns these
        }
    }
}
