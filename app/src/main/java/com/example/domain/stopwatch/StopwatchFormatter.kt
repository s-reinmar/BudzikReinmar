package com.example.domain.stopwatch

data class StopwatchLap(
    val number: Int,
    val lapDurationMillis: Long,
    val totalElapsedMillis: Long
)

data class StopwatchFormattedTime(
    val minutesSeconds: String,
    val centiseconds: String
) {
    val fullText: String
        get() = "$minutesSeconds.$centiseconds"
}

/**
 * Pure deterministic formatting for stopwatch elapsed milliseconds as MM:SS.cc.
 */
object StopwatchFormatter {

    fun formatParts(elapsedMillis: Long): StopwatchFormattedTime {
        val safeMillis = elapsedMillis.coerceAtLeast(0L)
        val totalSeconds = safeMillis / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centiseconds = (safeMillis % 1000L) / 10L
        return StopwatchFormattedTime(
            minutesSeconds = "%02d:%02d".format(minutes, seconds),
            centiseconds = "%02d".format(centiseconds)
        )
    }

    fun formatFull(elapsedMillis: Long): String = formatParts(elapsedMillis).fullText
}
