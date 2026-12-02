package com.example

import com.example.domain.speech.PolishTimeSpeechFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class PolishTimeSpeechFormatterTest {

    @Test
    fun midnightExact_formatsAsPolnoc() {
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = 0,
            minute = 0,
            includeGreeting = false
        )
        assertEquals("Jest północ.", phrase)
    }

    @Test
    fun morningExactHour_includesMorningGreetingAndOrdinalHour() {
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = 7,
            minute = 0,
            includeGreeting = true
        )
        assertEquals("Dzień dobry. Jest godzina siódma.", phrase)
    }

    @Test
    fun singleDigitMinute_prefixesZero() {
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = 7,
            minute = 5,
            includeGreeting = true
        )
        assertEquals("Dzień dobry. Jest godzina siódma zero 5.", phrase)
    }

    @Test
    fun afternoonWithCustomLabel_appendsLabel() {
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = 14,
            minute = 30,
            label = "Trening",
            includeGreeting = true
        )
        assertEquals("Dzień dobry. Jest godzina czternasta 30. Trening.", phrase)
    }

    @Test
    fun defaultBudzikLabel_isNotDuplicated() {
        val phrase = PolishTimeSpeechFormatter.formatSpokenAnnouncement(
            hour = 21,
            minute = 15,
            label = "Budzik",
            includeGreeting = true
        )
        assertEquals("Dobry wieczór. Jest godzina dwudziesta pierwsza 15.", phrase)
    }
}
