package com.billease.ui.screens.setup

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billease.ui.components.ProfileCompletionCard
import com.billease.ui.model.ShopProfile
import com.billease.utils.AppLockManager
import com.billease.utils.ValidationUtils
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSetupScreen(
    currentProfile: ShopProfile,
    onSave: (ShopProfile) -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    var shopName by remember(currentProfile) { mutableStateOf(currentProfile.shopName) }
    var ownerName by remember(currentProfile) { mutableStateOf(currentProfile.ownerName) }
    var mobile by remember(currentProfile) { mutableStateOf(currentProfile.mobile) }
    var address by remember(currentProfile) { mutableStateOf(currentProfile.address) }
    var businessType by remember(currentProfile) { mutableStateOf(currentProfile.businessType) }
    var isGstEnabled by remember(currentProfile) { mutableStateOf(currentProfile.isGstEnabled) }
    var gstin by remember(currentProfile) { mutableStateOf(currentProfile.gstin) }
    var upiId by remember(currentProfile) { mutableStateOf(currentProfile.upiId) }
    var footerNote by remember(currentProfile) { mutableStateOf(currentProfile.footerNote) }
    var logoUri by remember(currentProfile) { mutableStateOf(currentProfile.logoUri) }
    var signatureUri by remember(currentProfile) { mutableStateOf(currentProfile.signatureUri) }
    var businessMenuExpanded by remember { mutableStateOf(false) }

    val appLockManager = remember { AppLockManager(context) }
    var isPinEnabled by remember { mutableStateOf(appLockManager.isPinEnabled) }
    var pinInput by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var gstError by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val logoFile = File(context.filesDir, "shop_logo.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(logoFile).use { output ->
                        input.copyTo(output)
                    }
                }
                logoUri = logoFile.absolutePath
            }
        }
    }

    val signaturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val sigFile = File(context.filesDir, "shop_signature.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(sigFile).use { output ->
                        input.copyTo(output)
                    }
                }
                signatureUri = sigFile.absolutePath
            }
        }
    }

    val draftProfile = ShopProfile(
        shopName = shopName,
        ownerName = ownerName,
        mobile = mobile,
        address = address,
        businessType = businessType,
        isGstEnabled = isGstEnabled,
        gstin = if (isGstEnabled) gstin else "",
        gstPricingMode = currentProfile.gstPricingMode,
        upiId = upiId,
        logoUri = logoUri,
        signatureUri = signatureUri,
        footerNote = footerNote,
        isOnboardingComplete = true
    )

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
            ProfileCompletionCard(
                completionPercent = draftProfile.completionPercent,
                onCompleteClick = {}
            )

            // Shop Logo Upload (stored offline in app-private storage)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val bitmap = remember(logoUri) {
                        if (logoUri.isNotBlank() && File(logoUri).exists()) {
                            runCatching { BitmapFactory.decodeFile(logoUri) }.getOrNull()
                        } else null
                    }
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Shop Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shop Logo",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Shown on your PDF invoices",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (logoUri.isNotBlank()) {
                        TextButton(onClick = { logoUri = "" }) {
                            Text("Remove")
                        }
                    }
                    OutlinedButton(onClick = { logoPickerLauncher.launch("image/*") }) {
                        Text(if (logoUri.isBlank()) "Upload" else "Change")
                    }
                }
            }

            // Digital Signature Upload (stored offline in app-private storage)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val sigBitmap = remember(signatureUri) {
                        if (signatureUri.isNotBlank() && File(signatureUri).exists()) {
                            runCatching { BitmapFactory.decodeFile(signatureUri) }.getOrNull()
                        } else null
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (sigBitmap != null) {
                            Image(
                                bitmap = sigBitmap.asImageBitmap(),
                                contentDescription = "Digital Signature",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Sign",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Digital Signature",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Printed above Authorised Signatory",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (signatureUri.isNotBlank()) {
                        TextButton(onClick = { signatureUri = "" }) {
                            Text("Remove")
                        }
                    }
                    OutlinedButton(onClick = { signaturePickerLauncher.launch("image/*") }) {
                        Text(if (signatureUri.isBlank()) "Upload" else "Change")
                    }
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
                    onValueChange = {
                        gstin = it.uppercase().take(15)
                        gstError = null
                    },
                    label = { Text("GSTIN (15 characters)") },
                    isError = gstError != null,
                    supportingText = gstError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim() },
                label = { Text("UPI ID (for Scan & Pay QR on bills)") },
                placeholder = { Text("yourshop@upi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = footerNote,
                onValueChange = { footerNote = it },
                label = { Text("Invoice Footer Note / Terms") },
                placeholder = { Text("Thank you for shopping with us!") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (isGstEnabled) {
                        val err = ValidationUtils.validateGstin(gstin)
                        if (err != null) {
                            gstError = err
                            return@Button
                        }
                    }
                    onSave(
                        draftProfile.copy(
                            shopName = shopName.trim().ifEmpty { "My Shop" },
                            ownerName = ownerName.trim(),
                            mobile = mobile.trim(),
                            address = address.trim(),
                            gstin = if (isGstEnabled) gstin.trim() else "",
                            upiId = upiId.trim(),
                            footerNote = footerNote.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Shop Profile")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- App Lock PIN (for handing phone to staff) ---
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "App Lock PIN (Staff Protection)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isPinEnabled) "PIN Lock is ON" else "Protect BillEase with a 4-digit PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4) pinInput = it.filter(Char::isDigit) },
                        label = { Text(if (isPinEnabled) "New 4-digit PIN" else "Set 4-digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (pinInput.length == 4) {
                                    appLockManager.setPin(pinInput)
                                    isPinEnabled = true
                                    pinInput = ""
                                    pinMessage = "4-digit PIN saved!"
                                } else {
                                    pinMessage = "Enter exactly 4 digits."
                                }
                            }
                        ) {
                            Text(if (isPinEnabled) "Update PIN" else "Enable PIN")
                        }
                        if (isPinEnabled) {
                            OutlinedButton(
                                onClick = {
                                    appLockManager.clearPin()
                                    isPinEnabled = false
                                    pinInput = ""
                                    pinMessage = "PIN lock removed."
                                }
                            ) {
                                Text("Remove PIN")
                            }
                        }
                    }
                    pinMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // --- Logout Button ---
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Logout / Sign Out",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
