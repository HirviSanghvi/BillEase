package com.billease.ui.screens.bill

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatRupees
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBillScreen(
    shopProfile: ShopProfile,
    onSaveBill: (
        items: List<BillLineItem>,
        customerName: String,
        customerMobile: String,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus
    ) -> Unit
) {
    val items = remember { mutableStateListOf<BillLineItem>() }

    var itemName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var selectedGstRate by remember { mutableStateOf(if (shopProfile.isGstEnabled) 5 else 0) }

    var customerName by remember { mutableStateOf("") }
    var customerMobile by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paymentStatus by remember { mutableStateOf(PaymentStatus.PAID) }

    val gstRates = listOf(0, 5, 12, 18)

    val subtotalPaise = items.sumOf { it.grossPaise }
    val discountPaise = items.sumOf { it.discountPaise }
    val gstPaise = if (shopProfile.isGstEnabled) items.sumOf { it.gstPaise } else 0L
    val grandTotalPaise = (subtotalPaise - discountPaise) + gstPaise

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (shopProfile.isGstEnabled) "New GST Bill" else "New Bill")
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Add Item", style = MaterialTheme.typography.titleMedium)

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
                        text = "Items (${items.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(items, key = { it.id }) { line ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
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

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Customer & Payment (Optional)", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Customer Name (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customerMobile,
                            onValueChange = { if (it.length <= 10) customerMobile = it.filter(Char::isDigit) },
                            label = { Text("Customer Mobile (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Method:", style = MaterialTheme.typography.labelMedium)
                            PaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method.label) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Status:", style = MaterialTheme.typography.labelMedium)
                            PaymentStatus.entries.forEach { status ->
                                FilterChip(
                                    selected = paymentStatus == status,
                                    onClick = { paymentStatus = status },
                                    label = { Text(status.label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryRow("Subtotal", formatRupees(subtotalPaise))
                        if (discountPaise > 0) {
                            SummaryRow("Discount", "- ${formatRupees(discountPaise)}")
                        }
                        if (shopProfile.isGstEnabled) {
                            SummaryRow("Total GST", formatRupees(gstPaise))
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
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (items.isNotEmpty()) {
                            onSaveBill(
                                items.toList(),
                                customerName,
                                customerMobile,
                                paymentMethod,
                                paymentStatus
                            )
                        }
                    },
                    enabled = items.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Save & Preview Bill", style = MaterialTheme.typography.titleMedium)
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
