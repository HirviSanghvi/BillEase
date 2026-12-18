package com.billease.domain.calculator

import java.util.Calendar
import java.util.TimeZone

/**
 * Generates human-readable sequential invoice numbers following
 * the Indian financial year (April 1 to March 31).
 *
 * Example: INV-2026-27-0001
 */
object InvoiceNumberGenerator {

    fun financialYearLabel(
        timestampMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timestampMillis
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0 = Jan, 3 = Apr
        val startYear = if (month >= Calendar.APRIL) year else year - 1
        val endYearShort = (startYear + 1) % 100
        return String.format("%d-%02d", startYear, endYearShort)
    }

    fun format(
        financialYear: String,
        sequenceNumber: Int,
        prefix: String = "INV"
    ): String {
        require(sequenceNumber > 0) { "Sequence number must be positive" }
        return String.format("%s-%s-%04d", prefix, financialYear, sequenceNumber)
    }
}
