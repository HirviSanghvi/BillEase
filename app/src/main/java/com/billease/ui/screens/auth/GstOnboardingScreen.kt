package com.billease.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.billease.utils.ValidationUtils

/**
 * 1-step GST Onboarding screen shown right after Create Account.
 * Shopkeepers can upgrade from Non-GST to GST months later in Shop Profile.
 */
@Composable
fun GstOnboardingScreen(
    shopName: String,
    onComplete: (isGstEnabled: Boolean, gstin: String, pricingMode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isGstRegistered by remember { mutableStateOf(false) }
    var gstin by remember { mutableStateOf("") }
    var pricingMode by remember { mutableStateOf("EXCLUSIVE") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Quick Shop Setup",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = if (shopName.isNotBlank()) {
                "Welcome, $shopName! One quick question before you start billing."
            } else {
                "One quick question before you start billing."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Are you GST registered?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(
                        selected = !isGstRegistered,
                        onClick = {
                            isGstRegistered = false
                            errorMessage = null
                        },
                        label = { Text("No (Simple Receipt)") }
                    )
                    FilterChip(
                        selected = isGstRegistered,
                        onClick = {
                            isGstRegistered = true
                            errorMessage = null
                        },
                        label = { Text("Yes (GST Invoice)") }
                    )
                }

                if (isGstRegistered) {
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it.uppercase().take(15) },
                        label = { Text("GSTIN (15 characters)") },
                        placeholder = { Text("27AABCS1429B1Z5") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Default Tax Pricing Mode",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterChip(
                            selected = pricingMode == "EXCLUSIVE",
                            onClick = { pricingMode = "EXCLUSIVE" },
                            label = { Text("GST Exclusive") }
                        )
                        FilterChip(
                            selected = pricingMode == "INCLUSIVE",
                            onClick = { pricingMode = "INCLUSIVE" },
                            label = { Text("GST Inclusive") }
                        )
                    }
                } else {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No problem! GST options will stay hidden so your bills remain super clean and simple. You can add a GSTIN anytime later from Shop Profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (isGstRegistered) {
                    val gstError = ValidationUtils.validateGstin(gstin)
                    if (gstError != null) {
                        errorMessage = gstError
                        return@Button
                    }
                }
                onComplete(isGstRegistered, if (isGstRegistered) gstin.trim().uppercase() else "", pricingMode)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Finish Setup & Start Billing")
        }
    }
}
