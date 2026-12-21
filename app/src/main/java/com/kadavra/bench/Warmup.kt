package com.kadavra.bench

/**
 * 1.15.1 (stage 7): the audio code made ready before it is needed. A runtime compiles a method only once it has run
 * often; until then it is interpreted, many times slower — so the first second of a new effect or instrument could take
 * longer than a block lasts (the diagnostic's slowest blocks, far above the rest, were those). [run] plays every live
 * effect and every kind of layer, and CINDY's examples, for [seconds] each on throwaway instances (none the song uses:
 * nothing it plays is touched), so the methods they share are compiled by the time the user picks them. Deterministic, on
 * whatever thread calls it; [cancelled] stops it between cases.
 */
object Warmup {
    /** Each case, by name, and how to play it for [frames] frames at [rate]. */
    fun cases(rate: Int): List<Pair<String, (Int) -> Unit>> {
        val out = ArrayList<Pair<String, (Int) -> Unit>>()
        val slots = com.kadavra.session.InsertKind.entries.map { com.kadavra.session.InsertSlot(1, it) } + listOf(
            com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.HEISENBERG, listOf(com.kadavra.session.PValue("heisenberg.granular", 1.0))),
            com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.HEISENBERG, listOf(com.kadavra.session.PValue("heisenberg.spectral", 1.0))),
            com.kadavra.session.InsertSlot(1, com.kadavra.session.InsertKind.HEISENBERG, listOf(com.kadavra.session.PValue("heisenberg.shape", 4.0), com.kadavra.session.PValue("heisenberg.multiband", 1.0), com.kadavra.session.PValue("heisenberg.oversample", 2.0))),
        )
        for (s in slots) out += "fx ${s.kind.label}" to { frames ->
            val p = com.kadavra.session.InsertSpecs.create(s, rate)
            val buf = FloatArray(512); var x = 0x2545F4914F6CDD1DL; var done = 0
            while (done < frames) {
                for (i in buf.indices) { x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17); buf[i] = ((x ushr 40).toInt() / 16777216f - 0.5f) * 0.4f }
                p.process(buf, 256); done += 256
            }
        }
        val smp = com.kadavra.cindy.SampleData(rate, 1, FloatArray(rate) { (kotlin.math.sin(it * 0.03) * 0.5).toFloat() })
        for (src in com.kadavra.cindy.LayerSource.entries) {
            if (src == com.kadavra.cindy.LayerSource.SF2 || src == com.kadavra.cindy.LayerSource.PATCH) continue
            out += "layer ${src.name.lowercase()}" to { frames ->
                val l = com.kadavra.cindy.Layer("w", source = src, sample = "w", resonator = com.kadavra.cindy.Resonator(mix = 0.3))
                val e = com.kadavra.cindy.LayerSynth(rate, com.kadavra.cindy.TrackerInstrument("w", kind = "layers", voicing = com.kadavra.cindy.Voicing(voices = 4), layers = listOf(l)), { null }, { smp })
                for (k in 0 until 4) e.noteOn(48 + k * 7, 0.8f)
                playInstrument(frames) { buf, n, pos -> e.render(buf, n, pos, true) }
            }
        }
        for (ex in com.kadavra.cindy.CindyExamples.all) out += "cindy ${ex.name}" to { frames ->
            val e = com.kadavra.cindy.CindyEngine(rate, ex)
            for (k in 0 until 4) e.noteOn(48 + k * 7, 0.8f)
            playInstrument(frames) { buf, n, pos -> e.render(buf, n, pos, true) }
        }
        return out
    }

    private inline fun playInstrument(frames: Int, render: (FloatArray, Int, Long) -> Unit) {
        val buf = FloatArray(512); var done = 0
        while (done < frames) { render(buf, 256, done.toLong()); done += 256 }
    }

    /** Plays every case for [seconds]; how many ran. */
    fun run(rate: Int, seconds: Double = 1.0, cancelled: () -> Boolean = { false }): Int {
        var n = 0
        for ((_, play) in cases(rate)) {
            if (cancelled()) break
            try { play((seconds * rate).toInt()); n++ } catch (_: Throwable) { /* a warm-up never stops the app */ }
        }
        return n
    }
}
