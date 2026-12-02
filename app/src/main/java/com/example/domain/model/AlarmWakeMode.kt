package com.example.domain.model

/**
 * Available alarm wake-up variants selectable in Settings.
 */
enum class AlarmWakeMode {
    CLASSIC_SOUND,
    SPEAKING_TIME_PL;

    companion object {
        fun fromName(name: String): AlarmWakeMode =
            entries.firstOrNull { it.name == name } ?: CLASSIC_SOUND
    }
}
