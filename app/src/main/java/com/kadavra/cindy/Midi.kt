package com.kadavra.cindy

/**
 * MIDI bytes to note events (F5.6): note on and off (note on with velocity 0 is an off), "all notes off" and "all sound off"
 * (controllers 123 and 120); running status; system real-time bytes may appear anywhere and are skipped; system exclusive
 * and the other messages are skipped whole. [channel] 0..15 listens to one channel, -1 to all.
 * Not thread-safe: one parser per input port.
 */
class MidiParser(var channel: Int = -1, private val sink: Sink) {
    interface Sink {
        fun noteOn(note: Int, velocity: Float)
        fun noteOff(note: Int)
        fun allOff()
        /** 1.9.2: the same, with the MIDI channel (0..15) it came on — MPE gives each note its own. */
        fun noteOnAt(channel: Int, note: Int, velocity: Float) = noteOn(note, velocity)
        fun noteOffAt(channel: Int, note: Int) = noteOff(note)
        /** 1.9.2: a channel's pitch bend, −1..1 (the 14-bit value around its middle). */
        fun bend(channel: Int, value: Float) {}
        /** 1.9.2: a channel's pressure (aftertouch), 0..1. */
        fun pressure(channel: Int, value: Float) {}
        /** 1.9.2: one key's pressure (polyphonic aftertouch), 0..1. */
        fun keyPressure(note: Int, value: Float) {}
        /** 1.15.0: a controller change [cc] on a channel, its value 0..1 (only MPE's CC 74, timbre, is used). */
        fun control(channel: Int, cc: Int, value: Float) {}
    }

    private var status = 0
    private val data = IntArray(2)
    private var count = 0
    private var inSysex = false

    fun feed(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset) {
        for (i in offset until offset + length) byte(bytes[i].toInt() and 0xFF)
    }

    fun byte(b: Int) {
        if (b >= 0xF8) return                                   // real-time: clock, start, stop… (ignored, anywhere)
        if (b == 0xF0) { inSysex = true; status = 0; return }
        if (b == 0xF7) { inSysex = false; status = 0; return }
        if (inSysex) return
        if (b >= 0x80) {
            status = if (b >= 0xF0) 0 else b                     // system common cancels running status
            count = 0
            return
        }
        if (status == 0) return
        data[count++] = b
        if (count < lengthOf(status)) return
        count = 0
        val ch = status and 0x0F
        if (channel >= 0 && ch != channel) return
        when (status and 0xF0) {
            0x90 -> if (data[1] == 0) sink.noteOffAt(ch, data[0]) else sink.noteOnAt(ch, data[0], data[1] / 127f)
            0x80 -> sink.noteOffAt(ch, data[0])
            0xB0 -> if (data[0] == 123 || data[0] == 120) sink.allOff() else sink.control(ch, data[0], data[1] / 127f)
            0xE0 -> sink.bend(ch, (((data[1] shl 7) or data[0]) - 8192) / 8192f)
            0xD0 -> sink.pressure(ch, data[0] / 127f)
            0xA0 -> sink.keyPressure(data[0], data[1] / 127f)
        }
    }

    private fun lengthOf(s: Int): Int = when (s and 0xF0) { 0xC0, 0xD0 -> 1; else -> 2 }
}
