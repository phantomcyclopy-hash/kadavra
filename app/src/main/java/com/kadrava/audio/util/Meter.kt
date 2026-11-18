package com.kadrava.audio.util

import kotlin.math.log10

/** Meter position 0..1 for a linear peak: -60 dBFS (or [floorDb]) at 0, 0 dBFS at 1. */
fun meterFraction(peak: Float, floorDb: Float = -60f): Float =
    if (!(peak > 1e-6f)) 0f else ((20f * log10(peak) - floorDb) / -floorDb).coerceIn(0f, 1f)

/** "-12.3" style readout, "-inf" for silence. */
fun meterDbText(peak: Float): String = if (!(peak > 1e-6f)) "-inf" else "%.1f".format(20f * log10(peak))
