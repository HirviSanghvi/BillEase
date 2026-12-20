package com.billease.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.billease.domain.calculator.SalesSummary
import com.billease.ui.theme.BluePrimary
import com.billease.ui.theme.MutedTextLight
import com.billease.ui.theme.NegativeRed
import com.billease.ui.theme.OnSurfaceLight
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import com.billease.ui.theme.PositiveGreen
import com.billease.ui.theme.VioletAccent
import java.math.BigDecimal

enum class ReportPeriod(val label: String) {
    TODAY("Today"),
    THIS_MONTH("This Month")
}

@Composable
fun SalesReportsScreen(
    todaySummary: SalesSummary,
    monthlySummary: SalesSummary,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.TODAY) }
    val summary = if (selectedPeriod == ReportPeriod.TODAY) todaySummary else monthlySummary

    val cashVal = summary.cashTotal.toFloat().coerceAtLeast(0f)
    val upiVal = summary.upiTotal.toFloat().coerceAtLeast(0f)
    val unpaidVal = summary.totalUnpaidAmount.toFloat().coerceAtLeast(0f)
    val totalPie = (cashVal + upiVal + unpaidVal).coerceAtLeast(1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Sales Reports",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = OnSurfaceLight
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportPeriod.entries.forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period.label) }
                )
            }
        }

        // Summary KPIs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReportMetricCard(
                title = "Collected Sales",
                value = formatCurrency(summary.totalCollectedSales),
                accent = PositiveGreen,
                modifier = Modifier.weight(1f)
            )
            ReportMetricCard(
                title = "Pending Amount",
                value = formatCurrency(summary.totalUnpaidAmount),
                accent = PendingOrange,
                modifier = Modifier.weight(1f)
            )
        }

        // Payment Distribution Donut Chart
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
                    Canvas(modifier = Modifier.size(120.dp)) {
                        val strokeWidth = 24f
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
                                drawArc(
                                    color = BluePrimary,
                                    startAngle = start,
                                    sweepAngle = cashSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                                start += cashSweep
                            }
                            if (upiSweep > 0f) {
                                drawArc(
                                    color = VioletAccent,
                                    startAngle = start,
                                    sweepAngle = upiSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                                start += upiSweep
                            }
                            if (unpaidSweep > 0f) {
                                drawArc(
                                    color = PendingOrange,
                                    startAngle = start,
                                    sweepAngle = unpaidSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LegendRow("Cash", formatCurrency(summary.cashTotal), BluePrimary)
                        LegendRow("UPI", formatCurrency(summary.upiTotal), VioletAccent)
                        LegendRow("Pending", formatCurrency(summary.totalUnpaidAmount), PendingOrange)
                    }
                }
            }
        }

        // Bill Counts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReportMetricCard(
                title = "Active Bills",
                value = summary.activeBillCount.toString(),
                accent = BluePrimary,
                modifier = Modifier.weight(1f)
            )
            ReportMetricCard(
                title = "Cancelled Bills",
                value = summary.cancelledBillCount.toString(),
                accent = NegativeRed,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ReportMetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun LegendRow(label: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedTextLight)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = OnSurfaceLight)
        }
    }
}

private fun formatCurrency(amount: BigDecimal): String {
    return "₹${amount.toPlainString()}"
}
