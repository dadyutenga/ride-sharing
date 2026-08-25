package com.qarmalabs.ridesaretz.driver.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import com.qarmalabs.ridesaretz.driver.model.DriverProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Simple state-hoisting style — profile is static content, MVI would be overkill. */
data class ProfileUiState(
    val isLoading: Boolean = true,
    val profile: DriverProfile? = null,
    val errorMessage: String? = null,
)

class ProfileViewModel(
    private val driverRepository: com.qarmalabs.ridesaretz.driver.data.DriverRepository = DriverAppGraph.driverRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state

    fun load() {
        if (_state.value.profile != null) return // load once
        viewModelScope.launch {
            _state.value = ProfileUiState(isLoading = true)
            delay(350) // INTEGRATION POINT: real fetch latency.
            val profile = driverRepository.profile.value
            _state.value =
                if (profile == null) {
                    ProfileUiState(errorMessage = "Imeshindikana kupakia wasifu")
                } else {
                    ProfileUiState(profile = profile)
                }
        }
    }
}
