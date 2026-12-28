package com.billease.ui.screens.bill

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatRupees
import com.billease.ui.theme.EmeraldSecondary
import com.billease.ui.theme.NavyPrimary
import com.billease.ui.theme.NegativeRed
import com.billease.ui.theme.NegativeRedContainer
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillPreviewScreen(
    bill: BillRecord,
    shopProfile: ShopProfile,
    onBack: () -> Unit,
    onCancelBill: (String) -> Unit,
    onRefundBill: (String) -> Unit,
    onRecordPayment: (String, Long) -> Unit,
    onSharePdf: (BillRecord) -> Unit,
    onShareWhatsAppDirect: (BillRecord) -> Unit = {},
    onSendPaymentReminder: (BillRecord) -> Unit = {}
) {
    var showCancelDialog by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentInputText by remember { mutableStateOf("") }

    val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        .format(Date(bill.createdAtMillis))

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel ${bill.invoiceNumber}?") },
            text = {
                Text("This will mark the bill as CANCELLED and exclude it from sales totals without deleting history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancelBill(bill.billId)
                    }
                ) {
                    Text("Cancel Bill", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep")
                }
            }
        )
    }

    if (showRefundDialog) {
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text("Refund ${bill.invoiceNumber}?") },
            text = { Text("This will mark the bill as REFUNDED and update net sales.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRefundDialog = false
                        onRefundBill(bill.billId)
                    }
                ) {
                    Text("Confirm Refund", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Remaining balance: ${formatRupees(bill.remainingBalancePaise)}")
                    OutlinedTextField(
                        value = paymentInputText,
                        onValueChange = { paymentInputText = it },
                        label = { Text("Amount Received (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val paise = ((paymentInputText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
                        if (paise > 0L) {
                            onRecordPayment(bill.billId, paise)
                        }
                        paymentInputText = ""
                        showPaymentDialog = false
                    }
                ) {
                    Text("Save Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = { Text(bill.invoiceNumber, fontWeight = FontWeight.Bold, color = NavyPrimary) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (bill.status != BillStatus.ACTIVE) {
                Surface(
                    color = NegativeRedContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "THIS BILL IS ${bill.status.label.uppercase()}",
                        color = NegativeRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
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
                    Text(shopProfile.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    if (shopProfile.address.isNotBlank()) {
                        Text(shopProfile.address, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (shopProfile.isGstEnabled && shopProfile.gstin.isNotBlank()) {
                        Text("GSTIN: ${shopProfile.gstin}", style = MaterialTheme.typography.labelMedium)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date: $dateText", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${bill.paymentMethod.label} • ${bill.paymentStatus.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "Customer: ${bill.customerName.ifEmpty { "Walk-in Customer" }}" +
                            if (bill.customerMobile.isNotBlank()) " (${bill.customerMobile})" else "",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    bill.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${item.quantity} × ${formatRupees(item.unitPricePaise)}" +
                                        if (bill.isGstBill) " (GST ${item.gstRatePercent}%)" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatRupees(item.totalPaise),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    PreviewTotalRow("Subtotal", formatRupees(bill.subtotalPaise))
                    if (bill.totalDiscountPaise > 0) {
                        PreviewTotalRow("Discount", "- ${formatRupees(bill.totalDiscountPaise)}")
                    }
                    if (bill.isGstBill) {
                        if (bill.isInterState) {
                            PreviewTotalRow("IGST", formatRupees(bill.totalGstPaise))
                        } else {
                            PreviewTotalRow("CGST", formatRupees(bill.totalGstPaise / 2))
                            PreviewTotalRow("SGST", formatRupees(bill.totalGstPaise - (bill.totalGstPaise / 2)))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatRupees(bill.grandTotalPaise),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }
                    if (bill.remainingBalancePaise > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Paid", style = MaterialTheme.typography.bodyMedium)
                            Text(formatRupees(bill.effectivePaidPaise), style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Balance Due", style = MaterialTheme.typography.bodyMedium, color = PendingOrange, fontWeight = FontWeight.Bold)
                            Text(formatRupees(bill.remainingBalancePaise), style = MaterialTheme.typography.bodyMedium, color = PendingOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = { onShareWhatsAppDirect(bill) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Directly on WhatsApp")
            }

            Button(
                onClick = { onSharePdf(bill) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share PDF Invoice (WhatsApp / Apps)")
            }

            if (bill.status == BillStatus.ACTIVE && bill.paymentStatus != com.billease.ui.model.PaymentStatus.PAID && bill.remainingBalancePaise > 0L) {
                Button(
                    onClick = { onSendPaymentReminder(bill) },
                    colors = ButtonDefaults.buttonColors(containerColor = PendingOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Send Payment Reminder on WhatsApp")
                }
            }

            if (bill.status == BillStatus.ACTIVE) {
                if (bill.remainingBalancePaise > 0L) {
                    OutlinedButton(
                        onClick = { showPaymentDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record Payment")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showRefundDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Refund")
                    }
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel Bill")
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
