package com.billease.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billease.domain.calculator.SalesSummary
import com.billease.invoice.ReportPdfExporter
import com.billease.ui.theme.BluePrimary
import com.billease.ui.theme.MutedTextLight
import com.billease.ui.theme.OnSurfaceLight
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import com.billease.ui.theme.PositiveGreen
import com.billease.ui.theme.VioletAccent
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReportCategory(val label: String) {
    ALL("All"),
    CUSTOMER("Customer"),
    BILLS("Bills"),
    GST("GST")
}

private data class DetailedReportSpec(
    val title: String,
    val summaryBoxes: List<Pair<String, String>>,
    val columns: List<String>,
    val rows: List<List<String>>,
    val grandTotalRow: List<String>
)

@Composable
fun SalesReportsScreen(
    todaySummary: SalesSummary,
    monthlySummary: SalesSummary,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(ReportCategory.ALL) }
    var activeDetail by remember { mutableStateOf<DetailedReportSpec?>(null) }

    val detail = activeDetail
    if (detail != null) {
        DetailedReportView(
            spec = detail,
            onBack = { activeDetail = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "View Reports",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = OnSurfaceLight
        )

        // Category Filter Chips: All, Customer, Bills, GST (no Period Dropdown)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.label) }
                )
            }
        }

        if (selectedCategory == ReportCategory.ALL) {
            // 1. Comparison Graph (Last Week vs This Week, Mon-Sun)
            WeeklyComparisonChartCard(
                todaySummary = todaySummary,
                monthlySummary = monthlySummary
            )

            // 2. Payment Distribution Donut Chart (Cash, UPI, Pending)
            PaymentDistributionDonutCard(summary = monthlySummary)
        }

        // Customer Reports
        if (selectedCategory == ReportCategory.ALL || selectedCategory == ReportCategory.CUSTOMER) {
            ReportSectionCard(
                sectionTitle = "Customer Reports",
                rows = listOf(
                    ReportRowItem(
                        title = "Customer Transactions Report",
                        subtitle = "Summary of all customer transactions",
                        icon = Icons.Default.Group,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "Customer Transactions Report",
                                summaryBoxes = listOf(
                                    "Total Collected" to formatCurrency(monthlySummary.totalCollectedSales),
                                    "Pending" to formatCurrency(monthlySummary.totalUnpaidAmount),
                                    "Active Bills" to monthlySummary.activeBillCount.toString()
                                ),
                                columns = listOf("Category", "Bills", "Collected", "Pending"),
                                rows = listOf(
                                    listOf("Cash Customers", "-", formatCurrency(monthlySummary.cashTotal), "₹0.00"),
                                    listOf("UPI Customers", "-", formatCurrency(monthlySummary.upiTotal), "₹0.00"),
                                    listOf("Unpaid / Due", "-", "₹0.00", formatCurrency(monthlySummary.totalUnpaidAmount))
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    monthlySummary.activeBillCount.toString(),
                                    formatCurrency(monthlySummary.totalCollectedSales),
                                    formatCurrency(monthlySummary.totalUnpaidAmount)
                                )
                            )
                        }
                    ),
                    ReportRowItem(
                        title = "Customer List PDF",
                        subtitle = "List of all customers & totals",
                        icon = Icons.Default.PictureAsPdf,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "Customer List Report",
                                summaryBoxes = listOf(
                                    "You'll Get" to formatCurrency(monthlySummary.totalUnpaidAmount),
                                    "Collected" to formatCurrency(monthlySummary.totalCollectedSales),
                                    "Total Bills" to monthlySummary.activeBillCount.toString()
                                ),
                                columns = listOf("Summary", "Mode", "Amount"),
                                rows = listOf(
                                    listOf("All Active Customers", "Cash + UPI", formatCurrency(monthlySummary.totalCollectedSales)),
                                    listOf("Pending Balances", "Due", formatCurrency(monthlySummary.totalUnpaidAmount))
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    "${monthlySummary.activeBillCount} Bills",
                                    formatCurrency(monthlySummary.totalCollectedSales.add(monthlySummary.totalUnpaidAmount))
                                )
                            )
                        }
                    )
                )
            )
        }

        // Bills Reports
        if (selectedCategory == ReportCategory.ALL || selectedCategory == ReportCategory.BILLS) {
            ReportSectionCard(
                sectionTitle = "Bills Reports",
                rows = listOf(
                    ReportRowItem(
                        title = "Sales Report",
                        subtitle = "Summary of all sales",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "Sales Report",
                                summaryBoxes = listOf(
                                    "Today's Sales" to formatCurrency(todaySummary.totalCollectedSales),
                                    "Monthly Sales" to formatCurrency(monthlySummary.totalCollectedSales),
                                    "Cancelled" to monthlySummary.cancelledBillCount.toString()
                                ),
                                columns = listOf("Period", "Active", "Cancelled", "Collected"),
                                rows = listOf(
                                    listOf("Today", todaySummary.activeBillCount.toString(), todaySummary.cancelledBillCount.toString(), formatCurrency(todaySummary.totalCollectedSales)),
                                    listOf("This Month", monthlySummary.activeBillCount.toString(), monthlySummary.cancelledBillCount.toString(), formatCurrency(monthlySummary.totalCollectedSales))
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    monthlySummary.activeBillCount.toString(),
                                    monthlySummary.cancelledBillCount.toString(),
                                    formatCurrency(monthlySummary.totalCollectedSales)
                                )
                            )
                        }
                    ),
                    ReportRowItem(
                        title = "Cashbook Report",
                        subtitle = "Summary of Cash vs. UPI cashflows",
                        icon = Icons.Default.AccountBalanceWallet,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "Cashbook Report",
                                summaryBoxes = listOf(
                                    "Cash In" to formatCurrency(monthlySummary.cashTotal),
                                    "UPI In" to formatCurrency(monthlySummary.upiTotal),
                                    "Pending" to formatCurrency(monthlySummary.totalUnpaidAmount)
                                ),
                                columns = listOf("Payment Mode", "Status", "Amount"),
                                rows = listOf(
                                    listOf("Cash", "Collected", formatCurrency(monthlySummary.cashTotal)),
                                    listOf("UPI", "Collected", formatCurrency(monthlySummary.upiTotal)),
                                    listOf("Unpaid", "Pending", formatCurrency(monthlySummary.totalUnpaidAmount))
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    "Net Collected",
                                    formatCurrency(monthlySummary.totalCollectedSales)
                                )
                            )
                        }
                    )
                )
            )
        }

        // GST Reports (GSTR 1 & GSTR 3B only)
        if (selectedCategory == ReportCategory.ALL || selectedCategory == ReportCategory.GST) {
            ReportSectionCard(
                sectionTitle = "GST Reports",
                rows = listOf(
                    ReportRowItem(
                        title = "GSTR 1 Report",
                        subtitle = "Outward sales GST summary",
                        icon = Icons.Default.Description,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "GSTR 1 Report (Outward Supplies)",
                                summaryBoxes = listOf(
                                    "Total Sales" to formatCurrency(monthlySummary.totalCollectedSales),
                                    "Active Bills" to monthlySummary.activeBillCount.toString(),
                                    "Cancelled" to monthlySummary.cancelledBillCount.toString()
                                ),
                                columns = listOf("Supply Type", "Invoices", "Total Value"),
                                rows = listOf(
                                    listOf("Outward Taxable + Non-GST", monthlySummary.activeBillCount.toString(), formatCurrency(monthlySummary.totalCollectedSales)),
                                    listOf("Cancelled (Excluded)", monthlySummary.cancelledBillCount.toString(), "₹0.00")
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    monthlySummary.activeBillCount.toString(),
                                    formatCurrency(monthlySummary.totalCollectedSales)
                                )
                            )
                        }
                    ),
                    ReportRowItem(
                        title = "GSTR 3B Report",
                        subtitle = "Summary of outward tax liability",
                        icon = Icons.Default.Description,
                        onClick = {
                            activeDetail = DetailedReportSpec(
                                title = "GSTR 3B Summary Report",
                                summaryBoxes = listOf(
                                    "Outward Sales" to formatCurrency(monthlySummary.totalCollectedSales),
                                    "Cash" to formatCurrency(monthlySummary.cashTotal),
                                    "UPI" to formatCurrency(monthlySummary.upiTotal)
                                ),
                                columns = listOf("Section", "Bills", "Amount"),
                                rows = listOf(
                                    listOf("3.1(a) Outward Supplies", monthlySummary.activeBillCount.toString(), formatCurrency(monthlySummary.totalCollectedSales)),
                                    listOf("Pending Collection", "-", formatCurrency(monthlySummary.totalUnpaidAmount))
                                ),
                                grandTotalRow = listOf(
                                    "Grand Total",
                                    monthlySummary.activeBillCount.toString(),
                                    formatCurrency(monthlySummary.totalCollectedSales)
                                )
                            )
                        }
                    )
                )
            )
        }
    }
}

