package com.qarmalabs.ridesaretz.driver.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.qarmalabs.ridesaretz.driver.components.RSDriverAvatar
import com.qarmalabs.ridesaretz.driver.components.RSLoadingState
import com.qarmalabs.ridesaretz.driver.components.RSPrimaryButton
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSStatRow
import com.qarmalabs.ridesaretz.driver.components.RSStatusPill
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.preview.PreviewData
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.core.formatLocation
import com.qarmalabs.ridesaretz.driver.core.formatOnlineTime
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import com.qarmalabs.ridesaretz.driver.model.ConnectionState
import com.qarmalabs.ridesaretz.driver.model.LocationPermissionStatus
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenIncomingRequest: (requestId: String) -> Unit,
    onOpenActiveTrip: (tripId: String) -> Unit,
) {
    val state by viewModel.state.collectAsState()

    // Effect handling is the only place navigation is triggered from.
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DashboardEffect.OpenIncomingRequest -> onOpenIncomingRequest(effect.requestId)
                is DashboardEffect.OpenActiveTrip -> onOpenActiveTrip(effect.tripId)
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.dispatch(DashboardIntent.Load)
    }

    DashboardContent(
        state = state,
        onToggleAvailability = { viewModel.dispatch(DashboardIntent.ToggleAvailability) },
    )
}

@Composable
private fun DashboardContent(
    state: DashboardState,
    onToggleAvailability: () -> Unit,
) {
    RSScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = RSSpacing.L),
        ) {
            HeaderSection(state)
            Spacer(Modifier.height(RSSpacing.M))

            when {
                state.isLoadingStats && state.todayEarningsTzs == 0L ->
                    RSLoadingState("Inapakia taarifa za dereva...")
                else -> StatsSection(state)
            }

            Spacer(Modifier.height(RSSpacing.M))
            AvailabilityControl(state, onToggle = onToggleAvailability)
            Spacer(Modifier.height(RSSpacing.M))
            LocationCard(state)
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderSection(state: DashboardState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = RSSpacing.L),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RSDriverAvatar(initials = state.driverInitials.ifEmpty { "RS" })
        Spacer(Modifier.height(RSSpacing.S))
        Column(
            Modifier
                .weight(1f)
                .padding(start = RSSpacing.M),
        ) {
            Text("Habari, ${state.driverName.ifEmpty { "Dereva" }}", style = RSType.Title)
            val (statusText, statusColor, statusBg) = dashboardStatus(state)
            RSStatusPill(
                text = statusText,
                statusColor = statusColor,
                background = statusBg,
                modifier = Modifier.padding(top = RSSpacing.XS),
            )
        }
    }
}

private data class StatusVisuals(val text: String, val color: androidx.compose.ui.graphics.Color, val bg: androidx.compose.ui.graphics.Color)

private fun dashboardStatus(state: DashboardState): StatusVisuals = when {
    state.isOnline && state.isConnectedToDispatch ->
        StatusVisuals("MTANDAONI", RSColor.Primary, RSColor.StatusOnlineBg)
    state.isOnline && state.connectionState == ConnectionState.CONNECTING ->
        StatusVisuals("INAUNGANISHA...", RSColor.Warning, RSColor.StatusWarningBg)
    state.isOnline ->
        StatusVisuals("MUUNGANISHO UMEPOTEA", RSColor.Danger, RSColor.DangerDim)
    else ->
        StatusVisuals("NJE YA MTANDAO", RSColor.TextSecondary, RSColor.StatusOfflineBg)
}

@Composable
private fun StatsSection(state: DashboardState) {
    RSCard {
        RSStatRow(label = "Mapato ya leo", value = formatTzs(state.todayEarningsTzs))
        Spacer(Modifier.height(RSSpacing.M))
        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
        Spacer(Modifier.height(RSSpacing.M))
        RSStatRow(label = "Safari", value = "${state.tripsToday}")
        Spacer(Modifier.height(RSSpacing.M))
        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
        Spacer(Modifier.height(RSSpacing.M))
        RSStatRow(label = "Kiwango", value = "★ ${state.rating}")
        Spacer(Modifier.height(RSSpacing.M))
        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
        Spacer(Modifier.height(RSSpacing.M))
        RSStatRow(
            label = "Muda mtandaoni",
            value = formatOnlineTime(state.onlineSeconds),
            valueColor = if (state.isOnline) RSColor.Primary else RSColor.TextSecondary,
        )
    }
}

/**
 * The availability control — the single most important action in the app.
 * State-driven: the button reflects backend-confirmed status, never local UI flags.
 */
@Composable
private fun AvailabilityControl(state: DashboardState, onToggle: () -> Unit) {
    val processing = state.isTogglingAvailability
    val label = when {
        processing -> if (!state.isOnline) "Inaanza..." else "Inasitisha..."
        !state.isOnline -> "ANZA KUPOKEA SAFARI"
        else -> "SITISHA KUPOKEA SAFARI"
    }
    val accessible = if (state.isOnline) "Sitisha kupokea safari" else "Anza kupokea safari"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(RSShape.BigControlHeight)
            .background(
                if (state.isOnline) RSColor.DangerDim else RSColor.PrimaryDim,
                RSShape.Medium,
            )
            .then(
                if (!processing) {
                    Modifier.clickable(onClick = onToggle)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RSType.Button.copy(
                color = if (state.isOnline) RSColor.Danger else RSColor.Primary,
            ),
        )
    }
}

@Composable
private fun LocationCard(state: DashboardState) {
    RSCard {
        Text("Eneo la sasa", style = RSType.Label)
        Spacer(Modifier.height(RSSpacing.S))
        val location = state.location
        val message = when (state.locationPermission) {
            LocationPermissionStatus.GRANTED ->
                location?.let { formatLocation(it) }
                    ?: (if (state.isOnline) "Inatafuta eneo..." else "Washa mtandaoni kuona eneo lako")
            LocationPermissionStatus.UNKNOWN -> "Inakagua ruhusa za eneo..."
            LocationPermissionStatus.DENIED ->
                "Ruhusa ya eneo imekataliwa. Washisha ruhusa kwenye mipangilio ili abiria wakupate."
            LocationPermissionStatus.LOCATION_SERVICES_DISABLED ->
                "Huduma ya eneo imezimwa. Washa GPS kwenye simu yako."
        }
        Text(message, style = RSType.Body.copy(color = RSColor.TextSecondary))
        if (!state.isConnectedToDispatch && state.isOnline) {
            Spacer(Modifier.height(RSSpacing.M))
            Text(
                "Inajaribu kuunganisha na RideShareTZ...",
                style = RSType.Label.copy(color = RSColor.Warning),
            )
        }
    }
}


@Preview
@Composable
private fun DashboardOfflinePreview() {
    RideShareDriverTheme {
        DashboardContent(state = PreviewData.dashboard(online = false), onToggleAvailability = {})
    }
}

@Preview
@Composable
private fun DashboardOnlinePreview() {
    RideShareDriverTheme {
        DashboardContent(state = PreviewData.dashboard(online = true), onToggleAvailability = {})
    }
}

@Preview
@Composable
private fun DashboardReconnectingPreview() {
    val state = PreviewData.dashboard(online = true)
        .copy(connectionState = ConnectionState.CONNECTING)
    RideShareDriverTheme {
        DashboardContent(state = state, onToggleAvailability = {})
    }
}
