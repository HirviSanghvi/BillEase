package com.billease.domain.calculator

import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.PaymentMethod
import com.billease.data.local.entity.PaymentStatus
import com.billease.data.local.entity.TransactionStatus
import java.math.BigDecimal
import java.math.RoundingMode

data class SalesSummary(
    val totalCollectedSales: BigDecimal,
    val totalUnpaidAmount: BigDecimal,
    val cashTotal: BigDecimal,
    val upiTotal: BigDecimal,
    val activeBillCount: Int,
    val cancelledBillCount: Int
)

/**
 * Computes consistent sales summaries from saved bills.
 *
 * Rules:
 * - CANCELLED bills are excluded from sales totals and counted separately.
 * - UNPAID active bills are tracked separately and NOT counted in collected sales.
 */
object SalesReportCalculator {

    fun summarize(bills: List<BillEntity>): SalesSummary {
        var collected = BigDecimal.ZERO
        var unpaid = BigDecimal.ZERO
        var cash = BigDecimal.ZERO
        var upi = BigDecimal.ZERO
        var activeCount = 0
        var cancelledCount = 0

        for (bill in bills) {
            if (bill.transactionStatus == TransactionStatus.CANCELLED) {
                cancelledCount++
                continue
            }

            activeCount++
            val amount = bill.grandTotal.toBigDecimalOrNull() ?: BigDecimal.ZERO

            if (bill.paymentStatus == PaymentStatus.PAID) {
                collected += amount
                when (bill.paymentMethod) {
                    PaymentMethod.CASH -> cash += amount
                    PaymentMethod.UPI -> upi += amount
                }
            } else {
                unpaid += amount
            }
        }

        return SalesSummary(
            totalCollectedSales = collected.money(),
            totalUnpaidAmount = unpaid.money(),
            cashTotal = cash.money(),
            upiTotal = upi.money(),
            activeBillCount = activeCount,
            cancelledBillCount = cancelledCount
        )
    }

    private fun BigDecimal.money(): BigDecimal = setScale(2, RoundingMode.HALF_UP)
}
