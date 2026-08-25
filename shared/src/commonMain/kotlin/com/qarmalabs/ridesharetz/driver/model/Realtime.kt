package com.qarmalabs.ridesaretz.driver.model

/** WebSocket / realtime channel state as seen by the driver app. */
enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

sealed interface DriverEvent {
    data object ConnectionEstablished : DriverEvent
    data object ConnectionLost : DriverEvent
    data class RideRequestReceived(val request: RideRequest) : DriverEvent
    data class TripUpdated(val trip: ActiveTrip) : DriverEvent
    data class TripCancelled(val tripId: String, val reason: String?) : DriverEvent
}

/** Location permission state; the dashboard must react to every variant. */
enum class LocationPermissionStatus {
    UNKNOWN,
    GRANTED,
    DENIED,
    LOCATION_SERVICES_DISABLED,
}

data class DriverLocation(
    val point: GeoPoint,
    /** Degrees clockwise from true north. */
    val bearingDegrees: Float,
    val speedKmh: Float,
)
