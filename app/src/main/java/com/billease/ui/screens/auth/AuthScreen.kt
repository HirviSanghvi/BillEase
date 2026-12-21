package com.billease.ui.screens.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.billease.data.remote.AuthRepository
import com.billease.data.remote.AuthUserSession
import com.billease.utils.ValidationUtils
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch

/**
 * Combined Login Panel for BillEase:
 * 1) Create Account (name, mobile number, email, shop/store name, password)
 * 2) Sign In (shop name, password)
 * 3) Forgot Password
 * 4) Reset Password (sends Firebase reset link to their Gmail/email ID)
 * 5) Google Sign-In placeholder (to be enabled later)
 */
@Composable
fun AuthScreen(
    authRepository: AuthRepository,
    onAuthSuccess: (session: AuthUserSession, isNewAccount: Boolean) -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Create Account
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val webClientId = remember(context) {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId) else ""
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (idToken.isNullOrBlank()) {
                    errorMessage = "Google Sign-In did not return a token. Make sure Google Sign-In is enabled in Firebase and SHA-1 is added."
                } else {
                    isLoading = true
                    errorMessage = null
                    scope.launch {
                        val authResult = authRepository.signInWithGoogleIdToken(idToken)
                        isLoading = false
                        authResult.onSuccess { (session, isNewAccount) ->
                            onAuthSuccess(session, isNewAccount)
                        }.onFailure { err ->
                            errorMessage = err.message ?: "Google Sign-In failed."
                        }
                    }
                }
            } catch (e: ApiException) {
                errorMessage = "Google Sign-In failed (code ${e.statusCode}). Ensure SHA-1 is added in Firebase Console."
            }
        }
    }

    // Sign In fields
    var loginShopName by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Create Account fields
    var ownerName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var signupShopName by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var showSignupPassword by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "BillEase",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Digital Billing & Invoice Management",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (!authRepository.isFirebaseReady) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    text = "Cloud login is ready! Add app/google-services.json and rebuild to enable live Firebase Sign-In & real-time sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            errorMessage = null
                            infoMessage = null
                        },
                        text = { Text("Sign In") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            errorMessage = null
                            infoMessage = null
                        },
                        text = { Text("Create Account") }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        // --- Sign In (Shop Name + Password) ---
                        OutlinedTextField(
                            value = loginShopName,
                            onValueChange = { loginShopName = it },
                            label = { Text("Shop Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                    Text(if (showLoginPassword) "Hide" else "Show")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showForgotDialog = true }) {
                                Text("Forgot Password?")
                            }
                        }

                        errorMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        infoMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                if (loginShopName.isBlank() || loginPassword.isBlank()) {
                                    errorMessage = "Please enter your shop name and password."
                                    return@Button
                                }
                                isLoading = true
                                scope.launch {
                                    val result = authRepository.signInWithShopName(
                                        shopName = loginShopName,
                                        password = loginPassword
                                    )
                                    isLoading = false
                                    result.onSuccess { session ->
                                        onAuthSuccess(session, false)
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Sign-in failed. Please try again."
                                    }
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Sign In")
                            }
                        }
                    } else {
                        // --- Create Account ---
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(10) },
                            label = { Text("Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email (Gmail ID)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = signupShopName,
                            onValueChange = { signupShopName = it },
                            label = { Text("Shop / Store Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = signupPassword,
                            onValueChange = { signupPassword = it },
                            label = { Text("Create Password") },
                            placeholder = { Text("Min 8 chars, A-Z, 0-9, @#!") },
                            singleLine = true,
                            visualTransformation = if (showSignupPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showSignupPassword = !showSignupPassword }) {
                                    Text(if (showSignupPassword) "Hide" else "Show")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        errorMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                when {
                                    ownerName.isBlank() || signupShopName.isBlank() -> {
                                        errorMessage = "Please enter your name and shop name."
                                    }
                                    mobile.length < 10 -> {
                                        errorMessage = "Please enter a valid 10-digit mobile number."
                                    }
                                    !email.contains("@") -> {
                                        errorMessage = "Please enter a valid email address."
                                    }
                                    ValidationUtils.validatePassword(signupPassword) != null -> {
                                        errorMessage = ValidationUtils.validatePassword(signupPassword)
                                    }
                                    else -> {
                                        isLoading = true
                                        scope.launch {
                                            val result = authRepository.createAccount(
                                                ownerName = ownerName,
                                                mobile = mobile,
                                                email = email,
                                                shopName = signupShopName,
                                                password = signupPassword
                                            )
                                            isLoading = false
                                            result.onSuccess { session ->
                                                onAuthSuccess(session, true)
                                            }.onFailure { err ->
                                                errorMessage = err.message ?: "Could not create account."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Create Account")
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // --- Google Authentication ---
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            if (webClientId.isBlank()) {
                                errorMessage = "Enable Google Sign-In in Firebase Console and update app/google-services.json first."
                                return@OutlinedButton
                            }
                            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestIdToken(webClientId)
                                .requestEmail()
                                .build()
                            val client = GoogleSignIn.getClient(context, gso)
                            client.signOut().addOnCompleteListener {
                                googleSignInLauncher.launch(client.signInIntent)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text("Continue with Google")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onContinueOffline) {
            Text("Continue Offline (Without Cloud Login)")
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            authRepository = authRepository,
            onDismiss = { showForgotDialog = false },
            onResetSent = { sentEmail ->
                showForgotDialog = false
                infoMessage = "Password reset link sent to $sentEmail. Please check your inbox."
            }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    authRepository: AuthRepository,
    onDismiss: () -> Unit,
    onResetSent: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var resetEmail by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your registered Email (Gmail ID) OR your Shop Name. We will send a password reset link to your inbox.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email / Gmail ID or Shop Name") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                dialogError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (resetEmail.isBlank()) {
                        dialogError = "Please enter your email address or shop name."
                        return@Button
                    }
                    sending = true
                    dialogError = null
                    scope.launch {
                        val result = authRepository.sendPasswordResetEmail(resetEmail)
                        sending = false
                        result.onSuccess { sentToEmail ->
                            onResetSent("$sentToEmail (also check Spam folder)")
                        }.onFailure { err ->
                            dialogError = err.message ?: "Failed to send reset link."
                        }
                    }
                },
                enabled = !sending
            ) {
                Text(if (sending) "Sending..." else "Send Reset Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
