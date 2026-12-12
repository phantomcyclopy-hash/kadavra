package com.kadrava.audio.cindy

import com.kadrava.audio.session.InsertSlot

/**
 * 0.99.3: sidechain between Sapphire channels. An effect's [InsertSlot.key] on a channel is the channel it listens to,
 * counted from 1 (0 = its own signal) — the kick ducking the bass, the voice ducking the pads. Only dynamics that listen to
 * a key take one ([com.kadrava.audio.session.InsertKind.keyed]: the compressor and the gate). The key is what that channel
 * plays, after its effects; a channel rendered after the one that listens is heard one sub-block (32 frames, < 1 ms) late.
 */
object SideChain {
    /** The channel (0-based) slot [slot] of channel [ch] listens to, or −1 for its own signal. */
    fun keyChannel(slot: InsertSlot, ch: Int, channels: Int): Int {
        if (!slot.kind.keyed || slot.key <= 0) return -1
        val k = slot.key - 1
        return if (k in 0 until channels && k != ch) k else -1
    }

    /** The next key when the chip is tapped: own → channel 1 → … (skipping [ch] itself) → own. */
    fun next(current: Int, ch: Int, channels: Int): Int {
        var k = current + 1
        while (k <= channels && k - 1 == ch) k++
        return if (k > channels) 0 else k
    }

    /** The chip's word: "Key: self" or "Key: 3 Kick". */
    fun label(key: Int, name: String?): String = if (key <= 0) "Key: self" else "Key: $key" + (name?.takeIf { it.isNotBlank() }?.let { " ${it.take(10)}" } ?: "")
}
