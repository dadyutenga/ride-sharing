package com.qarmalabs.ridesaretz.driver.request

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
import com.qarmalabs.ridesaretz.driver.components.RSCard
import com.qarmalabs.ridesaretz.driver.components.RSDangerButton
import com.qarmalabs.ridesaretz.driver.components.RSLocationRow
import com.qarmalabs.ridesaretz.driver.components.RSPrimaryButton
import com.qarmalabs.ridesaretz.driver.components.RSPriceRow
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSStatusPill
import com.qarmalabs.ridesaretz.driver.core.formatDistance
import com.qarmalabs.ridesaretz.driver.core.formatDuration
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.preview.PreviewData
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.model.RideRequest
import com.qarmalabs.ridesaretz.driver.model.RideStop
import com.qarmalabs.ridesaretz.driver.model.StopKind
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun IncomingRequestScreen(
    viewModel: IncomingRequestViewModel,
    requestId: String,
    onNavigateToActiveTrip: (tripId: String) -> Unit,
    onCloseToDashboard: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.dispatch(IncomingRequestIntent.Load(requestId))
        viewModel.effects.collect { effect ->
            when (effect) {
                is IncomingRequestEffect.NavigateToActiveTrip -> onNavigateToActiveTrip(effect.tripId)
                IncomingRequestEffect.CloseToDashboard -> onCloseToDashboard()
            }
        }
    }

    IncomingRequestContent(
        state = state,
        onAccept = { viewModel.dispatch(IncomingRequestIntent.AcceptClicked) },
        onDecline = { viewModel.dispatch(IncomingRequestIntent.DeclineClicked) },
    )
}

@Composable
private fun IncomingRequestContent(
    state: IncomingRequestState,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    RSScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = RSSpacing.L),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(RSSpacing.L))
            Text("OMBI LA SAFARI", style = RSType.Title.copy(color = RSColor.Accent))
            Spacer(Modifier.height(RSSpacing.M))

            when (val s = state) {
                is IncomingRequestState.RequestReceived -> RequestContent(
                    request = s.request,
                    secondsRemaining = s.secondsRemaining,
                    progressFraction = s.progressFraction,
                )

                is IncomingRequestState.Accepting -> RequestContent(request = s.request, processingLabel = "Inakubali...")
                is IncomingRequestState.Declining -> RequestContent(request = s.request, processingLabel = "Inakataa...")
                is IncomingRequestState.Error -> {
                    if (s.request != null) {
                        RequestContent(request = s.request, error = s.message)
                    } else {
                        Text(s.message, style = RSType.Body.copy(color = RSColor.Danger))
                    }
                }

                IncomingRequestState.Expired -> ExpiredBanner()
                is IncomingRequestState.Accepted -> AcceptedBanner()
                IncomingRequestState.Loading -> Unit
                IncomingRequestState.NotFound -> Unit
            }

            Spacer(Modifier.weight(1f))

            // Action buttons — disabled while processing to prevent double actions.
            when (val s = state) {
                is IncomingRequestState.Error -> {
                    RSPrimaryButton(text = "JARIBU TENA", onClick = onAccept)
                    Spacer(Modifier.height(RSSpacing.M))
                    RSDangerButton(text = "FUNGA", onClick = onDecline)
                }

                IncomingRequestState.Expired, IncomingRequestState.NotFound -> Unit

                else -> {
                    RSPrimaryButton(
                        text = "KUBALI",
                        onClick = onAccept,
                        enabled = (state as? IncomingRequestState.RequestReceived)?.canAct == true,
                        isLoading = state is IncomingRequestState.Accepting,
                    )
                    Spacer(Modifier.height(RSSpacing.M))
                    RSDangerButton(
                        text = "KATAA",
                        onClick = onDecline,
                        enabled = state !is IncomingRequestState.Accepting && state !is IncomingRequestState.Declining,
                        isLoading = state is IncomingRequestState.Declining,
                    )
                }
            }
            Spacer(Modifier.height(RSSpacing.XL))
        }
    }
}

