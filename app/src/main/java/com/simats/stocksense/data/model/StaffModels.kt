package com.simats.stocksense.data.model

import com.google.gson.annotations.SerializedName

data class StaffAccount(
    val id: Int = 0,
    @SerializedName("shop_owner_id") val shopOwnerId: Int = 0,
    val name: String = "",
    val username: String = "",
    val status: String = "active",
    @SerializedName("failed_attempts") val failedAttempts: Int = 0,
    @SerializedName("locked_until") val lockedUntil: String? = null,
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("last_login_at") val lastLoginAt: String? = null
) {
    val isActive: Boolean
        get() = status.equals("active", ignoreCase = true)
}

data class CreateStaffRequest(
    val name: String,
    val username: String,
    val pin: String
)

data class UpdateStaffRequest(
    @SerializedName("staff_id") val staffId: Int,
    val name: String? = null,
    val status: String? = null,
    val pin: String? = null
)

data class StaffListData(
    val count: Int = 0,
    @SerializedName("max_staff") val maxStaff: Int = 10,
    val staff: List<StaffAccount> = emptyList()
)

data class StaffListResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: StaffListData? = null
)

data class StaffMutationData(
    val staff: StaffAccount? = null
)

data class StaffMutationResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: StaffMutationData? = null
)

data class DeleteStaffRequest(
    @SerializedName("staff_id") val staffId: Int
)

data class StaffDeleteData(
    @SerializedName("deleted_staff_id") val deletedStaffId: Int = 0,
    @SerializedName("staff_id") val staffId: Int = 0
)

data class StaffDeleteResponse(
    val status: Boolean = false,
    val message: String? = null,
    val data: StaffDeleteData? = null
)
