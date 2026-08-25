package com.qarmalabs.ridesaretz.driver.data

import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.DriverEvent
import com.qarmalabs.ridesaretz.driver.model.DriverLocation
import com.qarmalabs.ridesaretz.driver.model.DriverProfile
import com.qarmalabs.ridesaretz.driver.model.EarningsSummary
import com.qarmalabs.ridesaretz.driver.model.EarningsTransaction
import com.qarmalabs.ridesaretz.driver.model.HistoryItem
import com.qarmalabs.ridesaretz.driver.model.HistoryFilter
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus
import com.qarmalabs.ridesaretz.driver.model.RideRequest
import com.qarmalabs.ridesaretz.driver.model.TripSummary
import kotlinx.coroutines.flow.StateFlow

/** Driver identity, vehicle and availability. */
interface DriverRepository {
    val profile: StateFlow<DriverProfile>
    val isOnline: StateFlow<Boolean>

    /** Persists availability with the backend. Fails on network errors. */
    suspend fun setOnline(enabled: Boolean): Result<Unit>
}

/**
 * Ride lifecycle: staged incoming requests, the single active trip,
 * history and earnings.
 */
interface RideRepository {
    /** Request currently offered to this driver (null = none). */
    val stagedRequest: StateFlow<RideRequest?>

    /** The one and only active trip (null = none). Enforces "single active trip". */
    val activeTrip: StateFlow<com.qarmalabs.ridesaretz.driver.model.ActiveTrip?>

    val history: StateFlow<List<HistoryItem>>
    val earnings: StateFlow<EarningsSummary>
    val transactions: StateFlow<List<EarningsTransaction>>

    fun stageRequest(request: RideRequest)
    fun expireRequest(requestId: String)

    suspend fun acceptRide(requestId: String): Result<com.qarmalabs.ridesaretz.driver.model.ActiveTrip>
    suspend fun declineRide(requestId: String): Result<Unit>

    /** Trip state-machine transitions; each validates current status server-side. */
    suspend fun markArrivedAtStop(tripId: String): Result<com.qarmalabs.ridesaretz.driver.model.ActiveTrip>
    suspend fun markPassengerBoarded(tripId: String): Result<com.qarmalabs.ridesaretz.driver.model.ActiveTrip>
    suspend fun markPassengerDroppedOff(tripId: String): Result<com.qarmalabs.ridesaretz.driver.model.ActiveTrip>
    suspend fun completeTrip(tripId: String): Result<TripSummary>
    suspend fun cancelTrip(tripId: String, reason: String?): Result<Unit>

    suspend fun loadHistory(): Result<Unit>
    suspend fun loadEarnings(): Result<Unit>

    companion object {
        fun filterHistory(items: List<HistoryItem>, filter: HistoryFilter): List<HistoryItem> =
            when (filter) {
                HistoryFilter.ALL -> items
                HistoryFilter.COMPLETED -> items.filter { it.status == com.qarmalabs.ridesaretz.driver.model.HistoryStatus.COMPLETED }
                HistoryFilter.CANCELLED -> items.filter { it.status == com.qarmalabs.ridesaretz.driver.model.HistoryStatus.CANCELLED }
            }
    }
}

/**
 * Real-time channel to the RideShareTZ dispatch backend.
 * Implementations must guarantee a single underlying connection:
 * repeated [connect] calls while connected are no-ops.
 */
interface DriverRealtimeRepository {
    val connectionState: StateFlow<ConnectionState>

    /** Hot stream of dispatch events. Emits nothing until [connect] succeeds. */
    val events: kotlinx.coroutines.flow.SharedFlow<DriverEvent>

    suspend fun connect()
    suspend fun disconnect()

    /** Tells the backend whether this driver accepts new requests. */
    suspend fun setAvailability(online: Boolean)
}

/** Driver location tracking; implementations own GPS/platform specifics. */
interface LocationRepository {
    val permissionStatus: StateFlow<LocationPermissionStatus>
    val locationUpdates: kotlinx.coroutines.flow.SharedFlow<DriverLocation>

    fun startUpdates()
    fun stopUpdates()
    suspend fun refreshPermissionStatus()
}