@Composable
private fun ExpiredBanner() {
    Box(
        Modifier
            .fillMaxWidth()
            .background(RSColor.StatusWarningBg, RSShape.Large)
            .padding(RSSpacing.XL),
        contentAlignment = Alignment.Center,
    ) {
        Text("Imeisha muda\nOmbi limeondolewa", style = RSType.Title, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun AcceptedBanner() {
    Box(
        Modifier
            .fillMaxWidth()
            .background(RSColor.StatusOnlineBg, RSShape.Large)
            .padding(RSSpacing.XL),
        contentAlignment = Alignment.Center,
    ) {
        Text("Safari imekubaliwa!", style = RSType.Title.copy(color = RSColor.Primary))
    }
}

@Composable
private fun RequestContent(
    request: RideRequest,
    secondsRemaining: Long? = null,
    progressFraction: Float? = null,
    processingLabel: String? = null,
    error: String? = null,
) {
    RSCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            RSStatusPill(
                text = if (request.isPooled) "SHARED / POOL" else "MOJA",
                statusColor = if (request.isPooled) RSColor.Accent else RSColor.Info,
                background = if (request.isPooled) RSColor.StatusWarningBg else RSColor.SurfaceElevated,
            )
            if (secondsRemaining != null) {
                Text("$secondsRemaining s", style = RSType.Price.copy(color = RSColor.Warning))
            } else if (processingLabel != null) {
                Text(processingLabel, style = RSType.Label)
            }
        }

        // Countdown bar — visual reinforcement; the authoritative timer is in the ViewModel.
        if (progressFraction != null) {
            Spacer(Modifier.height(RSSpacing.M))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(RSShape.ProgressBarHeight)
                    .background(RSColor.Divider, RSShape.Pill)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(RSShape.ProgressBarHeight)
                        .background(RSColor.Warning, RSShape.Pill)
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(RSSpacing.M))
            Text(error, style = RSType.Body.copy(color = RSColor.Danger))
        }

        Spacer(Modifier.height(RSSpacing.M))

        // Stops preview: first pickup -> last drop-off.
        val pickups = request.stops.filter { it.kind == StopKind.PICKUP }
        val dropoffs = request.stops.filter { it.kind == StopKind.DROP_OFF }
        pickups.forEachIndexed { index, stop ->
            StopLine(stop)
            if (index == pickups.lastIndex && dropoffs.isNotEmpty()) {
                Spacer(Modifier.height(RSSpacing.S))
                Text("↓", style = RSType.Body.copy(color = RSColor.TextSecondary))
                Spacer(Modifier.height(RSSpacing.S))
            }
        }
        dropoffs.forEachIndexed { index, stop ->
            StopLine(stop)
            if (index != dropoffs.lastIndex) Spacer(Modifier.height(RSSpacing.S))
        }

        Spacer(Modifier.height(RSSpacing.M))
        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
        Spacer(Modifier.height(RSSpacing.M))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RSSpacing.XL),
        ) {
            Text(formatDistance(request.estimatedDistanceMeters), style = RSType.Body)
            Text(formatDuration(request.estimatedDurationSeconds), style = RSType.Body)
            Text("Abiria: ${request.passengers.size}", style = RSType.Body)
        }

        Spacer(Modifier.height(RSSpacing.M))
        RSPriceRow(label = "Mapato yako", amount = request.estimatedFare, emphasized = true)
    }
}

@Composable
private fun StopLine(stop: RideStop) {
    RSLocationRow(
        markerColor = if (stop.kind == StopKind.PICKUP) RSColor.Primary else RSColor.Accent,
        markerLabel = if (stop.kind == StopKind.PICKUP) "KUCHUKUA" else "KUSHUSHA",
        title = stop.address,
        subtitle = stop.passenger?.let { "${it.name} • ${it.maskedPhone}" },
    )
}


@Preview
@Composable
private fun IncomingRequestCountdownPreview() {
    RideShareDriverTheme {
        val request = PreviewData.rideRequest
        IncomingRequestContent(
            state = IncomingRequestState.RequestReceived(
                request = request,
                secondsRemaining = 12,
                initialSeconds = request.expiresInSeconds,
            ),
            onAccept = {}, onDecline = {},
        )
    }
}

@Preview
@Composable
private fun IncomingRequestAcceptingPreview() {
    RideShareDriverTheme {
        IncomingRequestContent(
            state = IncomingRequestState.Accepting(PreviewData.rideRequest),
            onAccept = {}, onDecline = {},
        )
    }
}

@Preview
@Composable
private fun IncomingRequestExpiredPreview() {
    RideShareDriverTheme {
        IncomingRequestContent(
            state = IncomingRequestState.Expired,
            onAccept = {}, onDecline = {},
        )
    }
}
