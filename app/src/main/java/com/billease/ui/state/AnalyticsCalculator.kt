package com.billease.ui.state

import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.DailyBarData
import com.billease.ui.model.GrowthInsight
import com.billease.ui.model.MonthlyBarData
import com.billease.ui.model.formatRupees
import java.util.Calendar

data class PeriodComparison(
    val currentPaise: Long,
    val previousPaise: Long,
    val growthPercent: Int?
)

data class DashboardAnalytics(
    val todaySalesPaise: Long,
    val yesterdaySalesPaise: Long,
    val todayGrowthPercent: Int?,
    val weekSalesPaise: Long,
    val lastWeekSalesPaise: Long,
    val weekGrowthPercent: Int?,
    val monthSalesPaise: Long,
    val lastMonthSalesPaise: Long,
    val monthGrowthPercent: Int?,
    val totalActiveBills: Int,
    val totalCustomers: Int,
    val pendingPaymentsPaise: Long,
    val weeklyBars: List<DailyBarData>,
    val weeklyAveragePaise: Long,
    val bestWeekDay: DailyBarData?,
    val monthlyBars: List<MonthlyBarData>,
    val monthlyAveragePaise: Long,
    val bestMonth: MonthlyBarData?,
    val yoyCurrentMonthPaise: Long,
    val yoyPrevYearMonthPaise: Long,
    val yoyGrowthPercent: Int?,
    val insights: List<GrowthInsight>
)

object AnalyticsCalculator {

