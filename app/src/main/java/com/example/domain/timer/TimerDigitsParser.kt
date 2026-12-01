package com.example.domain.timer

data class TimerTimeParts(
    val hours: Int,
    val minutes: Int,
    val seconds: Int
) {
    val totalSeconds: Long
        get() = (hours * 3600L) + (minutes * 60L) + seconds
}

/**
 * Pure 6-digit keypad input parser (HHMMSS right-to-left entry) for the timer screen.
 */
object TimerDigitsParser {
    private const val MAX_DIGITS = 6

    fun appendDigit(currentDigits: String, digit: Char): String {
        if (!digit.isDigit()) return currentDigits
        if (currentDigits.isEmpty() && digit == '0') return ""
        if (currentDigits.length >= MAX_DIGITS) return currentDigits
        return currentDigits + digit
    }

    fun appendDoubleZero(currentDigits: String): String {
        if (currentDigits.isEmpty()) return ""
        val remainingSpace = MAX_DIGITS - currentDigits.length
        return when {
            remainingSpace >= 2 -> currentDigits + "00"
            remainingSpace == 1 -> currentDigits + "0"
            else -> currentDigits
        }
    }

    fun deleteLast(currentDigits: String): String =
        if (currentDigits.isEmpty()) "" else currentDigits.dropLast(1)

    fun fromMinutes(minutes: Int): String {
        val safeMinutes = minutes.coerceIn(0, 99)
        return if (safeMinutes == 0) "" else "${safeMinutes}00"
    }

    fun parseInputParts(digits: String): TimerTimeParts {
        val padded = digits.takeLast(MAX_DIGITS).padStart(MAX_DIGITS, '0')
        val hours = padded.substring(0, 2).toInt()
        val minutes = padded.substring(2, 4).toInt()
        val seconds = padded.substring(4, 6).toInt()
        return TimerTimeParts(hours = hours, minutes = minutes, seconds = seconds)
    }

    fun fromTotalMillis(remainingMillis: Long): TimerTimeParts {
        val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
        val hours = (totalSeconds / 3600L).toInt()
        val minutes = ((totalSeconds % 3600L) / 60L).toInt()
        val seconds = (totalSeconds % 60L).toInt()
        return TimerTimeParts(hours = hours, minutes = minutes, seconds = seconds)
    }
}
