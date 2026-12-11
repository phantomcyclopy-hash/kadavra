package com.kadrava.audio.engine

/**
 * What Kadavra plans to offer. [implemented] is the truth: the UI never advertises more. [studio] is the session the module
 * belongs to (0.29.0): each module lives in exactly one.
 */
data class EngineInfo(val id: String, val name: String, val description: String, val implemented: Boolean, val studio: Studio = Studio.KADAVRA)

object EngineCatalog {
    val all: List<EngineInfo> = listOf(
        EngineInfo("mouton", "Mouton", "spectral time stretch: extreme (Paulstretch) or vocoder (attacks, freeze, smear, pitch)", true),
        EngineInfo("safo", "Safo", "advanced granular synthesis, live and offline", true),
        EngineInfo("charon", "Charon", "parametric equaliser (8 bands, curve, analyser, M/S)", true),
        EngineInfo("wagner", "Wagner", "reverb: rooms with early reflections and band decay, freeze, reverse, ducking, convolution", true),
        EngineInfo("heisenberg", "Heisenberg", "delay (synced, multitap, modulated, freeze) and distortion with 4x oversampling", true),
        EngineInfo("guglielmo", "Guglielmo", "noise and drone: resonant bank, micro-oscillator wall, chaos, feedback", true, Studio.LAMBDA),
        EngineInfo("velazquez", "Velazquez", "image to sound: spectrogram, grain cloud, step sequencer, colour harmony", true, Studio.LAMBDA),
        EngineInfo("field", "Field", "a seed's mathematical field read as sound and seen as an image; free, or to the tempo and the bar", true, Studio.LAMBDA),
        EngineInfo("biology", "Biology", "a sound organism grown over the selected track: grains, resonant creatures and an echo cloud that listen to it", true, Studio.LAMBDA),
        EngineInfo("slicer", "Slicer", "cuts a track at attacks, silences, the beat grid or by hand; edits, rearranges and exports the slices", true),
        EngineInfo("merge", "Merge", "merges up to seven tracks slice by slice: shares, levels, chances, patterns, transitions", true),
        EngineInfo("twilight", "Twilight", "precise editing and restoration of the selected track: cuts, levels, dynamics, time and pitch, repair", true),
        // the id stays "cindy" so saved projects keep working; the session shows it as Sapphire (0.29.0)
        EngineInfo("cindy", "Sapphire", "composition: tracker, modular synthesis, SoundFonts; play it live, sequence it, render it", true, Studio.SAPPHIRE),
    )
}
