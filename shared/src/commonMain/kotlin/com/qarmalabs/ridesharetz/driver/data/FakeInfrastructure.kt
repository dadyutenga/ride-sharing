package com.qarmalabs.ridesaretz.driver.data

import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.DriverEvent
import com.qarmalabs.ridesaretz.driver.model.GeoPoint
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus
import com.qarmalabs.ridesaretz.driver.model.Passenger
import com.qarmalabs.ridesaretz.driver.model.RideRequest
import com.qarmalabs.ridesaretz.driver.model.RideStop
import com.qarmalabs.ridesaretz.driver.model.StopKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * FAKE realtime channel. Simulates the dispatch WebSocket:
 * connect -> ConnectionEstablished, availability-gated ride requests,
 * simulated flaky network with automatic reconnection.
 *
 * INTEGRATION POINT: replace with a real WS client (e.g. Ktor websockets).
 */
class FakeDriverRealtimeRepository(
    private val rideRepository: FakeRideRepository,
    externalScope: CoroutineScope? = null,
) : DriverRealtimeRepository {

    /** Injectable for tests; production uses Default dispatcher. */
    private val scope = externalScope ?: CoroutineScope(SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState

    private val _events = MutableSharedFlow<DriverEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<DriverEvent> = _events

    private var connectJob: Job? = null
    private var requestLoopJob: Job? = null

    @kotlin.concurrent.Volatile
    private var isAvailable = false

    override suspend fun connect() {
        if (_connectionState.value == ConnectionState.CONNECTED ||
            _connectionState.value == ConnectionState.CONNECTING
        ) {
            return // single-connection guarantee: repeated connects are no-ops
        }
        connectJob?.cancel()
        connectJob = scope.launch {
            _connectionState.value = ConnectionState.CONNECTING
            delay(700)
            _connectionState.value = ConnectionState.CONNECTED
            _events.emit(DriverEvent.ConnectionEstablished)
            if (isAvailable) startRequestLoop()
            simulateFlakiness()
        }
    }

    /** Simulated network drop + auto reconnect (common on TZ mobile networks). */
    private suspend fun simulateFlakiness() {
        delay(Random.nextLong(45_000, 90_000))
        if (connectJob?.isCancelled == true) return
        requestLoopJob?.cancel()
        _connectionState.value = ConnectionState.DISCONNECTED
        _events.emit(DriverEvent.ConnectionLost)
        delay(2_500)
        if (!isAvailable && !isConnected()) return
        connect()
    }

    /** Test hook: inject a ride request through the same event pipeline as production. */
    suspend fun emitForTest(request: com.qarmalabs.ridesaretz.driver.model.RideRequest) {
        _events.emit(DriverEvent.RideRequestReceived(request))
    }

    /** Test hook: deterministic connection drop + automatic reconnect. */
    suspend fun forceDrop() {
        requestLoopJob?.cancel()
        requestLoopJob = null
        _connectionState.value = ConnectionState.DISCONNECTED
        _events.emit(DriverEvent.ConnectionLost)
        delay(2_500)
        connect()
    }

    private fun isConnected(): Boolean =
        _connectionState.value != ConnectionState.DISCONNECTED

    override suspend fun disconnect() {
        requestLoopJob?.cancel()
        requestLoopJob = null
        connectJob?.cancelAndJoin()
        connectJob = null
        isAvailable = false
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAvailability(online: Boolean) {
        isAvailable = online
        if (online) {
            if (_connectionState.value == ConnectionState.CONNECTED) {
                startRequestLoop()
            }
        } else {
            requestLoopJob?.cancel()
            requestLoopJob = null
        }
    }

    private fun startRequestLoop() {
        if (requestLoopJob?.isActive == true) return // never two loops
        requestLoopJob = scope.launch {
            while (true) {
                delay(6_000)
                val tripActive = rideRepository.activeTrip.value != null
                val requestPending = rideRepository.stagedRequest.value != null
                if (!_availableForNewWork(isAvailable, tripActive, requestPending)) continue
                _events.emit(DriverEvent.RideRequestReceived(generateRequest()))
                delay(24_000) // spacing between offers
            }
        }
    }

    private fun _availableForNewWork(available: Boolean, tripActive: Boolean, pending: Boolean): Boolean =
        available && !tripActive && !pending &&
            _connectionState.value == ConnectionState.CONNECTED

    // -- Dar es Salaam sample generator ---------------------------------------

    private val places = listOf(
        "Mbezi Beach", "Sinza", "Posta", "Mwenge", "Kariakoo",
        "Mikocheni", "Tegeta", "Ubungo", "Kimara", "Magomeni",
    )
    private val passengerNames = listOf("Asha", "Juma", "Neema", "Baraka", "Zawadi", "Emmanuel", "Fatuma", "Joseph")

    private var requestCounter = 10_300

    private fun generateRequest(): RideRequest {
        val idNumber = ++requestCounter
        val pooled = Random.nextBoolean()
        val firstPickup = places[Random.nextInt(places.size)]
        val destination = places[Random.nextInt(places.size)].let { if (it == firstPickup) "Posta" else it }

        val stops = mutableListOf<RideStop>()
        stops += RideStop(
            id = "s-$idNumber-a", order = 0, kind = StopKind.PICKUP,
            location = GeoPoint(-6.77, 39.23), address = firstPickup,
            passenger = Passenger("p1", passengerNames[Random.nextInt(passengerNames.size)], "+255 7•• ••• 421"),
            fareAllocation = 4_200,
        )
        if (pooled) {
            stops += RideStop(
                id = "s-$idNumber-b", order = 1, kind = StopKind.PICKUP,
                location = GeoPoint(-6.75, 39.25), address = "Sinza",
                passenger = Passenger("p2", passengerNames[Random.nextInt(passengerNames.size)], "+255 7•• ••• 907"),
                fareAllocation = 4_300,
            )
        }
        stops += RideStop(
            id = "s-$idNumber-c",
            order = stops.size.toLong().toInt(),
            kind = StopKind.DROP_OFF,
            location = GeoPoint(-6.82, 39.28),
            address = destination,
            passenger = stops.first().passenger,
            fareAllocation = 4_200,
        )
        if (pooled) {
            stops += RideStop(
                id = "s-$idNumber-d",
                order = stops.size,
                kind = StopKind.DROP_OFF,
                location = GeoPoint(-6.79, 39.27),
                address = "Mwenge",
                passenger = stops[1].passenger,
                fareAllocation = 4_300,
            )
        }

        return RideRequest(
            id = "req-$idNumber",
            reference = "RST-$idNumber",
            passengers = stops.mapNotNull { it.passenger }.distinctBy { it.id },
            stops = stops.sortedBy { it.order },
            estimatedFare = 8_500,
            estimatedDistanceMeters = 4_200,
            estimatedDurationSeconds = 1_080,
            isPooled = pooled,
            expiresInSeconds = 20,
        )
    }
}

/** FAKE location source. INTEGRATION POINT: platform GPS (Android FusedLocation / CoreLocation). */
class FakeLocationRepository(
    externalScope: CoroutineScope? = null,
) : LocationRepository {

    /** Injectable for tests; production uses Default dispatcher. */
    private val scope = externalScope ?: CoroutineScope(SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)

    private val _permissionStatus = MutableStateFlow(LocationPermissionStatus.GRANTED)
    override val permissionStatus: StateFlow<LocationPermissionStatus> = _permissionStatus

    private val _locationUpdates = MutableSharedFlow<com.qarmalabs.ridesaretz.driver.model.DriverLocation>(extraBufferCapacity = 16)
    override val locationUpdates: SharedFlow<com.qarmalabs.ridesaretz.driver.model.DriverLocation> = _locationUpdates

    private var updatesJob: Job? = null

    override fun startUpdates() {
        if (updatesJob?.isActive == true) return // one collector only
        updatesJob = scope.launch {
            var lat = -6.7923
            var lng = 39.2083
            while (true) {
                lat += Random.nextDouble(-0.0015, 0.0015)
                lng += Random.nextDouble(-0.0015, 0.0015)
                _locationUpdates.emit(
                    com.qarmalabs.ridesaretz.driver.model.DriverLocation(
                        point = GeoPoint(lat, lng),
                        bearingDegrees = Random.nextFloat() * 360f,
                        speedKmh = Random.nextFloat() * 35f + 5f,
                    )
                )
                delay(2_000)
            }
        }
    }

    override fun stopUpdates() {
        updatesJob?.cancel()
        updatesJob = null
    }

    override suspend fun refreshPermissionStatus() {
        // INTEGRATION POINT: query real OS permission state.
        _permissionStatus.value = LocationPermissionStatus.GRANTED
    }
}
