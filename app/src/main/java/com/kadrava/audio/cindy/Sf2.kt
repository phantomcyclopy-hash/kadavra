package com.kadrava.audio.cindy

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.pow

/**
 * A SoundFont 2 bank (.sf2), read for playing (0.28.0). The preset data (pdta) is parsed into ready zones; the samples stay
 * in the file, memory-mapped, so a bank of any size costs no heap. 16-bit samples (the 24-bit `sm24` extension is ignored).
 *
 * What a zone keeps: key and velocity ranges, sample start/end/loop (with the address offsets), loop mode, root key and
 * tuning (coarse, fine, the sample's correction, scale tuning), attenuation, pan, the volume envelope (delay, attack, hold,
 * decay, sustain, release). Preset-level generators add to the instrument's, ranges intersect (SoundFont 2.04, 9.4).
 * Not used: modulators, the modulation envelope and LFOs, filters, effects sends.
 * 0.63.0: exclusive classes — a note of a class silences the sounding notes of the same class (the open hi-hat closing).
 */
class Sf2Bank private constructor(val name: String, val presets: List<Sf2Preset>, private val data: ByteBuffer, private val smpl: Int, val sampleCount: Int) {

    /** Sample [i] of the bank, −1..1. Thread-safe (absolute reads of a read-only mapping). */
    fun sample(i: Int): Float = if (i < 0 || i >= sampleCount) 0f else data.getShort(smpl + 2 * i) / 32768f

    fun preset(bank: Int, program: Int): Sf2Preset? = presets.firstOrNull { it.bank == bank && it.program == program }

    /** Reads every page a preset's samples use, so the audio thread does not wait for the disk on the first note. */
    fun warm(p: Sf2Preset) {
        var sink = 0
        for (z in p.zones) { var i = z.start; while (i < z.end) { sink += data.get(smpl + 2 * i).toInt(); i += 2048 }; sink += data.get(smpl + 2 * (z.end - 1).coerceAtLeast(0)).toInt() }
        if (sink == Int.MIN_VALUE) println()
    }

    companion object {
        fun load(file: File): Sf2Bank {
            val buf = RandomAccessFile(file, "r").use { raf -> raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, raf.length()) }
            buf.order(ByteOrder.LITTLE_ENDIAN)
            return parse(buf, file.nameWithoutExtension)
        }

