package com.qarmalabs.ridesaretz.driver.data

import com.qarmalabs.ridesaretz.driver.model.ActiveTrip
import com.qarmalabs.ridesaretz.driver.model.DriverProfile
import com.qarmalabs.ridesaretz.driver.model.EarningsSummary
import com.qarmalabs.ridesaretz.driver.model.EarningsTransaction
import com.qarmalabs.ridesaretz.driver.model.GeoPoint
import com.qarmalabs.ridesaretz.driver.model.HistoryItem
import com.qarmalabs.ridesaretz.driver.model.HistoryStatus
import com.qarmalabs.ridesaretz.driver.model.Passenger
import com.qarmalabs.ridesaretz.driver.model.PaymentMethod
import com.qarmalabs.ridesaretz.driver.model.RideRequest
import com.qarmalabs.ridesaretz.driver.model.RideStop
import com.qarmalabs.ridesaretz.driver.model.StopKind
import com.qarmalabs.ridesaretz.driver.model.TripStatus
import com.qarmalabs.ridesaretz.driver.model.TripSummary
import com.qarmalabs.ridesaretz.driver.model.VehicleType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// ---------------------------------------------------------------------------
// FAKE implementations. These simulate the RideShareTZ backend until the real
// API/WS integration exists. INTEGRATION POINT: replace the bindings in
// DriverAppGraph with production implementations — UI code must not change.
// ---------------------------------------------------------------------------

/** INTEGRATION POINT: back with GET /driver/profile + PATCH /driver/availability. */
class FakeDriverRepository : DriverRepository {

    private val _profile = MutableStateFlow(
        DriverProfile(
            id = "DRV-2201",
            fullName = "Dadi Mushi",
            phone = "+255 712 000 220",
            vehicleType = VehicleType.BODA_BODA,
            vehicleRegistration = "T 224 BBA",
            rating = 4.8,
            completedTrips = 1_284,
            isVerified = true,
        )
    )
    override val profile: StateFlow<DriverProfile> = _profile

    private val _isOnline = MutableStateFlow(false)
    override val isOnline: StateFlow<Boolean> = _isOnline

    override suspend fun setOnline(enabled: Boolean): Result<Unit> {
        delay(400) // simulated network latency
        return runCatching {
            check(enabled || true) // backend accepts both transitions in fake
            _isOnline.value = enabled
        }
    }
}

/** INTEGRATION POINT: back with REST + WS dispatch endpoints. */
class FakeRideRepository : RideRepository {

    private val _stagedRequest = MutableStateFlow<RideRequest?>(null)
    override val stagedRequest: StateFlow<RideRequest?> = _stagedRequest

    private val _activeTrip = MutableStateFlow<ActiveTrip?>(null)
    override val activeTrip: StateFlow<ActiveTrip?> = _activeTrip

    private val _history = MutableStateFlow(defaultHistory())
    override val history: StateFlow<List<HistoryItem>> = _history

    private val _earnings = MutableStateFlow(defaultEarnings())
    override val earnings: StateFlow<EarningsSummary> = _earnings

    private val _transactions = MutableStateFlow(defaultTransactions())
    override val transactions: StateFlow<List<EarningsTransaction>> = _transactions

    /** Guards accept/decline/complete/cancel against racing duplicates. */
    private var transitionInProgress = false

    // -- Requests ------------------------------------------------------------

    override fun stageRequest(request: RideRequest) {
        if (_activeTrip.value != null) return // never offer rides while on a trip
        _stagedRequest.value = request
    }

    override fun expireRequest(requestId: String) {
        if (_stagedRequest.value?.id == requestId) {
            _stagedRequest.value = null
        }
    }

    override suspend fun acceptRide(requestId: String): Result<ActiveTrip> {
        if (transitionInProgress) return Result.failure(IllegalStateException("Transition already running"))
        val request = _stagedRequest.value
            ?: return Result.failure(NoSuchElementException("No staged request"))
        if (request.id != requestId) return Result.failure(IllegalArgumentException("Stale request"))
        transitionInProgress = true
        delay(600)
        transitionInProgress = false
        val trip = request.toActiveTrip()
        _stagedRequest.value = null
        _activeTrip.value = trip
        return Result.success(trip)
    }

    override suspend fun declineRide(requestId: String): Result<Unit> {
        if (transitionInProgress) return Result.failure(IllegalStateException("Transition already running"))
        val request = _stagedRequest.value ?: return Result.failure(NoSuchElementException("No staged request"))
        if (request.id != requestId) return Result.failure(IllegalArgumentException("Stale request"))
        transitionInProgress = true
        delay(300)
        transitionInProgress = false
        _stagedRequest.value = null
        return Result.success(Unit)
    }

    // -- Trip state machine ----------------------------------------------------

    override suspend fun markArrivedAtStop(tripId: String): Result<ActiveTrip> =
        updateTrip(tripId) { trip ->
            when (trip.currentStop?.kind) {
                StopKind.PICKUP -> trip.copy(status = TripStatus.ARRIVED_AT_PICKUP)
                StopKind.DROP_OFF -> trip.copy(status = TripStatus.ARRIVED_AT_DROPOFF)
                null -> error("No current stop")
            }
        }