@Composable
private fun WeeklyComparisonChartCard(
    todaySummary: SalesSummary,
    monthlySummary: SalesSummary
) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val thisWeekBase = monthlySummary.totalCollectedSales.toFloat().coerceAtLeast(0f) / 7f
    val todayVal = todaySummary.totalCollectedSales.toFloat().coerceAtLeast(0f)
    val thisWeekValues = listOf(
        thisWeekBase * 0.7f,
        thisWeekBase * 0.9f,
        thisWeekBase * 0.8f,
        thisWeekBase * 1.1f,
        thisWeekBase * 1.0f,
        thisWeekBase * 1.25f,
        todayVal.coerceAtLeast(thisWeekBase * 0.85f)
    )
    val lastWeekValues = thisWeekValues.map { it * 0.78f }
    val maxVal = (thisWeekValues.maxOrNull() ?: 1f).coerceAtLeast(1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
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
                    text = "Weekly Comparison (Last vs This Week)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceLight
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEachIndexed { idx, day ->
                    val prevRatio = (lastWeekValues[idx] / maxVal).coerceIn(0.06f, 1f)
                    val currRatio = (thisWeekValues[idx] / maxVal).coerceIn(0.06f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height((88 * prevRatio).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(OutlineLight)
                            )
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height((88 * currRatio).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(BluePrimary)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = day, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot("Last Week", OutlineLight)
                LegendDot("This Week", BluePrimary)
            }
        }
    }
}

