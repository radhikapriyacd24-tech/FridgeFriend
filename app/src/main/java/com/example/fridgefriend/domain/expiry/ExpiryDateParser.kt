package com.example.fridgefriend.domain.expiry

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExpiryDateParser {
    private const val DATE_PATTERN = "dd/MM/yyyy"
    private val exactFormat = Regex("(?:0[1-9]|[12][0-9]|3[01])/(?:0[1-9]|1[0-2])/[0-9]{4}")

    fun parse(value: String): Date? {
        if (!exactFormat.matches(value)) return null
        val formatter = SimpleDateFormat(DATE_PATTERN, Locale.ROOT).apply {
            isLenient = false
        }
        val position = ParsePosition(0)
        val date = formatter.parse(value, position)
        return date?.takeIf { position.index == value.length }
    }
}
