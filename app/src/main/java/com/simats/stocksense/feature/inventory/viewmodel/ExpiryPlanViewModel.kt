package com.simats.stocksense.feature.inventory.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simats.stocksense.data.model.ExpiryExpiredItemDto
import com.simats.stocksense.data.model.ExpiryOnTrackItemDto
import com.simats.stocksense.data.model.ExpiryPlanItemDto
import com.simats.stocksense.data.repository.DashboardRepository
import com.simats.stocksense.data.repository.InventoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ExpiryPlanUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val items: List<ExpiryPlanItemDto> = emptyList(),
    val expiredItems: List<ExpiryExpiredItemDto> = emptyList(),
    val onTrackItems: List<ExpiryOnTrackItemDto> = emptyList(),
    val expiredLossTotal: Double = 0.0,
    val isWritingOff: Boolean = false,
    val source: String? = null
)

class ExpiryPlanViewModel(
    private val repository: InventoryRepository = InventoryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpiryPlanUiState())
    val uiState: StateFlow<ExpiryPlanUiState> = _uiState.asStateFlow()

    init {
        loadPlans()
    }

    fun loadPlans(ai: Int? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            repository.fetchExpiryPlans(ai = ai).fold(
                onSuccess = { data ->
                    _uiState.value = ExpiryPlanUiState(
                        isLoading = false,
                        errorMessage = null,
                        items = data.items.orEmpty(),
                        expiredItems = data.expiredItems.orEmpty(),
                        onTrackItems = data.onTrackItems.orEmpty(),
                        expiredLossTotal = data.expiredLossTotal ?: 0.0,
                        source = data.source
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Failed to load expiry offer plans."
                    )
                }
            )
        }
    }

    fun writeOffExpired(
        item: ExpiryExpiredItemDto,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.isWritingOff) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isWritingOff = true)
            repository.writeOffExpired(item.productId).fold(
                onSuccess = { data ->
                    val unitsRemoved = data.unitsRemoved ?: item.units
                    val lossWhole = (data.loss ?: item.lossAtCost).roundToInt()
                    _uiState.value = _uiState.value.copy(
                        isWritingOff = false,
                        expiredItems = _uiState.value.expiredItems.filterNot { it.productId == item.productId },
                        expiredLossTotal = _uiState.value.expiredLossTotal + lossWhole
                    )
                    DashboardRepository.markStale()
                    onSuccess("$unitsRemoved units removed, loss Rs $lossWhole")
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(isWritingOff = false)
                    onError(err.message ?: "Failed to remove expired stock.")
                }
            )
        }
    }
}
