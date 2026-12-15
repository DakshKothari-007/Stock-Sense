package com.simats.stocksense.data.model

import com.google.gson.annotations.SerializedName

/**
 * Inventory network response and request models strictly adhering to API_DOCUMENT.md.
 */
data class InventoryProductsResponse(
    @SerializedName("status") val status: Boolean = false,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: InventoryProductsData? = null
)

data class InventoryProductsData(
    @SerializedName("shop_name") val shopName: String? = null,
    @SerializedName("total_products") val totalProducts: Int? = 0,
    @SerializedName("total_count") val totalCount: Int? = 0,
    @SerializedName("page") val page: Int? = 1,
    @SerializedName("limit") val limit: Int? = 0,
    @SerializedName("filter") val filter: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("search") val search: String? = null,
    @SerializedName("products") val products: List<NetworkInventoryProduct>? = emptyList()
)

data class NetworkInventoryProduct(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("price") val price: Any? = null,
    @SerializedName("raw_price") val rawPrice: Double? = null,
    @SerializedName("cost_price") val costPrice: Any? = null,
    @SerializedName("raw_cost_price") val rawCostPrice: Double? = null,
    @SerializedName("units") val units: Any? = null,
    @SerializedName("raw_units") val rawUnits: Int? = null,
    @SerializedName("total_units") val totalUnits: Int? = null,
    @SerializedName("usable_units") val usableUnits: Int? = null,
    @SerializedName("expired_units") val expiredUnits: Int? = null,
    @SerializedName("undated_units") val undatedUnits: Int? = null,
    @SerializedName("batch_units") val batchUnits: Int? = null,
    @SerializedName("min_stock_threshold") val minStockThreshold: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("statusColorHex") val statusColorHex: Long? = null,
    @SerializedName("iconType") val iconType: Int? = null,
    @SerializedName("icon_key") val iconKey: String? = null,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("days_to_expiry") val daysToExpiry: Int? = null,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("shelf_life_used_pct") val shelfLifeUsedPct: Double? = null,
    @SerializedName("active_offer") val activeOffer: ActiveOfferDto? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class AddProductRequest(
    @SerializedName("name") val name: String,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("category") val category: String? = "General",
    @SerializedName("description") val description: String? = "",
    @SerializedName("price") val price: Double,
    @SerializedName("cost_price") val costPrice: Double = 0.0,
    @SerializedName("units") val units: Int,
    @SerializedName("min_stock_threshold") val minStockThreshold: Int = 10,
    @SerializedName("status") val status: String? = null,
    @SerializedName("icon_type") val iconType: Int = 2,
    @SerializedName("icon_key") val iconKey: String? = null,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null
)

data class UpdateProductRequest(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("new_sku") val newSku: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("cost_price") val costPrice: Double? = null,
    @SerializedName("units") val units: Int? = null,
    @SerializedName("min_stock_threshold") val minStockThreshold: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("icon_type") val iconType: Int? = null,
    @SerializedName("icon_key") val iconKey: String? = null,
    @SerializedName("icon_auto") val iconAuto: Boolean? = null,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null
)

data class DeleteProductRequest(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("sku") val sku: String? = null
)

data class InventoryActionResponse(
    @SerializedName("status") val status: Boolean = false,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: InventoryActionData? = null
)

data class InventoryActionData(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("product") val product: AddProductData? = null
)

/**
 * DTO for POST /inventory/add_product.php response according to API_DOCUMENT.md Module 3.3.
 * Captures data.sku returned by the backend (both user-supplied and server-generated SKU).
 */
data class AddProductResponse(
    @SerializedName("status") val status: Boolean = false,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: AddProductData? = null
)

data class AddProductData(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("price") val price: Any? = null,
    @SerializedName("raw_price") val rawPrice: Double? = null,
    @SerializedName("cost_price") val costPrice: Any? = null,
    @SerializedName("raw_cost_price") val rawCostPrice: Double? = null,
    @SerializedName("units") val units: Any? = null,
    @SerializedName("min_stock_threshold") val minStockThreshold: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("iconType") val iconType: Int? = null,
    @SerializedName("icon_key") val iconKey: String? = null
)

data class AddProductResult(
    val message: String = "",
    val sku: String? = null
)

/**
 * Exception carrying the HTTP status code (e.g. 409 Conflict) and message for clean UI handling.
 */
class ApiException(val code: Int, message: String) : Exception(message)

data class ProductDetailResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: ProductDetailData? = null
)

