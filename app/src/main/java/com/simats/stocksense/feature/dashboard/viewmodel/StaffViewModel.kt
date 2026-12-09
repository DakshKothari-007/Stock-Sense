package com.simats.stocksense.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simats.stocksense.data.model.StaffAccount
import com.simats.stocksense.data.repository.DashboardRepository
import com.simats.stocksense.data.repository.StaffForbiddenException
import com.simats.stocksense.data.repository.StaffRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StaffUiState(
    val staffList: List<StaffAccount> = emptyList(),
    val maxStaff: Int = 10,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val errorMessage: String? = null,
    val isForbidden: Boolean = false
)

class StaffViewModel(
    private val repository: StaffRepository = StaffRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    companion object {
        private val USERNAME_REGEX = Regex("^[a-z0-9._]{3,20}$")
        private val PIN_REGEX = Regex("^\\d{6}$")
    }

    init {
        loadStaff(isRefresh = false)
    }

    fun loadStaff(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = if (isRefresh && it.staffList.isNotEmpty()) false else !isRefresh,
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }
            val result = repository.listStaff()
            result.onSuccess { data ->
                _uiState.update {
                    it.copy(
                        staffList = data.staff,
                        maxStaff = data.maxStaff,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                        isForbidden = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isForbidden = err is StaffForbiddenException,
                        errorMessage = err.message ?: "Failed to load staff accounts."
                    )
                }
            }
        }
    }

    fun createStaff(
        rawName: String,
        rawUsername: String,
        pin: String,
        onSuccess: (StaffAccount) -> Unit,
        onError: (String) -> Unit
    ) {
        val name = rawName.trim()
        val username = rawUsername.trim().lowercase()
        if (name.isEmpty()) {
            onError("Staff name is required.")
            return
        }
        if (!USERNAME_REGEX.matches(username)) {
            onError("Username must be 3-20 characters: lowercase letters, digits, dot, or underscore.")
            return
        }
        if (!PIN_REGEX.matches(pin)) {
            onError("PIN must be exactly 6 digits.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = repository.createStaff(name = name, username = username, pin = pin)
            _uiState.update { it.copy(isMutating = false) }
            result.onSuccess { created ->
                DashboardRepository.markStale()
                loadStaff(isRefresh = true)
                onSuccess(created)
            }.onFailure { err ->
                if (err is StaffForbiddenException) {
                    _uiState.update {
                        it.copy(isForbidden = true, errorMessage = err.message)
                    }
                }
                onError(err.message ?: "Unable to create staff account.")
            }
        }
    }

    fun renameStaff(
        staffId: Int,
        rawName: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            onError("Staff name is required.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = repository.updateStaff(staffId = staffId, name = name)
            _uiState.update { it.copy(isMutating = false) }
            result.onSuccess {
                DashboardRepository.markStale()
                loadStaff(isRefresh = true)
                onSuccess()
            }.onFailure { err ->
                if (err is StaffForbiddenException) {
                    _uiState.update {
                        it.copy(isForbidden = true, errorMessage = err.message)
                    }
                }
                onError(err.message ?: "Unable to rename staff member.")
            }
        }
    }

    fun toggleStaffStatus(
        staff: StaffAccount,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val nextStatus = if (staff.isActive) "disabled" else "active"
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = repository.updateStaff(staffId = staff.id, status = nextStatus)
            _uiState.update { it.copy(isMutating = false) }
            result.onSuccess {
                DashboardRepository.markStale()
                loadStaff(isRefresh = true)
                onSuccess(nextStatus)
            }.onFailure { err ->
                if (err is StaffForbiddenException) {
                    _uiState.update {
                        it.copy(isForbidden = true, errorMessage = err.message)
                    }
                }
                onError(err.message ?: "Unable to update staff status.")
            }
        }
    }

    fun resetStaffPin(
        staffId: Int,
        newPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!PIN_REGEX.matches(newPin)) {
            onError("PIN must be exactly 6 digits.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = repository.updateStaff(staffId = staffId, pin = newPin)
            _uiState.update { it.copy(isMutating = false) }
            result.onSuccess {
                DashboardRepository.markStale()
                loadStaff(isRefresh = true)
                onSuccess()
            }.onFailure { err ->
                if (err is StaffForbiddenException) {
                    _uiState.update {
                        it.copy(isForbidden = true, errorMessage = err.message)
                    }
                }
                onError(err.message ?: "Unable to reset PIN.")
            }
        }
    }

    fun deleteStaff(
        staffId: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = repository.deleteStaff(staffId = staffId)
            _uiState.update { it.copy(isMutating = false) }
            result.onSuccess {
                DashboardRepository.markStale()
                loadStaff(isRefresh = true)
                onSuccess()
            }.onFailure { err ->
                if (err is StaffForbiddenException) {
                    _uiState.update {
                        it.copy(isForbidden = true, errorMessage = err.message)
                    }
                }
                onError(err.message ?: "Unable to delete staff account.")
            }
        }
    }
}
