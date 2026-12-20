package com.billease.ui.screens.bill

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.formatRupees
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

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid"),
    CANCELLED("Cancelled"),
    REFUNDED("Refunded")
}

private enum class DateFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    WEEK("This Week"),
    MONTH("This Month")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillHistoryScreen(
    bills: List<BillRecord>,
    onOpenBillPreview: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }

    val filteredBills = remember(bills, query, filter, dateFilter) {
        val nowCal = Calendar.getInstance()
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val weekStart = todayStart - (6 * 86_400_000L)
        val monthStart = Calendar.getInstance().apply {
            set(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH), 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        bills.filter { bill ->
            val matchesQuery = query.isBlank() ||
                bill.invoiceNumber.contains(query, ignoreCase = true) ||
                bill.customerName.contains(query, ignoreCase = true) ||
                bill.customerMobile.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.PAID -> bill.status == BillStatus.ACTIVE && bill.paymentStatus == PaymentStatus.PAID
                HistoryFilter.PARTIAL -> bill.status == BillStatus.ACTIVE && bill.paymentStatus == PaymentStatus.PARTIALLY_PAID
                HistoryFilter.UNPAID -> bill.status == BillStatus.ACTIVE && bill.paymentStatus == PaymentStatus.UNPAID
                HistoryFilter.CANCELLED -> bill.status == BillStatus.CANCELLED
                HistoryFilter.REFUNDED -> bill.status == BillStatus.REFUNDED
            }

            val matchesDate = when (dateFilter) {
                DateFilter.ALL -> true
                DateFilter.TODAY -> bill.createdAtMillis >= todayStart
                DateFilter.WEEK -> bill.createdAtMillis >= weekStart
                DateFilter.MONTH -> bill.createdAtMillis >= monthStart
            }

            matchesQuery && matchesFilter && matchesDate
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = { Text("Bill History", fontWeight = FontWeight.Bold, color = NavyPrimary) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search invoice #, customer, mobile...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilter.entries.forEach { item ->
                    FilterChip(
                        selected = dateFilter == item,
                        onClick = { dateFilter = item },
                        label = { Text(item.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredBills.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No matching bills found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredBills, key = { it.billId }) { bill ->
                        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                            .format(Date(bill.createdAtMillis))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBillPreview(bill.billId) },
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
                                        text = bill.customerName.ifEmpty { "Walk-in Customer" },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "$dateText • ${bill.items.size} item(s)",
                                        style = MaterialTheme.typography.labelMedium,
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
                                    val (bg, fg, label) = when {
                                        bill.status == BillStatus.CANCELLED -> Triple(NegativeRedContainer, NegativeRed, "CANCELLED")
                                        bill.status == BillStatus.REFUNDED -> Triple(NegativeRedContainer, NegativeRed, "REFUNDED")
                                        bill.paymentStatus == PaymentStatus.PAID -> Triple(PositiveGreenContainer, PositiveGreen, "${bill.paymentMethod.label} • PAID")
                                        bill.paymentStatus == PaymentStatus.PARTIALLY_PAID -> Triple(PendingOrangeContainer, PendingOrange, "PARTIAL")
                                        else -> Triple(PendingOrangeContainer, PendingOrange, "UNPAID")
                                    }
                                    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = label,
                                            color = fg,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
