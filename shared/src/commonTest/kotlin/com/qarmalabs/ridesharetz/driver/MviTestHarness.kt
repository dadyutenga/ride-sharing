package com.qarmalabs.ridesaretz.driver

import com.qarmalabs.ridesaretz.driver.data.FakeDriverRepository
import com.qarmalabs.ridesaretz.driver.data.FakeDriverRealtimeRepository
import com.qarmalabs.ridesaretz.driver.data.FakeLocationRepository
import com.qarmalabs.ridesaretz.driver.data.FakeRideRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * Shared harness for MVI ViewModel tests: virtual-time Main dispatcher and
 * test-scoped fakes so all coroutines share one virtual clock.
 */
open class MviTestHarness {

    val testScope = TestScope()
    val testDispatcher = StandardTestDispatcher(testScope.testScheduler)

    lateinit var driverRepository: FakeDriverRepository
    lateinit var rideRepository: FakeRideRepository
    lateinit var realtimeRepository: FakeDriverRealtimeRepository
    lateinit var locationRepository: FakeLocationRepository

    @BeforeTest
    fun setUpHarness() {
        Dispatchers.setMain(testDispatcher)
        driverRepository = FakeDriverRepository()
        rideRepository = FakeRideRepository()
        realtimeRepository = FakeDriverRealtimeRepository(
            rideRepository,
            externalScope = CoroutineScope(SupervisorJob() + testDispatcher),
        )
        locationRepository = FakeLocationRepository(
            externalScope = CoroutineScope(SupervisorJob() + testDispatcher),
        )
    }

    @AfterTest
    fun tearDownHarness() {
        Dispatchers.resetMain()
    }
}
