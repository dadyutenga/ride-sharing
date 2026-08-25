package com.qarmalabs.ridesaretz.driver.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.qarmalabs.ridesaretz.driver.components.RSCard
import com.qarmalabs.ridesaretz.driver.components.RSConfirmationDialog
import com.qarmalabs.ridesaretz.driver.components.RSDangerButton
import com.qarmalabs.ridesaretz.driver.components.RSEmptyState
import com.qarmalabs.ridesaretz.driver.components.RSLoadingState
import com.qarmalabs.ridesaretz.driver.components.RSLocationRow
import com.qarmalabs.ridesaretz.driver.components.RSPrimaryButton
import com.qarmalabs.ridesaretz.driver.components.RSPriceRow
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSSecondaryButton
import com.qarmalabs.ridesaretz.driver.components.RSStatusPill
import com.qarmalabs.ridesaretz.driver.components.RSTripProgress
import com.qarmalabs.ridesaretz.driver.core.formatDistance
import com.qarmalabs.ridesaretz.driver.core.formatDuration
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.preview.PreviewData
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.model.ActiveTrip
import com.qarmalabs.ridesaretz.driver.model.PaymentMethod
import com.qarmalabs.ridesaretz.driver.model.RideStop
import com.qarmalabs.ridesaretz.driver.model.StopKind
import com.qarmalabs.ridesaretz.driver.model.TripStatus
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun ActiveTripScreen(
    viewModel: ActiveTripViewModel,
    tripId: String,
    onCloseToDashboard: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.dispatch(ActiveTripIntent.Load(tripId))
        viewModel.effects.collect { effect ->
            when (effect) {
                ActiveTripEffect.CloseToDashboard -> onCloseToDashboard()
            }
        }
    }

    RSScaffold { _ ->
        when (val s = state) {
            ActiveTripState.Loading -> RSLoadingState("Inapakia safari...")

            ActiveTripState.NoActiveTrip -> RSEmptyState(
                title = "Hakuna safari inayoendelea",
                message = "Ukikubali ombi la safari, taarifa zitaonekana hapa.",
            )

            is ActiveTripState.Error -> RSEmptyState(
                title = "Hitilafu",
                message = s.message,
            )

            is ActiveTripState.Completed -> TripSummaryView(s.summary, onDone = {
                viewModel.dispatch(ActiveTripIntent.BackToDashboard)
            })

            is ActiveTripState.TripActive -> TripActiveView(
                state = s,
                onArrive = { viewModel.dispatch(ActiveTripIntent.ArrivePressed) },
                onBoarded = { viewModel.dispatch(ActiveTripIntent.BoardedPressed) },
                onDroppedOff = { viewModel.dispatch(ActiveTripIntent.DroppedOffPressed) },
                onCompleteRequested = { viewModel.dispatch(ActiveTripIntent.CompleteRequested) },
                onCompleteConfirmed = { viewModel.dispatch(ActiveTripIntent.CompleteConfirmed) },
                onCompleteDismissed = { viewModel.dispatch(ActiveTripIntent.CompleteDismissed) },
                onCancel = { viewModel.dispatch(ActiveTripIntent.CancelPressed) },
            )
        }
    }
}