        fun parse(b: ByteBuffer, fallbackName: String = "SoundFont"): Sf2Bank {
            b.order(ByteOrder.LITTLE_ENDIAN)
            fun id(at: Int) = String(ByteArray(4) { b.get(at + it) }, Charsets.US_ASCII)
            fun str(at: Int, n: Int): String { val a = ByteArray(n) { b.get(at + it) }; val z = a.indexOf(0).let { if (it < 0) n else it }; return String(a, 0, z, Charsets.ISO_8859_1).trim() }
            require(b.limit() >= 12 && id(0) == "RIFF" && id(8) == "sfbk") { "not a SoundFont 2 file" }
            val end = minOf(b.limit(), 8 + b.getInt(4))
            var name = fallbackName
            var smpl = -1; var smplLen = 0
            val chunks = HashMap<String, Pair<Int, Int>>()
            var p = 12
            while (p + 8 <= end) {
                val cid = id(p); val size = b.getInt(p + 4)
                if (size < 0 || p + 8 + size > end) break
                if (cid == "LIST") {
                    val kind = id(p + 8)
                    var q = p + 12
                    while (q + 8 <= p + 8 + size) {
                        val sid = id(q); val ss = b.getInt(q + 4)
                        if (ss < 0 || q + 8 + ss > p + 8 + size) break
                        when {
                            kind == "INFO" && sid == "INAM" -> name = str(q + 8, ss).ifBlank { name }
                            kind == "sdta" && sid == "smpl" -> { smpl = q + 8; smplLen = ss }
                            kind == "pdta" -> chunks[sid] = (q + 8) to ss
                        }
                        q += 8 + ss + (ss and 1)
                    }
                }
                p += 8 + size + (size and 1)
            }
            require(smpl >= 0) { "the SoundFont has no samples" }
            for (k in listOf("phdr", "pbag", "pgen", "inst", "ibag", "igen", "shdr")) require(k in chunks) { "the SoundFont lacks its $k chunk" }
            val (phdr, phdrN) = chunks["phdr"]!!.let { it.first to it.second / 38 }
            val (pbag, pbagN) = chunks["pbag"]!!.let { it.first to it.second / 4 }
            val (pgen, pgenN) = chunks["pgen"]!!.let { it.first to it.second / 4 }
            val (inst, instN) = chunks["inst"]!!.let { it.first to it.second / 22 }
            val (ibag, ibagN) = chunks["ibag"]!!.let { it.first to it.second / 4 }
            val (igen, igenN) = chunks["igen"]!!.let { it.first to it.second / 4 }
            val (shdr, shdrN) = chunks["shdr"]!!.let { it.first to it.second / 46 }
            val sampleCount = smplLen / 2
            fun u16(at: Int) = b.getShort(at).toInt() and 0xFFFF

            /** Generators of bag [bagIdx] in a (bag, gen) chunk pair, as a map oper → raw 16-bit amount. */
            fun gens(bagBase: Int, bagCount: Int, genBase: Int, genCount: Int, bagIdx: Int): Map<Int, Int> {
                if (bagIdx + 1 >= bagCount + 1) return emptyMap()
                val g0 = u16(bagBase + 4 * bagIdx)
                val g1 = if (bagIdx + 1 < bagCount) u16(bagBase + 4 * (bagIdx + 1)) else genCount
                val m = LinkedHashMap<Int, Int>()
                for (g in g0 until minOf(g1, genCount)) m[u16(genBase + 4 * g)] = b.getShort(genBase + 4 * g + 2).toInt()
                return m
            }

            class SampleHdr(val start: Int, val end: Int, val loopStart: Int, val loopEnd: Int, val rate: Int, val pitch: Int, val corr: Int, val type: Int)
            val samples = (0 until shdrN).map { i ->
                val at = shdr + 46 * i
                SampleHdr(b.getInt(at + 20), b.getInt(at + 24), b.getInt(at + 28), b.getInt(at + 32), b.getInt(at + 36), b.get(at + 40).toInt() and 0xFF, b.get(at + 41).toInt(), u16(at + 44))
            }

            /** The zones of instrument [ii], each as its generators (global zone merged in). */
            fun instZones(ii: Int): List<Map<Int, Int>> {
                if (ii < 0 || ii + 1 >= instN) return emptyList()
                val b0 = u16(inst + 22 * ii + 20); val b1 = u16(inst + 22 * (ii + 1) + 20)
                var global: Map<Int, Int> = emptyMap()
                val out = ArrayList<Map<Int, Int>>()
                for (bag in b0 until minOf(b1, ibagN)) {
                    val g = gens(ibag, ibagN, igen, igenN, bag)
                    if (GEN_SAMPLE !in g) { if (bag == b0) global = g; continue }
                    out.add(global + g)
                }
                return out
            }

            val presets = ArrayList<Sf2Preset>()
            for (pi in 0 until phdrN - 1) {
                val at = phdr + 38 * pi
                val pname = str(at, 20); val program = u16(at + 20); val bankNo = u16(at + 22)
                val b0 = u16(at + 24); val b1 = u16(phdr + 38 * (pi + 1) + 24)
                var pglobal: Map<Int, Int> = emptyMap()
                val zones = ArrayList<Sf2Zone>()
                for (bag in b0 until minOf(b1, pbagN)) {
                    val pg = gens(pbag, pbagN, pgen, pgenN, bag)
                    if (GEN_INSTRUMENT !in pg) { if (bag == b0) pglobal = pg; continue }
                    val pz = pglobal + pg
                    for (iz in instZones(pz[GEN_INSTRUMENT]!!)) {
                        val sid = iz[GEN_SAMPLE] ?: continue
                        val s = samples.getOrNull(sid) ?: continue
                        if (s.type and 0x8000 != 0) continue                          // ROM samples
                        zones.add(zone(iz, pz, s.start, s.end, s.loopStart, s.loopEnd, s.rate, s.pitch, s.corr, sampleCount) ?: continue)
                    }
                }
                presets.add(Sf2Preset(pname, bankNo, program, zones))
            }
            return Sf2Bank(name, presets.sortedWith(compareBy({ it.bank }, { it.program })), b, smpl, sampleCount)
        }

        private fun range(v: Int?): IntRange = if (v == null) 0..127 else (v and 0xFF)..((v shr 8) and 0xFF)

