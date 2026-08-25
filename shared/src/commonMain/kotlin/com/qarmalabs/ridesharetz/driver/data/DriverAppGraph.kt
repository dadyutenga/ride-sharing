package com.qarmalabs.ridesaretz.driver.data

/**
 * Composition root (poor-man's service locator). The project has no DI
 * framework; when one is introduced, only this file changes.
 *
 * INTEGRATION POINT: swap Fake* bindings for production implementations.
 */
object DriverAppGraph {
    val driverRepository: DriverRepository = FakeDriverRepository()
    val rideRepository: RideRepository = FakeRideRepository()
    val realtimeRepository: DriverRealtimeRepository =
        FakeDriverRealtimeRepository(rideRepository as FakeRideRepository)
    val locationRepository: LocationRepository = FakeLocationRepository()
}
