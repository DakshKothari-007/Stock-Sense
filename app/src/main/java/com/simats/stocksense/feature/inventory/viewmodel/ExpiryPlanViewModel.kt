package com.simats.stocksense.feature.inventory.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simats.stocksense.data.model.ExpiryExpiredItemDto
import com.simats.stocksense.data.model.ExpiryOnTrackItemDto
import com.simats.stocksense.data.model.ExpiryPlanItemDto
import com.simats.stocksense.data.repository.InventoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExpiryPlanUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val items: List<ExpiryPlanItemDto> = emptyList(),
    val expiredItems: List<ExpiryExpiredItemDto> = emptyList(),
    val onTrackItems: List<ExpiryOnTrackItemDto> = emptyList(),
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
}