        private fun zone(i: Map<Int, Int>, p: Map<Int, Int>, s0: Int, e0: Int, ls0: Int, le0: Int, rate: Int, pitch: Int, corr: Int, count: Int): Sf2Zone? {
            fun add(op: Int, def: Int) = (i[op] ?: def) + (p[op] ?: 0)
            val keys = range(i[GEN_KEYRANGE]).let { a -> range(p[GEN_KEYRANGE]).let { b -> maxOf(a.first, b.first)..minOf(a.last, b.last) } }
            val vels = range(i[GEN_VELRANGE]).let { a -> range(p[GEN_VELRANGE]).let { b -> maxOf(a.first, b.first)..minOf(a.last, b.last) } }
            if (keys.isEmpty() || vels.isEmpty()) return null
            // address offsets are instrument-level only (they may not appear in presets)
            fun off(fine: Int, coarse: Int) = (i[fine] ?: 0) + 32768 * (i[coarse] ?: 0)
            val start = (s0 + off(0, 4)).coerceIn(0, count)
            val end = (e0 + off(1, 12)).coerceIn(start, count)
            val ls = (ls0 + off(2, 45)).coerceIn(start, end)
            val le = (le0 + off(3, 50)).coerceIn(ls, end)
            if (end - start < 2) return null
            val root = (i[GEN_ROOTKEY]?.takeIf { it in 0..127 }) ?: pitch.takeIf { it in 0..127 } ?: 60
            fun tc(op: Int) = 2.0.pow(add(op, -12000).coerceIn(-12000, 8000) / 1200.0)
            return Sf2Zone(
                keyLo = keys.first, keyHi = keys.last, velLo = vels.first, velHi = vels.last,
                start = start, end = end, loopStart = ls, loopEnd = le, loopMode = (i[GEN_SAMPLEMODES] ?: 0) and 3,
                rootKey = root, tuneCents = add(51, 0) * 100 + add(52, 0) + corr, scaleTuning = add(56, 100), sampleRate = rate.coerceAtLeast(1),
                gain = 10.0.pow(-add(48, 0).coerceIn(0, 1440) / 200.0).toFloat(), pan = (add(17, 0).coerceIn(-500, 500) / 500f),
                delay = tc(33), attack = tc(34), hold = tc(35), decay = tc(36),
                sustain = 10.0.pow(-add(37, 0).coerceIn(0, 1440) / 200.0).toFloat(), release = tc(38),
                exclusive = (i[GEN_EXCLUSIVE] ?: 0).coerceIn(0, 127),
            )
        }

        private const val GEN_INSTRUMENT = 41
        private const val GEN_KEYRANGE = 43
        private const val GEN_VELRANGE = 44
        private const val GEN_SAMPLE = 53
        private const val GEN_SAMPLEMODES = 54
        private const val GEN_ROOTKEY = 58
        private const val GEN_EXCLUSIVE = 57
    }
}

class Sf2Preset(val name: String, val bank: Int, val program: Int, val zones: List<Sf2Zone>) {
    /** Zones sounding for [key] at [vel] (both 0..127). */
    fun zonesFor(key: Int, vel: Int, into: Array<Sf2Zone?>): Int {
        var n = 0
        for (z in zones) if (key in z.keyLo..z.keyHi && vel in z.velLo..z.velHi && n < into.size) into[n++] = z
        return n
    }
    val label: String get() = "%03d:%03d %s".format(bank, program, name)
}

class Sf2Zone(
    val keyLo: Int, val keyHi: Int, val velLo: Int, val velHi: Int,
    val start: Int, val end: Int, val loopStart: Int, val loopEnd: Int,
    /** 0 no loop, 1 loop, 3 loop while held then play to the end. */
    val loopMode: Int,
    val rootKey: Int, val tuneCents: Int, val scaleTuning: Int, val sampleRate: Int,
    val gain: Float, val pan: Float,
    val delay: Double, val attack: Double, val hold: Double, val decay: Double, val sustain: Float, val release: Double,
    /** 0.63.0: the exclusive class (0 none): a new note of the class silences the others of it, fast. */
    val exclusive: Int = 0,
)

/**
 * A SoundFont preset played as a tracker channel's instrument: up to [Sf2Shape.voices] sample voices (the oldest is taken
 * when all are busy), linear interpolation, the zone's loop and volume envelope, its pan (stereo samples come as two zones
 * panned left and right). Renders on the audio thread without allocating.
 *
 * 0.53.0: [shape] adds the module's controls — a custom envelope instead of the zones', transposition and fine tuning, a
 * per-voice filter (state variable, as the layers'), level, pan and the velocity curve. Its defaults play the preset
 * exactly as before.
 */