    override suspend fun markPassengerBoarded(tripId: String): Result<ActiveTrip> =
        updateTrip(tripId) { trip ->
            require(trip.status == TripStatus.ARRIVED_AT_PICKUP) { "Invalid status ${trip.status}" }
            advanceToNextStop(trip, servedStopKind = StopKind.PICKUP)
        }

    override suspend fun markPassengerDroppedOff(tripId: String): Result<ActiveTrip> =
        updateTrip(tripId) { trip ->
            require(trip.status == TripStatus.ARRIVED_AT_DROPOFF) { "Invalid status ${trip.status}" }
            advanceToNextStop(trip, servedStopKind = StopKind.DROP_OFF)
        }

    override suspend fun completeTrip(tripId: String): Result<TripSummary> {
        if (transitionInProgress) return Result.failure(IllegalStateException("Transition already running"))
        val trip = _activeTrip.value
            ?: return Result.failure(NoSuchElementException("No active trip"))
        if (trip.id != tripId) return Result.failure(IllegalArgumentException("Stale trip"))
        if (!trip.awaitingCompletionConfirmation) {
            return Result.failure(IllegalStateException("Trip not ready for completion"))
        }
        transitionInProgress = true
        delay(500)
        transitionInProgress = false
        val summary = TripSummary(
            tripId = trip.id,
            reference = trip.reference,
            driverEarnings = trip.estimatedEarnings,
            totalFare = (trip.estimatedEarnings * 100) / 85, // 15% platform cut
            distanceMeters = trip.stops.sumOf { it.fareAllocation ?: 0 } * 2 / 3,
            durationSeconds = trip.stops.size * 12L * 60L,
            passengerCount = trip.passengerCount,
            isPooled = trip.isPooled,
            paymentMethod = trip.paymentMethod,
            completedAtLabel = "Leo",
        )
        _activeTrip.value = null
        recordCompletion(summary)
        return Result.success(summary)
    }

    override suspend fun cancelTrip(tripId: String, reason: String?): Result<Unit> {
        if (transitionInProgress) return Result.failure(IllegalStateException("Transition already running"))
        val trip = _activeTrip.value ?: return Result.failure(NoSuchElementException("No active trip"))
        if (trip.id != tripId) return Result.failure(IllegalArgumentException("Stale trip"))
        transitionInProgress = true
        delay(400)
        transitionInProgress = false
        _activeTrip.value = null
        _history.value = listOf(
            HistoryItem(
                tripId = trip.id,
                reference = trip.reference,
                dateLabel = "Leo",
                timeLabel = "sasa hivi",
                pickupAddress = trip.stops.first().address,
                dropoffAddress = trip.stops.last().address,
                amountTzs = 0,
                status = HistoryStatus.CANCELLED,
                isPooled = trip.isPooled,
                passengerCount = trip.passengerCount,
            )
        ) + _history.value
        return Result.success(Unit)
    }

    override suspend fun loadHistory(): Result<Unit> {
        delay(350)
        return Result.success(Unit)
    }

    override suspend fun loadEarnings(): Result<Unit> {
        delay(350)
        return Result.success(Unit)
    }

    // -- Internals -------------------------------------------------------------

    private inline fun updateTrip(
        tripId: String,
        block: (ActiveTrip) -> ActiveTrip,
    ): Result<ActiveTrip> {
        if (transitionInProgress) return Result.failure(IllegalStateException("Transition already running"))
        val trip = _activeTrip.value ?: return Result.failure(NoSuchElementException("No active trip"))
        if (trip.id != tripId) return Result.failure(IllegalArgumentException("Stale trip"))
        return runCatching {
            transitionInProgress = true
            try {
                val updated = block(trip)
                _activeTrip.value = updated
                updated
            } finally {
                transitionInProgress = false
            }
        }
    }

    /**
     * Core pooled-ride progression. After serving [servedStopKind] at the
     * current index, move to the next stop and pick the correct heading state.
     */
    private fun advanceToNextStop(trip: ActiveTrip, servedStopKind: StopKind): ActiveTrip {
        val nextIndex = trip.currentStopIndex + 1
        if (nextIndex >= trip.totalStops) {
            check(servedStopKind == StopKind.DROP_OFF) { "Cannot finish on a pickup" }
            return trip.copy(currentStopIndex = nextIndex, status = TripStatus.AWAITING_COMPLETION)
        }
        val next = trip.stops[nextIndex]
        val nextStatus = when (next.kind) {
            StopKind.PICKUP -> TripStatus.HEADING_TO_PICKUP
            StopKind.DROP_OFF ->
                if (servedStopKind == StopKind.PICKUP) TripStatus.PASSENGER_ON_BOARD
                else TripStatus.HEADING_TO_DROP_OFF
        }
        return trip.copy(currentStopIndex = nextIndex, status = nextStatus)
    }

