package com.billease.ui.screens.bill

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.CustomerSummary
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatRupees
import com.billease.ui.theme.EmeraldSecondary
import com.billease.ui.theme.NavyPrimary
import com.billease.ui.theme.OutlineLight
import com.billease.ui.theme.PendingOrange
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBillScreen(
    shopProfile: ShopProfile,
    savedCustomers: List<CustomerSummary> = emptyList(),
    onSaveBill: (
        items: List<BillLineItem>,
        customerName: String,
        customerMobile: String,
        customerEmail: String,
        customerAddress: String,
        customerGstin: String,
        overallDiscountPercent: Int,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        paidAmountPaise: Long
    ) -> Unit
) {
    val items = remember { mutableStateListOf<BillLineItem>() }

    var itemName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var selectedGstRate by remember { mutableStateOf(if (shopProfile.isGstEnabled) 5 else 0) }
    var overallDiscountText by remember { mutableStateOf("0") }

    var customerName by remember { mutableStateOf("") }
    var customerMobile by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerCity by remember { mutableStateOf("") }
    var customerState by remember { mutableStateOf("") }
    var customerGstin by remember { mutableStateOf("") }
    var showExtraCustomerFields by remember { mutableStateOf(false) }

    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paymentStatus by remember { mutableStateOf(PaymentStatus.PAID) }
    var partialPaidText by remember { mutableStateOf("") }

    val gstRates = listOf(0, 5, 12, 18)

    val subtotalPaise = items.sumOf { it.grossPaise }
    val itemDiscountPaise = items.sumOf { it.discountPaise }
    val overallDiscPct = overallDiscountText.toIntOrNull()?.coerceIn(0, 99) ?: 0
    val overallDiscountPaise = ((subtotalPaise - itemDiscountPaise) * overallDiscPct) / 100L
    val totalDiscountPaise = itemDiscountPaise + overallDiscountPaise
    val gstPaise = if (shopProfile.isGstEnabled) items.sumOf { it.gstPaise } else 0L
    val grandTotalPaise = (subtotalPaise - totalDiscountPaise) + gstPaise

    val partialPaidPaise = ((partialPaidText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
        .coerceIn(0L, grandTotalPaise)
    val effectivePaidPaise = when (paymentStatus) {
        PaymentStatus.PAID -> grandTotalPaise
        PaymentStatus.UNPAID -> 0L
        PaymentStatus.PARTIALLY_PAID -> partialPaidPaise
    }
    val remainingPaise = (grandTotalPaise - effectivePaidPaise).coerceAtLeast(0L)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Text(
                        text = if (shopProfile.isGstEnabled) "New GST Bill" else "New Bill",
                        fontWeight = FontWeight.Bold,
                        color = NavyPrimary
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineLight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Add Item", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = itemName,
                            onValueChange = { itemName = it },
                            label = { Text("Item Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { qtyText = it.filter(Char::isDigit) },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("Price (₹) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Disc %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (shopProfile.isGstEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("GST:", style = MaterialTheme.typography.labelMedium)
                                gstRates.forEach { rate ->
                                    FilterChip(
                                        selected = selectedGstRate == rate,
                                        onClick = { selectedGstRate = rate },
                                        label = { Text("$rate%") }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val qty = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                val priceRupees = priceText.toDoubleOrNull() ?: 0.0
                                val pricePaise = (priceRupees * 100.0).roundToLong()
                                val disc = discountText.toIntOrNull()?.coerceIn(0, 99) ?: 0
                                if (itemName.isNotBlank() && pricePaise > 0L) {
                                    items.add(
                                        BillLineItem(
                                            name = itemName.trim(),
                                            quantity = qty,
                                            unitPricePaise = pricePaise,
                                            discountPercent = disc,
                                            gstRatePercent = if (shopProfile.isGstEnabled) selectedGstRate else 0
                                        )
                                    )
                                    itemName = ""
                                    qtyText = "1"
                                    priceText = ""
                                    discountText = "0"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Bill")
                        }
                    }
                }
            }

            if (items.isNotEmpty()) {
                item {
                    Text(
                        text = "Bill Items (${items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(items, key = { it.id }) { line ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineLight),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.name, fontWeight = FontWeight.SemiBold)
                                val gstNote = if (shopProfile.isGstEnabled) " • GST ${line.gstRatePercent}%" else ""
                                val discNote = if (line.discountPercent > 0) " • ${line.discountPercent}% off" else ""
                                Text(
                                    text = "${line.quantity} × ${formatRupees(line.unitPricePaise)}$discNote$gstNote",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatRupees(line.totalPaise),
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { items.remove(line) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remove item",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Customer Details
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineLight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Customer Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        if (savedCustomers.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = customerName.isBlank(),
                                    onClick = {
                                        customerName = ""
                                        customerMobile = ""
                                        customerEmail = ""
                                        customerAddress = ""
                                        customerGstin = ""
                                    },
                                    label = { Text("Walk-in") }
                                )
                                savedCustomers.take(5).forEach { cust ->
                                    FilterChip(
                                        selected = customerName == cust.name && customerMobile == cust.mobile,
                                        onClick = {
                                            customerName = cust.name
                                            customerMobile = cust.mobile
                                            customerEmail = cust.email
                                            customerAddress = cust.address
                                            customerGstin = cust.gstin
                                        },
                                        label = { Text(cust.name) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Customer Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customerMobile,
                            onValueChange = { if (it.length <= 10) customerMobile = it.filter(Char::isDigit) },
                            label = { Text("Mobile Number * (10 digits)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = { showExtraCustomerFields = !showExtraCustomerFields },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (showExtraCustomerFields) "Hide Email / Address / GSTIN" else "+ Add Email / Address / GSTIN")
                        }

                        if (showExtraCustomerFields) {
                            OutlinedTextField(
                                value = customerEmail,
                                onValueChange = { customerEmail = it },
                                label = { Text("Email (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customerAddress,
                                onValueChange = { customerAddress = it },
                                label = { Text("Street / Area (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customerCity,
                                    onValueChange = { customerCity = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customerState,
                                    onValueChange = { customerState = it },
                                    label = { Text("State (for IGST)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = customerGstin,
                                onValueChange = { customerGstin = it.uppercase().take(15) },
                                label = { Text("Customer GSTIN (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Payment & Overall Discount
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineLight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Payment & Discount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = overallDiscountText,
                            onValueChange = { overallDiscountText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Overall Bill Discount %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method.label) }
                                )
                            }
                        }

                        Text("Payment Status", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentStatus.entries
                                .filter { it != PaymentStatus.PARTIALLY_PAID }
                                .forEach { status ->
                                    FilterChip(
                                        selected = paymentStatus == status,
                                        onClick = { paymentStatus = status },
                                        label = { Text(status.label) }
                                    )
                                }
                        }

                        if (paymentStatus == PaymentStatus.PARTIALLY_PAID) {
                            OutlinedTextField(
                                value = partialPaidText,
                                onValueChange = { partialPaidText = it },
                                label = { Text("Amount Paid Now (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Remaining Balance: ${formatRupees(remainingPaise)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PendingOrange,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Summary Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryRow("Subtotal", formatRupees(subtotalPaise))
                        if (totalDiscountPaise > 0) {
                            SummaryRow("Total Discount", "- ${formatRupees(totalDiscountPaise)}")
                        }
                        if (shopProfile.isGstEnabled) {
                            SummaryRow("CGST", formatRupees(gstPaise / 2))
                            SummaryRow("SGST", formatRupees(gstPaise - (gstPaise / 2)))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Grand Total",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatRupees(grandTotalPaise),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (items.isNotEmpty() && customerName.isNotBlank() && customerMobile.length == 10) {
                            val fullAddress = listOf(customerAddress.trim(), customerCity.trim(), customerState.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            onSaveBill(
                                items.toList(),
                                customerName,
                                customerMobile,
                                customerEmail,
                                fullAddress,
                                customerGstin,
                                overallDiscPct,
                                paymentMethod,
                                paymentStatus,
                                effectivePaidPaise
                            )
                        }
                    },
                    enabled = items.isNotEmpty() && customerName.isNotBlank() && customerMobile.length == 10,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSecondary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Save & Preview Bill", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
