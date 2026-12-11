package com.simats.stocksense.data.repository

import com.simats.stocksense.core.network.NetworkClient
import com.simats.stocksense.core.network.OffersApiService
import com.simats.stocksense.data.model.ActiveOfferDto
import com.simats.stocksense.data.model.BundleOfferDto
import com.simats.stocksense.data.model.BundleOffersListData
import com.simats.stocksense.data.model.EndBundleOfferRequest
import com.simats.stocksense.data.model.StartProductOfferRequest
import com.simats.stocksense.data.model.StopProductOfferRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class OffersRepository(
    private val apiService: OffersApiService = NetworkClient.createService()
) {
    suspend fun getOffers(status: String? = null): Result<BundleOffersListData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getOffers(status = status)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status == true && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body?.message ?: "Failed to load bundle offers."))
                }
            } else if (response.code() == 401) {
                Result.failure(UnauthorizedException("Session expired. Please log in again."))
            } else {
                Result.failure(Exception("Unable to load bundle offers (${response.code()})."))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Network error while loading bundle offers."))
        }
    }

    suspend fun endOffer(offerId: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.endOffer(EndBundleOfferRequest(offerId = offerId))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(body?.message ?: "Failed to end offer."))
                }
            } else if (response.code() == 401) {
                Result.failure(UnauthorizedException("Session expired. Please log in again."))
            } else {
                Result.failure(Exception("Unable to end offer (${response.code()})."))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Network error while ending offer."))
        }
    }

    suspend fun findActiveOfferPartnerName(productId: Int): String? {
        if (productId <= 0) return null
        val res = getOffers(status = "active")
        val offers: List<BundleOfferDto> = res.getOrNull()?.offers ?: return null
        val match = offers.firstOrNull {
            it.status.equals("active", ignoreCase = true) &&
                (it.product1.productId == productId || it.product2.productId == productId)
        } ?: return null
        return if (match.product1.productId == productId) match.product2.name else match.product1.name
    }

    private fun extractMessage(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return try {
            JSONObject(errorBody).optString("message").takeIf { it.isNotBlank() } ?: fallback
        } catch (_: Throwable) {
            fallback
        }
    }

    suspend fun startProductOffer(productId: Int, planType: String): Result<ActiveOfferDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.startProductOffer(StartProductOfferRequest(productId, planType))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status == true) {
                    Result.success(body.data?.offer)
                } else {
                    Result.failure(Exception(body?.message ?: "Could not start offer plan."))
                }
            } else if (response.code() == 401) {
                Result.failure(UnauthorizedException("Session expired. Please log in again."))
            } else {
                Result.failure(Exception(extractMessage(response.errorBody()?.string(), "Could not start offer (${response.code()}).")))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Network error while starting offer."))
        }
    }

    suspend fun stopProductOffer(productId: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.stopProductOffer(StopProductOfferRequest(productId))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(body?.message ?: "Could not stop offer."))
                }
            } else if (response.code() == 401) {
                Result.failure(UnauthorizedException("Session expired. Please log in again."))
            } else {
                Result.failure(Exception(extractMessage(response.errorBody()?.string(), "Could not stop offer (${response.code()}).")))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Network error while stopping offer."))
        }
    }

    suspend fun getActiveProductOffers(): Result<List<ActiveOfferDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getActiveProductOffers()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.status == true) {
                    Result.success(body.data?.offers.orEmpty())
                } else {
                    Result.failure(Exception(body?.message ?: "Failed to load active offers."))
                }
            } else if (response.code() == 401) {
                Result.failure(UnauthorizedException("Session expired. Please log in again."))
            } else {
                Result.failure(Exception(extractMessage(response.errorBody()?.string(), "Unable to load active offers (${response.code()}).")))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Network error while loading active offers."))
        }
    }
}
