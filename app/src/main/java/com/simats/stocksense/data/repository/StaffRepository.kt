package com.simats.stocksense.data.repository

import com.google.gson.Gson
import com.simats.stocksense.core.network.NetworkClient
import com.simats.stocksense.core.network.StaffApiService
import com.simats.stocksense.data.model.CreateStaffRequest
import com.simats.stocksense.data.model.DeleteStaffRequest
import com.simats.stocksense.data.model.StaffAccount
import com.simats.stocksense.data.model.StaffListData
import com.simats.stocksense.data.model.UpdateStaffRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StaffForbiddenException(message: String) : Exception(message)

class StaffRepository(
    private val apiService: StaffApiService = NetworkClient.createService(),
    private val gson: Gson = NetworkClient.gson
) {

    suspend fun listStaff(): Result<StaffListData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.listStaff()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(
                        Exception(body?.message?.ifBlank { "Failed to load staff." } ?: "Failed to load staff.")
                    )
                }
            } else {
                handleHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createStaff(name: String, username: String, pin: String): Result<StaffAccount> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.createStaff(CreateStaffRequest(name = name, username = username, pin = pin))
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.status && body.data?.staff != null) {
                        Result.success(body.data.staff)
                    } else {
                        Result.failure(
                            Exception(
                                body?.message?.ifBlank { "Unable to create staff account." }
                                    ?: "Unable to create staff account."
                            )
                        )
                    }
                } else {
                    handleHttpError(response.code(), response.errorBody()?.string())
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateStaff(
        staffId: Int,
        name: String? = null,
        status: String? = null,
        pin: String? = null
    ): Result<StaffAccount> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateStaff(
                UpdateStaffRequest(
                    staffId = staffId,
                    name = name,
                    status = status,
                    pin = pin
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status && body.data?.staff != null) {
                    Result.success(body.data.staff)
                } else {
                    Result.failure(
                        Exception(
                            body?.message?.ifBlank { "Unable to update staff account." }
                                ?: "Unable to update staff account."
                        )
                    )
                }
            } else {
                handleHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(staffId: Int): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteStaff(DeleteStaffRequest(staffId = staffId))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status) {
                    Result.success(body.data?.deletedStaffId ?: staffId)
                } else {
                    Result.failure(
                        Exception(
                            body?.message?.ifBlank { "Unable to delete staff account." }
                                ?: "Unable to delete staff account."
                        )
                    )
                }
            } else {
                handleHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun <T> handleHttpError(code: Int, errorBody: String?): Result<T> {
        if (code == 401) {
            NetworkClient.getSessionManager()?.clearSession()
            return Result.failure(Exception("Session expired. Please log in again."))
        }
        if (code == 403) {
            return Result.failure(StaffForbiddenException("Only the owner can manage staff."))
        }
        val msg = extractErrorMessage(errorBody, code)
        return Result.failure(Exception(msg))
    }

    private fun extractErrorMessage(errorBody: String?, fallbackCode: Int): String {
        if (errorBody.isNullOrBlank()) return "Server returned error code $fallbackCode"
        return try {
            val map = gson.fromJson(errorBody, Map::class.java)
            map["message"]?.toString()?.ifBlank { "Server returned error code $fallbackCode" }
                ?: "Server returned error code $fallbackCode"
        } catch (_: Exception) {
            "Server returned error code $fallbackCode"
        }
    }
}
