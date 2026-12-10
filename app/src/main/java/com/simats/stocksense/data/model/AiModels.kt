package com.simats.stocksense.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Data models for StockSense AI Assistant (Dukaan Mitra).
 */

data class AiHistoryItem(
    @SerializedName("role") val role: String,
    @SerializedName("text") val text: String
)

data class AiChatRequest(
    @SerializedName("message") val message: String,
    @SerializedName("language_hint") val languageHint: String? = null,
    @SerializedName("history") val history: List<AiHistoryItem>? = null
)

data class AiChatResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: AiChatData?
)

data class AiChatData(
    @SerializedName("answer") val answer: String,
    @SerializedName("cards") val cards: List<AiProductCard>? = null,
    @SerializedName("actions") val actions: List<AiAction>? = null,
    @SerializedName("suggestions") val suggestions: List<AiSuggestion>? = null,
    @SerializedName("plan_card") val planCard: AiPlanCardDto? = null,
    @SerializedName("plan_summary_list") val planSummaryList: List<AiPlanSummaryItemDto>? = null,
    @SerializedName("expired_items") val expiredItems: List<AiExpiredItemDto>? = null,
    @SerializedName("expiring_list") val expiringList: List<AiExpiringListItemDto>? = null
)

data class AiPlanCardRowDto(
    @SerializedName("date") val date: String? = "",
    @SerializedName("days_left") val daysLeft: Int? = 0,
    @SerializedName("discount_pct") val discountPct: Int? = 0,
    @SerializedName("price") val price: Double? = 0.0
)

data class AiPlanCardOptionDto(
    @SerializedName("rows") val rows: List<AiPlanCardRowDto>? = emptyList()
)

data class AiPlanCardDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("product_name") val productName: String = "",
    @SerializedName("units") val units: Int = 0,
    @SerializedName("days_left") val daysLeft: Int = 0,
    @SerializedName("at_risk_units") val atRiskUnits: Int = 0,
    @SerializedName("value_at_risk") val valueAtRisk: Double = 0.0,
    @SerializedName("chosen_plan") val chosenPlan: String = "balanced",
    @SerializedName("plans") val plans: Map<String, AiPlanCardOptionDto>? = emptyMap(),
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("tip") val tip: String? = null,
    @SerializedName("pair_product_name") val pairProductName: String? = null,
    @SerializedName("margin_note") val marginNote: String? = null,
    @SerializedName("source") val source: String? = null
)

data class AiPlanSummaryItemDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("chosen_plan") val chosenPlan: String = "balanced",
    @SerializedName("today_discount_pct") val todayDiscountPct: Int = 0,
    @SerializedName("today_price") val todayPrice: Double = 0.0,
    @SerializedName("days_left") val daysLeft: Int = 0
)

data class AiExpiredItemDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("units") val units: Int = 0,
    @SerializedName("loss_at_cost") val lossAtCost: Double = 0.0,
    @SerializedName("action") val action: String? = "Remove from shelf"
)

data class AiExpiringListItemDto(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("days_to_expiry") val daysToExpiry: Int? = null,
    @SerializedName("expiry_status") val expiryStatus: String? = null,
    @SerializedName("units") val units: Int = 0,
    @SerializedName("value_at_risk") val valueAtRisk: Double = 0.0
)

data class AiProductCard(
    @SerializedName("product_id") val productId: Int? = null,
    @SerializedName("name") val name: String,
    @SerializedName("sku") val sku: String? = null,
    @SerializedName("units_left") val unitsLeft: Int = 0,
    @SerializedName("avg_daily_sales") val avgDailySales: Double = 0.0,
    @SerializedName("status") val status: String? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("min_stock") val minStock: Int? = null
)

data class AiAction(
    @SerializedName("label") val label: String,
    @SerializedName("target") val target: String,
    @SerializedName("product_id") val productId: Int? = null
)

data class AiSuggestion(
    @SerializedName("label") val label: String,
    @SerializedName("message") val message: String
)

data class AiExplainRequest(
    @SerializedName("type") val type: String,
    @SerializedName("product_id") val productId: Int
)

data class AiExplainResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: AiExplainData?
)

data class AiExplainData(
    @SerializedName("explanation") val explanation: String
)

data class AiDailySummaryResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: AiDailySummaryData?
)

data class AiDailySummaryData(
    @SerializedName("summary") val summary: String
)

/**
 * Local chat message representation in UI state.
 */
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val cards: List<AiProductCard> = emptyList(),
    val actions: List<AiAction> = emptyList(),
    val suggestions: List<AiSuggestion> = emptyList(),
    val planCard: AiPlanCardDto? = null,
    val planSummaryList: List<AiPlanSummaryItemDto> = emptyList(),
    val expiredItems: List<AiExpiredItemDto> = emptyList(),
    val expiringList: List<AiExpiringListItemDto> = emptyList(),
    val isError: Boolean = false,
    val isTyping: Boolean = false,
    val retryQuestion: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

