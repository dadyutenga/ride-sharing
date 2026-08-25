package com.dadyutenga.rideshare.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dadyutenga.rideshare.shared.theme.RideShareTheme

/**
 * Root composable of the ride-sharing app.
 * Shared by Android (via MainActivity) and iOS (via MainViewController).
 */
@Composable
fun App() {
    RideShareTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Ride Sharing 🚗",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Kotlin Multiplatform + Compose",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
