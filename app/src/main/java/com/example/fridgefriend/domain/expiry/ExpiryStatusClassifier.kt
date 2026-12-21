package com.example.fridgefriend.domain.expiry

import java.util.Calendar
import java.util.Date

/** Classifies the date entered by the user; it does not measure food freshness or safety. */
enum class ExpiryStatus {
    EXPIRED,
    EXPIRING_SOON,
    WITHIN_EXPIRY_DATE,
    INVALID_DATE
}

/** Shared date-window rules used by the dashboard and expiry reminders. */
object ExpiryStatusClassifier {
    private const val REMINDER_WINDOW_DAYS = 7

    fun classify(expiryInput: String, today: Date = Date()): ExpiryStatus {
        val expiryDate = ExpiryDateParser.parse(expiryInput) ?: return ExpiryStatus.INVALID_DATE
        val todayStart = dayStart(today)
        val expiryDay = dayStart(expiryDate)

        return when {
            expiryDay.before(todayStart) -> ExpiryStatus.EXPIRED
            !expiryDay.after(dayStart(today).also {
                it.add(Calendar.DAY_OF_YEAR, REMINDER_WINDOW_DAYS)
            }) -> ExpiryStatus.EXPIRING_SOON
            else -> ExpiryStatus.WITHIN_EXPIRY_DATE
        }
    }

    private fun dayStart(date: Date): Calendar = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
