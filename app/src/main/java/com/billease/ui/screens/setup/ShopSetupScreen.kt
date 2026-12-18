package com.billease.ui.screens.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billease.ui.model.ShopProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSetupScreen(
    currentProfile: ShopProfile,
    onSave: (ShopProfile) -> Unit,
    onBack: () -> Unit
) {
    var shopName by remember(currentProfile) { mutableStateOf(currentProfile.shopName) }
    var ownerName by remember(currentProfile) { mutableStateOf(currentProfile.ownerName) }
    var mobile by remember(currentProfile) { mutableStateOf(currentProfile.mobile) }
    var address by remember(currentProfile) { mutableStateOf(currentProfile.address) }
    var businessType by remember(currentProfile) { mutableStateOf(currentProfile.businessType) }
    var isGstEnabled by remember(currentProfile) { mutableStateOf(currentProfile.isGstEnabled) }
    var gstin by remember(currentProfile) { mutableStateOf(currentProfile.gstin) }
    var businessMenuExpanded by remember { mutableStateOf(false) }

    val businessTypes = listOf(
        "Kirana / Grocery",
        "Juice & Snacks",
        "Salon / Parlour",
        "Medical / Pharmacy",
        "Electronics / Mobile",
        "Local Retail"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shop Setup & Profile") },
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
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "This info appears on your printed & WhatsApp PDF invoices.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("Shop Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Owner Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { if (it.length <= 10) mobile = it.filter(Char::isDigit) },
                label = { Text("Mobile Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Shop Address") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = businessMenuExpanded,
                onExpandedChange = { businessMenuExpanded = !businessMenuExpanded }
            ) {
                OutlinedTextField(
                    value = businessType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Business Type") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = businessMenuExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = businessMenuExpanded,
                    onDismissRequest = { businessMenuExpanded = false }
                ) {
                    businessTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = {
                                businessType = type
                                businessMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GST Billing",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isGstEnabled) "GSTIN & tax breakdown enabled" else "Non-GST simple bills",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isGstEnabled,
                        onCheckedChange = { isGstEnabled = it }
                    )
                }
            }

            if (isGstEnabled) {
                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it.uppercase().take(15) },
                    label = { Text("GSTIN (15 characters)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    onSave(
                        ShopProfile(
                            shopName = shopName.trim().ifEmpty { "My Shop" },
                            ownerName = ownerName.trim(),
                            mobile = mobile.trim(),
                            address = address.trim(),
                            businessType = businessType,
                            isGstEnabled = isGstEnabled,
                            gstin = if (isGstEnabled) gstin.trim() else ""
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Shop Profile")
            }
        }
    }
}
