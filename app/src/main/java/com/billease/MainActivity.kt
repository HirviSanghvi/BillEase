package com.billease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billease.data.remote.AuthRepository
import com.billease.ui.navigation.BillEaseNavGraph
import com.billease.ui.screens.auth.AuthScreen
import com.billease.ui.screens.auth.GstOnboardingScreen
import com.billease.ui.state.BillEaseViewModel
import com.billease.ui.theme.BillEaseTheme
import com.billease.utils.AppLockManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val authRepository = AuthRepository(applicationContext)
        val appLockManager = AppLockManager(applicationContext)

        setContent {
            BillEaseTheme {
                val vm: BillEaseViewModel = viewModel()
                val shopProfile by vm.shopProfile.collectAsState()

                var isSignedInOrOffline by remember {
                    mutableStateOf(authRepository.currentUser != null)
                }
                var needsGstOnboarding by remember {
                    mutableStateOf(false)
                }
                var isLocked by remember {
                    mutableStateOf(appLockManager.isPinEnabled)
                }

                when {
                    isLocked && isSignedInOrOffline -> {
                        var enteredPin by remember { mutableStateOf("") }
                        var pinError by remember { mutableStateOf<String?>(null) }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "BillEase Locked",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Enter your 4-digit PIN to continue",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                            )
                            OutlinedTextField(
                                value = enteredPin,
                                onValueChange = { if (it.length <= 4) enteredPin = it.filter(Char::isDigit) },
                                label = { Text("4-digit PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            pinError?.let {
                                Text(
                                    text = it,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    if (appLockManager.verifyPin(enteredPin)) {
                                        isLocked = false
                                    } else {
                                        pinError = "Incorrect PIN. Please try again."
                                        enteredPin = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                                    .height(48.dp)
                            ) {
                                Text("Unlock")
                            }
                            TextButton(
                                onClick = {
                                    appLockManager.clearPin()
                                    authRepository.signOut()
                                    vm.onUserSignedOut()
                                    isLocked = false
                                    needsGstOnboarding = false
                                    isSignedInOrOffline = false
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text("Forgot PIN? Sign out & Reset")
                            }
                        }
                    }

                    !isSignedInOrOffline -> {
                        AuthScreen(
                            authRepository = authRepository,
                            onAuthSuccess = { session, isNewAccount ->
                                vm.onUserSignedIn(session.uid, session.shopName)
                                isSignedInOrOffline = true
                                needsGstOnboarding = isNewAccount
                            },
                            onContinueOffline = {
                                isSignedInOrOffline = true
                            }
                        )
                    }

                    needsGstOnboarding -> {
                        GstOnboardingScreen(
                            shopName = shopProfile.shopName,
                            onComplete = { isGstEnabled, gstin, pricingMode ->
                                vm.updateShopProfile(
                                    shopProfile.copy(
                                        isGstEnabled = isGstEnabled,
                                        gstin = gstin,
                                        gstPricingMode = pricingMode,
                                        isOnboardingComplete = true
                                    )
                                )
                                needsGstOnboarding = false
                            }
                        )
                    }

                    else -> {
                        BillEaseNavGraph(
                            viewModel = vm,
                            onLogout = {
                                authRepository.signOut()
                                vm.onUserSignedOut()
                                needsGstOnboarding = false
                                isSignedInOrOffline = false
                            }
                        )
                    }
                }
            }
        }
    }
}
