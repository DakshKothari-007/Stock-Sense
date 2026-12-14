package com.simats.stocksense.feature.inventory.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simats.stocksense.data.model.ActiveOfferDto
import com.simats.stocksense.data.model.ExpiryExpiredItemDto
import com.simats.stocksense.data.model.ExpiryOnTrackItemDto
import com.simats.stocksense.data.model.ExpiryPlanItemDto
import com.simats.stocksense.data.repository.DashboardRepository
import com.simats.stocksense.data.repository.InventoryRepository
import com.simats.stocksense.data.repository.OffersRepository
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
    val activeOffers: List<ActiveOfferDto> = emptyList(),
    val sellingPriceByProductId: Map<Int, Double> = emptyMap(),
    val expiredLossTotal: Double = 0.0,
    val isWritingOff: Boolean = false,
    val isOfferActionRunning: Boolean = false,
    val source: String? = null
)

class ExpiryPlanViewModel(
    private val repository: InventoryRepository = InventoryRepository(),
    private val offersRepository: OffersRepository = OffersRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpiryPlanUiState())
    val uiState: StateFlow<ExpiryPlanUiState> = _uiState.asStateFlow()

    init {
        loadPlans()
    }

    fun loadPlans(ai: Int? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val activeList = offersRepository.getActiveProductOffers().getOrElse { emptyList() }
            val priceMap = repository.fetchProducts(expiry = "at_risk", limit = 200)
                .getOrNull()?.products.orEmpty()
                .mapNotNull { prod ->
                    val pid = prod.id?.toString()?.toDoubleOrNull()?.toInt() ?: return@mapNotNull null
                    val p = prod.rawPrice ?: prod.price?.toString()?.replace("₹", "")?.replace(",", "")?.trim()?.toDoubleOrNull()
                    if (p != null && p > 0.0) pid to p else null
                }.toMap()
            repository.fetchExpiryPlans(ai = ai).fold(
                onSuccess = { data ->
                    _uiState.value = ExpiryPlanUiState(
                        isLoading = false,
                        errorMessage = null,
                        items = data.items.orEmpty(),
                        expiredItems = data.expiredItems.orEmpty(),
                        onTrackItems = data.onTrackItems.orEmpty(),
                        activeOffers = activeList,
                        sellingPriceByProductId = priceMap,
                        expiredLossTotal = data.expiredLossTotal ?: 0.0,
                        source = data.source
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        activeOffers = activeList,
                        sellingPriceByProductId = priceMap,
                        errorMessage = err.message ?: "Failed to load expiry offer plans."
                    )
                }
            )
        }
    }

    fun startOffer(
        productId: Int,
        productName: String,
        planType: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.isOfferActionRunning) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isOfferActionRunning = true)
            offersRepository.startProductOffer(productId, planType).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(isOfferActionRunning = false)
                    DashboardRepository.markStale()
                    loadPlans()
                    onSuccess("Started $planType plan for $productName")
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(isOfferActionRunning = false)
                    onError(err.message ?: "Failed to start offer plan.")
                }
            )
        }
    }

    fun stopOffer(
        productId: Int,
        productName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.isOfferActionRunning) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isOfferActionRunning = true)
            offersRepository.stopProductOffer(productId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(isOfferActionRunning = false)
                    DashboardRepository.markStale()
                    loadPlans()
                    onSuccess("Stopped offer for $productName")
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(isOfferActionRunning = false)
                    onError(err.message ?: "Failed to stop offer.")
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
                    val lossWhole = (data.costValue ?: data.loss ?: item.lossAtCost).roundToInt()
                    _uiState.value = _uiState.value.copy(
                        isWritingOff = false,
                        expiredItems = _uiState.value.expiredItems.filterNot { it.productId == item.productId },
                        expiredLossTotal = _uiState.value.expiredLossTotal + lossWhole
                    )
                    DashboardRepository.markStale()
                    loadPlans()
                    onSuccess("$unitsRemoved expired units removed (₹$lossWhole)")
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(isWritingOff = false)
                    onError(err.message ?: "Failed to remove expired stock.")
                }
            )
        }
    }
}
