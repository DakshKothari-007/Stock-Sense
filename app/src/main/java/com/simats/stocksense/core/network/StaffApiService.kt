package com.simats.stocksense.core.network

import com.simats.stocksense.data.model.CreateStaffRequest
import com.simats.stocksense.data.model.DeleteStaffRequest
import com.simats.stocksense.data.model.StaffDeleteResponse
import com.simats.stocksense.data.model.StaffListResponse
import com.simats.stocksense.data.model.StaffMutationResponse
import com.simats.stocksense.data.model.UpdateStaffRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Retrofit API service for Owner Staff Management (staff/).
 */
interface StaffApiService {

    @GET("staff/list.php")
    suspend fun listStaff(): Response<StaffListResponse>

    @POST("staff/create.php")
    suspend fun createStaff(
        @Body request: CreateStaffRequest
    ): Response<StaffMutationResponse>

    @POST("staff/update.php")
    suspend fun updateStaff(
        @Body request: UpdateStaffRequest
    ): Response<StaffMutationResponse>

    @POST("staff/delete.php")
    suspend fun deleteStaff(
        @Body request: DeleteStaffRequest
    ): Response<StaffDeleteResponse>
}