@Composable
private fun TripActiveView(
    state: ActiveTripState.TripActive,
    onArrive: () -> Unit,
    onBoarded: () -> Unit,
    onDroppedOff: () -> Unit,
    onCompleteRequested: () -> Unit,
    onCompleteConfirmed: () -> Unit,
    onCompleteDismissed: () -> Unit,
    onCancel: () -> Unit,
) {
    val trip = state.trip

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = RSSpacing.L),
    ) {
        Spacer(Modifier.height(RSSpacing.L))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("SAFARI INAYOENDELEA", style = RSType.Title)
            RSStatusPill(
                text = if (trip.isPooled) "POOL" else "MOJA",
                statusColor = if (trip.isPooled) RSColor.Accent else RSColor.Info,
                background = if (trip.isPooled) RSColor.StatusWarningBg else RSColor.SurfaceElevated,
            )
        }
        Text(trip.reference, style = RSType.Label)
        Spacer(Modifier.height(RSSpacing.M))

        RSTripProgress(
            completedStops = trip.completedStops.size,
            totalStops = trip.totalStops,
        )
        Spacer(Modifier.height(RSSpacing.M))

        // Current stop — the single most important block while driving.
        trip.currentStop?.let { stop ->
            RSCard(modifier = Modifier.fillMaxWidth()) {
                Text("NEXT STOP", style = RSType.Label.copy(color = RSColor.Accent))
                Spacer(Modifier.height(RSSpacing.M))
                StopLine(stop, highlight = true)
                Spacer(Modifier.height(RSSpacing.L))

                val actionLabel = when (trip.status) {
                    TripStatus.HEADING_TO_PICKUP, TripStatus.HEADING_TO_DROP_OFF -> "NIMEFIKA"
                    TripStatus.ARRIVED_AT_PICKUP ->
                        "ABIRIA ${stop.passenger?.name?.uppercase() ?: ""} AMEPANDA"
                    TripStatus.ARRIVED_AT_DROPOFF ->
                        "ABIRIA ${stop.passenger?.name?.uppercase() ?: ""} AMESHUKA"
                    else -> null
                }
                when (trip.status) {
                    TripStatus.HEADING_TO_PICKUP, TripStatus.HEADING_TO_DROP_OFF ->
                        RSPrimaryButton(actionLabel ?: "", onArrive, isLoading = state.isProcessingAction)

                    TripStatus.ARRIVED_AT_PICKUP ->
                        RSPrimaryButton(actionLabel ?: "", onBoarded, isLoading = state.isProcessingAction)

                    TripStatus.ARRIVED_AT_DROPOFF ->
                        RSPrimaryButton(actionLabel ?: "", onDroppedOff, isLoading = state.isProcessingAction)

                    TripStatus.AWAITING_COMPLETION ->
                        RSPrimaryButton(
                            "KAMILISHA SAFARI",
                            onCompleteRequested,
                            isLoading = state.isProcessingAction,
                        )

                    else -> Unit
                }
            }
        }

        Spacer(Modifier.height(RSSpacing.M))

        if (trip.remainingStops.isNotEmpty()) {
            RSCard(modifier = Modifier.fillMaxWidth()) {
                Text("STOPU ZINAZOFUATA", style = RSType.Label)
                Spacer(Modifier.height(RSSpacing.M))
                trip.remainingStops.forEachIndexed { index, stop ->
                    StopLine(stop, highlight = false)
                    if (index != trip.remainingStops.lastIndex) {
                        Spacer(Modifier.height(RSSpacing.M))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
            RSCard(modifier = Modifier.fillMaxWidth()) {
                RSPriceRow(label = "Mapato yaliyokadiriwa", amount = trip.estimatedEarnings, emphasized = true)
            }
        }

        Spacer(Modifier.height(RSSpacing.M))
        if (!state.isProcessingAction && !trip.awaitingCompletionConfirmation) {
            RSDangerButton("RIPOTI HITILAFU / GHAIRI SAFARI", onCancel)
        }
        Spacer(Modifier.height(RSSpacing.XL))
    }

    if (state.showCompleteConfirmation) {
        RSConfirmationDialog(
            title = "Kamilisha safari?",
            body = "Mapato yaliyokadiriwa\n${formatTzs(trip.estimatedEarnings)}",
            confirmText = "KAMILISHA SAFARI",
            dismissText = "SUBIRI",
            onConfirm = onCompleteConfirmed,
            onDismiss = onCompleteDismissed,
        )
    }
}

@Composable
private fun StopLine(stop: RideStop, highlight: Boolean) {
    RSLocationRow(
        markerColor = if (stop.kind == StopKind.PICKUP) RSColor.Primary else RSColor.Accent,
        markerLabel = if (stop.kind == StopKind.PICKUP) "KUCHUKUA" else "KUSHUSHA",
        title = stop.address + if (highlight) "" else "  (baadaye)",
        subtitle = stop.passenger?.let { "${it.name} • ${it.maskedPhone}" },
    )
}

@Composable
private fun TripSummaryView(summary: com.qarmalabs.ridesaretz.driver.model.TripSummary, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = RSSpacing.L),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Text("SAFARI IMEKAMILIKA", style = RSType.Title.copy(color = RSColor.Primary))
        Spacer(Modifier.height(RSSpacing.XL))
        RSCard(modifier = Modifier.fillMaxWidth()) {
            Text(formatTzs(summary.driverEarnings), style = RSType.Price.copy(color = RSColor.Primary), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(RSSpacing.L))
            Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
            Spacer(Modifier.height(RSSpacing.M))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RSSpacing.XL),
            ) {
                Text(formatDistance(summary.distanceMeters), style = RSType.Body)
                Text(formatDuration(summary.durationSeconds), style = RSType.Body)
                Text("Abiria: ${summary.passengerCount}", style = RSType.Body)
            }
            Spacer(Modifier.height(RSSpacing.M))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    if (summary.isPooled) "RideShareTZ Pool" else "Safari ya moja kwa moja",
                    style = RSType.Label,
                )
                Text(paymentLabel(summary.paymentMethod), style = RSType.Label)
            }
            Spacer(Modifier.height(RSSpacing.S))
            Text("Ref: ${summary.reference}", style = RSType.Label)
        }
        Spacer(Modifier.weight(1f))
        RSPrimaryButton("RUDI NYUMBANI", onDone)
        Spacer(Modifier.height(RSSpacing.XL))
    }
}

