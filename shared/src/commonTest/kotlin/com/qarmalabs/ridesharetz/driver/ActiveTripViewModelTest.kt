package com.qarmalabs.ridesaretz.driver

import com.qarmalabs.ridesaretz.driver.data.FakeRideRepository
import com.qarmalabs.ridesaretz.driver.model.StopKind
import com.qarmalabs.ridesaretz.driver.model.TripStatus
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripEffect
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripIntent
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripState
import com.qarmalabs.ridesaretz.driver.trip.ActiveTripViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pooled-trip state machine coverage:
 * accepted -> heading to pickup -> arrived -> boarded -> next stops -> completed,
 * plus cancellation and duplicate-completion guards.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ActiveTripViewModelTest : MviTestHarness() {

    /** Accepts the pooled sample request so a 4-stop pooled trip exists. */
    private suspend fun createPooledTrip(): String {
        rideRepository.stageRequest(FakeRideRepository.samplePooledRequest())
        val trip = rideRepository.acceptRide("req-1").getOrThrow()
        return trip.id
    }

    @Test
    fun `accepted trip starts heading to first pickup`() = testScope.runTest {
        val tripId = createPooledTrip()
        val vm = newViewModel()
        vm.dispatch(ActiveTripIntent.Load(tripId))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(TripStatus.HEADING_TO_PICKUP, state.trip.status)
        assertEquals("Mbezi Beach", state.trip.currentStop?.address)
        assertEquals(StopKind.PICKUP, state.trip.currentStop?.kind)
        assertEquals(4, state.trip.totalStops)
        assertTrue(state.trip.isPooled)
    }

    @Test
    fun `pooled stop progression walks the full machine`() = testScope.runTest {
        val tripId = createPooledTrip()
        val vm = newViewModel()
        vm.dispatch(ActiveTripIntent.Load(tripId))
        testDispatcher.scheduler.advanceUntilIdle()

        // Stop 1: pickup Asha at Mbezi Beach.
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        var state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(TripStatus.ARRIVED_AT_PICKUP, state.trip.status)

        vm.dispatch(ActiveTripIntent.BoardedPressed); advance()
        state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(TripStatus.HEADING_TO_PICKUP, state.trip.status) // next is another pickup (pool)
        assertEquals("Sinza", state.trip.currentStop?.address)

        // Stop 2: pickup Juma at Sinza.
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        assertEquals(TripStatus.ARRIVED_AT_PICKUP, activeStatus(vm))
        vm.dispatch(ActiveTripIntent.BoardedPressed); advance()
        state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(
            TripStatus.PASSENGER_ON_BOARD,
            state.trip.status,
            "after last pickup the driver heads to drop-offs with passengers on board",
        )

        // Stop 3: drop off Asha at Posta.
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        assertEquals(TripStatus.ARRIVED_AT_DROPOFF, activeStatus(vm))
        vm.dispatch(ActiveTripIntent.DroppedOffPressed); advance()
        state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(TripStatus.HEADING_TO_DROP_OFF, state.trip.status)

        // Stop 4: final drop-off -> awaiting completion confirmation.
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        assertEquals(TripStatus.ARRIVED_AT_DROPOFF, activeStatus(vm))
        vm.dispatch(ActiveTripIntent.DroppedOffPressed); advance()
        state = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertEquals(TripStatus.AWAITING_COMPLETION, state.trip.status)
        assertEquals(0, state.trip.remainingStops.size)

        // Invalid transition attempts are ignored by the repository.
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        assertEquals(TripStatus.AWAITING_COMPLETION, activeStatus(vm))
    }

    @Test
    fun `completion requires confirmation and cannot happen twice`() = testScope.runTest {
        val tripId = createPooledTrip()
        val vm = newViewModel()
        val effects = mutableListOf<ActiveTripEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        vm.dispatch(ActiveTripIntent.Load(tripId))
        testDispatcher.scheduler.advanceUntilIdle()

        runAllStops(vm)

        // CompleteRequested arms the dialog only; nothing completes yet.
        vm.dispatch(ActiveTripIntent.CompleteRequested); advance()
        val armed = assertIs<ActiveTripState.TripActive>(vm.state.value)
        assertTrue(armed.showCompleteConfirmation)
        assertNotNull(rideRepository.activeTrip.value)

        vm.dispatch(ActiveTripIntent.CompleteConfirmed); advance()

        val completed = assertIs<ActiveTripState.Completed>(vm.state.value)
        assertEquals("RST-10300", completed.summary.reference)
        assertNull(rideRepository.activeTrip.value)

        // Earnings and history were updated exactly once.
        assertEquals(45_000L + 8_500L, rideRepository.earnings.value.todayTzs)

        // Duplicate completion attempt changes nothing.
        vm.dispatch(ActiveTripIntent.CompleteConfirmed); advance()
        assertIs<ActiveTripState.Completed>(vm.state.value)
        assertEquals(53_500L, rideRepository.earnings.value.todayTzs)
    }

    @Test
    fun `cancel removes trip and records history`() = testScope.runTest {
        val tripId = createPooledTrip()
        val vm = newViewModel()
        val effects = mutableListOf<ActiveTripEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        vm.dispatch(ActiveTripIntent.Load(tripId))
        testDispatcher.scheduler.advanceUntilIdle()

        vm.dispatch(ActiveTripIntent.CancelPressed); advance()

        assertNull(rideRepository.activeTrip.value)
        assertIs<ActiveTripEffect.CloseToDashboard>(effects.last())
        val cancelled = rideRepository.history.value.first()
        assertEquals(tripId, cancelled.tripId)
        assertEquals(com.qarmalabs.ridesaretz.driver.model.HistoryStatus.CANCELLED, cancelled.status)
    }

    @Test
    fun `loading an unknown trip id shows empty and closes`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<ActiveTripEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }

        vm.dispatch(ActiveTripIntent.Load("ghost-trip"))
        testDispatcher.scheduler.advanceTimeBy(1_000)

        assertIs<ActiveTripState.NoActiveTrip>(vm.state.value)
        assertIs<ActiveTripEffect.CloseToDashboard>(effects.last())
    }

    // -- helpers -------------------------------------------------------------

    private fun newViewModel(): ActiveTripViewModel =
        ActiveTripViewModel(rideRepository = rideRepository)

    private fun advance() {
        testDispatcher.scheduler.advanceTimeBy(2_000)
        testDispatcher.scheduler.runCurrent()
    }

    private fun activeStatus(vm: ActiveTripViewModel): TripStatus {
        val state = vm.state.value
        return assertIs<ActiveTripState.TripActive>(state).trip.status
    }

    private suspend fun runAllStops(vm: ActiveTripViewModel) {
        // Deterministic walk through the sample's 4-stop pooled sequence.
        repeat(2) { // two pickups
            vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
            vm.dispatch(ActiveTripIntent.BoardedPressed); advance()
        }
        repeat(1) { // first drop-off
            vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
            vm.dispatch(ActiveTripIntent.DroppedOffPressed); advance()
        }
        // second drop-off
        vm.dispatch(ActiveTripIntent.ArrivePressed); advance()
        vm.dispatch(ActiveTripIntent.DroppedOffPressed); advance()
    }
}
