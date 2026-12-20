package com.billease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.billease.data.remote.AuthRepository
import com.billease.ui.navigation.BillEaseNavGraph
import com.billease.ui.screens.auth.AuthScreen
import com.billease.ui.theme.BillEaseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val authRepository = AuthRepository(applicationContext)

        setContent {
            BillEaseTheme {
                var isSignedInOrOffline by remember {
                    mutableStateOf(authRepository.currentUser != null)
                }

                if (isSignedInOrOffline) {
                    BillEaseNavGraph()
                } else {
                    AuthScreen(
                        authRepository = authRepository,
                        onAuthSuccess = { isSignedInOrOffline = true },
                        onContinueOffline = { isSignedInOrOffline = true }
                    )
                }
            }
        }
    }
}
