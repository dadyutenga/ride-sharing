package com.qarmalabs.ridesaretz.driver.preview

import com.qarmalabs.ridesaretz.driver.dashboard.DashboardState
import com.qarmalabs.ridesaretz.driver.model.ActiveTrip
import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.DriverLocation
import com.qarmalabs.ridesaretz.driver.model.DriverProfile
import com.qarmalabs.ridesaretz.driver.model.EarningsSummary
import com.qarmalabs.ridesaretz.driver.model.GeoPoint
import com.qarmalabs.ridesaretz.driver.model.HistoryItem
import com.qarmalabs.ridesaretz.driver.model.HistoryStatus
import com.qarmalabs.ridesaretz.driver.model.PaymentMethod
import com.qarmalabs.ridesaretz.driver.model.TripStatus
import com.qarmalabs.ridesaretz.driver.model.TripSummary
import com.qarmalabs.ridesaretz.driver.model.VehicleType
import com.qarmalabs.ridesaretz.driver.data.FakeRideRepository

/**
 * Deterministic sample data for @Preview composables.
 * Preview-only — never used by production code paths.
 */
object PreviewData {

    val driverProfile = DriverProfile(
        id = "DRV-2201",
        fullName = "Dadi Mushi",
        phone = "+255 712 000 220",
        vehicleType = VehicleType.BODA_BODA,
        vehicleRegistration = "T 224 BBA",
        rating = 4.8,
        completedTrips = 1_284,
        isVerified = true,
    )

    fun dashboard(
        online: Boolean = false,
        connected: Boolean = online,
        withLocation: Boolean = online,
    ): DashboardState = DashboardState(
        driverName = "Dadi",
        driverInitials = "DM",
        vehicleLabel = "pikipiki",
        isOnline = online,
        connectionState = if (connected) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED,
        locationPermission = com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus.GRANTED,
        location = if (withLocation) {
            DriverLocation(GeoPoint(-6.7923, 39.2083), bearingDegrees = 90f, speedKmh = 24f)
        } else {
            null
        },
        todayEarningsTzs = 45_000,
        tripsToday = 8,
        rating = 4.8,
        onlineSeconds = 19_200, // 5h 20m
    )

    val rideRequest = FakeRideRepository.samplePooledRequest()

    /** Pooled trip at an arbitrary state-machine position for previews. */
    fun trip(
        status: TripStatus = TripStatus.HEADING_TO_PICKUP,
        currentStopIndex: Int = 0,
    ): ActiveTrip {
        val request = rideRequest
        return ActiveTrip(
            id = "trip-req-1",
            reference = request.reference,
            stops = request.stops.sortedBy { it.order },
            status = status,
            currentStopIndex = currentStopIndex,
            isPooled = true,
            paymentMethod = PaymentMethod.MOBILE_MONEY,
            estimatedEarnings = request.estimatedFare,
        )
    }

    val tripSummary = TripSummary(
        tripId = "trip-req-1",
        reference = "RST-10300",
        driverEarnings = 12_500,
        totalFare = 14_700,
        distanceMeters = 18_400,
        durationSeconds = 42 * 60,
        passengerCount = 3,
        isPooled = true,
        paymentMethod = PaymentMethod.MOBILE_MONEY,
        completedAtLabel = "Leo",
    )

    val historyItems = listOf(
        HistoryItem("h1", "RST-10291", "Leo", "10:42", "Mbezi Beach", "Posta", 8_500, HistoryStatus.COMPLETED, true, 2),
        HistoryItem("h2", "RST-10288", "Leo", "09:15", "Sinza", "Mwenge", 6_200, HistoryStatus.COMPLETED, false, 1),
        HistoryItem("h3", "RST-10271", "Jana", "17:20", "Mikocheni", "Kariakoo", 0, HistoryStatus.CANCELLED, false, 1),
    )

    /** Pre-built history UI state for previews. */
    val historyState: com.qarmalabs.ridesaretz.driver.history.HistoryUiState
        get() = com.qarmalabs.ridesaretz.driver.history.HistoryUiState(
            isLoading = false,
            items = historyItems,
        )

    val earningsSummary = EarningsSummary(
        todayTzs = 45_000,
        weekTzs = 145_000,
        monthTzs = 612_000,
        tripsToday = 8,
        tripsTotal = 1_284,
        platformFeesWeekTzs = 21_750,
    )
}
