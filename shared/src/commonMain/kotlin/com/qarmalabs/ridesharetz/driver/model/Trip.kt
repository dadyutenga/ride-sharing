package com.qarmalabs.ridesaretz.driver.model

/**
 * Trip state machine. Transitions are validated by the repository (backend
 * authority); the UI only renders the current status and offers valid actions.
 *
 * HEADING_TO_PICKUP -> ARRIVED_AT_PICKUP -> PASSENGER_ON_BOARD
 *   -> (HEADING_TO_PICKUP | HEADING_TO_DROP_OFF)* -> ARRIVED_AT_DROPOFF
 *   -> AWAITING_COMPLETION -> COMPLETED
 * Any pre-completion state -> CANCELLED.
 */
enum class TripStatus {
    HEADING_TO_PICKUP,
    ARRIVED_AT_PICKUP,
    PASSENGER_ON_BOARD,
    HEADING_TO_DROP_OFF,
    ARRIVED_AT_DROPOFF,
    AWAITING_COMPLETION,
    COMPLETED,
    CANCELLED,
}

enum class PaymentMethod {
    CASH,
    MOBILE_MONEY,
    CARD,
}

/**
 * A trip in progress. Supports pooled rides: [stops] is backend-ordered and may
 * interleave pickups and drop-offs of several passengers.
 */
data class ActiveTrip(
    val id: String,
    val reference: String,
    /** Backend-ordered by [RideStop.order]. Includes already-visited stops. */
    val stops: List<RideStop>,
    val status: TripStatus,
    /** Index into [stops] of the stop currently being served. */
    val currentStopIndex: Int = 0,
    val isPooled: Boolean,
    val paymentMethod: PaymentMethod,
    /** Driver earnings estimate for the whole trip in TZS. */
    val estimatedEarnings: Long,
) {
    val totalStops: Int get() = stops.size
    val completedStops: List<RideStop> get() = stops.take(currentStopIndex)
    val currentStop: RideStop? get() = stops.getOrNull(currentStopIndex)
    val remainingStops: List<RideStop> get() = stops.drop(currentStopIndex + 1)
    val passengerCount: Int
        get() = stops.mapNotNull { it.passenger?.id }.distinct().size

    /** True when the current stop is a pickup the driver has arrived at. */
    val waitingForBoarding: Boolean
        get() = status == TripStatus.ARRIVED_AT_PICKUP

    /** True when the driver can complete the trip (final stop served). */
    val awaitingCompletionConfirmation: Boolean
        get() = status == TripStatus.AWAITING_COMPLETION
}

data class TripSummary(
    val tripId: String,
    val reference: String,
    val driverEarnings: Long,
    val totalFare: Long,
    val distanceMeters: Long,
    val durationSeconds: Long,
    val passengerCount: Int,
    val isPooled: Boolean,
    val paymentMethod: PaymentMethod,
    val completedAtLabel: String,
)
