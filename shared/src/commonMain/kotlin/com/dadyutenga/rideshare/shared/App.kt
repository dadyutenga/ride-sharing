package com.dadyutenga.rideshare.shared

import androidx.compose.runtime.Composable
import com.qarmalabs.ridesaretz.driver.navigation.DriverAppRoot
import com.dadyutenga.rideshare.shared.theme.RideShareTheme

/**
 * Root composable of the app.
 * Hosts the RideShareTZ Driver experience (MVI + navigation).
 */
@Composable
fun App() {
    RideShareTheme {
        DriverAppRoot()
    }
}
