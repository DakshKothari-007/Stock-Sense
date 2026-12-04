package com.simats.stocksense.data.repository

import com.simats.stocksense.core.network.AuthApiService
import com.simats.stocksense.core.network.NetworkClient
import com.simats.stocksense.core.network.SessionManager
import com.simats.stocksense.core.network.TokenStore
import com.simats.stocksense.data.model.AuthUser
import com.simats.stocksense.data.model.BaseResponse
import com.simats.stocksense.data.model.DeleteAccountRequest
import com.simats.stocksense.data.model.LoginRequest
import com.simats.stocksense.data.model.LoginResponse
import com.simats.stocksense.data.model.SignUpRequest
import com.simats.stocksense.data.model.SignUpResponse
import com.simats.stocksense.data.model.StoreProfile
import com.simats.stocksense.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Authentication repository executing real backend operations via Retrofit,
 * managing session tokens with SessionManager/TokenStore, and translating network/HTTP errors
 * into friendly user-facing messages.
 */
class AuthRepository(
    private val apiService: AuthApiService = NetworkClient.createService(),
    customSessionManager: SessionManager? = null,
    customTokenStore: TokenStore? = null
) {
    private val _customSessionManager = customSessionManager
    private val _customTokenStore = customTokenStore

    private val sessionManager: SessionManager?
        get() = _customSessionManager ?: NetworkClient.getSessionManager()

    private val tokenStore: TokenStore?
        get() = _customTokenStore ?: NetworkClient.getTokenStore()

    private val _currentUser = MutableStateFlow(
        UserProfile(
            fullName = sessionManager?.getUserFullName() ?: "",
            email = sessionManager?.getUserEmail() ?: "",
            shopName = sessionManager?.getShopName() ?: ""
        )
    )
    val currentUser: StateFlow<UserProfile> = _currentUser.asStateFlow()

    /**
     * Executes login against auth/login.php.
     * On 200, clears previous session and persists Bearer token, expiration, and user details in SessionManager SharedPreferences.
     */
    suspend fun login(email: String, password: String): Result<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val normalizedEmail = email.trim().lowercase()
            val response = apiService.login(LoginRequest(email = normalizedEmail, password = password))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && (body.status == true || body.success == true)) {
                    sessionManager?.clearSession()
                    tokenStore?.clearToken()

                    val token = body.token
                    if (!token.isNullOrBlank()) {
                        sessionManager?.saveSession(token, body.expiresAt, body.user)
                        tokenStore?.saveToken(token, body.expiresAt)
                    }
                    body.user?.let { u ->
                        _currentUser.value = UserProfile(
                            fullName = u.fullName.orEmpty(),
                            email = u.email ?: normalizedEmail,
                            shopName = u.shopName.orEmpty()
                        )
                    }
                    NetworkClient.getAppContext()?.let { ctx ->
                        com.simats.stocksense.core.fcm.FcmTokenManager.registerDeviceTokenAsync(ctx)
                    }
                    Result.success(body)
                } else {
                    Result.failure(Exception(body?.message ?: "Login failed. Please try again."))
                }
            } else {
                val rawError = response.errorBody()?.string()
                val loginError = try {
                    if (!rawError.isNullOrBlank()) {
                        NetworkClient.gson.fromJson(rawError, com.simats.stocksense.data.model.LoginErrorResponse::class.java)
                    } else null
                } catch (_: Exception) {
                    null
                }

                if (loginError?.errorCode != null) {
                    Result.failure(
                        com.simats.stocksense.data.model.LoginApiException(
                            errorCode = loginError.errorCode,
                            attemptsLeft = loginError.attemptsLeft,
                            retryAfterSeconds = loginError.retryAfterSeconds,
                            message = loginError.message ?: parseHttpError(response.code(), rawError)
                        )
                    )
                } else if (response.code() == 429) {
                    Result.failure(
                        com.simats.stocksense.data.model.LoginApiException(
                            errorCode = "ACCOUNT_LOCKED",
                            attemptsLeft = 0,
                            retryAfterSeconds = loginError?.retryAfterSeconds ?: 300,
                            message = loginError?.message ?: "Too many failed login attempts. Account locked for 5 minutes."
                        )
                    )
                } else {
                    val errorMsg = parseHttpError(response.code(), rawError)
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: Throwable) {
            if (e is com.simats.stocksense.data.model.LoginApiException) {
                Result.failure(e)
            } else {
                Result.failure(Exception(parseNetworkException(e)))
            }
        }
    }

    /**
     * Executes signup against auth/signup.php.
     */
    suspend fun signUp(
        fullName: String,
        shopName: String,
        location: String = "",
        storeType: String = "",
        currency: String = "",
        email: String,
        password: String
    ): Result<SignUpResponse> = withContext(Dispatchers.IO) {
        try {
            val normalizedEmail = email.trim().lowercase()
            val request = SignUpRequest(
                fullName = fullName.trim(),
                shopName = shopName.trim(),
                location = location.trim().ifEmpty { null },
                storeType = storeType.trim().ifEmpty { null },
                currency = currency.trim().ifEmpty { null },
                email = normalizedEmail,
                password = password
            )

            val response = apiService.signup(request)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && (body.status == true || body.success == true)) {
                    sessionManager?.clearSession()
                    tokenStore?.clearToken()

                    val token = body.token
                    val userObj = body.user ?: AuthUser(
                        id = body.data?.userId,
                        fullName = fullName.trim(),
                        shopName = shopName.trim(),
                        location = location.trim(),
                        storeType = storeType.trim(),
                        currency = currency.trim(),
                        email = normalizedEmail
                    )
                    if (!token.isNullOrBlank()) {
                        sessionManager?.saveSession(token, body.expiresAt, userObj)
                        tokenStore?.saveToken(token, body.expiresAt)
                    } else {
                        sessionManager?.saveSession(
                            token = "",
                            expiresAt = null,
                            user = userObj
                        )
                    }

                    _currentUser.value = UserProfile(
                        fullName = fullName.trim(),
                        email = normalizedEmail,
                        shopName = shopName.trim()
                    )
                    sessionManager?.saveStoreProfile(
                        StoreProfile(
                            name = shopName.trim(),
                            ownerName = fullName.trim(),
                            email = normalizedEmail,
                            location = location.trim().ifEmpty { "Bengaluru" },
                            storeType = storeType.trim().ifEmpty { "Neighbourhood supermarket" },
                            currency = currency.trim().ifEmpty { "INR (₹)" }
                        )
                    )
                    NetworkClient.getAppContext()?.let { ctx ->
                        com.simats.stocksense.core.fcm.FcmTokenManager.registerDeviceTokenAsync(ctx)
                    }
                    Result.success(body)
                } else {
                    Result.failure(Exception(body?.message ?: "Sign up failed. Please try again."))
                }
            } else {
                val errorMsg = parseHttpError(response.code(), response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(parseNetworkException(e)))
        }
    }

    /**
     * Reads the current auth token, then immediately clears local session, token store,
     * cached user profile, AI chat cache, and stored FCM tokens.
     */
    fun clearLocalSession(): String? {
        val savedToken = sessionManager?.getToken()?.takeIf { it.isNotBlank() }
            ?: tokenStore?.getToken()?.takeIf { it.isNotBlank() }
        sessionManager?.clearSession()
        tokenStore?.clearToken()
        _currentUser.value = UserProfile()
        try {
            com.simats.stocksense.feature.ai.AiChatStore.clear()
        } catch (_: Throwable) {}
        try {
            NetworkClient.getAppContext()?.let { ctx ->
                com.simats.stocksense.core.fcm.FcmTokenManager.clearStoredTokens(ctx)
            }
        } catch (_: Throwable) {}
        return savedToken
    }

    /**
     * Best-effort background FCM unregister and auth/logout.php token revoke.
     * Ignores all failures and timeouts.
     */
    suspend fun revokeTokenInBackground(savedToken: String?) = withContext(Dispatchers.IO) {
        withTimeoutOrNull(10_000L) {
            try {
                NetworkClient.getAppContext()?.let { ctx ->
                    com.simats.stocksense.core.fcm.FcmTokenManager.unregisterAndClearToken(ctx, savedToken)
                }
            } catch (_: Throwable) {}
            if (!savedToken.isNullOrBlank()) {
                try {
                    apiService.logout("Bearer $savedToken")
                } catch (_: Throwable) {}
            }
        }
    }

    /**
     * Clears local session immediately and revokes server token best-effort.
     */
    suspend fun logout(): Result<BaseResponse> {
        val savedToken = clearLocalSession()
        revokeTokenInBackground(savedToken)
        return Result.success(BaseResponse(status = true, message = "Logged out locally."))
    }

    fun hasValidToken(): Boolean = sessionManager?.isLoggedIn() ?: (tokenStore?.hasValidToken() == true)

    fun clearToken() {
        sessionManager?.clearSession()
        tokenStore?.clearToken()
    }

    fun sendPasswordReset(email: String): Boolean {
        return email.isNotBlank() && email.contains("@")
    }

    suspend fun resetPassword(
        email: String,
        newPassword: String,
        confirmPassword: String
    ): Result<BaseResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.resetPassword(
                com.simats.stocksense.data.model.ResetPasswordRequest(
                    email = email.trim().lowercase(),
                    newPassword = newPassword,
                    confirmPassword = confirmPassword
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && (body.status == true || body.success == true)) {
                    Result.success(body)
                } else {
                    Result.failure(Exception("Unable to update password. Please check your details and try again."))
                }
            } else {
                val msg = when (response.code()) {
                    429 -> "Too many attempts, try again later"
                    404 -> "Unable to update password. Please check your details and try again."
                    else -> parseHttpError(response.code(), response.errorBody()?.string())
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception(parseNetworkException(e)))
        }
    }

    /**
     * Executes account deletion against auth/delete_account.php.
     * On 200, clears session and tokens.
     * On 401, clears session/tokens and returns UnauthorizedException.
     * On other errors, returns Exception with parsed server message.
     */
    suspend fun deleteAccount(password: String, confirmText: String): Result<BaseResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteAccount(
                DeleteAccountRequest(
                    currentPassword = password,
                    confirmText = confirmText
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && (body.status == true || body.success == true)) {
                    sessionManager?.clearSession()
                    tokenStore?.clearToken()
                    _currentUser.value = UserProfile()
                    try {
                        com.simats.stocksense.feature.ai.AiChatStore.clear()
                    } catch (_: Throwable) {}
                    NetworkClient.getAppContext()?.let { ctx ->
                        try {
                            com.simats.stocksense.core.fcm.FcmTokenManager.clearLocalTokenOnly(ctx)
                        } catch (_: Throwable) {}
                    }
                    Result.success(body)
                } else {
                    Result.failure(Exception(body?.message ?: "Failed to delete account."))
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string()
                if (code == 401) {
                    sessionManager?.clearSession()
                    tokenStore?.clearToken()
                    _currentUser.value = UserProfile()
                    try {
                        com.simats.stocksense.feature.ai.AiChatStore.clear()
                    } catch (_: Throwable) {}
                    Result.failure(UnauthorizedException(parseHttpError(code, errorBody)))
                } else {
                    val errorMsg = parseHttpError(code, errorBody)
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: Throwable) {
            if (e is UnauthorizedException) {
                Result.failure(e)
            } else {
                Result.failure(Exception(parseNetworkException(e)))
            }
        }
    }

    /**
     * Maps HTTP status codes and error JSON payloads to friendly user-facing messages.
     */
    private fun parseHttpError(code: Int, errorBody: String?): String {
        val serverMessage = try {
            if (!errorBody.isNullOrBlank()) {
                val envelope = NetworkClient.gson.fromJson(errorBody, BaseResponse::class.java)
                envelope?.message
            } else null
        } catch (_: Exception) {
            null
        }

        return when (code) {
            400 -> serverMessage ?: "Invalid request details."
            401 -> serverMessage ?: "Invalid email or password."
            409 -> serverMessage ?: "This email is already registered."
            422 -> serverMessage ?: "Please check the entered values."
            429 -> serverMessage ?: "Too many attempts, try later."
            in 500..599 -> "An unexpected error occurred. Please try again later."
            else -> serverMessage ?: "Request failed with code $code."
        }
    }

    /**
     * Maps network/socket exceptions to friendly user-facing messages.
     */
    private fun parseNetworkException(e: Throwable): String {
        return when (e) {
            is UnknownHostException, is ConnectException -> "No internet connection. Please check your network and try again."
            is SocketTimeoutException -> "Connection timed out. Please try again."
            else -> e.message ?: "An unexpected error occurred. Please try again."
        }
    }
}

class UnauthorizedException(message: String = "Session expired. Please log in again.") : Exception(message)
