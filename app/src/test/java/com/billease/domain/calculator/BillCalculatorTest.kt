package com.billease.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class BillCalculatorTest {

    @Test
    fun `non-GST bill calculates subtotal and discount accurately`() {
        val items = listOf(
            LineItemInput(
                description = "Rice 1kg",
                quantity = BigDecimal("2"),
                unitPrice = BigDecimal("65.50")
            ),
            LineItemInput(
                description = "Sugar 1kg",
                quantity = BigDecimal("1"),
                unitPrice = BigDecimal("45.00"),
                discountAmount = BigDecimal("5.00")
            )
        )

        val result = BillCalculator.calculate(items, taxMode = TaxMode.NON_GST)

        assertEquals(BigDecimal("176.00"), result.subtotal)
        assertEquals(BigDecimal("5.00"), result.totalDiscount)
        assertEquals(BigDecimal("171.00"), result.taxableAmount)
        assertEquals(BigDecimal("0.00"), result.taxTotal)
        assertEquals(BigDecimal("171.00"), result.finalPayableAmount)
    }

    @Test
    fun `GST exclusive CGST and SGST split evenly`() {
        val items = listOf(
            LineItemInput(
                description = "Haircut Service",
                quantity = BigDecimal("1"),
                unitPrice = BigDecimal("500.00"),
                gstRatePercent = BigDecimal("18"),
                isTaxInclusive = false
            )
        )

        val result = BillCalculator.calculate(items, taxMode = TaxMode.CGST_SGST)

        assertEquals(BigDecimal("500.00"), result.taxableAmount)
        assertEquals(BigDecimal("45.00"), result.cgstTotal)
        assertEquals(BigDecimal("45.00"), result.sgstTotal)
        assertEquals(BigDecimal("0.00"), result.igstTotal)
        assertEquals(BigDecimal("90.00"), result.taxTotal)
        assertEquals(BigDecimal("590.00"), result.finalPayableAmount)
    }

    @Test
    fun `GST inclusive extracts taxable value and tax accurately`() {
        val items = listOf(
            LineItemInput(
                description = "Shampoo Bottle",
                quantity = BigDecimal("1"),
                unitPrice = BigDecimal("118.00"),
                gstRatePercent = BigDecimal("18"),
                isTaxInclusive = true
            )
        )

        val result = BillCalculator.calculate(items, taxMode = TaxMode.CGST_SGST)

        assertEquals(BigDecimal("100.00"), result.taxableAmount)
        assertEquals(BigDecimal("9.00"), result.cgstTotal)
        assertEquals(BigDecimal("9.00"), result.sgstTotal)
        assertEquals(BigDecimal("18.00"), result.taxTotal)
        assertEquals(BigDecimal("118.00"), result.finalPayableAmount)
    }

    @Test
    fun `IGST applies full rate without CGST or SGST`() {
        val items = listOf(
            LineItemInput(
                description = "Wholesale Box",
                quantity = BigDecimal("2"),
                unitPrice = BigDecimal("250.00"),
                gstRatePercent = BigDecimal("12"),
                isTaxInclusive = false
            )
        )

        val result = BillCalculator.calculate(items, taxMode = TaxMode.IGST)

        assertEquals(BigDecimal("500.00"), result.taxableAmount)
        assertEquals(BigDecimal("0.00"), result.cgstTotal)
        assertEquals(BigDecimal("0.00"), result.sgstTotal)
        assertEquals(BigDecimal("60.00"), result.igstTotal)
        assertEquals(BigDecimal("560.00"), result.finalPayableAmount)
    }

    @Test
    fun `round off adjusts payable amount to nearest rupee`() {
        val items = listOf(
            LineItemInput(
                description = "Juice",
                quantity = BigDecimal("1"),
                unitPrice = BigDecimal("49.40"),
                gstRatePercent = BigDecimal("5"),
                isTaxInclusive = false
            )
        )

        val result = BillCalculator.calculate(
            items = items,
            taxMode = TaxMode.CGST_SGST,
            roundToNearestRupee = true
        )

        // 49.40 * 5% = 2.47 tax -> 51.87 total -> rounds to 52.00 (+0.13)
        assertEquals(BigDecimal("51.87"), result.grandTotalBeforeRounding)
        assertEquals(BigDecimal("0.13"), result.roundOff)
        assertEquals(BigDecimal("52.00"), result.finalPayableAmount)
    }
}
