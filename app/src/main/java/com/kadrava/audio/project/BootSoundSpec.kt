package com.kadrava.audio.project

/** 0.67.0: where the boot sound is in the APK, and when it plays (see com.kadrava.audio.audio.BootSound). */
object BootSoundSpec {
    const val ASSET = "sounds/kadavra-boot.wav"

    /** A fresh start ([fresh]: no saved state — not a turned screen) with the sound on. */
    fun shouldPlay(fresh: Boolean, on: Boolean) = fresh && on
}