data class ProductDetailData(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("categoryName") val categoryName: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("price") val price: Any? = null,
    @SerializedName("raw_price") val rawPrice: Double? = null,
    @SerializedName("cost_price") val costPrice: Any? = null,
    @SerializedName("raw_cost_price") val rawCostPrice: Double? = null,
    @SerializedName("units") val units: Any? = null,
    @SerializedName("raw_units") val rawUnits: Int? = null,
    @SerializedName("total_units") val totalUnits: Int? = null,
    @SerializedName("usable_units") val usableUnits: Int? = null,
    @SerializedName("expired_units") val expiredUnits: Int? = null,
    @SerializedName("undated_units") val undatedUnits: Int? = null,
    @SerializedName("batch_units") val batchUnits: Int? = null,
    @SerializedName("batches") val batches: List<BatchDto>? = emptyList(),
    @SerializedName("min_stock_threshold") val minStockThreshold: Int? = null,
    @SerializedName("minimumStockThreshold") val minimumStockThreshold: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("statusColorHex") val statusColorHex: Long? = null,
    @SerializedName("iconType") val iconType: Int? = null,
    @SerializedName("icon_key") val iconKey: String? = null,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("days_to_expiry") val daysToExpiry: Int? = null,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("shelf_life_used_pct") val shelfLifeUsedPct: Double? = null,
    @SerializedName("active_offer") val activeOffer: ActiveOfferDto? = null,
    @SerializedName("stock_cover_days") val stockCoverDays: Double? = null,
    @SerializedName("unitsToReorder") val unitsToReorder: Int? = null,
    @SerializedName("suggested_reorder_units") val suggestedReorderUnits: Int? = null,
    @SerializedName("on_order_units") val onOrderUnits: Int? = null,
    @SerializedName("estimatedCost") val estimatedCost: Any? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("product") val product: ProductDetailData? = null
)

data class ProductHistoryResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: ProductHistoryData? = null
)

data class ProductHistoryData(
    @SerializedName("product_id") val productId: Int? = null,
    @SerializedName("product_name") val productName: String? = null,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("days_count") val daysCount: Int? = 7,
    @SerializedName("total_units_sold") val totalUnitsSold: Int? = 0,
    @SerializedName("total_revenue") val totalRevenue: Double? = 0.0,
    @SerializedName("average_daily_units") val averageDailyUnits: Double? = 0.0,
    @SerializedName("has_sales") val hasSales: Boolean? = false,
    @SerializedName("history") val history: List<DailyProductSalesPoint>? = emptyList()
)

data class DailyProductSalesPoint(
    @SerializedName("date") val date: String? = null,
    @SerializedName("day_number") val dayNumber: String? = null,
    @SerializedName("day_label") val dayLabel: String? = null,
    @SerializedName("day_of_week") val dayOfWeek: String? = null,
    @SerializedName("units_sold") val unitsSold: Int? = 0,
    @SerializedName("revenue") val revenue: Double? = 0.0,
    @SerializedName("height_ratio") val heightRatio: Float? = 0.0f,
    @SerializedName("is_today") val isToday: Boolean? = false
)

// --- Expiry Offer Plan Models (GET /inventory/expiry_plan.php) ---

data class ExpiryPlanListResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: ExpiryPlanListData? = null
)

data class ExpiryPlanListData(
    @SerializedName("count") val count: Int? = 0,
    @SerializedName("items") val items: List<ExpiryPlanItemDto>? = emptyList(),
    @SerializedName("expired_items") val expiredItems: List<ExpiryExpiredItemDto>? = emptyList(),
    @SerializedName("on_track_items") val onTrackItems: List<ExpiryOnTrackItemDto>? = emptyList(),
    @SerializedName("expired_loss_total") val expiredLossTotal: Double? = 0.0,
    @SerializedName("source") val source: String? = null
)

data class ExpiryPlanRowDto(
    @SerializedName("date") val date: String? = "",
    @SerializedName("days_left") val daysLeft: Int? = 0,
    @SerializedName("discount_pct") val discountPct: Int? = 0,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("offer_price") val offerPrice: Double? = null,
    @SerializedName("profit_per_unit") val profitPerUnit: Double? = null,
    @SerializedName("is_summary") val isSummary: Boolean? = false,
    @SerializedName("label") val label: String? = null
)

