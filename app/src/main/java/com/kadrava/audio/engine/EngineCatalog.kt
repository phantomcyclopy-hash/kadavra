package com.kadrava.audio.engine

/**
 * What Kadavra plans to offer. [implemented] is the truth: the UI never advertises more. [studio] is the session the module
 * belongs to (0.29.0): each module lives in exactly one.
 */
data class EngineInfo(val id: String, val name: String, val description: String, val implemented: Boolean, val studio: Studio = Studio.KADAVRA)

object EngineCatalog {
    val all: List<EngineInfo> = listOf(
        EngineInfo("mouton", "Mouton", "extreme spectral time stretch (STFT, random phase)", true),
        EngineInfo("safo", "Safo", "advanced granular synthesis, live and offline", true),
        EngineInfo("charon", "Charon", "parametric equaliser (8 bands, curve, analyser, M/S)", true),
        EngineInfo("wagner", "Wagner", "feedback-delay-network reverb (8 lines, damping, diffusion, modulation)", true),
        EngineInfo("heisenberg", "Heisenberg", "delay with filtered, pitch-shifting feedback, plus distortion", true),
        EngineInfo("guglielmo", "Guglielmo", "noise and drone: resonant bank, micro-oscillator wall, chaos, feedback", true, Studio.LAMBDA),
        EngineInfo("velazquez", "Velazquez", "image to sound: spectrogram, grain cloud, step sequencer, colour harmony", true, Studio.LAMBDA),
        EngineInfo("slicer", "Slicer", "cuts a track into slices and rearranges them: order, reverse, crossfade, gaps, silence", true),
        EngineInfo("merge", "Merge", "merges two tracks slice by slice: ratio, pattern, shuffle, crossfade", true),
        EngineInfo("twilight", "Twilight", "precise editing and restoration of the selected track: cuts, levels, dynamics, time and pitch, repair", true),
        // the id stays "cindy" so saved projects keep working; the session shows it as Sapphire (0.29.0)
        EngineInfo("cindy", "Sapphire", "composition: tracker, modular synthesis, SoundFonts; play it live, sequence it, render it", true, Studio.SAPPHIRE),
    )
}