    fun compute(bills: List<BillRecord>, selectedYear: Int): DashboardAnalytics {
        val activeBills = bills.filter { it.status == BillStatus.ACTIVE }

        val cal = Calendar.getInstance()
        val todayStart = startOfDay(cal)
        val yesterdayStart = todayStart - 86_400_000L

        val weekStart = startOfWeek(Calendar.getInstance())
        val lastWeekStart = weekStart - (7 * 86_400_000L)

        val monthCal = Calendar.getInstance()
        val currentMonth = monthCal.get(Calendar.MONTH)
        val currentYear = monthCal.get(Calendar.YEAR)
        val monthStart = startOfMonth(currentYear, currentMonth)

        val prevMonthCal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
        val prevMonthStart = startOfMonth(prevMonthCal.get(Calendar.YEAR), prevMonthCal.get(Calendar.MONTH))

        val todaySales = activeBills.filter { it.createdAtMillis >= todayStart }.sumOf { it.grandTotalPaise }
        val yesterdaySales = activeBills.filter { it.createdAtMillis in yesterdayStart until todayStart }.sumOf { it.grandTotalPaise }

        val weekSales = activeBills.filter { it.createdAtMillis >= weekStart }.sumOf { it.grandTotalPaise }
        val lastWeekSales = activeBills.filter { it.createdAtMillis in lastWeekStart until weekStart }.sumOf { it.grandTotalPaise }

        val monthSales = activeBills.filter { it.createdAtMillis >= monthStart }.sumOf { it.grandTotalPaise }
        val lastMonthSales = activeBills.filter { it.createdAtMillis in prevMonthStart until monthStart }.sumOf { it.grandTotalPaise }

        val uniqueCustomers = activeBills
            .map { it.customerMobile.ifBlank { it.customerName } }
            .filter { it.isNotBlank() && it != "Walk-in Customer" }
            .distinct()
            .size

        val pendingPaise = activeBills.sumOf { it.remainingBalancePaise }

        // Weekly Mon..Sun
        val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val weeklyBars = (0..6).map { offset ->
            val dStart = weekStart + offset * 86_400_000L
            val dEnd = dStart + 86_400_000L
            val dayBills = activeBills.filter { it.createdAtMillis in dStart until dEnd }
            DailyBarData(
                dayLabel = dayLabels[offset],
                revenuePaise = dayBills.sumOf { it.grandTotalPaise },
                billCount = dayBills.size
            )
        }
        val weeklyAvg = if (weeklyBars.isNotEmpty()) weeklyBars.sumOf { it.revenuePaise } / 7L else 0L
        val bestDay = weeklyBars.filter { it.revenuePaise > 0L }.maxByOrNull { it.revenuePaise }

        // Monthly Jan..Dec for selectedYear
        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val monthlyBars = (0..11).map { m ->
            val mStart = startOfMonth(selectedYear, m)
            val mEnd = startOfMonth(if (m == 11) selectedYear + 1 else selectedYear, (m + 1) % 12)
            val mBills = activeBills.filter { it.createdAtMillis in mStart until mEnd }
            MonthlyBarData(
                monthIndex = m,
                monthLabel = monthLabels[m],
                revenuePaise = mBills.sumOf { it.grandTotalPaise },
                billCount = mBills.size
            )
        }
        val nonZeroMonths = monthlyBars.filter { it.revenuePaise > 0L }
        val monthlyAvg = if (nonZeroMonths.isNotEmpty()) nonZeroMonths.sumOf { it.revenuePaise } / nonZeroMonths.size else 0L
        val bestMonth = nonZeroMonths.maxByOrNull { it.revenuePaise }

        // YoY same month comparison
        val prevYearMonthStart = startOfMonth(currentYear - 1, currentMonth)
        val prevYearMonthEnd = startOfMonth(if (currentMonth == 11) currentYear else currentYear - 1, (currentMonth + 1) % 12)
        val prevYearMonthSales = activeBills.filter { it.createdAtMillis in prevYearMonthStart until prevYearMonthEnd }
            .sumOf { it.grandTotalPaise }

        // Build real-data Business Growth Insights
        val insights = buildList {
            val monthGrowth = calcGrowthPercent(monthSales, lastMonthSales)
            if (monthGrowth != null) {
                add(
                    GrowthInsight(
                        category = "SALES GROWTH",
                        headline = "${if (monthGrowth >= 0) "+" else ""}$monthGrowth% vs Last Month",
                        detail = "This month's sales are ${formatRupees(monthSales)} compared to ${formatRupees(lastMonthSales)} last month.",
                        isPositive = monthGrowth >= 0
                    )
                )
            }
            if (bestDay != null) {
                add(
                    GrowthInsight(
                        category = "WEEKLY PERFORMANCE",
                        headline = "${bestDay.dayLabel} – ${formatRupees(bestDay.revenuePaise)}",
                        detail = "Your highest sales this week were on ${bestDay.dayLabel} with ${bestDay.billCount} bill(s).",
                        isPositive = true
                    )
                )
            }
            val highestBill = activeBills.maxByOrNull { it.grandTotalPaise }
            if (highestBill != null) {
                add(
                    GrowthInsight(
                        category = "TOP TRANSACTION",
                        headline = "${highestBill.invoiceNumber} – ${formatRupees(highestBill.grandTotalPaise)}",
                        detail = "Highest single bill generated for ${highestBill.customerName.ifEmpty { "Walk-in Customer" }}.",
                        isPositive = true
                    )
                )
            }
            if (pendingPaise > 0L) {
                add(
                    GrowthInsight(
                        category = "COLLECTION ALERT",
                        headline = "${formatRupees(pendingPaise)} Pending",
                        detail = "Follow up on unpaid or partially paid bills to improve cash flow.",
                        isPositive = false
                    )
                )
            }
        }

        return DashboardAnalytics(
            todaySalesPaise = todaySales,
            yesterdaySalesPaise = yesterdaySales,
            todayGrowthPercent = calcGrowthPercent(todaySales, yesterdaySales),
            weekSalesPaise = weekSales,
            lastWeekSalesPaise = lastWeekSales,
            weekGrowthPercent = calcGrowthPercent(weekSales, lastWeekSales),
            monthSalesPaise = monthSales,
            lastMonthSalesPaise = lastMonthSales,
            monthGrowthPercent = calcGrowthPercent(monthSales, lastMonthSales),
            totalActiveBills = activeBills.size,
            totalCustomers = uniqueCustomers,
            pendingPaymentsPaise = pendingPaise,
            weeklyBars = weeklyBars,
            weeklyAveragePaise = weeklyAvg,
            bestWeekDay = bestDay,
            monthlyBars = monthlyBars,
            monthlyAveragePaise = monthlyAvg,
            bestMonth = bestMonth,
            yoyCurrentMonthPaise = monthSales,
            yoyPrevYearMonthPaise = prevYearMonthSales,
            yoyGrowthPercent = calcGrowthPercent(monthSales, prevYearMonthSales),
            insights = insights
        )
    }

    fun calcGrowthPercent(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        return (((current - previous).toDouble() / previous.toDouble()) * 100.0).toInt()
    }

    private fun startOfDay(cal: Calendar): Long {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun startOfWeek(cal: Calendar): Long {
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return startOfDay(cal)
    }

    private fun startOfMonth(year: Int, month: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
