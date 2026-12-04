package com.simats.stocksense.feature.auth.viewmodel

import android.content.Context
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simats.stocksense.data.repository.AuthRepository
import com.simats.stocksense.data.repository.InventoryRepository
import com.simats.stocksense.data.repository.UnauthorizedException
import com.simats.stocksense.feature.inventory.util.ExportCsvException
import com.simats.stocksense.feature.inventory.util.ProductCsvExportHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Unified UI state representing async operations for loading, errors, and success.
 */
data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val bannerError: String? = null,
    val lockRetryAfterSeconds: Int = 0,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

data class SignUpUiState(
    val fullName: String = "",
    val shopName: String = "",
    val location: String = "",
    val storeType: String = "Neighbourhood supermarket",
    val currency: String = "INR (₹)",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isSubmitted: Boolean = false,
    val errorMessage: String? = null
)

data class DeleteAccountUiState(
    val password: String = "",
    val confirmText: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSessionExpired: Boolean = false,
    val isSuccess: Boolean = false,
    val isExportingCsv: Boolean = false,
    val exportErrorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val inventoryRepository: InventoryRepository = InventoryRepository(),
    private val backgroundScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : ViewModel() {

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _signUpState = MutableStateFlow(SignUpUiState())
    val signUpState: StateFlow<SignUpUiState> = _signUpState.asStateFlow()

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _deleteAccountState = MutableStateFlow(DeleteAccountUiState())
    val deleteAccountState: StateFlow<DeleteAccountUiState> = _deleteAccountState.asStateFlow()

    private var lockoutJob: Job? = null

    // -------------------------------------------------------------
    // Input State Modifiers
    // -------------------------------------------------------------

    fun updateLoginEmail(email: String) {
        _loginState.update { it.copy(email = email, emailError = null, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateLoginPassword(password: String) {
        _loginState.update { it.copy(password = password, passwordError = null, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun startLockoutCountdown(seconds: Int) {
        lockoutJob?.cancel()
        if (seconds <= 0) {
            _loginState.update { it.copy(lockRetryAfterSeconds = 0, bannerError = null) }
            return
        }
        _loginState.update {
            it.copy(
                lockRetryAfterSeconds = seconds,
                bannerError = formatLockoutMessage(seconds)
            )
        }
        lockoutJob = viewModelScope.launch(Dispatchers.Default) {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                if (remaining > 0) {
                    _loginState.update {
                        it.copy(
                            lockRetryAfterSeconds = remaining,
                            bannerError = formatLockoutMessage(remaining)
                        )
                    }
                } else {
                    _loginState.update {
                        it.copy(
                            lockRetryAfterSeconds = 0,
                            bannerError = null
                        )
                    }
                }
            }
        }
    }

    fun formatLockoutMessage(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        val timeStr = String.format("%d:%02d", mins, secs)
        return "Too many failed attempts. Try again in $timeStr"
    }

    // -------------------------------------------------------------
    // Login Operations
    // -------------------------------------------------------------

    /**
     * Executes login with input validation, viewModelScope coroutine, and real backend authentication.
     */
    fun onLogin(email: String, password: String, onSuccess: () -> Unit = {}) {
        // Prevent submission if currently locked out
        if (_loginState.value.lockRetryAfterSeconds > 0) {
            return
        }

        val trimmedEmail = email.trim().lowercase()

        // 1. Phone-side validation
        if (trimmedEmail.isBlank() || !isValidEmail(trimmedEmail)) {
            val error = "Enter a valid email"
            _loginState.update { it.copy(emailError = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        if (password.isBlank()) {
            val error = "Please enter your password"
            _loginState.update { it.copy(passwordError = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        _loginState.update {
            it.copy(
                email = trimmedEmail,
                isLoading = true,
                emailError = null,
                passwordError = null,
                errorMessage = null
            )
        }
        _authUiState.update { it.copy(isLoading = true, errorMessage = null, isSuccess = false) }

        viewModelScope.launch {
            val result = authRepository.login(trimmedEmail, password)
            result.fold(
                onSuccess = {
                    lockoutJob?.cancel()
                    _loginState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true,
                            emailError = null,
                            passwordError = null,
                            bannerError = null,
                            lockRetryAfterSeconds = 0,
                            errorMessage = null
                        )
                    }
                    _authUiState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    onSuccess()
                },
                onFailure = { err ->
                    _loginState.update { it.copy(isLoading = false, isSuccess = false) }
                    _authUiState.update { it.copy(isLoading = false, isSuccess = false) }

                    if (err is com.simats.stocksense.data.model.LoginApiException) {
                        when (err.errorCode) {
                            "EMAIL_NOT_FOUND" -> {
                                val msg = err.message ?: "No account found with this email"
                                _loginState.update { it.copy(emailError = msg) }
                            }
                            "WRONG_PASSWORD" -> {
                                val attempts = err.attemptsLeft ?: 0
                                val attemptsText = if (attempts == 1) "1 attempt left" else "$attempts attempts left"
                                val msg = "Invalid password. $attemptsText"
                                _loginState.update { it.copy(passwordError = msg) }
                            }
                            "ACCOUNT_LOCKED" -> {
                                val retrySecs = err.retryAfterSeconds ?: 300
                                startLockoutCountdown(retrySecs)
                            }
                            else -> {
                                val msg = err.message ?: "Login failed."
                                _loginState.update { it.copy(errorMessage = msg) }
                                _authUiState.update { it.copy(errorMessage = msg) }
                            }
                        }
                    } else {
                        val errorMsg = err.message ?: "Login failed. Please check your credentials."
                        _loginState.update { it.copy(errorMessage = errorMsg) }
                        _authUiState.update { it.copy(errorMessage = errorMsg) }
                    }
                }
            )
        }
    }

    fun updateSignUpFullName(name: String) {
        _signUpState.update { it.copy(fullName = name, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpShopName(shop: String) {
        _signUpState.update { it.copy(shopName = shop, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpLocation(location: String) {
        _signUpState.update { it.copy(location = location, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpStoreType(storeType: String) {
        _signUpState.update { it.copy(storeType = storeType, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpCurrency(currency: String) {
        _signUpState.update { it.copy(currency = currency, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpEmail(email: String) {
        _signUpState.update { it.copy(email = email, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpPassword(password: String) {
        _signUpState.update { it.copy(password = password, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateSignUpConfirmPassword(confirm: String) {
        _signUpState.update { it.copy(confirmPassword = confirm, errorMessage = null) }
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun updateForgotPasswordEmail(email: String) {
        _forgotPasswordState.update { it.copy(email = email, errorMessage = null) }
    }

    /**
     * Bridge method for existing LoginScreen.kt callers.
     */
    fun login(onSuccess: () -> Unit) {
        val s = _loginState.value
        onLogin(s.email, s.password, onSuccess)
    }

    // -------------------------------------------------------------
    // Signup Operations
    // -------------------------------------------------------------

    /**
     * Executes signup with input validation, viewModelScope coroutine, and real backend registration.
     */
    fun onSignup(
        fullName: String,
        shopName: String,
        location: String = "",
        storeType: String = "",
        currency: String = "",
        email: String,
        password: String,
        confirmPassword: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val trimmedName = fullName.trim()
        val trimmedShop = shopName.trim()
        val trimmedLocation = location.trim()
        val trimmedStoreType = storeType.trim()
        val trimmedCurrency = currency.trim()
        val trimmedEmail = email.trim().lowercase()

        // Non-empty fields check
        if (trimmedName.isBlank() || trimmedShop.isBlank() || trimmedLocation.isBlank() || trimmedStoreType.isBlank() || trimmedEmail.isBlank() || password.isBlank()) {
            val error = "Please fill in all required fields."
            _signUpState.update { it.copy(errorMessage = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        // Valid email check
        if (!isValidEmail(trimmedEmail)) {
            val error = "Please enter a valid email address."
            _signUpState.update { it.copy(errorMessage = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        // Passwords match check (if confirmPassword provided)
        if (confirmPassword != null && confirmPassword.isNotEmpty() && password != confirmPassword) {
            val error = "Passwords do not match."
            _signUpState.update { it.copy(errorMessage = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        // Minimum password length check (min 6 chars per API_DOCUMENT.md)
        if (password.length < 6) {
            val error = "Password must be at least 6 characters."
            _signUpState.update { it.copy(errorMessage = error, isLoading = false) }
            _authUiState.update { it.copy(errorMessage = error, isLoading = false) }
            return
        }

        _signUpState.update { it.copy(isLoading = true, errorMessage = null) }
        _authUiState.update { it.copy(isLoading = true, errorMessage = null, isSuccess = false) }

        viewModelScope.launch {
            val result = authRepository.signUp(
                fullName = trimmedName,
                shopName = trimmedShop,
                location = trimmedLocation,
                storeType = trimmedStoreType,
                currency = trimmedCurrency,
                email = trimmedEmail,
                password = password
            )
            result.fold(
                onSuccess = {
                    _signUpState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    _authUiState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    onSuccess()
                },
                onFailure = { err ->
                    val errorMsg = err.message ?: "Registration failed. Please try again."
                    _signUpState.update { it.copy(isLoading = false, errorMessage = errorMsg, isSuccess = false) }
                    _authUiState.update { it.copy(isLoading = false, errorMessage = errorMsg, isSuccess = false) }
                }
            )
        }
    }

    /**
     * Bridge method for existing SignUpScreen.kt callers.
     */
    fun signUp(onSuccess: () -> Unit) {
        val s = _signUpState.value
        val confirm = if (s.confirmPassword.isNotBlank()) s.confirmPassword else null
        onSignup(
            fullName = s.fullName,
            shopName = s.shopName,
            location = s.location,
            storeType = s.storeType,
            currency = s.currency,
            email = s.email,
            password = s.password,
            confirmPassword = confirm,
            onSuccess = onSuccess
        )
    }

    // -------------------------------------------------------------
    // Logout Operations
    // -------------------------------------------------------------

    fun logout(onComplete: () -> Unit = {}) {
        val savedToken = authRepository.clearLocalSession()
        onComplete()
        _authUiState.update { AuthUiState() }
        _loginState.update { LoginUiState(email = "", password = "") }
        backgroundScope.launch {
            authRepository.revokeTokenInBackground(savedToken)
        }
    }

    fun sendPasswordReset() {
        val success = authRepository.sendPasswordReset(_forgotPasswordState.value.email)
        if (success) {
            _forgotPasswordState.update { it.copy(isSubmitted = true, errorMessage = null) }
        } else {
            _forgotPasswordState.update { it.copy(errorMessage = "Please enter a valid email address.") }
        }
    }

    fun clearForgotPasswordState() {
        _forgotPasswordState.value = ForgotPasswordUiState()
    }

    fun resetPassword(
        email: String,
        newPassword: String,
        confirmPassword: String,
        expectedAccountEmail: String? = null,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        if (_forgotPasswordState.value.isLoading) return

        val trimmedEmail = email.trim().lowercase()
        if (trimmedEmail.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
            val msg = "Please fill in all fields."
            _forgotPasswordState.update { it.copy(errorMessage = msg) }
            onError(msg)
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            val msg = "Please enter a valid email address."
            _forgotPasswordState.update { it.copy(errorMessage = msg) }
            onError(msg)
            return
        }

        if (!expectedAccountEmail.isNullOrBlank() &&
            !trimmedEmail.equals(expectedAccountEmail.trim(), ignoreCase = true)
        ) {
            val msg = "This email does not match your account."
            _forgotPasswordState.update { it.copy(errorMessage = msg) }
            onError(msg)
            return
        }

        if (newPassword.length < 8) {
            val msg = "Password must be at least 8 characters."
            _forgotPasswordState.update { it.copy(errorMessage = msg) }
            onError(msg)
            return
        }

        if (newPassword != confirmPassword) {
            val msg = "Passwords do not match."
            _forgotPasswordState.update { it.copy(errorMessage = msg) }
            onError(msg)
            return
        }

        _forgotPasswordState.update { it.copy(isLoading = true, errorMessage = null, isSubmitted = false) }
        viewModelScope.launch {
            val result = authRepository.resetPassword(
                email = trimmedEmail,
                newPassword = newPassword,
                confirmPassword = confirmPassword
            )
            result.fold(
                onSuccess = {
                    _forgotPasswordState.update { it.copy(isLoading = false, isSubmitted = true, errorMessage = null) }
                    onSuccess()
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to update password. Please try again."
                    _forgotPasswordState.update {
                        it.copy(
                            isLoading = false,
                            isSubmitted = false,
                            errorMessage = msg
                        )
                    }
                    onError(msg)
                }
            )
        }
    }

    // -------------------------------------------------------------
    // Delete Account Operations
    // -------------------------------------------------------------

    fun updateDeletePassword(password: String) {
        _deleteAccountState.update { it.copy(password = password, errorMessage = null) }
    }

    fun updateDeleteConfirmText(confirmText: String) {
        _deleteAccountState.update { it.copy(confirmText = confirmText, errorMessage = null) }
    }

    fun clearDeleteAccountState() {
        _deleteAccountState.value = DeleteAccountUiState()
    }

    fun exportProductsCsv(context: Context, fileName: String? = null) {
        if (_deleteAccountState.value.isExportingCsv) return

        _deleteAccountState.update { it.copy(isExportingCsv = true, exportErrorMessage = null) }
        val appContext = context.applicationContext

        viewModelScope.launch {
            val result = ProductCsvExportHelper.downloadAndShare(
                context = appContext,
                inventoryRepository = inventoryRepository,
                chosenFileName = fileName
            )
            result.fold(
                onSuccess = {
                    _deleteAccountState.update { it.copy(isExportingCsv = false, exportErrorMessage = null) }
                },
                onFailure = { err ->
                    val expired = err is UnauthorizedException ||
                        (err as? ExportCsvException)?.error?.isSessionExpired == true
                    val mapped = ProductCsvExportHelper.mapExportError(throwable = err)
                    _deleteAccountState.update {
                        it.copy(
                            isExportingCsv = false,
                            isSessionExpired = it.isSessionExpired || expired,
                            exportErrorMessage = if (expired) null else mapped.message
                        )
                    }
                }
            )
        }
    }

    fun deleteAccount(
        onSuccess: (String) -> Unit,
        onSessionExpired: () -> Unit
    ) {
        val state = _deleteAccountState.value
        if (state.password.isBlank() || state.confirmText != "DELETE") {
            return
        }

        _deleteAccountState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.deleteAccount(
                password = state.password,
                confirmText = state.confirmText
            )
            result.fold(
                onSuccess = { res ->
                    try {
                        com.simats.stocksense.feature.ai.AiChatStore.clear()
                    } catch (_: Throwable) {}
                    _deleteAccountState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    val msg = res.message ?: "Your account has been deleted."
                    onSuccess(msg)
                },
                onFailure = { err ->
                    if (err is com.simats.stocksense.data.repository.UnauthorizedException) {
                        _deleteAccountState.update { it.copy(isLoading = false, isSessionExpired = true) }
                        onSessionExpired()
                    } else {
                        val errorMsg = err.message ?: "Failed to delete account."
                        _deleteAccountState.update { it.copy(isLoading = false, errorMessage = errorMsg) }
                    }
                }
            )
        }
    }

    private fun isValidEmail(email: String): Boolean {
        if (email.isBlank()) return false
        val regex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return try {
            Patterns.EMAIL_ADDRESS?.matcher(email)?.matches() ?: regex.matches(email)
        } catch (_: Throwable) {
            regex.matches(email)
        }
    }
}
