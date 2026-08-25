package com.qarmalabs.ridesaretz.driver.core

/**
 * Pure-Kotlin formatting helpers for driver-facing values.
 * No platform APIs so it stays usable in commonTest.
 */

/** Formats an amount in Tanzanian Shillings, e.g. 8500L -> "TZS 8,500". */
fun formatTzs(amount: Long): String {
    val negative = amount < 0
    var digits = (if (negative) -amount else amount).toString()
    val groups = mutableListOf<String>()
    while (digits.length > 3) {
        groups.add(0, digits.takeLast(3))
        digits = digits.dropLast(3)
    }
    groups.add(0, digits)
    val sign = if (negative) "-" else ""
    return "$sign${"TZS"} ${groups.joinToString(",")}"
}

/** 4250 m -> "4.2 km"; 850 m -> "850 m". */
fun formatDistance(meters: Long): String {
    return if (meters >= 1_000) {
        val tenths = ((meters / 100.0) + 0.5).toLong()
        val whole = tenths / 10
        val remainder = tenths % 10
        "$whole.$remainder km"
    } else {
        "$meters m"
    }
}

/** 1080 s -> "18 min"; 7500 s -> "2h 05m". Rounds up partial minutes. */
fun formatDuration(seconds: Long): String {
    val minutes = (seconds + 59) / 60
    return if (minutes >= 60) {
        val hours = minutes / 60
        val rest = minutes % 60
        "${hours}h ${rest.toString().padStart(2, '0')}m"
    } else {
        "$minutes min"
    }
}

/** Online time label from seconds, e.g. 19200 -> "5h 20m". Floors partial minutes. */
fun formatOnlineTime(seconds: Long): String {
    val minutes = seconds / 60
    return if (minutes >= 60) {
        "${minutes / 60}h ${minutes % 60}m"
    } else {
        "$minutes m"
    }
}

/** "-6.7923, 39.2083 • 24 km/h" for the dashboard location card. */
fun formatLocation(location: com.qarmalabs.ridesaretz.driver.model.DriverLocation): String {
    fun fmt(v: Double): String {
        val scaled = ((v * 10000.0) + (if (v >= 0) 0.5 else -0.5)).toLong() / 10000.0
        return scaled.toString()
    }
    val speed = location.speedKmh.toInt()
    return "${fmt(location.point.latitude)}, ${fmt(location.point.longitude)} • $speed km/h"
}
