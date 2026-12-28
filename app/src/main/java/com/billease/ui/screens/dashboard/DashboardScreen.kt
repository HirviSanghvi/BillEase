package com.billease.ui.screens.dashboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.DailyBarData
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatCompactRupees
import com.billease.ui.model.formatRupees
import com.billease.ui.state.AnalyticsCalculator
import com.billease.ui.theme.BluePrimary
import com.billease.ui.theme.BrandGradient
import com.billease.ui.theme.MutedTextLight
import com.billease.ui.theme.NegativeRed
import com.billease.ui.theme.NegativeRedContainer
import com.billease.ui.theme.OnSurfaceLight
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import com.billease.ui.theme.PendingOrangeContainer
import com.billease.ui.theme.PositiveGreen
import com.billease.ui.theme.PositiveGreenContainer
import com.billease.ui.theme.VioletAccent
import com.billease.ui.theme.VioletBorder
import com.billease.ui.theme.VioletSoft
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
    onOpenReports: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenMore: () -> Unit = {}
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val analytics = remember(bills, currentYear) {
        AnalyticsCalculator.compute(bills, currentYear)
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
    var menuExpanded by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }

    val logoBitmap = remember(shopProfile.logoUri) {
        if (shopProfile.logoUri.isNotBlank() && java.io.File(shopProfile.logoUri).exists()) {
            runCatching { BitmapFactory.decodeFile(shopProfile.logoUri) }.getOrNull()
        } else null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (logoBitmap != null) {
                                Image(
                                    bitmap = logoBitmap.asImageBitmap(),
                                    contentDescription = "Shop Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Store,
                                    contentDescription = null,
                                    tint = BluePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = shopProfile.shopName.ifBlank { "BillEase" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = OnSurfaceLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = todayDateStr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedTextLight
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenShopSetup) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Profile & Shop Setup",
                            tint = BluePrimary
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = OnSurfaceLight
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.width(190.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Settings",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = BluePrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "More",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Store, contentDescription = null, tint = BluePrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenMore()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showMoreDialog) {
            AlertDialog(
                onDismissRequest = { showMoreDialog = false },
                title = { Text("About BillEase") },
                text = {
                    Text("BillEase v1.0.0\nOffline-First Digital Billing & Invoice Management System.\n\nAll bills are saved locally on your phone and synced to Cloud Firestore when online.")
                },
                confirmButton = {
                    TextButton(onClick = { showMoreDialog = false }) {
                        Text("OK")
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Light-first Greeting & Quick Action
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineLight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnSurfaceLight
                            )
                            Text(
                                text = "Here's your business snapshot for today.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedTextLight
                            )
                        }
                        Button(
                            onClick = onCreateBill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BluePrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create New Bill", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 2. 4 Key Metrics (10-second overview)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            title = "Today's Sales",
                            value = formatRupees(analytics.todaySalesPaise),
                            icon = Icons.Default.Payments,
                            growthPercent = analytics.todayGrowthPercent,
                            comparisonLabel = "vs yesterday",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        KpiCard(
                            title = "This Month",
                            value = formatRupees(analytics.monthSalesPaise),
                            icon = Icons.Default.CalendarMonth,
                            growthPercent = analytics.monthGrowthPercent,
                            comparisonLabel = "vs last month",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            title = "Total Bills",
                            value = analytics.totalActiveBills.toString(),
                            icon = Icons.Default.Receipt,
                            growthPercent = null,
                            comparisonLabel = "${analytics.totalCustomers} customers",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenHistory
                        )
                        KpiCard(
                            title = "Pending",
                            value = formatRupees(analytics.pendingPaymentsPaise),
                            icon = Icons.Default.PendingActions,
                            growthPercent = null,
                            comparisonLabel = "To collect",
                            accentColor = PendingOrange,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenHistory
                        )
                    }
                }
            }

            // 3. Weekly Sales Line Chart
            item {
                WeeklyLineChartCard(
                    bars = analytics.weeklyBars,
                    averagePaise = analytics.weeklyAveragePaise,
                    bestDay = analytics.bestWeekDay,
                    onViewMore = onOpenReports
                )
            }

            // 4. Top Business Growth Insight (AI/Violet accent)
            analytics.insights.firstOrNull()?.let { topInsight ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VioletSoft),
                        border = BorderStroke(1.dp, VioletBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable(onClick = onOpenReports)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = topInsight.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VioletAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = topInsight.headline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnSurfaceLight
                            )
                            Text(
                                text = topInsight.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. Recent Bills (Top 3)
            item {
                Text(
                    text = "Recent Bills",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceLight
                )
            }

            if (bills.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineLight),
                        shape = RoundedCornerShape(14.dp)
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
                                tint = MutedTextLight
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No bills yet. Tap 'Create New Bill' to start.", color = MutedTextLight)
                        }
                    }
                }
            } else {
                items(bills.take(3), key = { it.billId }) { bill ->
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
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    growthPercent: Int?,
    comparisonLabel: String,
    modifier: Modifier = Modifier,
    accentColor: Color = BluePrimary,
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
                    color = MutedTextLight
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
                color = OnSurfaceLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (growthPercent != null) {
                val isPos = growthPercent >= 0
                val arrow = if (isPos) "↑" else "↓"
                Text(
                    text = "$arrow ${kotlin.math.abs(growthPercent)}% $comparisonLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPos) PositiveGreen else NegativeRed,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = comparisonLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedTextLight
                )
            }
        }
    }
}

@Composable
private fun WeeklyLineChartCard(
    bars: List<DailyBarData>,
    averagePaise: Long,
    bestDay: DailyBarData?,
    onViewMore: () -> Unit
) {
    val maxVal = (bars.maxOfOrNull { it.revenuePaise } ?: 0L).coerceAtLeast(1L)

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
                Column {
                    Text(
                        text = "Weekly Sales Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceLight
                    )
                    Text(
                        text = "Avg: ${formatCompactRupees(averagePaise)}/day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedTextLight
                    )
                }
                Text(
                    text = "Full Reports →",
                    style = MaterialTheme.typography.labelMedium,
                    color = BluePrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onViewMore)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                if (bars.size >= 2) {
                    val stepX = size.width / (bars.size - 1).coerceAtLeast(1)
                    val points = bars.mapIndexed { index, bar ->
                        val ratio = (bar.revenuePaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val x = index * stepX
                        val y = size.height - (ratio * (size.height - 16f)) - 8f
                        Offset(x, y)
                    }

                    val fillPath = Path().apply {
                        moveTo(points.first().x, size.height)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                BluePrimary.copy(alpha = 0.20f),
                                VioletAccent.copy(alpha = 0.02f)
                            )
                        )
                    )

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = linePath,
                        brush = BrandGradient,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )

                    points.forEachIndexed { idx, pt ->
                        val isPeak = bestDay?.dayLabel == bars[idx].dayLabel && bars[idx].revenuePaise > 0L
                        drawCircle(
                            color = if (isPeak) VioletAccent else BluePrimary,
                            radius = if (isPeak) 8f else 5f,
                            center = pt
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                bars.forEach { bar ->
                    Text(
                        text = bar.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (bestDay?.dayLabel == bar.dayLabel) VioletAccent else MutedTextLight,
                        fontWeight = if (bestDay?.dayLabel == bar.dayLabel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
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
                    fontWeight = FontWeight.SemiBold,
                    color = OnSurfaceLight
                )
                Text(
                    text = "${bill.customerName.ifEmpty { "Walk-in Customer" }} • $timeText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTextLight
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupees(bill.grandTotalPaise),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceLight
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
