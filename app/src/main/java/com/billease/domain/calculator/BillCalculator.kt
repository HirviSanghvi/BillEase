package com.billease.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure Kotlin billing calculation engine for BillEase.
 *
 * Uses BigDecimal with explicit HALF_UP rounding to 2 decimal places
 * so financial totals are never affected by binary floating-point errors.
 */
object BillCalculator {

    private val SCALE = 2
    private val CALC_SCALE = 6
    private val ROUNDING = RoundingMode.HALF_UP
    private val HUNDRED = BigDecimal("100")
    private val TWO = BigDecimal("2")

    fun calculate(
        items: List<LineItemInput>,
        taxMode: TaxMode = TaxMode.CGST_SGST,
        billDiscountAmount: BigDecimal = BigDecimal.ZERO,
        roundToNearestRupee: Boolean = true
    ): BillCalculationResult {
        require(billDiscountAmount >= BigDecimal.ZERO) {
            "Bill discount cannot be negative"
        }

        val itemResults = items.map { calculateLineItem(it, taxMode) }

        val subtotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.grossAmount }
            .money()
        val itemDiscountTotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.discountAmount }
            .money()

        val effectiveBillDiscount = billDiscountAmount.money()
        val totalDiscount = (itemDiscountTotal + effectiveBillDiscount).money()

        val rawTaxableTotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.taxableAmount }
            .money()
        val taxableAmount = (rawTaxableTotal - effectiveBillDiscount).coerceAtLeast(BigDecimal.ZERO)
            .money()

        val cgstTotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.cgstAmount }.money()
        val sgstTotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.sgstAmount }.money()
        val igstTotal = itemResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.igstAmount }.money()
        val taxTotal = (cgstTotal + sgstTotal + igstTotal).money()

        val grandTotalBeforeRounding = (taxableAmount + taxTotal).money()

        val finalPayableAmount = if (roundToNearestRupee) {
            grandTotalBeforeRounding.setScale(0, ROUNDING).setScale(SCALE, ROUNDING)
        } else {
            grandTotalBeforeRounding
        }

        val roundOff = (finalPayableAmount - grandTotalBeforeRounding).money()

        return BillCalculationResult(
            items = itemResults,
            subtotal = subtotal,
            itemDiscountTotal = itemDiscountTotal,
            billDiscountAmount = effectiveBillDiscount,
            totalDiscount = totalDiscount,
            taxableAmount = taxableAmount,
            cgstTotal = cgstTotal,
            sgstTotal = sgstTotal,
            igstTotal = igstTotal,
            taxTotal = taxTotal,
            grandTotalBeforeRounding = grandTotalBeforeRounding,
            roundOff = roundOff,
            finalPayableAmount = finalPayableAmount
        )
    }

    fun calculateLineItem(
        input: LineItemInput,
        taxMode: TaxMode
    ): LineItemResult {
        require(input.quantity >= BigDecimal.ZERO) { "Quantity cannot be negative" }
        require(input.unitPrice >= BigDecimal.ZERO) { "Unit price cannot be negative" }
        require(input.discountAmount >= BigDecimal.ZERO) { "Discount cannot be negative" }
        require(input.gstRatePercent >= BigDecimal.ZERO) { "GST rate cannot be negative" }

        val grossAmount = (input.quantity * input.unitPrice).money()
        val discount = input.discountAmount.min(grossAmount).money()
        val netAfterDiscount = (grossAmount - discount).money()

        val effectiveRate = if (taxMode == TaxMode.NON_GST) BigDecimal.ZERO else input.gstRatePercent

        val taxableAmount: BigDecimal
        val taxAmount: BigDecimal

        if (effectiveRate.compareTo(BigDecimal.ZERO) == 0) {
            taxableAmount = netAfterDiscount
            taxAmount = BigDecimal.ZERO.money()
        } else if (input.isTaxInclusive) {
            val divisor = BigDecimal.ONE + effectiveRate.divide(HUNDRED, CALC_SCALE, ROUNDING)
            taxableAmount = netAfterDiscount.divide(divisor, SCALE, ROUNDING)
            taxAmount = (netAfterDiscount - taxableAmount).money()
        } else {
            taxableAmount = netAfterDiscount
            taxAmount = taxableAmount
                .multiply(effectiveRate)
                .divide(HUNDRED, SCALE, ROUNDING)
        }

        val cgstAmount: BigDecimal
        val sgstAmount: BigDecimal
        val igstAmount: BigDecimal

        when (taxMode) {
            TaxMode.NON_GST -> {
                cgstAmount = BigDecimal.ZERO.money()
                sgstAmount = BigDecimal.ZERO.money()
                igstAmount = BigDecimal.ZERO.money()
            }
            TaxMode.CGST_SGST -> {
                val half = taxAmount.divide(TWO, SCALE, ROUNDING)
                cgstAmount = half
                // Assign any 0.01 remainder to SGST so CGST + SGST always equals taxAmount exactly.
                sgstAmount = (taxAmount - half).money()
                igstAmount = BigDecimal.ZERO.money()
            }
            TaxMode.IGST -> {
                cgstAmount = BigDecimal.ZERO.money()
                sgstAmount = BigDecimal.ZERO.money()
                igstAmount = taxAmount
            }
        }

        val lineTotal = (taxableAmount + taxAmount).money()

        return LineItemResult(
            description = input.description,
            quantity = input.quantity,
            unitPrice = input.unitPrice.money(),
            grossAmount = grossAmount,
            discountAmount = discount,
            taxableAmount = taxableAmount,
            gstRatePercent = effectiveRate,
            cgstAmount = cgstAmount,
            sgstAmount = sgstAmount,
            igstAmount = igstAmount,
            taxAmount = taxAmount,
            lineTotal = lineTotal
        )
    }

    private fun BigDecimal.money(): BigDecimal = this.setScale(SCALE, ROUNDING)
}
