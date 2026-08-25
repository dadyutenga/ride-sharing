package com.qarmalabs.ridesaretz.driver.trip

import com.qarmalabs.ridesaretz.driver.core.MviEffect
import com.qarmalabs.ridesaretz.driver.core.MviIntent
import com.qarmalabs.ridesaretz.driver.core.MviState
import com.qarmalabs.ridesaretz.driver.model.ActiveTrip
import com.qarmalabs.ridesaretz.driver.model.TripSummary

sealed interface ActiveTripState : MviState {
    data object Loading : ActiveTripState
    data object NoActiveTrip : ActiveTripState

    data class TripActive(
        val trip: ActiveTrip,
        val isProcessingAction: Boolean = false,
        val showCompleteConfirmation: Boolean = false,
    ) : ActiveTripState

    data class Completed(val summary: TripSummary) : ActiveTripState

    /** Terminal failure — trip could not be loaded or a hard backend error occurred. */
    data class Error(val message: String) : ActiveTripState
}

sealed interface ActiveTripIntent : MviIntent {
    data class Load(val tripId: String) : ActiveTripIntent
    data object ArrivePressed : ActiveTripIntent
    data object BoardedPressed : ActiveTripIntent
    data object DroppedOffPressed : ActiveTripIntent
    data object CompleteRequested : ActiveTripIntent
    data object CompleteConfirmed : ActiveTripIntent
    data object CompleteDismissed : ActiveTripIntent
    data object CancelPressed : ActiveTripIntent
    data object BackToDashboard : ActiveTripIntent
}

sealed interface ActiveTripEffect : MviEffect {
    data object CloseToDashboard : ActiveTripEffect
}
