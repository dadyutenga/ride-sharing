package com.qarmalabs.ridesaretz.driver.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import com.qarmalabs.ridesaretz.driver.model.HistoryFilter
import com.qarmalabs.ridesaretz.driver.model.HistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    val items: List<HistoryItem> = emptyList(),
    val filter: HistoryFilter = HistoryFilter.ALL,
    val errorMessage: String? = null,
) {
    /** Filtering is pure presentation state derivation — computed, not stored twice. */
    val visibleItems: List<HistoryItem>
        get() = com.qarmalabs.ridesaretz.driver.data.RideRepository.filterHistory(items, filter)
}

class HistoryViewModel(
    private val rideRepository: com.qarmalabs.ridesaretz.driver.data.RideRepository = DriverAppGraph.rideRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state

    private var loadedOnce = false

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            rideRepository.loadHistory()
                .onSuccess {
                    loadedOnce = true
                    _state.value = _state.value.copy(
                        isLoading = false,
                        items = rideRepository.history.value,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        // Keep previously loaded items; show recoverable error banner.
                        errorMessage = if (loadedOnce) null else "Imeshindikana kupakia historia",
                    )
                }
        }
    }

    fun setFilter(filter: HistoryFilter) {
        _state.value = _state.value.copy(filter = filter)
    }
}
