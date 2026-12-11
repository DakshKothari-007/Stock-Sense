package com.simats.stocksense.feature.analytics.model

import androidx.annotation.Keep

@Keep
data class BillReceiptData(
    val shopName: String,
    val billNo: String,
    val dateFormatted: String,
    val items: List<BillReceiptItem>,
    val totalAmount: Double,
    val bundleDiscount: Double = 0.0,
    val totalQuantity: Int,
    val totalItems: Int = items.size,
    val thankYouMessage: String = "Thank you for shopping!",
    val gstin: String? = null,
    val location: String? = null,
    val billedBy: String? = null
)

@Keep
data class BillReceiptItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double,
    val lineTotal: Double,
    val originalPrice: Double? = null,
    val offerDiscountPct: Double? = null
)

sealed class PhoneNumberValidationResult {
    object Empty : PhoneNumberValidationResult()
    data class Valid(val formattedNumber: String) : PhoneNumberValidationResult()
    data class Invalid(val errorMessage: String) : PhoneNumberValidationResult()
}

