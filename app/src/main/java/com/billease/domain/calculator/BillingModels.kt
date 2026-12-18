package com.billease.domain.calculator

import java.math.BigDecimal

/**
 * Tax regime for a bill.
 */
enum class TaxMode {
    /** Non-GST receipt (no tax applied). */
    NON_GST,
    /** Intra-state GST: split equally into CGST and SGST. */
    CGST_SGST,
    /** Inter-state GST: full rate applied as IGST. */
    IGST
}

/**
 * Input line item for billing calculation.
 * Uses String or BigDecimal to avoid binary floating-point rounding errors.
 */
data class LineItemInput(
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    /** Optional flat discount amount on this line item. */
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    /** GST percentage rate (e.g., 5, 12, 18, 28). Ignored when TaxMode is NON_GST. */
    val gstRatePercent: BigDecimal = BigDecimal.ZERO,
    /** True if unitPrice already includes GST; false if GST is added on top. */
    val isTaxInclusive: Boolean = false
)

/**
 * Calculated breakdown for a single line item.
 */
data class LineItemResult(
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val grossAmount: BigDecimal,
    val discountAmount: BigDecimal,
    val taxableAmount: BigDecimal,
    val gstRatePercent: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstAmount: BigDecimal,
    val taxAmount: BigDecimal,
    val lineTotal: BigDecimal
)

/**
 * Complete calculated summary for a bill.
 */
data class BillCalculationResult(
    val items: List<LineItemResult>,
    val subtotal: BigDecimal,
    val itemDiscountTotal: BigDecimal,
    val billDiscountAmount: BigDecimal,
    val totalDiscount: BigDecimal,
    val taxableAmount: BigDecimal,
    val cgstTotal: BigDecimal,
    val sgstTotal: BigDecimal,
    val igstTotal: BigDecimal,
    val taxTotal: BigDecimal,
    val grandTotalBeforeRounding: BigDecimal,
    val roundOff: BigDecimal,
    val finalPayableAmount: BigDecimal
)
