package com.kadrava.audio.cindy

/**
 * A patch ready to run (F5.1): built off the audio thread from a valid patch — instances created (one per voice for the
 * polyphonic modules), buffers assigned, run order fixed, delayed cables given their own buffers. Rendering a sub-block
 * allocates nothing. Immutable in structure; the engine swaps whole compiled patches.
 */
class CompiledPatch private constructor(
    val patch: CindyPatch,
    /** Module ids in run order. */
    val ids: IntArray,
    val defs: Array<ModuleDef>,
    /** Per module (run order): its instances (one, or one per voice). */
    val instances: Array<Array<CModule>>,
    val polyFlags: BooleanArray,
    /** Delayed cables: after each sub-block, src buffers are copied to dst buffers (per voice when polyphonic). */
    private val delaySrc: Array<FloatArray>,
    private val delayDst: Array<FloatArray>,
    /** The parameter values applied, per module (run order). */
    val values: Array<DoubleArray>,
    val voices: Int,
    /** What identifies the structure: two patches with the same signature differ only in parameter values. */
    val signature: String,
) {
    fun indexOf(id: Int): Int = ids.indexOf(id)

    /** Runs every module for [n] frames; voices not sounding are skipped. */
    fun render(n: Int, c: Ctx) {
        for (k in ids.indices) {
            val inst = instances[k]
            if (polyFlags[k]) {
                for (j in 0 until c.activeCount) inst[c.activeList[j]].process(n, c)
            } else inst[0].process(n, c)
        }
        for (i in delaySrc.indices) System.arraycopy(delaySrc[i], 0, delayDst[i], 0, SUB)
    }

    fun resetAll() { for (a in instances) for (m in a) m.reset() }

    /** Takes the running state of the same modules (same id and kind, same voice count) from [old]. Audio thread. */
    fun copyStateFrom(old: CompiledPatch) {
        if (old.voices != voices) return
        for (k in ids.indices) {
            val j = old.indexOf(ids[k])
            if (j < 0 || old.defs[j] !== defs[k] || old.polyFlags[j] != polyFlags[k]) continue
            val a = instances[k]; val b = old.instances[j]
            for (v in a.indices) a[v].copyState(b[v])
        }
    }

    /** Applies new parameter values (same structure). Audio thread, no allocation. */
    fun applyValues(newValues: Array<DoubleArray>) {
        for (k in values.indices) {
            val cur = values[k]; val nv = newValues[k]
            for (p in cur.indices) if (cur[p] != nv[p]) {
                cur[p] = nv[p]
                for (m in instances[k]) m.set(p, nv[p])
            }
        }
    }

    /** The values of [p] (same structure as this compiled patch), in run order. Not on the audio thread. */
    fun valuesOf(p: CindyPatch): Array<DoubleArray> = Array(ids.size) { k ->
        val m = p.module(ids[k])!!
        DoubleArray(defs[k].params.size) { i -> defs[k].params[i].clamp(m.value(defs[k].params[i].field, defs[k].params[i].default)) }
    }

    companion object {
        fun signatureOf(p: CindyPatch): String = buildString {
            append(p.voice.instances).append('|')
            for (m in p.modules.sortedBy { it.id }) append(m.id).append(':').append(m.kind).append(',')
            append('|')
            for (c in p.cables.sortedWith(compareBy({ it.from }, { it.out }, { it.to }, { it.inp }))) append(c.from).append('.').append(c.out).append('>').append(c.to).append('.').append(c.inp).append(',')
        }

        /** Compiles [patch] (repaired first, so it always compiles) for [ctx]. */
        fun compile(patch: CindyPatch): CompiledPatch {
            val p = PatchRules.repaired(patch)
            val delayed = PatchRules.delayed(p)
            val order = PatchRules.order(p, delayed)
            val poly = PatchRules.poly(p)
            val voices = p.voice.instances
            val n = order.size
            val defs = Array(n) { CindyModules.of(p.module(order[it])!!.kind)!! }
            val polyFlags = BooleanArray(n) { order[it] in poly }
            val pos = HashMap<Int, Int>().also { m -> order.forEachIndexed { i, id -> m[id] = i } }
            val zero = FloatArray(SUB)
            val instances = Array(n) { k ->
                val count = if (polyFlags[k]) voices else 1
                Array(count) { v ->
                    defs[k].create().also { m ->
                        m.voice = if (polyFlags[k]) v else -1
                        m.seed = order[k] * 7919L + v * 104729L + 1
                        m.out = Array(defs[k].outputs.size) { FloatArray(SUB) }
                        m.used = BooleanArray(defs[k].outputs.size) { o -> p.cables.any { it.from == order[k] && it.out == defs[k].outputs[o].id } }
                        m.inp = Array(defs[k].inputs.size) { zero }
                        m.connected = BooleanArray(defs[k].inputs.size)
                        m.polyIn = arrayOfNulls(defs[k].inputs.size)
                    }
                }
            }
            val dSrc = ArrayList<FloatArray>(); val dDst = ArrayList<FloatArray>()
            for (c in p.cables) {
                val fk = pos[c.from] ?: continue; val tk = pos[c.to] ?: continue
                val oi = defs[fk].outputs.indexOfFirst { it.id == c.out }
                val ii = defs[tk].inputs.indexOfFirst { it.id == c.inp }
                if (oi < 0 || ii < 0) continue
                val isDelayed = c in delayed
                val src = instances[fk]; val dst = instances[tk]
                // the buffer a reader sees for source voice v: the source's output, or a copy one sub-block late
                fun bufferOf(v: Int): FloatArray {
                    val s = src[v].out[oi]
                    if (!isDelayed) return s
                    val d = FloatArray(SUB); dSrc.add(s); dDst.add(d); return d
                }
                val srcPoly = polyFlags[fk]; val dstPoly = polyFlags[tk]
                when {
                    srcPoly && dstPoly -> for (v in dst.indices) { dst[v].inp[ii] = bufferOf(v); dst[v].connected[ii] = true }
                    srcPoly && !dstPoly -> {
                        // a boundary (SUM / OUTPUT): every voice
                        val all = Array(src.size) { v -> bufferOf(v) }
                        dst[0].polyIn[ii] = all; dst[0].inp[ii] = all[0]; dst[0].connected[ii] = true
                    }
                    else -> { val b = bufferOf(0); for (d in dst) { d.inp[ii] = b; d.connected[ii] = true } }
                }
            }
            val values = Array(n) { k ->
                val m = p.module(order[k])!!
                DoubleArray(defs[k].params.size) { i -> defs[k].params[i].clamp(m.value(defs[k].params[i].field, defs[k].params[i].default)) }
            }
            for (k in 0 until n) for (m in instances[k]) { m.reset(); for (i in values[k].indices) m.set(i, values[k][i]) }
            return CompiledPatch(p, order.toIntArray(), defs, instances, polyFlags, dSrc.toTypedArray(), dDst.toTypedArray(), values, voices, signatureOf(p))
        }
    }
}
