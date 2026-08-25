package com.qarmalabs.ridesaretz.driver.model

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

data class Passenger(
    val id: String,
    val name: String,
    /** Masked number for display, e.g. "+255 7•• ••• 421". Full numbers never reach the UI. */
    val maskedPhone: String,
)

enum class StopKind {
    PICKUP,
    DROP_OFF,
}

/**
 * A single stop on a (possibly pooled) ride.
 * Stop ordering comes from the backend — the app must not assume a fixed sequence.
 */
data class RideStop(
    val id: String,
    /** Backend-provided visit order, 0-based. */
    val order: Int,
    val kind: StopKind,
    val location: GeoPoint,
    val address: String,
    /** Null on stops not yet assigned / non-pooled single-passenger flows. */
    val passenger: Passenger? = null,
    /** Driver earnings allocated to this stop in TZS. Null until priced. */
    val fareAllocation: Long? = null,
)

/**
 * Incoming ride request. May be pooled with multiple passengers and stops.
 * [estimatedFare] is the DRIVER's estimated earnings for the whole ride.
 */
data class RideRequest(
    val id: String,
    val reference: String,
    val passengers: List<Passenger>,
    /** Ordered by [RideStop.order]. */
    val stops: List<RideStop>,
    val estimatedFare: Long,
    val estimatedDistanceMeters: Long,
    val estimatedDurationSeconds: Long,
    val isPooled: Boolean,
    /** Initial validity window communicated by the backend, in seconds. */
    val expiresInSeconds: Long,
)
