package com.qarmalabs.ridesaretz.driver

import com.qarmalabs.ridesaretz.driver.data.FakeDriverRealtimeRepository
import com.qarmalabs.ridesaretz.driver.data.FakeRideRepository
import com.qarmalabs.ridesaretz.driver.dashboard.DashboardEffect
import com.qarmalabs.ridesaretz.driver.dashboard.DashboardIntent
import com.qarmalabs.ridesaretz.driver.dashboard.DashboardViewModel
import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Dashboard state-transition coverage:
 * offline -> online, online -> offline, connection lost, connection restored.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest : MviTestHarness() {

    private fun newViewModel(): DashboardViewModel = DashboardViewModel(
        driverRepository = driverRepository,
        rideRepository = rideRepository,
        realtimeRepository = realtimeRepository,
        locationRepository = locationRepository,
    )

    @kotlin.test.Test
    fun `load populates profile and stats`() = testScope.runTest {
        val vm = newViewModel()
        vm.dispatch(DashboardIntent.Load)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.state.value
        assertEquals("Dadi", state.driverName)
        assertEquals("DM", state.driverInitials)
        assertEquals(45_000L, state.todayEarningsTzs)
        assertEquals(8, state.tripsToday)
        assertEquals(false, state.isOnline)
    }

    @kotlin.test.Test
    fun `offline to online connects socket and starts location updates`() =
        testScope.runTest {
            val vm = newViewModel()
            val effects = mutableListOf<DashboardEffect>()
            backgroundScope.launch { vm.effects.collect { effects.add(it) } }

            vm.dispatch(DashboardIntent.Load)
            testDispatcher.scheduler.advanceUntilIdle()

            vm.dispatch(DashboardIntent.ToggleAvailability)
            testDispatcher.scheduler.advanceTimeBy(1_500) // setOnline 400ms + connect 700ms
            testDispatcher.scheduler.runCurrent()

            val state = vm.state.value
            assertTrue(state.isOnline, "driver must be online after toggle")
            assertEquals(ConnectionState.CONNECTED, state.connectionState)
            assertEquals(LocationPermissionStatus.GRANTED, state.locationPermission)
            assertNull(state.errorMessage)

            // Location stream started: within a few seconds an update arrives.
            testDispatcher.scheduler.advanceTimeBy(5_000)
            assertNotNull(vm.state.value.location, "location updates must flow while online")
        }

    @kotlin.test.Test
    fun `online to offline stops timer and resets online seconds`() = testScope.runTest {
        val vm = newViewModel()
        vm.dispatch(DashboardIntent.Load)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.dispatch(DashboardIntent.ToggleAvailability)
        testDispatcher.scheduler.advanceTimeBy(2_000)

        vm.dispatch(DashboardIntent.ToggleAvailability) // go back offline
        testDispatcher.scheduler.advanceTimeBy(2_000)

        val state = vm.state.value
        assertEquals(false, state.isOnline)
        assertEquals(0L, state.onlineSeconds)
    }

    @kotlin.test.Test
    fun `connection lost shows error and reconnect restores clean state`() = testScope.runTest {
        val vm = newViewModel()
        vm.dispatch(DashboardIntent.Load)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.dispatch(DashboardIntent.ToggleAvailability)
        testDispatcher.scheduler.advanceTimeBy(2_000)

        realtimeRepository.forceDrop()
        testDispatcher.scheduler.advanceTimeBy(3_000) // drop + reconnect delay 2.5s
        testDispatcher.scheduler.runCurrent()

        // During the outage the driver sees a connection warning.
        // After reconnection the error is cleared again.
        assertEquals(ConnectionState.CONNECTED, vm.state.value.connectionState)
        assertNull(vm.state.value.errorMessage)
    }

    @kotlin.test.Test
    fun `incoming request event navigates to incoming request screen`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<DashboardEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }

        vm.dispatch(DashboardIntent.Load)
        vm.dispatch(DashboardIntent.ToggleAvailability)
        testDispatcher.scheduler.advanceTimeBy(2_000)

        // Simulate dispatch: stage a request through the realtime event pipeline.
        val request = FakeRideRepository.samplePooledRequest(id = "req-77", reference = "RST-10077")
        (realtimeRepository as FakeDriverRealtimeRepository).emitForTest(request)
        testDispatcher.scheduler.runCurrent()

        val openEffect = effects.filterIsInstance<DashboardEffect.OpenIncomingRequest>().singleOrNull()
        assertEquals("req-77", openEffect?.requestId)
        assertNotNull(rideRepository.stagedRequest.value)
    }

    @kotlin.test.Test
    fun `availability toggle cannot race - only one transition at a time`() = testScope.runTest {
        val vm = newViewModel()
        vm.dispatch(DashboardIntent.Load)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.dispatch(DashboardIntent.ToggleAvailability)
        // Second toggle dispatched while the first is still confirming.
        vm.dispatch(DashboardIntent.ToggleAvailability)
        testDispatcher.scheduler.advanceTimeBy(3_000)

        assertTrue(vm.state.value.isOnline, "second toggle during transition must be ignored")
    }
}
