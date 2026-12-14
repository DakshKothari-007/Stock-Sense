package com.simats.stocksense.data.model

/**
 * Model representing an inventory item on the Inventory screen and product detail flows.
 */
data class InventoryProduct(
    val id: String = "",
    val name: String = "",
    val sku: String = "",
    val price: String = "",
    val status: String? = null,
    val statusColorHex: Long = 0xFF98621A,
    val units: String = "0",
    val iconType: Int = 2, // 0: Milk, 1: Cookie, 2: Box, 3: Tea
    val iconKey: String? = null,
    val category: String? = null,
    val minStockThreshold: Int = 10,
    val costPrice: String? = null,
    val rawPrice: Double = 0.0,
    val rawUnits: Int = 0,
    val totalUnits: Int? = null,
    val usableUnits: Int? = null,
    val expiredUnits: Int? = null,
    val batchUnits: Int? = null,
    val description: String? = null,
    val mfgDate: String? = null,
    val expiryDate: String? = null,
    val daysToExpiry: Int? = null,
    val expiryStatus: String? = null,
    val shelfLifeUsedPct: Double? = null,
    val activeOffer: ActiveOfferDto? = null
)
