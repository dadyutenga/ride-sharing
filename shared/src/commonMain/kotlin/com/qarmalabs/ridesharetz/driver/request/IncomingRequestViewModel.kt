package com.qarmalabs.ridesaretz.driver.request

import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.core.MviViewModel
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the ride-request countdown and accept/decline lifecycle.
 * The timer NEVER lives in the UI — this ViewModel cancels it on any terminal
 * transition (accepted / declined / expired / error). The countdown job runs in
 * [viewModelScope], so it dies with the ViewModel automatically.
 */
class IncomingRequestViewModel(
    private val rideRepository: com.qarmalabs.ridesaretz.driver.data.RideRepository = DriverAppGraph.rideRepository,
) : MviViewModel<IncomingRequestState, IncomingRequestIntent, IncomingRequestEffect>(
    initialState = IncomingRequestState.Loading,
) {

    private var countdownJob: Job? = null

    override suspend fun handleIntent(intent: IncomingRequestIntent) {
        when (intent) {
            is IncomingRequestIntent.Load -> load(intent.requestId)
            IncomingRequestIntent.AcceptClicked -> accept()
            IncomingRequestIntent.DeclineClicked -> decline()
        }
    }

    private suspend fun load(requestId: String) {
        setState { IncomingRequestState.Loading }
        val request = rideRepository.stagedRequest.value
        if (request == null || request.id != requestId) {
            // Stale navigation (already accepted/expired) — never show a dead screen.
            setState { IncomingRequestState.NotFound }
            emitEffect(IncomingRequestEffect.CloseToDashboard)
            return
        }
        setState {
            IncomingRequestState.RequestReceived(
                request = request,
                secondsRemaining = request.expiresInSeconds,
                initialSeconds = request.expiresInSeconds,
            )
        }
        startCountdown()
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        val start = currentState as? IncomingRequestState.RequestReceived ?: return
        countdownJob = viewModelScope.launch {
            var remaining = start.secondsRemaining
            while (isActive && remaining > 0) {
                delay(1_000)
                remaining -= 1
                val snapshot = currentState as? IncomingRequestState.RequestReceived
                if (snapshot == null || !snapshot.canAct) return@launch
                setState { snapshot.copy(secondsRemaining = remaining) }
            }
            if (remaining <= 0 && isActive) expire()
        }
    }

    private suspend fun expire() {
        // NOTE: do NOT cancel countdownJob here — expire() may run inside the
        // countdown coroutine itself; cancelling would abort this function.
        val current = currentState as? IncomingRequestState.RequestReceived ?: return
        rideRepository.expireRequest(current.request.id)
        setState { IncomingRequestState.Expired }
        delay(900) // let the driver read "Imeisha muda"
        emitEffect(IncomingRequestEffect.CloseToDashboard)
    }

    private suspend fun accept() {
        val current = currentState as? IncomingRequestState.RequestReceived ?: return
        // Guards: act-after-expiry. Double-accept is impossible because the
        // state leaves RequestReceived immediately and this function early-returns.
        if (!current.canAct) {
            setState { IncomingRequestState.Expired }
            emitEffect(IncomingRequestEffect.CloseToDashboard)
            return
        }
        countdownJob?.cancel()
        setState { IncomingRequestState.Accepting(current.request) }

        rideRepository.acceptRide(current.request.id)
            .onSuccess { trip ->
                setState { IncomingRequestState.Accepted(trip.id) }
                emitEffect(IncomingRequestEffect.NavigateToActiveTrip(trip.id))
            }
            .onFailure { failure ->
                when (failure) {
                    is NoSuchElementException -> {
                        // Request vanished server-side (expired elsewhere).
                        setState { IncomingRequestState.Expired }
                        delay(900)
                        emitEffect(IncomingRequestEffect.CloseToDashboard)
                    }
                    else -> setState {
                        IncomingRequestState.Error(
                            message = "Imeshindikana kukubali safari. Jaribu tena.",
                            request = current.request,
                        )
                    }
                }
            }
    }

    private suspend fun decline() {
        val current = currentState as? IncomingRequestState.RequestReceived ?: return
        if (!current.canAct) return
        countdownJob?.cancel()
        setState { IncomingRequestState.Declining(current.request) }

        rideRepository.declineRide(current.request.id)
            .onSuccess {
                emitEffect(IncomingRequestEffect.CloseToDashboard)
            }
            .onFailure { failure ->
                if (failure is NoSuchElementException) {
                    emitEffect(IncomingRequestEffect.CloseToDashboard)
                } else {
                    setState {
                        IncomingRequestState.Error(
                            message = "Imeshindikana kukataa safari. Jaribu tena.",
                            request = current.request,
                        )
                    }
                }
            }
    }
}
