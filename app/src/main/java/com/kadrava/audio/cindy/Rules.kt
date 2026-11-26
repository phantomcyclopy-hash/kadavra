package com.kadrava.audio.cindy

/**
 * The connection rules of section 6.1, checked when connecting and again when a patch is loaded:
 * - an output feeds any number of inputs; an input takes one cable (a new cable replaces the old one);
 * - audio feeds audio, control and gate inputs (audio-rate modulation; gates read it through a threshold);
 * - control feeds control, pitch and gate inputs; gate feeds gate and control; pitch feeds pitch and control;
 * - control, gate and pitch reach an audio input only through a module whose input takes anything (VCA, MIXER, OFFSET…);
 * - utilities' outputs marked "any" take the type of what they feed;
 * - polyphony follows the cables from KEYS: every module fed by a polyphonic module runs once per voice, and only SUM and
 *   OUTPUT bring voices back to one signal;
 * - cycles are allowed: the cables that close them (found by a depth-first search in module order) carry the signal one
 *   sub-block ([SUB] frames) late, so feedback is always computable and deterministic.
 */
object PatchRules {
    const val MAX_MODULES = 64

    fun accepts(out: Sig, inp: Port): Boolean {
        if (inp.any || out == Sig.ANY) return true
        return when (out) {
            Sig.AUDIO -> inp.type == Sig.AUDIO || inp.type == Sig.CONTROL || inp.type == Sig.GATE
            Sig.CONTROL -> inp.type == Sig.CONTROL || inp.type == Sig.PITCH || inp.type == Sig.GATE
            Sig.GATE -> inp.type == Sig.GATE || inp.type == Sig.CONTROL
            Sig.PITCH -> inp.type == Sig.PITCH || inp.type == Sig.CONTROL
            Sig.ANY -> true
        }
    }

    /** Why the cable cannot be made, or null when it can. */
    fun whyNot(p: CindyPatch, c: Cable): String? {
        val fm = p.module(c.from) ?: return "no module ${c.from}"
        val tm = p.module(c.to) ?: return "no module ${c.to}"
        val fd = CindyModules.of(fm.kind) ?: return "unknown module ${fm.kind}"
        val td = CindyModules.of(tm.kind) ?: return "unknown module ${tm.kind}"
        val o = fd.output(c.out) ?: return "${fd.label} has no output ${c.out}"
        val i = td.input(c.inp) ?: return "${td.label} has no input ${c.inp}"
        if (!accepts(o.type, i)) return "${o.type.label} cannot feed a ${i.type.label} input (${td.label} ${i.label})" +
            if (i.type == Sig.AUDIO) ": go through a VCA or a MIXER" else ""
        return null
    }

    /** [p] with cable [c] (replacing whatever fed that input). Throws [IllegalArgumentException] with the reason when not allowed. */
    fun connect(p: CindyPatch, c: Cable): CindyPatch {
        whyNot(p, c)?.let { throw IllegalArgumentException(it) }
        return p.copy(cables = p.cables.filter { !(it.to == c.to && it.inp == c.inp) } + c)
    }

    fun disconnect(p: CindyPatch, c: Cable): CindyPatch = p.copy(cables = p.cables.filter { it != c })

    /** Every problem of [p] (empty = valid). */
    fun problems(p: CindyPatch): List<String> {
        val out = ArrayList<String>()
        if (p.modules.size > MAX_MODULES) out.add("more than $MAX_MODULES modules")
        val ids = HashSet<Int>()
        for (m in p.modules) {
            if (!ids.add(m.id)) out.add("module id ${m.id} used twice")
            if (CindyModules.of(m.kind) == null) out.add("unknown module ${m.kind}")
        }
        if (p.modules.count { it.kind == KEYS_DEF.kind } > 1) out.add("only one KEYS module")
        val inputs = HashSet<Pair<Int, String>>()
        for (c in p.cables) {
            whyNot(p, c)?.let { out.add(it) }
            if (!inputs.add(c.to to c.inp)) out.add("two cables into ${c.to}.${c.inp}")
        }
        return out
    }

    /** [p] without what makes it invalid (unknown modules and their cables, bad cables, second cables into one input). */
    fun repaired(p: CindyPatch): CindyPatch {
        val seen = HashSet<Int>()
        var keys = false
        val mods = p.modules.filter { m ->
            val ok = CindyModules.of(m.kind) != null && seen.add(m.id) && !(m.kind == KEYS_DEF.kind && keys)
            if (ok && m.kind == KEYS_DEF.kind) keys = true
            ok
        }.take(MAX_MODULES)
        val q = p.copy(modules = mods, voice = p.voice.copy(voices = p.voice.voices.coerceIn(1, 16), unison = p.voice.unison.coerceIn(1, 8)))
        val inputs = HashSet<Pair<Int, String>>()
        return q.copy(cables = q.cables.filter { whyNot(q, it) == null && inputs.add(it.to to it.inp) })
    }

    /** The cables that close cycles: delayed by one sub-block. */
    fun delayed(p: CindyPatch): Set<Cable> {
        val byFrom = p.cables.groupBy { it.from }
        val state = HashMap<Int, Int>()     // 0 new, 1 on the stack, 2 done
        val back = HashSet<Cable>()
        fun dfs(u: Int) {
            state[u] = 1
            for (c in byFrom[u].orEmpty().sortedWith(compareBy({ it.to }, { it.out }, { it.inp }))) {
                when (state[c.to] ?: 0) {
                    0 -> dfs(c.to)
                    1 -> back.add(c)
                }
            }
            state[u] = 2
        }
        for (m in p.modules.sortedBy { it.id }) if ((state[m.id] ?: 0) == 0) dfs(m.id)
        return back
    }

    /** Module ids in an order where every module comes after what feeds it (delayed cables ignored); ties by id. */
    fun order(p: CindyPatch, delayed: Set<Cable>): List<Int> {
        val indeg = HashMap<Int, Int>()
        for (m in p.modules) indeg[m.id] = 0
        val edges = p.cables.filter { it !in delayed && it.from in indeg && it.to in indeg }
        for (c in edges) indeg[c.to] = indeg[c.to]!! + 1
        val ready = java.util.TreeSet<Int>(indeg.filter { it.value == 0 }.keys)
        val out = ArrayList<Int>()
        val byFrom = edges.groupBy { it.from }
        while (ready.isNotEmpty()) {
            val u = ready.pollFirst()!!
            out.add(u)
            for (c in byFrom[u].orEmpty()) { val d = indeg[c.to]!! - 1; indeg[c.to] = d; if (d == 0) ready.add(c.to) }
        }
        check(out.size == p.modules.size) { "cycle left after delaying ${delayed.size} cables" }
        return out
    }

    /** The modules that run once per voice. */
    fun poly(p: CindyPatch): Set<Int> {
        val res = HashSet<Int>()
        for (m in p.modules) if (CindyModules.of(m.kind)?.role == Role.VOICE_IN) res.add(m.id)
        var changed = true
        while (changed) {
            changed = false
            for (c in p.cables) {
                if (c.from !in res || c.to in res) continue
                val role = p.module(c.to)?.let { CindyModules.of(it.kind)?.role } ?: continue
                if (role == Role.NORMAL) { res.add(c.to); changed = true }
            }
        }
        return res
    }

    /** What the patch's modules weigh together (cost class × instances): the panel's CPU estimate. */
    fun cost(p: CindyPatch): Int {
        val poly = poly(p)
        val inst = p.voice.instances
        return p.modules.sumOf { m -> (CindyModules.of(m.kind)?.cost ?: 0) * if (m.id in poly) inst else 1 }
    }
}
