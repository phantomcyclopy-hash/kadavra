package com.kadrava.audio.record

/**
 * Whether an internal recording that the interface shows as running is really running. Returns the reason it is not, or null
 * when it is healthy. The ViewModel stops the recording (keeping what was captured) as soon as this is non-null, so the
 * record key never claims a capture that already failed.
 */
object InternalRecHealth {
    fun problem(writerError: String?, tapInstalled: Boolean, enginePlaying: Boolean, mixerError: String?): String? = when {
        writerError != null -> "the recording file could not be written: $writerError"
        !tapInstalled -> mixerError ?: "the capture stopped"
        !enginePlaying -> "the audio engine stopped"
        else -> null
    }
}
