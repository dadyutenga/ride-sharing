package com.qarmalabs.ridesaretz.driver.model

/** Vehicle categories supported by RideShareTZ Tanzania. */
enum class VehicleType {
    BODA_BODA,
    BAJAJI,
}

data class DriverProfile(
    val id: String,
    val fullName: String,
    val phone: String,
    val vehicleType: VehicleType,
    val vehicleRegistration: String,
    val rating: Double,
    val completedTrips: Int,
    /** Whether driver documents (license, insurance) are verified by the platform. */
    val isVerified: Boolean,
) {
    val initials: String
        get() = fullName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
}
