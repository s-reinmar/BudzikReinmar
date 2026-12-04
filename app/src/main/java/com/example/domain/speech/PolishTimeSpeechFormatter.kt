package com.example.domain.speech

/**
 * Pure deterministic formatter producing natural Polish spoken clock announcements
 * for Android TextToSpeech (Locale("pl", "PL")).
 */
object PolishTimeSpeechFormatter {

    private val hourOrdinals = arrayOf(
        "północ",
        "pierwsza",
        "druga",
        "trzecia",
        "czwarta",
        "piąta",
        "szósta",
        "siódma",
        "ósma",
        "dziewiąta",
        "dziesiąta",
        "jedenasta",
        "dwunasta",
        "trzynasta",
        "czternasta",
        "piętnasta",
        "szesnasta",
        "siedemnasta",
        "osiemnasta",
        "dziewiętnasta",
        "dwudziesta",
        "dwudziesta pierwsza",
        "dwudziesta druga",
        "dwudziesta trzecia"
    )

    fun formatSpokenAnnouncement(
        hour: Int,
        minute: Int,
        label: String = "",
        includeGreeting: Boolean = true,
        includeLabel: Boolean = true
    ): String {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)

        val greeting = when {
            !includeGreeting -> ""
            safeHour in 4..17 -> "Dzień dobry. "
            else -> "Dobry wieczór. "
        }

        val timeSentence = when {
            safeHour == 0 && safeMinute == 0 -> "Jest północ."
            safeHour == 0 -> "Jest godzina zerowa ${formatMinuteWord(safeMinute)}."
            safeMinute == 0 -> "Jest godzina ${hourOrdinals[safeHour]}."
            else -> "Jest godzina ${hourOrdinals[safeHour]} ${formatMinuteWord(safeMinute)}."
        }

        val cleanedLabel = label.trim()
        val labelSuffix = if (includeLabel &&
            cleanedLabel.isNotBlank() &&
            !cleanedLabel.equals("Budzik", ignoreCase = true)
        ) {
            " Czas wstać: $cleanedLabel."
        } else {
            ""
        }

        return "$greeting$timeSentence$labelSuffix".trim()
    }

    private fun formatMinuteWord(minute: Int): String {
        return if (minute < 10) "zero $minute" else "$minute"
    }
}
