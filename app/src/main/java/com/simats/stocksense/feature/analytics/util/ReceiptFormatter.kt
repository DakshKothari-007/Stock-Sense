package com.simats.stocksense.feature.analytics.util

import com.simats.stocksense.core.util.NumberFormatUtil
import com.simats.stocksense.feature.analytics.model.BillReceiptData
import com.simats.stocksense.feature.analytics.model.BillReceiptItem
import com.simats.stocksense.feature.analytics.model.PhoneNumberValidationResult
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ReceiptFormatter {

    const val GSTIN_REGEX = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$"
    private val gstinPattern = Regex(GSTIN_REGEX)

    /**
     * Validates optional GSTIN:
     * - If null or empty / blank -> true (empty is valid).
     * - Trims and uppercases.
     * - Must match 15-character GSTIN pattern:
     *   ^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$
     */
    fun validateGstin(raw: String?): Boolean {
        if (raw == null || raw.trim().isEmpty()) {
            return true
        }
        val trimmed = raw.trim().uppercase()
        return gstinPattern.matches(trimmed)
    }

    /**
     * Cleans GSTIN: null or blank becomes null, otherwise trimmed and uppercase.
     */
    fun cleanGstin(raw: String?): String? {
        if (raw == null || raw.trim().isEmpty()) return null
        return raw.trim().uppercase()
    }

    /**
     * Cleans and validates optional phone number:
     * - Strips spaces and dashes.
     * - If empty / blank -> Empty.
     * - If 10 digits -> adds '91' country code.
     * - If 11 digits starting with '0' -> strips '0' and adds '91'.
     * - If 12 digits starting with '91' -> Valid.
     * - Otherwise -> Invalid with clear message.
     */
    fun cleanPhoneNumber(raw: String?): PhoneNumberValidationResult {
        if (raw == null || raw.trim().isEmpty()) {
            return PhoneNumberValidationResult.Empty
        }

        var cleaned = raw.replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
            .trim()

        if (cleaned.startsWith("+")) {
            cleaned = cleaned.substring(1)
        }

        if (cleaned.isEmpty()) {
            return PhoneNumberValidationResult.Empty
        }

        if (!cleaned.all { it.isDigit() }) {
            return PhoneNumberValidationResult.Invalid("Phone number must contain digits only.")
        }

        if (cleaned.length == 10) {
            return PhoneNumberValidationResult.Valid("91$cleaned")
        }

        if (cleaned.length == 11 && cleaned.startsWith("0")) {
            return PhoneNumberValidationResult.Valid("91${cleaned.substring(1)}")
        }

        if (cleaned.length == 12 && cleaned.startsWith("91")) {
            return PhoneNumberValidationResult.Valid(cleaned)
        }

        return PhoneNumberValidationResult.Invalid("Please enter a valid 10-digit mobile number.")
    }

    /**
     * Formats currency amount in Indian Rupees (e.g. ₹1,480).
     */
    fun formatAmount(amount: Double): String {
        return NumberFormatUtil.formatIndianRupees(amount)
    }

    /**
     * Formats plain number with two decimals and no currency symbol (e.g. 1,480.00).
     */
    fun formatPlainAmount(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val fmt = java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
        return fmt.format(safe)
    }

    /**
     * Formats a single bill line item string for summary / display.
     */
    fun formatLineItem(item: BillReceiptItem): String {
        val priceStr = formatAmount(item.unitPrice)
        val totalStr = formatAmount(item.lineTotal)
        return "${item.name} (${item.quantity} × $priceStr) = $totalStr"
    }

    /**
     * Formats bill total summary string.
     */
    fun formatBillTotal(totalAmount: Double, totalQuantity: Int, totalItems: Int): String {
        val amountStr = formatAmount(totalAmount)
        return "Total: $amountStr ($totalItems items · $totalQuantity units)"
    }

    /**
     * Formats plain text receipt for text sharing and wa.me fallback.
     */
    fun formatPlainTextBill(bill: BillReceiptData): String {
        val sb = StringBuilder()
        val shopTitle = bill.shopName.ifBlank { "StockSense Store" }.uppercase()
        val subtotal = if (bill.bundleDiscount > 0.0) bill.totalAmount + bill.bundleDiscount else bill.totalAmount
        val billedBy = bill.billedBy?.takeIf { it.isNotBlank() } ?: "Owner"
        val totalQty = bill.items.sumOf { it.quantity }

        sb.appendLine(shopTitle)
        if (!bill.location.isNullOrBlank()) {
            sb.appendLine(bill.location.trim())
        }
        if (!bill.gstin.isNullOrBlank()) {
            sb.appendLine("GSTIN: ${bill.gstin.trim()}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Bill No: ${bill.billNo}")
        sb.appendLine("Date: ${bill.dateFormatted}")
        sb.appendLine("Cashier: $billedBy")
        sb.appendLine("--------------------------------")
        sb.appendLine("ITEM                      AMOUNT")
        sb.appendLine("--------------------------------")
        bill.items.forEach { item ->
            sb.appendLine(item.name)
            val offerSuffix = if (item.offerDiscountPct != null && item.originalPrice != null) {
                " (was ₹${Math.round(item.originalPrice)}, ${item.offerDiscountPct.toInt()}% off)"
            } else ""
            sb.appendLine("  ${item.quantity} x ${formatPlainAmount(item.unitPrice)}$offerSuffix   ${formatPlainAmount(item.lineTotal)}")
        }
        sb.appendLine("--------------------------------")
        val distinctCount = bill.items.distinctBy { it.productId ?: it.name }.size
        sb.appendLine("Items: $distinctCount   Qty: $totalQty")
        sb.appendLine("Sub total: ${formatPlainAmount(subtotal)}")
        if (bill.bundleDiscount > 0.0) {
            sb.appendLine("Bundle discount: -${formatPlainAmount(bill.bundleDiscount)}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("TOTAL: ${formatAmount(bill.totalAmount)}")
        sb.appendLine("--------------------------------")
        if (bill.bundleDiscount > 0.0) {
            sb.appendLine("You saved ${formatAmount(bill.bundleDiscount)}")
        }
        sb.appendLine("Thank you for shopping!")
        sb.appendLine("Visit again")
        return sb.toString().trim()
    }

    /**
     * Builds wa.me link with URL-encoded bill text.
     */
    fun buildWaMeUrl(phoneNumber: String?, bill: BillReceiptData): String {
        val text = formatPlainTextBill(bill)
        val encodedText = try {
            URLEncoder.encode(text, StandardCharsets.UTF_8.toString())
        } catch (e: Exception) {
            text.replace(" ", "%20")
        }

        return if (!phoneNumber.isNullOrBlank()) {
            "https://wa.me/$phoneNumber?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
    }
}

