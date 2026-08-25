package com.qarmalabs.ridesaretz.driver.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.components.RSCard
import com.qarmalabs.ridesaretz.driver.components.RSDangerButton
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSSectionHeader
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onLoggedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    SettingsContent(
        state = state,
        onNotificationsChanged = { viewModel.setNotifications(it) },
        onSoundChanged = { viewModel.setSound(it) },
        onLanguageChanged = { viewModel.setLanguage(it) },
        onNavigationPreferenceChanged = { viewModel.setNavigationPreference(it) },
        onShareLocationChanged = { viewModel.setShareLocationOnlyWhileOnline(it) },
        onLogout = { viewModel.logout(onLoggedOut) },
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onNotificationsChanged: (Boolean) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onNavigationPreferenceChanged: (NavigationPreference) -> Unit,
    onShareLocationChanged: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    RSScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = RSSpacing.L),
        ) {
            Spacer(Modifier.height(RSSpacing.L))
            Text("MIPANGILIO", style = RSType.Title)
            Spacer(Modifier.height(RSSpacing.M))

            RSSectionHeader("ARIFA")
            RSCard(modifier = Modifier.fillMaxWidth()) {
                ToggleRow("Arifa za ombi la safari", state.notificationsEnabled, onNotificationsChanged)
                Spacer(Modifier.height(RSSpacing.M))
                Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                Spacer(Modifier.height(RSSpacing.M))
                ToggleRow("Mlio wa arifa", state.soundEnabled, onSoundChanged)
            }

            Spacer(Modifier.height(RSSpacing.M))
            RSSectionHeader("LUGHA")
            RSCard(modifier = Modifier.fillMaxWidth()) {
                AppLanguage.entries.forEach { language ->
                    SelectRow(
                        label = language.displayName,
                        selected = state.language == language,
                        onClick = { onLanguageChanged(language) },
                    )
                    if (language != AppLanguage.entries.last()) {
                        Spacer(Modifier.height(RSSpacing.S))
                    }
                }
            }

            Spacer(Modifier.height(RSSpacing.M))
            RSSectionHeader("RAMANI")
            RSCard(modifier = Modifier.fillMaxWidth()) {
                NavigationPreference.entries.forEach { pref ->
                    SelectRow(
                        label = pref.displayName,
                        selected = state.preferredNavigationApp == pref,
                        onClick = { onNavigationPreferenceChanged(pref) },
                    )
                    if (pref != NavigationPreference.entries.last()) {
                        Spacer(Modifier.height(RSSpacing.S))
                    }
                }
            }

            Spacer(Modifier.height(RSSpacing.M))
            RSSectionHeader("FARAGHA")
            RSCard(modifier = Modifier.fillMaxWidth()) {
                ToggleRow(
                    "Toa eneo wakati mtandaoni tu",
                    state.shareLocationOnlyWhileOnline,
                    onShareLocationChanged,
                )
            }

            Spacer(Modifier.height(RSSpacing.M))
            RSSectionHeader("KUHUSU")
            RSCard(modifier = Modifier.fillMaxWidth()) {
                InfoRow("RideShareTZ Driver", "Toleo 1.0")
                Spacer(Modifier.height(RSSpacing.M))
                Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                Spacer(Modifier.height(RSSpacing.M))
                InfoRow("Msaada na ushauri", "+255 712 000 100")
            }

            Spacer(Modifier.weight(1f))

            RSDangerButton(
                text = if (state.isLoggingOut) "Inatoka..." else "TOKA KWENYE AKAUNTI",
                onClick = onLogout,
                enabled = !state.isLoggingOut,
                isLoading = state.isLoggingOut,
            )
            Spacer(Modifier.height(RSSpacing.XL))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RSType.Body, modifier = Modifier.weight(1f))
        SwitchLikeToggle(checked = checked, onToggle = onToggle)
    }
}

/**
 * Large driver-friendly switch built from primitives to keep the design system
 * self-contained (no Material switch colors leaking in).
 */
@Composable
private fun SwitchLikeToggle(checked: Boolean, onToggle: (Boolean) -> Unit) {
    val thumbColor = if (checked) RSColor.Primary else RSColor.TextDisabled
    val trackColor = if (checked) RSColor.PrimaryDim else RSColor.SurfaceElevated
    Row(
        modifier = Modifier
            .height(RSShape.ControlHeight / 2)
            .clickable { onToggle(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = RSSpacing.XXL, height = RSSpacing.XL)
                .background(trackColor, RSShape.Pill),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(horizontal = RSSpacing.XS)
                    .size(RSSpacing.L)
                    .background(thumbColor, CircleShape)
            )
        }
    }
}

@Composable
private fun SelectRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RSType.Body)
        Box(
            Modifier
                .size(RSSpacing.XL)
                .border(RSShape.Hairline, RSColor.Outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(RSSpacing.M)
                        .background(RSColor.Primary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = RSType.Label)
        Text(value, style = RSType.Label.copy(color = RSColor.TextSecondary))
    }
}


@Preview
@Composable
private fun SettingsPreview() {
    RideShareDriverTheme {
        SettingsContent(
            state = SettingsUiState(),
            onNotificationsChanged = {}, onSoundChanged = {},
            onLanguageChanged = {}, onNavigationPreferenceChanged = {},
            onShareLocationChanged = {}, onLogout = {},
        )
    }
}