class Sf2Instrument(private val bank: Sf2Bank, private val preset: Sf2Preset, private val rate: Int, private val shape: Sf2Shape = Sf2Shape()) : ChannelInstrument {
    private class Voice {
        var zone: Sf2Zone? = null
        var note = -1
        var pos = 0.0
        var baseInc = 0.0
        var env = 0f
        var stage = 0             // 0 off, 1 delay, 2 attack, 3 hold, 4 decay, 5 sustain, 6 release
        var stageLeft = 0
        var held = false
        var order = 0L
        var amp = 0f
        var gl = 1f; var gr = 1f
        var ic1 = 0f; var ic2 = 0f  // filter state
        var choke = false         // released by its exclusive class: fades in a few milliseconds
    }
    private val limit = shape.voices.coerceIn(1, Sf2Shape.MAX_VOICES)
    private val voices = Array(limit) { Voice() }
    private val found = arrayOfNulls<Sf2Zone>(Sf2Shape.MAX_VOICES)
    private var counter = 0L
    // 0.99.4: the variation's random numbers (xorshift: nothing allocated on the audio thread)
    private var seed = 0x2545F4914F6CDD1DL
    private val variation = shape.variation.coerceIn(0.0, 1.0)
    private fun rnd(): Double { var x = seed; x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17); seed = x; return ((x ushr 11).toDouble() / (1L shl 53)) * 2 - 1 }
    override var bend: Float = 0f

    private val tuneCents = shape.transpose * 100 + shape.fine
    private val levelGain = 10.0.pow(shape.level.coerceIn(-48.0, 12.0) / 20.0).toFloat()
    private val sens = shape.velocity.coerceIn(0.0, 1.0).toFloat()
    private val custom = shape.customEnvelope
    // the filter's coefficients (TPT state variable), fixed for the instrument
    private val filterOn = shape.filter != FilterMode.OFF
    private val fg = kotlin.math.tan(Math.PI * shape.cutoff.coerceIn(20.0, rate * 0.45) / rate).toFloat()
    private val fk = (2.0 - 1.96 * shape.resonance.coerceIn(0.0, 1.0)).toFloat()
    private val fa1 = 1f / (1f + fg * (fg + fk)); private val fa2 = fg * fa1; private val fa3 = fg * fa2
    private val chokeCoef = Math.exp(Math.log(1e-5) / (0.008 * rate)).toFloat()

    override fun noteOn(note: Int, velocity: Float) {
        val vel = (velocity * 127).toInt().coerceIn(1, 127)
        val n = preset.zonesFor(note, vel, found)
        val vc0 = 1f - sens + sens * velocity * velocity
        // one variation per note, shared by its zones (a stereo pair stays together)
        val varCents = if (variation > 0) rnd() * 6.0 * variation else 0.0
        val vc = if (variation > 0) vc0 * 10.0.pow(rnd() * 1.5 * variation / 20).toFloat() else vc0
        // exclusive classes: the class's sounding notes give way (before this note's own voices start)
        for (k in 0 until n) {
            val c = found[k]!!.exclusive
            if (c != 0) for (v in voices) if (v.stage != 0 && v.zone?.exclusive == c) { v.stage = 6; v.held = false; v.choke = true }
        }
        for (k in 0 until n) {
            val z = found[k]!!
            var v = voices.firstOrNull { it.stage == 0 }
            if (v == null) { v = voices[0]; for (x in voices) if (x.order < v!!.order) v = x }
            v!!.zone = z; v.note = note; v.pos = z.start.toDouble(); v.held = true; v.order = ++counter
            val cents = (note - z.rootKey) * z.scaleTuning + z.tuneCents + tuneCents + varCents
            v.baseInc = 2.0.pow(cents / 1200.0) * z.sampleRate / rate
            v.amp = z.gain * vc * levelGain
            val a = ((z.pan + shape.pan.toFloat()).coerceIn(-1f, 1f) + 1f) * (Math.PI / 4).toFloat()
            v.gl = kotlin.math.cos(a) * 1.4142135f; v.gr = kotlin.math.sin(a) * 1.4142135f
            v.ic1 = 0f; v.ic2 = 0f; v.choke = false
            v.env = 0f
            if (custom) { v.stage = 2; v.stageLeft = 0 } else { v.stage = 1; v.stageLeft = (z.delay * rate).toInt() }
        }
    }

    override fun noteOff(note: Int) {
        for (v in voices) if (v.note == note && v.held) { v.held = false; if (v.stage in 1..5) v.stage = 6 }
    }

    override fun cut() { for (v in voices) { v.stage = 0; v.held = false } }
    override fun restart() = cut()

    override fun render(out: FloatArray, n: Int, pos: Long, playing: Boolean) {
        java.util.Arrays.fill(out, 0, n * 2, 0f)
        val bendMul = if (bend == 0f) 1.0 else 2.0.pow(bend / 12.0)
        val e = shape.amp
        for (v in voices) {
            if (v.stage == 0) continue
            val z = v.zone ?: continue
            val inc = v.baseInc * bendMul
            val looping = z.loopMode == 1 || (z.loopMode == 3 && v.held)
            val loopLen = z.loopEnd - z.loopStart
            val attS = if (custom) e.attackMs / 1000.0 else z.attack
            val decS = if (custom) e.decayMs / 1000.0 else z.decay
            val relS = if (custom) e.releaseMs / 1000.0 else z.release
            val sus = if (custom) e.sustain.toFloat().coerceIn(0f, 1f) else z.sustain
            val holdS = if (custom) 0.0 else z.hold
            val att = (attS * rate).coerceAtLeast(1.0)
            val decCoef = Math.exp(Math.log(1e-5) / (decS * rate).coerceAtLeast(1.0)).toFloat()
            val relCoef = Math.exp(Math.log(1e-5) / (relS * rate).coerceAtLeast(1.0)).toFloat()
            for (i in 0 until n) {
                // envelope
                when (v.stage) {
                    1 -> if (v.stageLeft-- <= 0) v.stage = 2
                    2 -> { v.env += (1.0 / att).toFloat(); if (v.env >= 1f) { v.env = 1f; v.stage = 3; v.stageLeft = (holdS * rate).toInt() } }
                    3 -> if (v.stageLeft-- <= 0) v.stage = 4
                    4 -> { v.env = sus + (v.env - sus) * decCoef; if (v.env - sus < 1e-4f) { v.env = sus; v.stage = 5 } }
                    5 -> if (custom && sus <= 1e-5f) { v.stage = 0; break }
                    6 -> { v.env *= if (v.choke) chokeCoef else relCoef; if (v.env < 1e-5f) { v.stage = 0; break } }
                }
                // sample, linear interpolation, loop
                val ip = v.pos.toInt()
                val fr = (v.pos - ip).toFloat()
                var nx = ip + 1
                if (looping && loopLen > 1 && nx >= z.loopEnd) nx -= loopLen
                var s = bank.sample(ip) * (1f - fr) + bank.sample(nx) * fr
                if (filterOn) {
                    val v3 = s - v.ic2
                    val v1 = fa1 * v.ic1 + fa2 * v3
                    val v2 = v.ic2 + fa2 * v.ic1 + fa3 * v3
                    v.ic1 = 2 * v1 - v.ic1; v.ic2 = 2 * v2 - v.ic2
                    s = when (shape.filter) {
                        FilterMode.LOWPASS -> v2
                        FilterMode.HIGHPASS -> s - fk * v1 - v2
                        FilterMode.BANDPASS, FilterMode.FORMANT -> v1   // the SoundFont module offers no formant (a band-pass if one comes)
                        FilterMode.NOTCH -> s - fk * v1
                        FilterMode.OFF -> s
                    }
                }
                val g = s * v.env * v.amp
                out[2 * i] += g * v.gl
                out[2 * i + 1] += g * v.gr
                v.pos += inc
                if (looping && loopLen > 1) { while (v.pos >= z.loopEnd) v.pos -= loopLen }
                else if (v.pos >= z.end - 1) { v.stage = 0; break }
            }
        }
    }

    /** Voices sounding (tests and the panel). */
    val sounding: Int get() = voices.count { it.stage != 0 }

    /** The envelope the file gives [key] (first zone at velocity 100), in ms and 0..1: where a custom one starts. */
    companion object {
        const val MAX = 16
        fun ownEnvelope(p: Sf2Preset, key: Int = 60): Envelope {
            val z = p.zones.firstOrNull { key in it.keyLo..it.keyHi && 100 in it.velLo..it.velHi } ?: p.zones.firstOrNull() ?: return Envelope()
            fun ms(sec: Double) = (sec * 1000.0).coerceIn(0.0, 10000.0)
            return Envelope(ms(z.attack), ms(z.decay), z.sustain.toDouble().coerceIn(0.0, 1.0), ms(z.release))
        }
    }
}