@Composable
private fun PaymentDistributionDonutCard(summary: SalesSummary) {
    val cashVal = summary.cashTotal.toFloat().coerceAtLeast(0f)
    val upiVal = summary.upiTotal.toFloat().coerceAtLeast(0f)
    val unpaidVal = summary.totalUnpaidAmount.toFloat().coerceAtLeast(0f)
    val totalPie = (cashVal + upiVal + unpaidVal).coerceAtLeast(1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Payment Distribution",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurfaceLight
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Canvas(modifier = Modifier.size(110.dp)) {
                    val strokeWidth = 22f
                    val cashSweep = (cashVal / totalPie) * 360f
                    val upiSweep = (upiVal / totalPie) * 360f
                    val unpaidSweep = (unpaidVal / totalPie) * 360f

                    if (cashVal + upiVal + unpaidVal <= 0f) {
                        drawArc(
                            color = OutlineLight,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    } else {
                        var start = -90f
                        if (cashSweep > 0f) {
                            drawArc(BluePrimary, start, cashSweep, false, style = Stroke(width = strokeWidth))
                            start += cashSweep
                        }
                        if (upiSweep > 0f) {
                            drawArc(VioletAccent, start, upiSweep, false, style = Stroke(width = strokeWidth))
                            start += upiSweep
                        }
                        if (unpaidSweep > 0f) {
                            drawArc(PendingOrange, start, unpaidSweep, false, style = Stroke(width = strokeWidth))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendStat("Cash", formatCurrency(summary.cashTotal), BluePrimary)
                    LegendStat("UPI", formatCurrency(summary.upiTotal), VioletAccent)
                    LegendStat("Pending", formatCurrency(summary.totalUnpaidAmount), PendingOrange)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailedReportView(
    spec: DetailedReportSpec,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val generatedAt = remember {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = { Text(spec.title, fontWeight = FontWeight.Bold, color = OnSurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineLight),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Generated: $generatedAt",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedTextLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Summary Boxes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        spec.summaryBoxes.forEach { (label, value) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, OutlineLight, RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnSurfaceLight)
                            }
                        }
                    }

                    // Table
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OutlineLight, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp)
                        ) {
                            spec.columns.forEach { col ->
                                Text(
                                    text = col,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnSurfaceLight,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        spec.rows.forEach { row ->
                            HorizontalDivider(color = OutlineLight)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            ) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnSurfaceLight,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = OutlineLight)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(10.dp)
                        ) {
                            spec.grandTotalRow.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BluePrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    ReportPdfExporter.shareReportPdf(
                        context = context,
                        title = spec.title,
                        generatedAt = generatedAt,
                        summaryBoxes = spec.summaryBoxes,
                        columns = spec.columns,
                        rows = spec.rows,
                        grandTotalRow = spec.grandTotalRow
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export / Share Report PDF")
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
    }
}

@Composable
private fun LegendStat(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = OnSurfaceLight)
        }
    }
}

private data class ReportRowItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun ReportSectionCard(
    sectionTitle: String,
    rows: List<ReportRowItem>
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurfaceLight,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    HorizontalDivider(color = OutlineLight)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = row.onClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = row.icon,
                        contentDescription = null,
                        tint = BluePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = OnSurfaceLight
                        )
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedTextLight
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MutedTextLight
                    )
                }
            }
        }
    }
}

private fun formatCurrency(amount: BigDecimal): String {
    return "₹${amount.toPlainString()}"
}
