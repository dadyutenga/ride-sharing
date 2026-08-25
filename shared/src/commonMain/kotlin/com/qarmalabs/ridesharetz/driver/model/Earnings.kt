package com.qarmalabs.ridesaretz.driver.model

import com.qarmalabs.ridesaretz.driver.core.formatTzs

data class EarningsSummary(
    val todayTzs: Long = 0,
    val weekTzs: Long = 0,
    val monthTzs: Long = 0,
    val tripsToday: Int = 0,
    val tripsTotal: Int = 0,
    /** Platform commission deducted from gross fares. */
    val platformFeesWeekTzs: Long = 0,
) {
    /** Net weekly earnings after platform fees. */
    val netWeekTzs: Long get() = (weekTzs - platformFeesWeekTzs).coerceAtLeast(0)
    val averagePerTripTzs: Long
        get() = if (tripsTotal == 0) 0 else monthTzs / tripsTotal

    val todayFormatted: String get() = formatTzs(todayTzs)
}

enum class TransactionStatus { COMPLETED, CANCELLED }

data class EarningsTransaction(
    val id: String,
    val reference: String,
    val amountTzs: Long,
    val timestampLabel: String,
    val status: TransactionStatus,
)

enum class HistoryFilter { ALL, COMPLETED, CANCELLED }

enum class HistoryStatus { COMPLETED, CANCELLED }

data class HistoryItem(
    val tripId: String,
    val reference: String,
    val dateLabel: String,
    val timeLabel: String,
    val pickupAddress: String,
    val dropoffAddress: String,
    val amountTzs: Long,
    val status: HistoryStatus,
    val isPooled: Boolean,
    val passengerCount: Int,
)
