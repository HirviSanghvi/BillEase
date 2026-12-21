package com.billease

import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.PaymentMethod
import com.billease.data.local.entity.PaymentStatus
import com.billease.data.local.entity.TransactionStatus
import com.billease.domain.calculator.BillCalculator
import com.billease.domain.calculator.InvoiceNumberGenerator
import com.billease.domain.calculator.LineItemInput
import com.billease.domain.calculator.SalesReportCalculator
import com.billease.domain.calculator.TaxMode
import com.billease.domain.model.QuickItemsHelper
import com.billease.invoice.InvoiceCustomizationHelper
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.BillRecord
import com.billease.ui.model.PaymentMethod as UiPaymentMethod
import com.billease.ui.model.PaymentStatus as UiPaymentStatus
import com.billease.ui.model.ShopProfile
import com.billease.utils.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BillEaseFlowTest {

    @Test
    fun `full billing flow with dummy customers and multiple bills`() {
        val shop = ShopProfile(
            shopName = "Hirvi Kirana Store",
            ownerName = "Hirvi Sanghvi",
            mobile = "9876543210",
            address = "MG Road, Ahmedabad",
            businessType = "Kirana / Grocery",
            isGstEnabled = true,
            gstin = "27AABCS1429B1Z5",
            upiId = "hirvi@upi",
            logoUri = "/data/user/0/com.billease/files/shop_logo.png",
            footerNote = "Thank you for visiting!",
            isOnboardingComplete = true
        )
        assertEquals(100, shop.completionPercent)

        // Generate 4 bills for dummy customers
        val fy = "2026-27"
        val inv1 = InvoiceNumberGenerator.format(fy, 1)
        val inv2 = InvoiceNumberGenerator.format(fy, 2)
        val inv3 = InvoiceNumberGenerator.format(fy, 3)
        val inv4 = InvoiceNumberGenerator.format(fy, 4)
        assertEquals("INV-2026-27-0001", inv1)
        assertEquals("INV-2026-27-0004", inv4)

        val calc1 = BillCalculator.calculate(
            items = listOf(
                LineItemInput("Basmati Rice 5kg", BigDecimal("1"), BigDecimal("500.00"), gstRatePercent = BigDecimal("5"))
            ),
            taxMode = TaxMode.CGST_SGST
        )
        assertEquals(BigDecimal("525.00"), calc1.finalPayableAmount)

        val calc2 = BillCalculator.calculate(
            items = listOf(
                LineItemInput("Cold Coffee", BigDecimal("2"), BigDecimal("60.00"), discountAmount = BigDecimal("20.00"), gstRatePercent = BigDecimal("5"))
            ),
            taxMode = TaxMode.CGST_SGST
        )
        assertEquals(BigDecimal("105.00"), calc2.finalPayableAmount)

        // Summarize sales across PAID Cash, PAID UPI, UNPAID, and CANCELLED bills
        val bills = listOf(
            BillEntity(
                billId = "b1", shopId = "s1", customerName = "Ananya Verma",
                invoiceNumber = inv1, invoiceDate = 1L, subtotal = "500.00", discountTotal = "0.00",
                taxableAmount = "500.00", cgstTotal = "12.50", sgstTotal = "12.50", igstTotal = "0.00",
                taxTotal = "25.00", roundOff = "0.00", grandTotal = "525.00",
                paymentMethod = PaymentMethod.UPI, paymentStatus = PaymentStatus.PAID,
                invoiceType = "CGST_SGST", transactionStatus = TransactionStatus.ACTIVE
            ),
            BillEntity(
                billId = "b2", shopId = "s1", customerName = "Rajesh Patel",
                invoiceNumber = inv2, invoiceDate = 2L, subtotal = "120.00", discountTotal = "20.00",
                taxableAmount = "100.00", cgstTotal = "2.50", sgstTotal = "2.50", igstTotal = "0.00",
                taxTotal = "5.00", roundOff = "0.00", grandTotal = "105.00",
                paymentMethod = PaymentMethod.CASH, paymentStatus = PaymentStatus.PAID,
                invoiceType = "CGST_SGST", transactionStatus = TransactionStatus.ACTIVE
            ),
            BillEntity(
                billId = "b3", shopId = "s1", customerName = "Meera Joshi",
                invoiceNumber = inv3, invoiceDate = 3L, subtotal = "300.00", discountTotal = "0.00",
                taxableAmount = "300.00", cgstTotal = "0.00", sgstTotal = "0.00", igstTotal = "0.00",
                taxTotal = "0.00", roundOff = "0.00", grandTotal = "300.00",
                paymentMethod = PaymentMethod.CASH, paymentStatus = PaymentStatus.UNPAID,
                invoiceType = "NON_GST", transactionStatus = TransactionStatus.ACTIVE
            ),
            BillEntity(
                billId = "b4", shopId = "s1", customerName = "Walk-in",
                invoiceNumber = inv4, invoiceDate = 4L, subtotal = "200.00", discountTotal = "0.00",
                taxableAmount = "200.00", cgstTotal = "0.00", sgstTotal = "0.00", igstTotal = "0.00",
                taxTotal = "0.00", roundOff = "0.00", grandTotal = "200.00",
                paymentMethod = PaymentMethod.CASH, paymentStatus = PaymentStatus.PAID,
                invoiceType = "NON_GST", transactionStatus = TransactionStatus.CANCELLED
            )
        )

        val summary = SalesReportCalculator.summarize(bills)
        assertEquals(BigDecimal("630.00"), summary.totalCollectedSales)
        assertEquals(BigDecimal("525.00"), summary.upiTotal)
        assertEquals(BigDecimal("105.00"), summary.cashTotal)
        assertEquals(BigDecimal("300.00"), summary.totalUnpaidAmount)
        assertEquals(3, summary.activeBillCount)
        assertEquals(1, summary.cancelledBillCount)

        // Verify Quick-Tap items & Repeat Bill
        val quickItems = QuickItemsHelper.defaultItemsFor("Juice & Snacks", isGstEnabled = false)
        assertTrue(quickItems.isNotEmpty())

        // Verify UPI QR URI & WhatsApp message formatter
        val uiBill = BillRecord(
            invoiceNumber = inv1,
            customerName = "Ananya Verma",
            items = listOf(BillLineItem(name = "Basmati Rice 5kg", quantity = 1, unitPricePaise = 50000, gstRatePercent = 5)),
            paymentMethod = UiPaymentMethod.UPI,
            paymentStatus = UiPaymentStatus.PAID,
            isGstBill = true
        )
        val upiUri = InvoiceCustomizationHelper.buildUpiPaymentUri(shop.upiId, shop.shopName, uiBill.grandTotalPaise, inv1)
        assertNotNull(upiUri)
        assertTrue(upiUri!!.startsWith("upi://pay?pa=hirvi@upi"))

        val msg = InvoiceCustomizationHelper.formatWhatsAppMessage(
            InvoiceCustomizationHelper.DEFAULT_WHATSAPP_TEMPLATE,
            shop,
            uiBill
        )
        assertTrue(msg.contains("Hirvi Kirana Store"))
        assertTrue(msg.contains(inv1))
    }

    @Test
    fun `gstin and password validation reject invalid inputs and accept valid ones`() {
        // Fake repeated letters must be rejected
        assertNotNull(ValidationUtils.validateGstin("HHHHHHHHHHHHHHH"))
        // Bad checksum must be rejected
        assertNotNull(ValidationUtils.validateGstin("27AABCU9603R1Z0"))
        // Valid GSTIN must pass
        assertNull(ValidationUtils.validateGstin("27AAPFU0939F1ZV"))

        // Weak passwords must be rejected
        assertNotNull(ValidationUtils.validatePassword("short"))
        assertNotNull(ValidationUtils.validatePassword("lowercase1@"))
        assertNotNull(ValidationUtils.validatePassword("NoDigitsHere@"))
        assertNotNull(ValidationUtils.validatePassword("NoSpecial123"))
        // Strong password must pass
        assertNull(ValidationUtils.validatePassword("BillEase@2026"))
    }
}
