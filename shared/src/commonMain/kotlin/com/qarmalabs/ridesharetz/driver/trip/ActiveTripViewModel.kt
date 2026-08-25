package com.qarmalabs.ridesaretz.driver.trip

import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.core.MviViewModel
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Owns the active-trip state machine on the client side. The repository
 * validates every transition against the current trip status; this ViewModel
 * maps repository results to UI states and guards duplicate actions.
 */
class ActiveTripViewModel(
    private val rideRepository: com.qarmalabs.ridesaretz.driver.data.RideRepository = DriverAppGraph.rideRepository,
) : MviViewModel<ActiveTripState, ActiveTripIntent, ActiveTripEffect>(
    initialState = ActiveTripState.Loading,
) {

    private var loadedTripId: String? = null
    private var observeJob: Job? = null

    override suspend fun handleIntent(intent: ActiveTripIntent) {
        when (intent) {
            is ActiveTripIntent.Load -> load(intent.tripId)
            ActiveTripIntent.ArrivePressed -> transition { rideRepository.markArrivedAtStop(it) }
            ActiveTripIntent.BoardedPressed -> transition { rideRepository.markPassengerBoarded(it) }
            ActiveTripIntent.DroppedOffPressed -> transition { rideRepository.markPassengerDroppedOff(it) }
            ActiveTripIntent.CompleteRequested -> armCompletion()
            ActiveTripIntent.CompleteConfirmed -> complete()
            ActiveTripIntent.CompleteDismissed -> disarmCompletion()
            ActiveTripIntent.CancelPressed -> cancel()
            ActiveTripIntent.BackToDashboard -> emitEffect(ActiveTripEffect.CloseToDashboard)
        }
    }

    private suspend fun load(tripId: String) {
        if (loadedTripId == tripId && currentState !is ActiveTripState.Loading) return
        loadedTripId = tripId
        setState { ActiveTripState.Loading }

        // Single observer of the authoritative trip stream: external updates
        // (backend push, cancellations) flow into the UI automatically.
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            rideRepository.activeTrip.collectLatest { trip ->
                val summaryShown = (currentState as? ActiveTripState.Completed)?.summary
                when {
                    summaryShown != null -> Unit // keep summary visible until driver leaves
                    trip == null -> setState { ActiveTripState.NoActiveTrip }
                    trip.id == tripId -> updateFromTrip(trip)
                    else -> setState { ActiveTripState.NoActiveTrip } // different/stale trip id
                }
            }
        }

        val current = rideRepository.activeTrip.value
        if (current == null || current.id != tripId) {
            setState { ActiveTripState.NoActiveTrip }
            delayShort()
            emitEffect(ActiveTripEffect.CloseToDashboard)
        }
    }

    private fun updateFromTrip(trip: com.qarmalabs.ridesaretz.driver.model.ActiveTrip) {
        val previous = currentState as? ActiveTripState.TripActive
        val keepConfirmation =
            previous?.showCompleteConfirmation == true && trip.awaitingCompletionConfirmation
        setState {
            ActiveTripState.TripActive(
                trip = trip,
                isProcessingAction = false,
                showCompleteConfirmation = keepConfirmation,
            )
        }
    }

    /**
     * Runs one validated state-machine step. While a transition runs, further
     * intents are ignored (no double arrive / board / drop races).
     */
    private suspend fun transition(step: suspend (String) -> Result<com.qarmalabs.ridesaretz.driver.model.ActiveTrip>) {
        val active = currentState as? ActiveTripState.TripActive ?: return
        if (active.isProcessingAction) return
        setState { active.copy(isProcessingAction = true) }

        step(active.trip.id)
            .onSuccess { updated ->
                setState { ActiveTripState.TripActive(trip = updated) }
            }
            .onFailure { failure ->
                when (failure) {
                    is NoSuchElementException -> setState { ActiveTripState.NoActiveTrip }
                    is IllegalStateException ->
                        // Invalid transition (e.g. stale screen): re-sync with truth.
                        rideRepository.activeTrip.value?.let { trip ->
                            setState { ActiveTripState.TripActive(trip = trip) }
                        } ?: setState { ActiveTripState.NoActiveTrip }
                    else -> setState {
                        active.copy(isProcessingAction = false)
                    }
                }
            }
    }

    private fun armCompletion() {
        val active = currentState as? ActiveTripState.TripActive ?: return
        if (!active.trip.awaitingCompletionConfirmation || active.isProcessingAction) return
        setState { active.copy(showCompleteConfirmation = true) }
    }

    private fun disarmCompletion() {
        val active = currentState as? ActiveTripState.TripActive ?: return
        setState { active.copy(showCompleteConfirmation = false) }
    }

    private suspend fun complete() {
        val active = currentState as? ActiveTripState.TripActive ?: return
        // Guard: only from AWAITING_COMPLETION and never twice.
        if (!active.trip.awaitingCompletionConfirmation || active.isProcessingAction) return
        setState { active.copy(isProcessingAction = true, showCompleteConfirmation = false) }

        rideRepository.completeTrip(active.trip.id)
            .onSuccess { summary ->
                setState { ActiveTripState.Completed(summary) }
            }
            .onFailure { failure ->
                when (failure) {
                    is NoSuchElementException -> setState { ActiveTripState.NoActiveTrip }
                    else -> setState { active.copy(isProcessingAction = false) }
                }
            }
    }

    private suspend fun cancel() {
        val active = currentState as? ActiveTripState.TripActive ?: return
        if (active.isProcessingAction || active.trip.awaitingCompletionConfirmation) return
        setState { active.copy(isProcessingAction = true) }
        rideRepository.cancelTrip(active.trip.id, reason = null)
            .onSuccess { emitEffect(ActiveTripEffect.CloseToDashboard) }
            .onFailure { setState { active.copy(isProcessingAction = false) } }
    }

    private suspend fun delayShort() {
        kotlinx.coroutines.delay(400)
    }
}