private fun paymentLabel(method: PaymentMethod): String = when (method) {
    PaymentMethod.CASH -> "Malipo ya pesa taslimu"
    PaymentMethod.MOBILE_MONEY -> "M-Pesa"
    PaymentMethod.CARD -> "Kadi"
}


@Preview
@Composable
private fun TripHeadingToPickupPreview() {
    RideShareDriverTheme {
        TripActiveView(
            state = ActiveTripState.TripActive(trip = PreviewData.trip()),
            onArrive = {}, onBoarded = {}, onDroppedOff = {},
            onCompleteRequested = {}, onCompleteConfirmed = {}, onCompleteDismissed = {},
            onCancel = {},
        )
    }
}

@Preview
@Composable
private fun TripArrivedAtPickupPreview() {
    RideShareDriverTheme {
        TripActiveView(
            state = ActiveTripState.TripActive(
                trip = PreviewData.trip(
                    status = TripStatus.ARRIVED_AT_PICKUP,
                    currentStopIndex = 0,
                ),
            ),
            onArrive = {}, onBoarded = {}, onDroppedOff = {},
            onCompleteRequested = {}, onCompleteConfirmed = {}, onCompleteDismissed = {},
            onCancel = {},
        )
    }
}

@Preview
@Composable
private fun TripAwaitingCompletionPreview() {
    val stops = PreviewData.rideRequest.stops.sortedBy { it.order }
    RideShareDriverTheme {
        TripActiveView(
            state = ActiveTripState.TripActive(
                trip = PreviewData.trip(
                    status = TripStatus.AWAITING_COMPLETION,
                    currentStopIndex = stops.size,
                ),
            ),
            onArrive = {}, onBoarded = {}, onDroppedOff = {},
            onCompleteRequested = {}, onCompleteConfirmed = {}, onCompleteDismissed = {},
            onCancel = {},
        )
    }
}

@Preview
@Composable
private fun TripCompletedSummaryPreview() {
    RideShareDriverTheme {
        TripSummaryView(summary = PreviewData.tripSummary, onDone = {})
    }
}
