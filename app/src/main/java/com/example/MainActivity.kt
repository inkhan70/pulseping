package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ping.PingViewModel
import com.example.ui.screens.PingDashboardScreen
import com.example.ui.theme.PulsePingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val pingViewModel: PingViewModel = viewModel()
            val uiState by pingViewModel.uiState.collectAsStateWithLifecycle()

            PulsePingTheme(darkTheme = uiState.isDarkTheme) {
                PingDashboardScreen(
                    uiState = uiState,
                    viewModel = pingViewModel
                )
            }
        }
    }
}
