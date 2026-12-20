package com.kadavra.dsp

/**
 * 1.7.0: a processor whose parameters [modIds] can be moved while it plays, by the shared modulation layer
 * (`com.kadavra.signal`). [modulate] is called on the audio thread between two blocks, never while [Processor.process]
 * runs; it must not allocate, lock or touch the disk. The value is in the parameter's own units and stays in force over
 * the processor's settings (including settings that arrive later) until changed again; NaN gives the parameter back to
 * its setting. A processor smooths what it must (a delay time glides) so a moved value never clicks.
 */
interface Modulatable {
    /** The parameters that can be moved, in a fixed order (the indices [modulate] takes). */
    val modIds: Array<String>

    fun modulate(index: Int, value: Double)
}

/** 1.7.0: the values a [Modulatable] holds over its settings (NaN: the setting). Allocation-free reads. */
class LiveValues(n: Int) {
    val v = DoubleArray(n) { Double.NaN }
    fun or(i: Int, setting: Double): Double { val x = v[i]; return if (x.isNaN()) setting else x }
    fun set(i: Int, x: Double) { if (i >= 0 && i < v.size) v[i] = x }
    val any: Boolean get() { for (x in v) if (!x.isNaN()) return true; return false }
}
