package com.qarmalabs.ridesaretz.driver.profile

import androidx.compose.foundation.background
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
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.preview.PreviewData
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.components.RSCard
import com.qarmalabs.ridesaretz.driver.components.RSDriverAvatar
import com.qarmalabs.ridesaretz.driver.components.RSErrorState
import com.qarmalabs.ridesaretz.driver.components.RSLoadingState
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSStatRow
import com.qarmalabs.ridesaretz.driver.components.RSStatusPill
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun ProfileScreen(viewModel: ProfileViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    RSScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = RSSpacing.L),
        ) {
            Spacer(Modifier.height(RSSpacing.L))
            Text("WASIFU", style = RSType.Title)
            Spacer(Modifier.height(RSSpacing.M))

            when {
                state.isLoading -> RSLoadingState("Inapakia wasifu...")
                state.errorMessage != null -> RSErrorState(
                    title = "Samahani",
                    message = state.errorMessage ?: "",
                    retryText = "JARIBU TENA",
                    onRetry = { viewModel.load() },
                )

                else -> {
                    val profile = state.profile ?: return@RSScaffold
                    ProfileContent(profile)
                }
            }
        }
    }
}

@Composable
private fun ProfileContent(profile: com.qarmalabs.ridesaretz.driver.model.DriverProfile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = RSSpacing.L),
    ) {
                    RSCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RSDriverAvatar(initials = profile.initials)
                            Column(Modifier.padding(start = RSSpacing.M)) {
                                Text(profile.fullName, style = RSType.Title)
                                Text(profile.phone, style = RSType.Label)
                            }
                        }
                        Spacer(Modifier.height(RSSpacing.M))
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(RSSpacing.S)) {
                            RSStatusPill(
                                text = if (profile.isVerified) "IMEHAKIKIWA" else "HAIJAHAKIKIWA",
                                statusColor = if (profile.isVerified) RSColor.Primary else RSColor.Warning,
                                background = if (profile.isVerified) RSColor.StatusOnlineBg else RSColor.StatusWarningBg,
                            )
                        }
                    }
                    Spacer(Modifier.height(RSSpacing.M))

                    RSCard(modifier = Modifier.fillMaxWidth()) {
                        ProfileRow("Aina ya gari", vehicleLabel(profile.vehicleType))
                        Spacer(Modifier.height(RSSpacing.M))
                        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                        Spacer(Modifier.height(RSSpacing.M))
                        ProfileRow("Namba ya usajili", profile.vehicleRegistration)
                        Spacer(Modifier.height(RSSpacing.M))
                        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                        Spacer(Modifier.height(RSSpacing.M))
                        ProfileRow("Simu", profile.phone)
                    }
                    Spacer(Modifier.height(RSSpacing.M))

                    RSCard(modifier = Modifier.fillMaxWidth()) {
                        RSStatRow(label = "Kiwango", value = "★ ${profile.rating}")
                        Spacer(Modifier.height(RSSpacing.M))
                        Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                        Spacer(Modifier.height(RSSpacing.M))
                        RSStatRow(label = "Safari zilizokamilika", value = "${profile.completedTrips}")
                    }
    }
}

@Preview
@Composable
private fun ProfileLoadedPreview() {
    RideShareDriverTheme {
        ProfileContent(PreviewData.driverProfile)
    }
}

@Preview
@Composable
private fun ProfileUnverifiedPreview() {
    RideShareDriverTheme {
        ProfileContent(PreviewData.driverProfile.copy(isVerified = false))
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
    ) {
        Text(label, style = RSType.Label)
        Text(value, style = RSType.Body)
    }
}

private fun vehicleLabel(type: com.qarmalabs.ridesaretz.driver.model.VehicleType): String = when (type) {
    com.qarmalabs.ridesaretz.driver.model.VehicleType.BODA_BODA -> "Pikipiki (Boda Boda)"
    com.qarmalabs.ridesaretz.driver.model.VehicleType.BAJAJI -> "Bajaji"
}
