package com.qarmalabs.ridesaretz.driver.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Language abstraction. The app currently ships Swahili strings inline; when a
 * full localization strategy lands (e.g. per-platform resource bundles), this
 * enum becomes the selection source and screens read from a Strings interface.
 */
enum class AppLanguage(val displayName: String) {
    KISWAHILI("Kiswahili"),
    ENGLISH("English"),
}

data class SettingsUiState(
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.KISWAHILI,
    val preferredNavigationApp: NavigationPreference = NavigationPreference.GOOGLE_MAPS,
    val shareLocationOnlyWhileOnline: Boolean = true,
    val isLoggingOut: Boolean = false,
)

enum class NavigationPreference(val displayName: String) {
    GOOGLE_MAPS("Google Maps"),
    WAZE("Waze"),
}

class SettingsViewModel(
    private val driverRepository: com.qarmalabs.ridesaretz.driver.data.DriverRepository = DriverAppGraph.driverRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    // INTEGRATION POINT: persist via DataStore/NSUserDefaults-backed settings repository.

    fun setNotifications(enabled: Boolean) {
        _state.value = _state.value.copy(notificationsEnabled = enabled)
    }

    fun setSound(enabled: Boolean) {
        _state.value = _state.value.copy(soundEnabled = enabled)
    }

    fun setLanguage(language: AppLanguage) {
        _state.value = _state.value.copy(language = language)
    }

    fun setNavigationPreference(preference: NavigationPreference) {
        _state.value = _state.value.copy(preferredNavigationApp = preference)
    }

    fun setShareLocationOnlyWhileOnline(enabled: Boolean) {
        _state.value = _state.value.copy(shareLocationOnlyWhileOnline = enabled)
    }

    fun logout(onLoggedOut: () -> Unit) {
        if (_state.value.isLoggingOut) return // guard double logout
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoggingOut = true)
            // Go offline-of-record before ending the session.
            driverRepository.setOnline(false)
            com.qarmalabs.ridesaretz.driver.data.DriverAppGraph.realtimeRepository.setAvailability(false)
            delay(400)
            _state.value = _state.value.copy(isLoggingOut = false)
            onLoggedOut()
        }
    }
}
