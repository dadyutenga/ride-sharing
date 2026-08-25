package com.qarmalabs.ridesaretz.driver.request

import com.qarmalabs.ridesaretz.driver.core.MviEffect
import com.qarmalabs.ridesaretz.driver.core.MviIntent
import com.qarmalabs.ridesaretz.driver.core.MviState
import com.qarmalabs.ridesaretz.driver.model.RideRequest

sealed interface IncomingRequestState : MviState {
    data object Loading : IncomingRequestState
    data object NotFound : IncomingRequestState

    data class RequestReceived(
        val request: RideRequest,
        val secondsRemaining: Long,
        val initialSeconds: Long,
    ) : IncomingRequestState {
        val progressFraction: Float
            get() = if (initialSeconds <= 0) 0f else secondsRemaining.toFloat() / initialSeconds
        val canAct: Boolean get() = secondsRemaining > 0
    }

    data class Accepting(val request: RideRequest) : IncomingRequestState
    data class Accepted(val tripId: String) : IncomingRequestState
    data class Declining(val request: RideRequest) : IncomingRequestState
    data object Expired : IncomingRequestState
    data class Error(val message: String, val request: RideRequest?) : IncomingRequestState
}

sealed interface IncomingRequestIntent : MviIntent {
    data class Load(val requestId: String) : IncomingRequestIntent
    data object AcceptClicked : IncomingRequestIntent
    data object DeclineClicked : IncomingRequestIntent
}

sealed interface IncomingRequestEffect : MviEffect {
    data class NavigateToActiveTrip(val tripId: String) : IncomingRequestEffect
    data object CloseToDashboard : IncomingRequestEffect
}
