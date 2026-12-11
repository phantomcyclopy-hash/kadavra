package com.kadrava.audio.guide

/**
 * F9.6 (0.49.0): shortcuts by what one wants to do, for who does not yet know which module does it. Each opens the module
 * and the page that do it (on a track of the right session), or sets up the export, or opens the meters.
 */
object Tasks {
    enum class Kind { MODULE, MASTER_EXPORT, SHARE_EXPORT, METERS }

    data class Task(val id: String, val title: String, val description: String, val kind: Kind, val engine: String = "", val page: String = "")

    val all: List<Task> = listOf(
        Task("stretch", "Stretch a sound", "Make it many times longer — a pad, an ambience — or slow it with its pitch kept.", Kind.MODULE, "mouton", "STRETCH"),
        Task("texture", "Turn a sound into a texture", "Grains of the sound, scattered in time, space and pitch; playable live.", Kind.MODULE, "safo", "GRANULATION"),
        Task("clean", "Clean noise, hum and clicks", "Noise reduction, de-hum, de-click, rumble, voice clean-up on the selected track.", Kind.MODULE, "twilight", "RESTORE"),
        Task("level", "Fix the level", "Gain, normalise, fades in and out, soft clip — measured.", Kind.MODULE, "twilight", "LEVEL"),
        Task("tone", "Shape the tone (EQ)", "Bass, presence, air: bands drawn on a curve over the analyser.", Kind.MODULE, "charon", "BAND"),
        Task("space", "Add space (reverb)", "A room, a hall, a plate — or your own impulse response.", Kind.MODULE, "wagner", "SPACE"),
        Task("echo", "Add echoes", "Delays in time with the tempo, ping-pong, taps; distortion.", Kind.MODULE, "heisenberg", "DELAY"),
        Task("slice", "Slice and rearrange", "Cut at the attacks or the beat, reorder, reverse, export the slices.", Kind.MODULE, "slicer", "CUT"),
        Task("drone", "Make a drone", "A resonant bank and a wall of oscillators (a Lambda track).", Kind.MODULE, "guglielmo", "BANK"),
        Task("field", "Hear a mathematical field", "A seed becomes a field you see and hear, free or on the bar (a Lambda track).", Kind.MODULE, "field", "FIELD"),
        Task("organism", "Grow an organism over a sound", "Grains, creatures and echoes that listen to the selected audio (Lambda).", Kind.MODULE, "biology", "GROWTH"),
        Task("picture", "Turn a picture into sound", "A photo read as a spectrogram, a grain cloud or a sequence (a Lambda track).", Kind.MODULE, "velazquez", "IMAGE"),
        Task("master", "Master for streaming", "Every export mastered to −14 LUFS with a −1 dBTP ceiling (then export the mix).", Kind.MASTER_EXPORT),
        Task("share", "Share a small file", "Exports become small files for messages (Opus where the phone has it, else FLAC), mastered.", Kind.SHARE_EXPORT),
        Task("measure", "Measure the loudness", "The master's meters: LUFS, true peak, spectrum, correlation.", Kind.METERS),
    )

    fun byId(id: String): Task? = all.firstOrNull { it.id == id }
}
