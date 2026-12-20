package com.billease.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.DailyBarData
import com.billease.ui.model.GrowthInsight
import com.billease.ui.model.MonthlyBarData
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatCompactRupees
import com.billease.ui.model.formatRupees
import com.billease.ui.state.AnalyticsCalculator
import com.billease.ui.theme.EmeraldSecondary
import com.billease.ui.theme.NavyPrimary
import com.billease.ui.theme.NegativeRed
import com.billease.ui.theme.NegativeRedContainer
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import com.billease.ui.theme.PendingOrangeContainer
import com.billease.ui.theme.PositiveGreen
import com.billease.ui.theme.PositiveGreenContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    shopProfile: ShopProfile,
    bills: List<BillRecord>,
    onCreateBill: () -> Unit,
    onOpenShopSetup: () -> Unit,
    onOpenBillPreview: (String) -> Unit,
    onOpenReports: () -> Unit = {}
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    val analytics = remember(bills, selectedYear) {
        AnalyticsCalculator.compute(bills, selectedYear)
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good Morning!"
            in 12..16 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }
    val todayDateStr = remember {
        SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Text(
                            text = shopProfile.shopName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                        Text(
                            text = todayDateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenShopSetup) {
                        Icon(
                            Icons.Default.Store,
                            contentDescription = "Shop Setup",
                            tint = NavyPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // A. Welcome Section
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Here's how your business is performing today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onCreateBill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSecondary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create New Bill", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // B. Sales Overview Cards (6 cards in 3x2 grid)
            item {
                Text(
                    text = "Sales Overview",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OverviewMetricCard(
                            title = "Today's Sales",
                            value = formatRupees(analytics.todaySalesPaise),
                            icon = Icons.Default.Payments,
                            growthPercent = analytics.todayGrowthPercent,
                            comparisonLabel = "vs yesterday",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        OverviewMetricCard(
                            title = "This Week",
                            value = formatRupees(analytics.weekSalesPaise),
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            growthPercent = analytics.weekGrowthPercent,
                            comparisonLabel = "vs last week",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OverviewMetricCard(
                            title = "This Month",
                            value = formatRupees(analytics.monthSalesPaise),
                            icon = Icons.Default.CalendarMonth,
                            growthPercent = analytics.monthGrowthPercent,
                            comparisonLabel = "vs last month",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        OverviewMetricCard(
                            title = "Total Bills",
                            value = analytics.totalActiveBills.toString(),
                            icon = Icons.Default.Receipt,
                            growthPercent = null,
                            comparisonLabel = "Active invoices",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OverviewMetricCard(
                            title = "Customers",
                            value = analytics.totalCustomers.toString(),
                            icon = Icons.Default.Group,
                            growthPercent = null,
                            comparisonLabel = "Saved profiles",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        OverviewMetricCard(
                            title = "Pending",
                            value = formatRupees(analytics.pendingPaymentsPaise),
                            icon = Icons.Default.PendingActions,
                            growthPercent = null,
                            comparisonLabel = "To collect",
                            accentColor = PendingOrange,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                    }
                }
            }

            // C. Weekly Sales Chart (Interactive Mon-Sun)
            item {
                WeeklySalesChartCard(
                    bars = analytics.weeklyBars,
                    averagePaise = analytics.weeklyAveragePaise,
                    bestDay = analytics.bestWeekDay
                )
            }

            // D. Monthly Sales Trend (Jan-Dec with Year Selector)
            item {
                MonthlyTrendCard(
                    selectedYear = selectedYear,
                    onYearChange = { selectedYear = it },
                    bars = analytics.monthlyBars,
                    averagePaise = analytics.monthlyAveragePaise,
                    bestMonth = analytics.bestMonth
                )
            }

            // E. Year-over-Year Comparison
            item {
                YearOverYearCard(
                    currentYear = currentYear,
                    currentMonthPaise = analytics.yoyCurrentMonthPaise,
                    prevYearMonthPaise = analytics.yoyPrevYearMonthPaise,
                    growthPercent = analytics.yoyGrowthPercent
                )
            }

            // 5. Business Growth Insights
            if (analytics.insights.isNotEmpty()) {
                item {
                    Text(
                        text = "Business Growth Insights",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(analytics.insights) { insight ->
                    InsightCard(insight = insight)
                }
            }

            // Recent Bills
            item {
                Text(
                    text = "Recent Bills",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (bills.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineLight)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No bills yet. Tap 'Create New Bill' to get started.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(bills.take(5), key = { it.billId }) { bill ->
                    RecentBillRow(
                        bill = bill,
                        onClick = { onOpenBillPreview(bill.billId) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OverviewMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    growthPercent: Int?,
    comparisonLabel: String,
    modifier: Modifier = Modifier,
    accentColor: Color = NavyPrimary,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (growthPercent != null) {
                val isPos = growthPercent >= 0
                val arrow = if (isPos) "↑" else "↓"
                val color = if (isPos) PositiveGreen else NegativeRed
                Text(
                    text = "$arrow ${kotlin.math.abs(growthPercent)}% $comparisonLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = comparisonLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeeklySalesChartCard(
    bars: List<DailyBarData>,
    averagePaise: Long,
    bestDay: DailyBarData?
) {
    var selectedBar by remember(bars) { mutableStateOf<DailyBarData?>(bestDay ?: bars.firstOrNull()) }
    val maxVal = (bars.maxOfOrNull { it.revenuePaise } ?: 0L).coerceAtLeast(1L)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Sales (Mon–Sun)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Avg: ${formatCompactRupees(averagePaise)}/day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val fraction = (bar.revenuePaise.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                    val isBest = bestDay?.dayLabel == bar.dayLabel && bar.revenuePaise > 0L
                    val isSelected = selectedBar?.dayLabel == bar.dayLabel
                    val barColor = when {
                        isBest -> EmeraldSecondary
                        isSelected -> NavyPrimary
                        else -> NavyPrimary.copy(alpha = 0.35f)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedBar = bar }
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height((95 * fraction).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(barColor)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bar.dayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            selectedBar?.let { sel ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${sel.dayLabel}: ${formatRupees(sel.revenuePaise)} (${sel.billCount} bill${if (sel.billCount == 1) "" else "s"})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (bestDay != null) {
                Text(
                    text = "Your highest sales this week were on ${bestDay.dayLabel}, with ${formatRupees(bestDay.revenuePaise)} in revenue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun MonthlyTrendCard(
    selectedYear: Int,
    onYearChange: (Int) -> Unit,
    bars: List<MonthlyBarData>,
    averagePaise: Long,
    bestMonth: MonthlyBarData?
) {
    val maxVal = (bars.maxOfOrNull { it.revenuePaise } ?: 0L).coerceAtLeast(1L)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Sales Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onYearChange(selectedYear - 1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Year")
                    }
                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { onYearChange(selectedYear + 1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Year")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val fraction = (bar.revenuePaise.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                    val isBest = bestMonth?.monthIndex == bar.monthIndex && bar.revenuePaise > 0L
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height((72 * fraction).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (isBest) EmeraldSecondary else NavyPrimary.copy(alpha = 0.65f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bar.monthLabel.take(1),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Avg: ${formatCompactRupees(averagePaise)}/mo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (bestMonth != null) {
                    Text(
                        text = "Best: ${bestMonth.monthLabel} (${formatCompactRupees(bestMonth.revenuePaise)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun YearOverYearCard(
    currentYear: Int,
    currentMonthPaise: Long,
    prevYearMonthPaise: Long,
    growthPercent: Int?
) {
    val monthName = remember {
        SimpleDateFormat("MMMM", Locale.getDefault()).format(Date())
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Year-over-Year ($monthName)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$monthName ${currentYear - 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRupees(prevYearMonthPaise), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("$monthName $currentYear", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRupees(currentMonthPaise), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyPrimary)
                }
            }
            if (growthPercent != null) {
                val isPos = growthPercent >= 0
                Surface(
                    color = if (isPos) PositiveGreenContainer else NegativeRedContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "YoY Growth: ${if (isPos) "+" else ""}$growthPercent%",
                        color = if (isPos) PositiveGreen else NegativeRed,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "No $monthName ${currentYear - 1} data yet for YoY comparison.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InsightCard(insight: GrowthInsight) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = insight.category,
                style = MaterialTheme.typography.labelMedium,
                color = if (insight.isPositive) EmeraldSecondary else PendingOrange,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = insight.headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = insight.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentBillRow(
    bill: BillRecord,
    onClick: () -> Unit
) {
    val timeText = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        .format(Date(bill.createdAtMillis))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.invoiceNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${bill.customerName.ifEmpty { "Walk-in Customer" }} • $timeText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupees(bill.grandTotalPaise),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                val (badgeBg, badgeTextColor, badgeLabel) = when {
                    bill.status == BillStatus.CANCELLED -> Triple(NegativeRedContainer, NegativeRed, "CANCELLED")
                    bill.status == BillStatus.REFUNDED -> Triple(NegativeRedContainer, NegativeRed, "REFUNDED")
                    bill.paymentStatus == PaymentStatus.PAID -> Triple(PositiveGreenContainer, PositiveGreen, "${bill.paymentMethod.label} • PAID")
                    bill.paymentStatus == PaymentStatus.PARTIALLY_PAID -> Triple(PendingOrangeContainer, PendingOrange, "PARTIAL")
                    else -> Triple(PendingOrangeContainer, PendingOrange, "UNPAID")
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        color = badgeTextColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
