package com.example.domain.model

/**
 * Available alarm wake-up variants selectable in Settings.
 */
enum class AlarmWakeMode {
    CLASSIC_SOUND,
    SPEAKING_TIME_PL,
    SOUND_AND_VOICE_PL;

    val usesPolishVoice: Boolean
        get() = this == SPEAKING_TIME_PL || this == SOUND_AND_VOICE_PL

    companion object {
        fun fromName(name: String): AlarmWakeMode =
            entries.firstOrNull { it.name == name } ?: CLASSIC_SOUND
    }
}