    private fun recordCompletion(summary: TripSummary) {
        _earnings.value = _earnings.value.copy(
            todayTzs = _earnings.value.todayTzs + summary.driverEarnings,
            weekTzs = _earnings.value.weekTzs + summary.driverEarnings,
            monthTzs = _earnings.value.monthTzs + summary.driverEarnings,
            tripsToday = _earnings.value.tripsToday + 1,
            tripsTotal = _earnings.value.tripsTotal + 1,
            platformFeesWeekTzs = _earnings.value.platformFeesWeekTzs +
                ((summary.totalFare - summary.driverEarnings).coerceAtLeast(0)),
        )
        _transactions.value = listOf(
            EarningsTransaction(
                id = "txn-${summary.tripId}",
                reference = summary.reference,
                amountTzs = summary.driverEarnings,
                timestampLabel = "Leo • sasa hivi",
                status = com.qarmalabs.ridesaretz.driver.model.TransactionStatus.COMPLETED,
            )
        ) + _transactions.value
        _history.value = listOf(
            HistoryItem(
                tripId = summary.tripId,
                reference = summary.reference,
                dateLabel = summary.completedAtLabel,
                timeLabel = "sasa hivi",
                pickupAddress = "Safari iliyokamilika",
                dropoffAddress = "Safari iliyokamilika",
                amountTzs = summary.driverEarnings,
                status = HistoryStatus.COMPLETED,
                isPooled = summary.isPooled,
                passengerCount = summary.passengerCount,
            )
        ) + _history.value
    }

    private fun RideRequest.toActiveTrip(): ActiveTrip = ActiveTrip(
        id = "trip-$id",
        reference = reference,
        stops = stops.sortedBy { it.order },
        status = TripStatus.HEADING_TO_PICKUP,
        currentStopIndex = 0,
        isPooled = isPooled,
        paymentMethod = PaymentMethod.MOBILE_MONEY,
        estimatedEarnings = estimatedFare,
    )

    // -- Seed data (Dar es Salaam) ----------------------------------------------

    private fun defaultEarnings() = EarningsSummary(
        todayTzs = 45_000,
        weekTzs = 145_000,
        monthTzs = 612_000,
        tripsToday = 8,
        tripsTotal = 1_284,
        platformFeesWeekTzs = 21_750,
    )

    private fun defaultTransactions() = listOf(
        EarningsTransaction("t1", "RST-10291", 8_500, "Leo • 10:42", com.qarmalabs.ridesaretz.driver.model.TransactionStatus.COMPLETED),
        EarningsTransaction("t2", "RST-10288", 6_200, "Leo • 09:15", com.qarmalabs.ridesaretz.driver.model.TransactionStatus.COMPLETED),
        EarningsTransaction("t3", "RST-10276", 11_000, "Jana • 18:03", com.qarmalabs.ridesaretz.driver.model.TransactionStatus.COMPLETED),
        EarningsTransaction("t4", "RST-10271", 5_800, "Jana • 17:20", com.qarmalabs.ridesaretz.driver.model.TransactionStatus.CANCELLED),
    )

    private fun defaultHistory() = listOf(
        HistoryItem("h1", "RST-10291", "Leo", "10:42", "Mbezi Beach", "Posta", 8_500, HistoryStatus.COMPLETED, true, 2),
        HistoryItem("h2", "RST-10288", "Leo", "09:15", "Sinza", "Mwenge", 6_200, HistoryStatus.COMPLETED, false, 1),
        HistoryItem("h3", "RST-10271", "Jana", "17:20", "Mikocheni", "Kariakoo", 0, HistoryStatus.CANCELLED, false, 1),
    )

    companion object {
        /** Builds a realistic pooled Dar-route request for tests/fakes. */
        fun samplePooledRequest(
            id: String = "req-1",
            reference: String = "RST-10300",
            expiresInSeconds: Long = 20,
        ): RideRequest = RideRequest(
            id = id,
            reference = reference,
            passengers = listOf(
                Passenger("p1", "Asha", "+255 7•• ••• 421"),
                Passenger("p2", "Juma", "+255 7•• ••• 907"),
            ),
            stops = listOf(
                RideStop("s1", 0, StopKind.PICKUP, GeoPoint(-6.77, 39.23), "Mbezi Beach", Passenger("p1", "Asha", "+255 7•• ••• 421"), 4_200),
                RideStop("s2", 1, StopKind.PICKUP, GeoPoint(-6.75, 39.25), "Sinza", Passenger("p2", "Juma", "+255 7•• ••• 907"), 4_300),
                RideStop("s3", 2, StopKind.DROP_OFF, GeoPoint(-6.82, 39.28), "Posta", Passenger("p1", "Asha", "+255 7•• ••• 421"), 4_200),
                RideStop("s4", 3, StopKind.DROP_OFF, GeoPoint(-6.79, 39.27), "Mwenge", Passenger("p2", "Juma", "+255 7•• ••• 907"), 4_300),
            ),
            estimatedFare = 8_500,
            estimatedDistanceMeters = 4_200,
            estimatedDurationSeconds = 1_080,
            isPooled = true,
            expiresInSeconds = expiresInSeconds,
        )
    }
}
