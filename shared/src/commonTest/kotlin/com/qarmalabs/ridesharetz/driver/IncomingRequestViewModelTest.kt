package com.qarmalabs.ridesaretz.driver

import com.qarmalabs.ridesaretz.driver.data.FakeRideRepository
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestEffect
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestIntent
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestState
import com.qarmalabs.ridesaretz.driver.request.IncomingRequestViewModel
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
 * Incoming-request lifecycle: receive, accept, decline, expire,
 * accept-after-expiry, double-accept.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IncomingRequestViewModelTest : MviTestHarness() {

    private fun newViewModel(): IncomingRequestViewModel =
        IncomingRequestViewModel(rideRepository = rideRepository)

    private suspend fun stageAndLoad(vm: IncomingRequestViewModel, requestId: String = "req-1") {
        rideRepository.stageRequest(FakeRideRepository.samplePooledRequest(id = requestId))
        vm.dispatch(IncomingRequestIntent.Load(requestId))
        testDispatcher.scheduler.runCurrent()
    }

    @Test
    fun `request received shows countdown and details`() = testScope.runTest {
        val vm = newViewModel()
        stageAndLoad(vm)

        val state = assertIs<IncomingRequestState.RequestReceived>(vm.state.value)
        assertEquals(20L, state.secondsRemaining)
        assertEquals(true, state.request.isPooled)
        assertEquals(4, state.request.stops.size)
        assertEquals("Asha", state.request.passengers.first().name)
    }

    @Test
    fun `stale or missing request closes back to dashboard`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }

        vm.dispatch(IncomingRequestIntent.Load("does-not-exist"))
        testDispatcher.scheduler.runCurrent()

        assertIs<IncomingRequestEffect.CloseToDashboard>(effects.single())
    }

    @Test
    fun `accept creates active trip and navigates`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        stageAndLoad(vm)

        vm.dispatch(IncomingRequestIntent.AcceptClicked)
        testDispatcher.scheduler.advanceTimeBy(1_000)
        testDispatcher.scheduler.runCurrent()

        val navEffect = effects.filterIsInstance<IncomingRequestEffect.NavigateToActiveTrip>().singleOrNull()
        assertNotNull(navEffect, "must navigate to active trip after acceptance")
        assertNull(rideRepository.stagedRequest.value)
        assertNotNull(rideRepository.activeTrip.value)
        assertEquals("trip-req-1", rideRepository.activeTrip.value?.id)
    }

    @Test
    fun `double accept is ignored`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        stageAndLoad(vm)

        vm.dispatch(IncomingRequestIntent.AcceptClicked)
        vm.dispatch(IncomingRequestIntent.AcceptClicked) // racing duplicate
        testDispatcher.scheduler.advanceTimeBy(1_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, effects.filterIsInstance<IncomingRequestEffect.NavigateToActiveTrip>().size)
    }

    @Test
    fun `accept after expiry is rejected`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        stageAndLoad(vm)

        // Let the 20s window lapse (countdown ticks in the ViewModel).
        testDispatcher.scheduler.advanceTimeBy(21_000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(IncomingRequestState.Expired, vm.state.value)
        assertNull(rideRepository.stagedRequest.value)

        vm.dispatch(IncomingRequestIntent.AcceptClicked) // too late
        testDispatcher.scheduler.advanceTimeBy(2_000)

        assertEquals(
            0,
            effects.filterIsInstance<IncomingRequestEffect.NavigateToActiveTrip>().size,
            "no navigation after expiry",
        )
        assertNull(rideRepository.activeTrip.value)
    }

    @Test
    fun `decline clears request and returns to dashboard`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        stageAndLoad(vm)

        vm.dispatch(IncomingRequestIntent.DeclineClicked)
        testDispatcher.scheduler.advanceTimeBy(500)

        assertNull(rideRepository.stagedRequest.value)
        assertNull(rideRepository.activeTrip.value)
        assertIs<IncomingRequestEffect.CloseToDashboard>(effects.last())
    }

    @Test
    fun `request expires automatically when untouched`() = testScope.runTest {
        val vm = newViewModel()
        val effects = mutableListOf<IncomingRequestEffect>()
        backgroundScope.launch { vm.effects.collect { effects.add(it) } }
        stageAndLoad(vm)

        testDispatcher.scheduler.advanceTimeBy(21_500)
        testDispatcher.scheduler.runCurrent()

        assertEquals(IncomingRequestState.Expired, vm.state.value)
        assertNull(rideRepository.stagedRequest.value)
        println("DEBUG effects=$effects size=${'$'}{effects.size} state=${'$'}{vm.state.value}")
        assertTrue(effects.contains(IncomingRequestEffect.CloseToDashboard))
    }
}