data class ExpiryPlanOptionDto(
    @SerializedName("key") val key: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("peak_discount_pct") val peakDiscountPct: Int? = 0,
    @SerializedName("end_price") val endPrice: Double? = null,
    @SerializedName("effective_pct") val effectivePct: Int? = null,
    @SerializedName("can_start") val canStart: Boolean? = null,
    @SerializedName("no_offer_reason") val noOfferReason: String? = null,
    @SerializedName("rows") val rows: List<ExpiryPlanRowDto>? = emptyList()
)

data class ExpiryPlanItemDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("units") val units: Int = 0,
    @SerializedName("total_units") val totalUnits: Int? = null,
    @SerializedName("batch_units") val batchUnits: Int? = null,
    @SerializedName("days_left") val daysLeft: Int = 0,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("at_risk_units") val atRiskUnits: Int = 0,
    @SerializedName("value_at_risk") val valueAtRisk: Double = 0.0,
    @SerializedName("chosen_plan") val chosenPlan: String = "balanced",
    @SerializedName("today_discount_pct") val todayDiscountPct: Int = 0,
    @SerializedName("today_price") val todayPrice: Double = 0.0,
    @SerializedName("rows") val rows: List<ExpiryPlanRowDto>? = emptyList(),
    @SerializedName("plans") val plans: Map<String, ExpiryPlanOptionDto>? = emptyMap(),
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("tip") val tip: String? = null,
    @SerializedName("pair_product_name") val pairProductName: String? = null,
    @SerializedName("margin_note") val marginNote: String? = null,
    @SerializedName("source") val source: String? = "rules",
    @SerializedName("offer_possible") val offerPossible: Boolean? = null,
    @SerializedName("active_offer") val activeOffer: ActiveOfferDto? = null
)

data class ExpiryExpiredItemDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("units") val units: Int = 0,
    @SerializedName("days_left") val daysLeft: Int? = null,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("loss_at_cost") val lossAtCost: Double = 0.0,
    @SerializedName("action") val action: String? = "Remove from shelf"
)

data class ExpiryOnTrackItemDto(
    @SerializedName("product_id") val productId: Int? = null,
    @SerializedName("name") val name: String = "",
    @SerializedName("days_left") val daysLeft: Int = 0,
    @SerializedName("note") val note: String? = "no plan"
)

data class WriteOffExpiredRequest(
    @SerializedName("product_id") val productId: Int
)

data class WriteOffExpiredResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: WriteOffExpiredData? = null
)

data class WriteOffExpiredData(
    @SerializedName("product_id") val productId: Int? = null,
    @SerializedName("units_removed") val unitsRemoved: Int? = 0,
    @SerializedName("loss") val loss: Double? = 0.0,
    @SerializedName("cost_value") val costValue: Double? = null,
    @SerializedName("batches_removed") val batchesRemoved: Int? = null,
    @SerializedName("new_status") val newStatus: String? = null
)

data class BatchDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("units") val units: Int = 0,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("days_left") val daysLeft: Int? = null
)

data class BatchUpdateRequest(
    @SerializedName("batch_id") val batchId: Int,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("units") val units: Int? = null
)

data class BatchUpdateResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: BatchUpdateData? = null
)

data class BatchUpdateData(
    @SerializedName("merged") val merged: Boolean? = false,
    @SerializedName("total_units") val totalUnits: Int? = null,
    @SerializedName("batch") val batch: BatchDto? = null
)

data class BatchAssignDateRequest(
    @SerializedName("product_id") val productId: Int,
    @SerializedName("expiry_date") val expiryDate: String,
    @SerializedName("mfg_date") val mfgDate: String? = null,
    @SerializedName("units") val units: Int? = null
)

data class BatchAssignDateResponse(
    @SerializedName("status") val status: Boolean? = false,
    @SerializedName("message") val message: String? = "",
    @SerializedName("data") val data: BatchAssignDateData? = null
)

data class BatchAssignDateData(
    @SerializedName("product_id") val productId: Int? = null,
    @SerializedName("assigned_units") val assignedUnits: Int? = null,
    @SerializedName("total_units") val totalUnits: Int? = null,
    @SerializedName("usable_units") val usableUnits: Int? = null,
    @SerializedName("expired_units") val expiredUnits: Int? = null,
    @SerializedName("undated_units") val undatedUnits: Int? = null,
    @SerializedName("batches") val batches: List<BatchDto>? = emptyList()
)

