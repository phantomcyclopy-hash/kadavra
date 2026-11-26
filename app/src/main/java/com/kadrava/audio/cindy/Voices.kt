package com.kadrava.audio.cindy

/**
 * Notes to voices (F5.3). Writes the voices' note state into a [Ctx]: target pitch with portamento, gate, velocity, the
 * trigger of a new note, the unison pan. Voice instances form groups of `unison` voices, one group per note.
 *
 * POLY: a new note takes a free group; when none is free (or the CPU guard holds the count) it steals, in this order, the
 * group released longest ago, then the group held longest. The same note played again restarts its own group.
 * MONO: one group; every note retriggers; releasing the newest note returns to the previous held one (retriggered).
 * LEGATO: one group; a note played while another is held changes the pitch without a new trigger.
 * Portamento (GLIDE ms) moves the pitch linearly in semitones; with "legato only" it applies only between held notes.
 */
class VoiceAllocator(private val c: Ctx) {
    var settings: VoiceSettings = VoiceSettings()
        set(v) {
            // a new layout of groups: everything is released (tails go on) and no group keeps its note
            if (v.instances != field.instances || v.mode != field.mode || v.unison != field.unison) { allOff(); note.fill(-1); lastPitch = Float.NaN }
            field = v
        }

    /** Most groups that may sound at once (lowered by the CPU guard). */
    var limitGroups: Int = VoiceSettings.MAX_VOICES

    private val note = IntArray(VoiceSettings.MAX_VOICES) { -1 }
    private val held = BooleanArray(VoiceSettings.MAX_VOICES)
    private val startOrder = LongArray(VoiceSettings.MAX_VOICES)
    private val releaseOrder = LongArray(VoiceSettings.MAX_VOICES)
    private var counter = 0L
    private val stack = IntArray(128)
    private val stackVel = FloatArray(128)
    private var stackN = 0
    private var lastPitch = Float.NaN

    private val unison: Int get() = settings.unison.coerceIn(1, VoiceSettings.MAX_VOICES)
    val groups: Int get() = if (settings.mode == VoiceMode.POLY) (settings.instances / unison).coerceAtLeast(1) else 1

    /** The note group [g] plays, or -1. */
    fun noteOf(g: Int): Int = note[g]
    fun isHeld(g: Int): Boolean = held[g]

    fun noteOn(n: Int, vel: Float) {
        holdAdd(n, vel)
        if (settings.mode == VoiceMode.POLY) polyOn(n, vel) else monoOn(n, vel)
    }

    fun noteOff(n: Int) {
        holdRemove(n)
        if (settings.mode == VoiceMode.POLY) {
            for (g in 0 until groups) if (note[g] == n && held[g]) { held[g] = false; releaseOrder[g] = ++counter; setGate(g, false) }
        } else monoOff(n)
    }

    /** Releases everything and forgets the voices (they fall silent through their release). */
    fun allOff() {
        for (g in 0 until VoiceSettings.MAX_VOICES) { if (held[g]) releaseOrder[g] = ++counter; held[g] = false; c.gate[g] = false }
        stackN = 0
        c.heldCount = 0; c.heldVersion++
    }

    /** Frees every voice at once (transport restart, patch reset). */
    fun silence() {
        allOff()
        for (v in 0 until VoiceSettings.MAX_VOICES) { c.active[v] = false; note[v] = -1 }
    }

    private fun groupActive(g: Int): Boolean { val u = unison; for (k in 0 until u) if (c.active[g * u + k]) return true; return false }

    private fun polyOn(n: Int, vel: Float) {
        val count = groups
        // plain loops: this runs on the audio thread and allocates nothing
        var g = -1
        for (x in 0 until count) if (note[x] == n && (held[x] || groupActive(x))) { g = x; break }
        if (g < 0) {
            var sounding = 0
            for (x in 0 until count) if (groupActive(x)) sounding++
            if (sounding < limitGroups) for (x in 0 until count) if (!groupActive(x)) { g = x; break }
        }
        if (g < 0) {
            var best = -1
            for (x in 0 until count) if (!held[x] && groupActive(x) && (best < 0 || releaseOrder[x] < releaseOrder[best])) best = x
            if (best < 0) for (x in 0 until count) if (best < 0 || startOrder[x] < startOrder[best]) best = x
            g = best
        }
        val glide = settings.glide > 0 && !settings.glideLegato && !lastPitch.isNaN()
        start(g, n, vel, trig = true, glide = glide)
    }

    private fun monoOn(n: Int, vel: Float) {
        val wasHeld = stackN > 1
        val retrig = settings.mode == VoiceMode.MONO || !wasHeld || !groupActive(0)
        val glide = settings.glide > 0 && !lastPitch.isNaN() && (!settings.glideLegato || wasHeld)
        start(0, n, vel, trig = retrig, glide = glide)
    }

    private fun monoOff(n: Int) {
        if (note[0] != n) return
        if (stackN > 0) {
            val prev = stack[stackN - 1]
            start(0, prev, stackVel[stackN - 1], trig = settings.mode == VoiceMode.MONO, glide = settings.glide > 0)
        } else { held[0] = false; releaseOrder[0] = ++counter; setGate(0, false) }
    }

    private fun start(g: Int, n: Int, vel: Float, trig: Boolean, glide: Boolean) {
        val u = unison
        val target = (n - 69).toFloat()
        val frames = (settings.glide * c.rate / 1000.0).toInt()
        for (k in 0 until u) {
            val v = g * u + k
            val off = if (u == 1) 0f else (k.toFloat() / (u - 1)) * 2f - 1f
            val det = (off * settings.detune / 100.0).toFloat()
            if (glide && frames > 0) {
                // from where the voice is heard now (or the last note) to the new pitch
                c.glideFrom[v] = if (c.active[v] && c.glideLeft[v] > 0) currentPitch(v) else lastPitch + det
                c.glideLeft[v] = frames; c.glideTotal[v] = frames
            } else c.glideLeft[v] = 0
            c.pitch[v] = target + det
            c.velocity[v] = vel
            c.pan[v] = (off * settings.spread).toFloat()
            c.gate[v] = true
            if (trig || !c.active[v]) c.trig[v] = true
            c.active[v] = true
        }
        note[g] = n; held[g] = true
        if (trig) startOrder[g] = ++counter
        lastPitch = target
    }

    private fun currentPitch(v: Int): Float {
        val t = 1f - c.glideLeft[v].toFloat() / c.glideTotal[v].coerceAtLeast(1)
        return c.glideFrom[v] + (c.pitch[v] - c.glideFrom[v]) * t
    }

    private fun setGate(g: Int, on: Boolean) { val u = unison; for (k in 0 until u) c.gate[g * u + k] = on }

    private fun holdAdd(n: Int, vel: Float) {
        var i = 0
        while (i < stackN && stack[i] != n) i++
        if (i < stackN) { for (j in i until stackN - 1) { stack[j] = stack[j + 1]; stackVel[j] = stackVel[j + 1] }; stackN-- }
        if (stackN < stack.size) { stack[stackN] = n; stackVel[stackN] = vel; stackN++ }
        syncHeld()
    }

    private fun holdRemove(n: Int) {
        var i = 0
        while (i < stackN && stack[i] != n) i++
        if (i == stackN) return
        for (j in i until stackN - 1) { stack[j] = stack[j + 1]; stackVel[j] = stackVel[j + 1] }
        stackN--
        syncHeld()
    }

    private fun syncHeld() {
        for (i in 0 until stackN) { c.held[i] = stack[i]; c.heldVel[i] = stackVel[i] }
        c.heldCount = stackN
        c.heldVersion++
    }
}
