package com.qarmalabs.ridesaretz.driver.earnings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qarmalabs.ridesaretz.driver.data.DriverAppGraph
import com.qarmalabs.ridesaretz.driver.model.EarningsSummary
import com.qarmalabs.ridesaretz.driver.model.EarningsTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class EarningsUiState(
    val isLoading: Boolean = true,
    val summary: EarningsSummary? = null,
    val transactions: List<EarningsTransaction> = emptyList(),
    val errorMessage: String? = null,
)

class EarningsViewModel(
    private val rideRepository: com.qarmalabs.ridesaretz.driver.data.RideRepository = DriverAppGraph.rideRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EarningsUiState())
    val state: StateFlow<EarningsUiState> = _state

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            rideRepository.loadEarnings()
                .onSuccess {
                    _state.value = EarningsUiState(
                        isLoading = false,
                        summary = rideRepository.earnings.value,
                        transactions = rideRepository.transactions.value,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Imeshindikana kupakia mapato",
                    )
                }
        }
    }
}
