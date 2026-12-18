package com.billease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.billease.ui.navigation.BillEaseNavGraph
import com.billease.ui.theme.BillEaseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BillEaseTheme {
                BillEaseNavGraph()
            }
        }
    }
}
