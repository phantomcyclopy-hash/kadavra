package com.kadrava.audio.cindy

/**
 * Every edit of a Sapphire song (0.32.0), as plain functions from a song to a song: what the tracker, the piano roll, the
 * curves and the arrangement do. Notes keep their place in their pattern's list (an index names a note until it is
 * removed), so a selection survives moves and changes; additions go at the end.
 */
object SongEdits {
    /** Ticks per row of the grid. */
    fun rowTicks(s: SSong): Long = maxOf(1L, s.ppq / s.lpb.coerceIn(1, 32))

    fun pattern(s: SSong, p: Int): SPattern = s.patterns.getOrElse(p) { s.patterns.first() }

    fun withPattern(s: SSong, p: Int, f: (SPattern) -> SPattern): SSong =
        if (p !in s.patterns.indices) s else s.copy(patterns = s.patterns.mapIndexed { i, x -> if (i == p) f(x) else x })

    /** A song for a patch-only instrument: that patch as instrument 01, four bars of 4/4 in one clip. */
    fun fromPatch(patch: CindyPatch): SSong = SSong(instruments = listOf(TrackerInstrument(patch.name, patch = patch)),
        patterns = listOf(SPattern("Pattern 1", SSong.PPQ * 16)), clips = listOf(SClip(0, 0, 0)))

    // ------------------------------------------------------------------ notes

    /** Adds [n]; returns the song and the new note's index. */
    fun addNote(s: SSong, p: Int, n: SNote): Pair<SSong, Int> {
        val pat = pattern(s, p)
        val clean = clamp(n, pat)
        return withPattern(s, p) { it.copy(notes = it.notes + clean) } to pat.notes.size
    }

    private fun clamp(n: SNote, pat: SPattern): SNote = n.copy(
        start = n.start.coerceIn(0L, maxOf(0L, pat.length - 1)), length = maxOf(1L, n.length), pitch = n.pitch.coerceIn(0, 127),
        velocity = n.velocity.coerceIn(0f, 1f), gate = n.gate.coerceIn(0.05f, 1f), probability = n.probability.coerceIn(0f, 1f),
        pan = n.pan.coerceIn(-1f, 1f), fine = n.fine.coerceIn(-100f, 100f), delay = maxOf(0L, n.delay))

    fun update(s: SSong, p: Int, idx: Collection<Int>, f: (SNote) -> SNote): SSong {
        if (idx.isEmpty()) return s
        val pat = pattern(s, p)
        return withPattern(s, p) { it.copy(notes = it.notes.mapIndexed { i, n -> if (i in idx) clamp(f(n), pat) else n }) }
    }

    fun remove(s: SSong, p: Int, idx: Collection<Int>): SSong =
        if (idx.isEmpty()) s else withPattern(s, p) { it.copy(notes = it.notes.filterIndexed { i, _ -> i !in idx }) }

    /** Moves notes by [dt] ticks and [dp] semitones, as a block (the block stays inside the pattern and the keys). */
    fun move(s: SSong, p: Int, idx: Collection<Int>, dt: Long, dp: Int): SSong {
        val pat = pattern(s, p)
        val sel = idx.mapNotNull { pat.notes.getOrNull(it) }
        if (sel.isEmpty()) return s
        val t = dt.coerceIn(-sel.minOf { it.start }, pat.length - 1 - sel.maxOf { it.start })
        val q = dp.coerceIn(-sel.minOf { it.pitch }, 127 - sel.maxOf { it.pitch })
        return update(s, p, idx) { it.copy(start = it.start + t, pitch = it.pitch + q) }
    }

    /** Copies notes [dt] ticks later (and [dCh] channels over); returns the song and the copies' indices. */
    fun duplicate(s: SSong, p: Int, idx: Collection<Int>, dt: Long, dCh: Int = 0): Pair<SSong, List<Int>> {
        val pat = pattern(s, p)
        val copies = idx.sorted().mapNotNull { pat.notes.getOrNull(it) }.map { it.copy(start = it.start + dt, ch = (it.ch + dCh).coerceIn(0, s.channels.size - 1)) }
            .filter { it.start in 0 until pat.length }
        val first = pat.notes.size
        return withPattern(s, p) { it.copy(notes = it.notes + copies) } to (first until first + copies.size).toList()
    }

    /** Pastes [clip] (starts relative to its first note, channels relative to the first channel) at [at] on channel [ch]. */
    fun paste(s: SSong, p: Int, clip: List<SNote>, at: Long, ch: Int): Pair<SSong, List<Int>> {
        if (clip.isEmpty()) return s to emptyList()
        val t0 = clip.minOf { it.start }; val c0 = clip.minOf { it.ch }
        val pat = pattern(s, p)
        val notes = clip.map { it.copy(start = at + it.start - t0, ch = (ch + it.ch - c0).coerceIn(0, s.channels.size - 1)) }.filter { it.start in 0 until pat.length }
        val first = pat.notes.size
        return withPattern(s, p) { it.copy(notes = it.notes + notes) } to (first until first + notes.size).toList()
    }

    /** Moves note starts to the nearest multiple of [grid] ticks (lengths too, at least one grid). */
    fun quantize(s: SSong, p: Int, idx: Collection<Int>, grid: Long): SSong {
        val g = maxOf(1L, grid)
        return update(s, p, idx) { n -> n.copy(start = Math.round(n.start.toDouble() / g) * g, length = maxOf(g, Math.round(n.length.toDouble() / g) * g)) }
    }

    /** Notes of channel [ch] that start in the row at [tick] (ticks [tick] .. [tick] + one row). */
    fun notesAt(s: SSong, p: Int, ch: Int, tick: Long): List<Int> {
        val rt = rowTicks(s)
        return pattern(s, p).notes.withIndex().filter { (_, n) -> n.ch == ch && n.start >= tick && n.start < tick + rt }.sortedBy { it.value.pitch }.map { it.index }
    }

    /**
     * Lanes of a channel's chords for the grid: each note gets the first lane free at its start (a lane is busy until the
     * note's end). Returns lane per note index of [notes] and the number of lanes.
     */
    fun chordLanes(notes: List<SNote>): Pair<IntArray, Int> {
        val order = notes.indices.sortedWith(compareBy({ notes[it].start }, { notes[it].pitch }))
        val lane = IntArray(notes.size)
        val busyUntil = ArrayList<Long>()
        for (i in order) {
            val n = notes[i]
            var l = busyUntil.indexOfFirst { it <= n.start }
            if (l < 0) { l = busyUntil.size; busyUntil.add(0L) }
            busyUntil[l] = n.start + maxOf(1L, n.length)
            lane[i] = l
        }
        return lane to maxOf(1, busyUntil.size)
    }

    /** The sustain pedal of [ch] at [tick]: puts a "down" there, or turns the event there over, or (when up) removes it. */
    fun togglePedal(s: SSong, p: Int, ch: Int, tick: Long): SSong = withPattern(s, p) { pat ->
        val at = pat.pedals.indexOfFirst { it.ch == ch && it.tick == tick }
        when {
            at < 0 -> pat.copy(pedals = (pat.pedals + SPedal(ch, tick, true)).sortedBy { it.tick })
            pat.pedals[at].down -> pat.copy(pedals = pat.pedals.mapIndexed { i, x -> if (i == at) x.copy(down = false) else x })
            else -> pat.copy(pedals = pat.pedals.filterIndexed { i, _ -> i != at })
        }
    }

    /** The channel's notes in the pattern replaced by what its arpeggiator plays, and the arpeggiator off. */
    fun printArp(s: SSong, p: Int, ch: Int): SSong {
        val arp = s.channels.getOrNull(ch)?.arp ?: return s
        if (!arp.on) return s
        val pat = pattern(s, p)
        val mine = pat.notes.filter { it.ch == ch }.map { it.copy(start = it.start + it.delay, delay = 0, length = maxOf(1L, Math.round(it.length * it.gate.toDouble())), gate = 1f) }
        val played = Arpeggiator.apply(mine, arp, s.ppq, pat.length, s.seed * 31 + ch)
        return withPattern(s, p) { it.copy(notes = it.notes.filter { n -> n.ch != ch } + played) }
            .let { x -> x.copy(channels = x.channels.mapIndexed { i, c -> if (i == ch) c.copy(arp = c.arp.copy(mode = ArpMode.OFF)) else c }) }
    }

    // ------------------------------------------------------------------ patterns and the arrangement

    /** A new empty pattern of [beats] beats; returns its index. */
    fun newPattern(s: SSong, beats: Int = 16): Pair<SSong, Int> =
        s.copy(patterns = s.patterns + SPattern("Pattern ${s.patterns.size + 1}", s.ppq * beats.coerceIn(1, 256))) to s.patterns.size

    fun duplicatePattern(s: SSong, p: Int): Pair<SSong, Int> {
        val pat = pattern(s, p)
        return s.copy(patterns = s.patterns + pat.copy(name = "${pat.name} copy")) to s.patterns.size
    }

    fun setPatternLength(s: SSong, p: Int, ticks: Long): SSong = withPattern(s, p) { it.copy(length = ticks.coerceIn(s.ppq / 4, s.ppq * 1024)) }

    /** Removes a pattern (a song keeps one): its clips go, later patterns' clips are renumbered. */
    fun removePattern(s: SSong, p: Int): SSong {
        if (s.patterns.size <= 1 || p !in s.patterns.indices) return s
        return s.copy(patterns = s.patterns.filterIndexed { i, _ -> i != p },
            clips = s.clips.filter { it.pattern != p }.map { if (it.pattern > p) it.copy(pattern = it.pattern - 1) else it })
    }

    /** Places pattern [p] at [start]; returns the clip's index. */
    fun addClip(s: SSong, p: Int, start: Long): Pair<SSong, Int> = s.copy(clips = s.clips + SClip(p.coerceIn(0, s.patterns.size - 1), maxOf(0L, start))) to s.clips.size

    fun updateClip(s: SSong, i: Int, f: (SClip) -> SClip): SSong =
        if (i !in s.clips.indices) s else s.copy(clips = s.clips.mapIndexed { k, c -> if (k == i) f(c).let { x -> x.copy(start = maxOf(0L, x.start), length = maxOf(0L, x.length), transpose = x.transpose.coerceIn(-48, 48)) } else c })

    fun removeClip(s: SSong, i: Int): SSong = if (i !in s.clips.indices) s else s.copy(clips = s.clips.filterIndexed { k, _ -> k != i })

    /** A copy of clip [i] right after it; returns its index. */
    fun duplicateClip(s: SSong, i: Int): Pair<SSong, Int> {
        val c = s.clips.getOrNull(i) ?: return s to -1
        return s.copy(clips = s.clips + c.copy(start = c.start + s.clipLength(c))) to s.clips.size
    }

    /** The clip playing at [tick] (the latest placed), and where in its pattern: (clip, tick in the pattern), or null. */
    fun at(s: SSong, tick: Long): Pair<Int, Long>? {
        for (i in s.clips.indices.reversed()) {
            val c = s.clips[i]
            val len = s.clipLength(c)
            if (tick >= c.start && tick < c.start + len) {
                val plen = s.patterns.getOrNull(c.pattern)?.length?.takeIf { it > 0 } ?: len
                return i to (tick - c.start) % plen
            }
        }
        return null
    }

    /** Rows of clips for drawing: overlapping clips go to separate lanes. */
    fun clipLanes(s: SSong): IntArray {
        val lane = IntArray(s.clips.size)
        val busy = ArrayList<Long>()
        for (i in s.clips.indices.sortedBy { s.clips[it].start }) {
            val c = s.clips[i]
            var l = busy.indexOfFirst { it <= c.start }
            if (l < 0) { l = busy.size; busy.add(0L) }
            busy[l] = c.start + s.clipLength(c)
            lane[i] = l
        }
        return lane
    }

    // ------------------------------------------------------------------ curves

    fun lane(s: SSong, p: Int, ch: Int, param: String): Curve = pattern(s, p).lanes.firstOrNull { it.ch == ch && it.param == param }?.curve ?: Curve()

    fun setLane(s: SSong, p: Int, ch: Int, param: String, c: Curve): SSong = withPattern(s, p) { pat ->
        val others = pat.lanes.filter { !(it.ch == ch && it.param == param) }
        pat.copy(lanes = if (c.isEmpty) others else others + SLane(ch, param, Curve(c.points.sortedBy { it.tick })))
    }

    /** A point at [tick] (it replaces one already there, keeping that one's shape); returns the curve. */
    fun withPoint(c: Curve, tick: Long, value: Float): Curve {
        val old = c.points.firstOrNull { it.tick == tick }
        return Curve((c.points.filter { it.tick != tick } + CurvePoint(tick, value, old?.shape ?: CurveShape.LINEAR, old?.tension ?: 0f)).sortedBy { it.tick })
    }

    fun movePoint(c: Curve, i: Int, tick: Long, value: Float): Curve {
        if (i !in c.points.indices) return c
        val lo = if (i > 0) c.points[i - 1].tick + 1 else 0L
        val hi = if (i < c.points.size - 1) c.points[i + 1].tick - 1 else Long.MAX_VALUE
        return Curve(c.points.mapIndexed { k, pt -> if (k == i) pt.copy(tick = tick.coerceIn(lo, maxOf(lo, hi)), value = value) else pt })
    }

    fun removePoint(c: Curve, i: Int): Curve = Curve(c.points.filterIndexed { k, _ -> k != i })

    /** The point's segment: step → linear → curved (bending one way, then the other) → step. */
    fun cycleShape(c: Curve, i: Int): Curve = Curve(c.points.mapIndexed { k, pt ->
        if (k != i) pt else when {
            pt.shape == CurveShape.STEP -> pt.copy(shape = CurveShape.LINEAR, tension = 0f)
            pt.shape == CurveShape.LINEAR -> pt.copy(shape = CurveShape.CURVED, tension = 0.5f)
            pt.tension > 0f -> pt.copy(tension = -0.5f)
            else -> pt.copy(shape = CurveShape.STEP, tension = 0f)
        }
    })

    // ------------------------------------------------------------------ channels, instruments, layers

    fun updateChannel(s: SSong, ch: Int, f: (SChannel) -> SChannel): SSong =
        if (ch !in s.channels.indices) s else s.copy(channels = s.channels.mapIndexed { i, c -> if (i == ch) f(c) else c })

    /** Channels 1..16; notes on removed channels stay (they come back with the channel). */
    fun setChannels(s: SSong, n: Int): SSong {
        val k = n.coerceIn(1, SSong.MAX_CHANNELS)
        return s.copy(channels = if (k <= s.channels.size) s.channels.take(k) else s.channels + List(k - s.channels.size) { SChannel() })
    }

    fun addInstrument(s: SSong, i: TrackerInstrument): Pair<SSong, Int> =
        if (s.instruments.size >= 99) s to -1 else s.copy(instruments = s.instruments + i) to s.instruments.size

    fun updateInstrument(s: SSong, i: Int, f: (TrackerInstrument) -> TrackerInstrument): SSong =
        if (i !in s.instruments.indices) s else s.copy(instruments = s.instruments.mapIndexed { k, x -> if (k == i) f(x) else x })

    /** Removes instrument [i] (a song keeps one): its notes play instrument 01, later ones move down by one. */
    fun removeInstrument(s: SSong, i: Int): SSong {
        if (s.instruments.size <= 1 || i !in s.instruments.indices) return s
        fun fix(n: SNote) = when { n.instrument == i -> n.copy(instrument = 0); n.instrument > i -> n.copy(instrument = n.instrument - 1); else -> n }
        return s.copy(instruments = s.instruments.filterIndexed { k, _ -> k != i }, patterns = s.patterns.map { p -> p.copy(notes = p.notes.map(::fix)) })
    }

    fun addLayer(s: SSong, i: Int, l: Layer): SSong = updateInstrument(s, i) { x ->
        if (!x.isLayered || x.layers.size >= TrackerInstrument.MAX_LAYERS) x else x.copy(layers = x.layers + l)
    }

    fun updateLayer(s: SSong, i: Int, l: Int, f: (Layer) -> Layer): SSong = updateInstrument(s, i) { x ->
        if (l !in x.layers.indices) x else x.copy(layers = x.layers.mapIndexed { k, y -> if (k == l) f(y) else y })
    }

    fun removeLayer(s: SSong, i: Int, l: Int): SSong = updateInstrument(s, i) { x ->
        if (x.layers.size <= 1 || l !in x.layers.indices) x else x.copy(layers = x.layers.filterIndexed { k, _ -> k != l })
    }

    // ------------------------------------------------------------------ 0.33.0: the piano roll's tools

    /**
     * Stretches the notes in time by [factor] from the start of the selection: starts and lengths scale together, so the
     * intervals between the notes and their durations keep their proportions.
     */
    fun stretch(s: SSong, p: Int, idx: Collection<Int>, factor: Double): SSong {
        val pat = pattern(s, p)
        val sel = idx.mapNotNull { pat.notes.getOrNull(it) }
        if (sel.isEmpty() || factor <= 0.0) return s
        val s0 = sel.minOf { it.start }
        return update(s, p, idx) { n -> n.copy(start = s0 + Math.round((n.start - s0) * factor), length = maxOf(1L, Math.round(n.length * factor))) }
    }

    /** Every selected note [dt] ticks longer (or shorter, to a tick at least). */
    fun resizeBy(s: SSong, p: Int, idx: Collection<Int>, dt: Long): SSong = update(s, p, idx) { n -> n.copy(length = maxOf(1L, n.length + dt)) }

    /** The selected notes moved onto the song's scale (nearest note, ties down). */
    fun snapToScale(s: SSong, p: Int, idx: Collection<Int>): SSong = update(s, p, idx) { n -> n.copy(pitch = Scales.snap(n.pitch, s.scale, s.scaleRoot, s.customScales)) }

    /** Legato: each selected note lasts until the next selected note of its channel starts (the last keeps its length). */
    fun legato(s: SSong, p: Int, idx: Collection<Int>): SSong {
        val pat = pattern(s, p)
        val sel = idx.filter { it in pat.notes.indices }
        val starts = sel.groupBy { pat.notes[it].ch }.mapValues { (_, l) -> l.map { pat.notes[it].start }.distinct().sorted() }
        return update(s, p, sel) { n -> val next = starts[n.ch]?.firstOrNull { it > n.start }; if (next != null) n.copy(length = next - n.start) else n }
    }

    /** Copies of the notes [semis] semitones away (an octave up or down), stacked on them; returns the copies' indices. */
    fun duplicateTransposed(s: SSong, p: Int, idx: Collection<Int>, semis: Int): Pair<SSong, List<Int>> {
        val pat = pattern(s, p)
        val copies = idx.sorted().mapNotNull { pat.notes.getOrNull(it) }.map { it.copy(pitch = it.pitch + semis) }.filter { it.pitch in 0..127 }
        val first = pat.notes.size
        return withPattern(s, p) { it.copy(notes = it.notes + copies) } to (first until first + copies.size).toList()
    }

    /** Notes of channel [ch] (all channels when −1) inside ticks [t0, t1) and pitches [p0, p1]. */
    fun inRect(s: SSong, p: Int, ch: Int, t0: Long, t1: Long, p0: Int, p1: Int): List<Int> =
        pattern(s, p).notes.withIndex().filter { (_, n) -> (ch < 0 || n.ch == ch) && n.pitch in p0..p1 && n.start < t1 && n.start + maxOf(1L, n.length) > t0 }.map { it.index }

    // ------------------------------------------------------------------ 0.33.0: channels as a channel rack

    fun addChannel(s: SSong, instrument: Int = -1): SSong =
        if (s.channels.size >= SSong.MAX_CHANNELS) s else s.copy(channels = s.channels + SChannel(instrument = instrument))

    /** Removes channel [ch] with its notes, pedals and lanes; the channels after it move up. A song keeps one channel. */
    fun removeChannel(s: SSong, ch: Int): SSong {
        if (s.channels.size <= 1 || ch !in s.channels.indices) return s
        fun m(c: Int) = if (c > ch) c - 1 else c
        return s.copy(channels = s.channels.filterIndexed { i, _ -> i != ch }, patterns = s.patterns.map { pat ->
            pat.copy(notes = pat.notes.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) }, pedals = pat.pedals.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) },
                lanes = pat.lanes.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) })
        })
    }

    /** Moves channel [ch] [d] places (its notes, pedals and lanes go with it). */
    fun moveChannel(s: SSong, ch: Int, d: Int): SSong {
        val to = ch + d
        if (ch !in s.channels.indices || to !in s.channels.indices || d == 0) return s
        val order = s.channels.indices.toMutableList().also { it.removeAt(ch); it.add(to, ch) }      // new index → old index
        val where = IntArray(s.channels.size).also { a -> order.forEachIndexed { new, old -> a[old] = new } }
        return s.copy(channels = order.map { s.channels[it] }, patterns = s.patterns.map { pat ->
            pat.copy(notes = pat.notes.map { n -> n.copy(ch = where.getOrElse(n.ch) { n.ch }) }, pedals = pat.pedals.map { x -> x.copy(ch = where.getOrElse(x.ch) { x.ch }) },
                lanes = pat.lanes.map { l -> l.copy(ch = where.getOrElse(l.ch) { l.ch }) })
        })
    }

    /** Gives channel [ch] its own copy of the instrument it plays (so shaping it changes no other channel); returns its index. */
    fun uniqueInstrument(s: SSong, ch: Int): Pair<SSong, Int> {
        val c = s.channels.getOrNull(ch) ?: return s to -1
        val i = if (c.instrument >= 0) c.instrument else 0
        val ins = s.instruments.getOrNull(i) ?: return s to -1
        val sharing = s.channels.withIndex().count { (k, x) -> k != ch && x.instrument == i } > 0
        if (!sharing && c.instrument >= 0) return s to i
        val (t, ni) = addInstrument(s, ins.copy(name = ins.name.take(20) + " ${ch + 1}"))
        if (ni < 0) return s to i
        return updateChannel(t, ch) { it.copy(instrument = ni) } to ni
    }

    fun moveLayer(s: SSong, i: Int, l: Int, d: Int): SSong = updateInstrument(s, i) { x ->
        val to = l + d
        if (l !in x.layers.indices || to !in x.layers.indices) x else x.copy(layers = x.layers.toMutableList().also { val y = it.removeAt(l); it.add(to, y) })
    }

    // ------------------------------------------------------------------ 0.33.0: effect chains (a channel's or the master's)

    /** A new effect at the end of the chain (or in its first empty slot); a chain holds [TrackerChannel.MAX_FX]. */
    fun fxAdd(list: List<com.kadrava.audio.session.InsertSlot>, kind: com.kadrava.audio.session.InsertKind): List<com.kadrava.audio.session.InsertSlot> {
        if (list.size < TrackerChannel.MAX_FX) return renumber(list + com.kadrava.audio.session.InsertSlot(list.size + 1, kind, mix = 1.0))
        val free = list.indexOfFirst { it.bypass && it.params.isEmpty() }
        if (free < 0) return list
        return list.mapIndexed { k, x -> if (k == free) com.kadrava.audio.session.InsertSlot(k + 1, kind, mix = 1.0) else x }
    }

    fun fxRemove(list: List<com.kadrava.audio.session.InsertSlot>, k: Int): List<com.kadrava.audio.session.InsertSlot> = renumber(list.filterIndexed { i, _ -> i != k })

    fun fxMove(list: List<com.kadrava.audio.session.InsertSlot>, k: Int, d: Int): List<com.kadrava.audio.session.InsertSlot> {
        val to = k + d
        if (k !in list.indices || to !in list.indices) return list
        return renumber(list.toMutableList().also { val x = it.removeAt(k); it.add(to, x) })
    }

    fun fxUpdate(list: List<com.kadrava.audio.session.InsertSlot>, k: Int, f: (com.kadrava.audio.session.InsertSlot) -> com.kadrava.audio.session.InsertSlot) =
        list.mapIndexed { i, x -> if (i == k) f(x) else x }

    private fun renumber(l: List<com.kadrava.audio.session.InsertSlot>) = l.mapIndexed { i, x -> x.copy(id = i + 1) }

    fun updateMaster(s: SSong, f: (SMaster) -> SMaster): SSong = s.copy(master = f(s.master))

    /** A lane of the master ("volume", "fx<k>.mix", "fx<k>.<param>"), in ticks of the arrangement. */
    fun masterLane(s: SSong, param: String): Curve = s.master.lanes.firstOrNull { it.param == param }?.curve ?: Curve()

    fun setMasterLane(s: SSong, param: String, c: Curve): SSong = updateMaster(s) { m ->
        val others = m.lanes.filter { it.param != param }
        m.copy(lanes = if (c.isEmpty) others else others + SLane(0, param, Curve(c.points.sortedBy { it.tick })))
    }

    /** Ticks of the song's end, in frames at [framesPerBeat]. */
    fun frames(s: SSong, ticks: Long, framesPerBeat: Double): Long = Math.round(ticks * framesPerBeat / s.ppq)
    fun ticks(s: SSong, frames: Long, framesPerBeat: Double): Long = (frames * s.ppq / framesPerBeat).toLong()
}

/** Ranges of the automatable things the curve editor draws, for a value in its own unit. */
object LaneRanges {
    /** (min, max, default) of [param]. */
    fun of(param: String): Triple<Float, Float, Float> = when {
        param == SLane.VOLUME -> Triple(0f, 1.5f, 1f)
        param == SLane.PAN -> Triple(0f, 1f, 0.5f)
        param.endsWith(".mix") -> Triple(0f, 1f, 1f)
        param.endsWith("level") -> Triple(-24f, 12f, 0f)
        param.endsWith("cutoff") -> Triple(-5f, 5f, 0f)
        param.endsWith("resonance") -> Triple(-1f, 1f, 0f)
        param.endsWith("pitch") -> Triple(-12f, 12f, 0f)
        param.endsWith(".pan") -> Triple(-1f, 1f, 0f)
        param.endsWith("wheel") -> Triple(0f, 1f, 0f)
        param == NOTE_EXPRESSION -> Triple(0f, 1f, 1f)
        param == NOTE_BEND -> Triple(-12f, 12f, 0f)
        else -> Triple(0f, 1f, 0f)
    }

    /** The song's tempo curve (BPM over the arrangement, 0.33.0). */
    const val TEMPO = "tempo"

    /**
     * (min, max, default) of [param] on channel [ch] (−1 = the master): an effect's parameter ("fx<k>.<id>") moves within
     * its own range, from the value set on the effect; the tempo within 40..240 BPM.
     */
    fun of(s: SSong, ch: Int, param: String): Triple<Float, Float, Float> {
        if (param == TEMPO) return Triple(40f, 240f, (if (s.bpm > 0) s.bpm else 120.0).toFloat())
        val fp = Regex("fx([0-9])[.](.+)").matchEntire(param)
        if (fp != null && fp.groupValues[2] != "mix") {
            val slot = (if (ch < 0) s.master.fx else s.channels.getOrNull(ch)?.fx.orEmpty()).getOrNull(fp.groupValues[1].toInt())
            val spec = slot?.let { com.kadrava.audio.session.InsertSpecs.spec(it.kind, fp.groupValues[2]) }
            if (slot != null && spec != null) return Triple(spec.min.toFloat(), spec.max.toFloat(), slot.value(spec.id).toFloat())
        }
        return of(param)
    }

    /** The parameters of [slots] that can change while they play (delay and reverb), as lanes. */
    private fun fxParams(slots: List<com.kadrava.audio.session.InsertSlot>): List<String> = slots.withIndex().flatMap { (k, x) ->
        if (x.bypass) emptyList() else listOf(SLane.fxMix(k)) +
            if (x.kind == com.kadrava.audio.session.InsertKind.HEISENBERG || x.kind == com.kadrava.audio.session.InsertKind.WAGNER)
                com.kadrava.audio.session.InsertSpecs.specs(x.kind).map { "fx$k.${it.id}" } else emptyList()
    }

    /** What the master's lanes can be: its volume, the tempo, its effects' mix and parameters. */
    fun masterParams(s: SSong): List<String> = listOf(SLane.VOLUME, TEMPO) + fxParams(s.master.fx)

    /** The selected note's own curves, edited by the same editor. */
    const val NOTE_EXPRESSION = "note.expression"
    const val NOTE_BEND = "note.bend"

    /** What a channel's lanes can be: its volume, pan, effects' mix and its layered instruments' parameters. */
    fun params(s: SSong, ch: Int): List<String> {
        val out = mutableListOf(SLane.VOLUME, SLane.PAN)
        val c = s.channels.getOrNull(ch)
        out.addAll(fxParams(c?.fx.orEmpty().take(TrackerChannel.MAX_FX)))
        val used = s.patterns.flatMap { p -> p.notes.filter { it.ch == ch }.map { it.instrument } }.toSortedSet()
        for (i in used) {
            val ins = s.instruments.getOrNull(i) ?: continue
            if (!ins.isLayered) continue
            out.add(SLane.instrument(i, "level")); out.add(SLane.instrument(i, "wheel"))
            for (l in ins.layers.indices) for (q in listOf("pitch", "cutoff", "resonance", "level", "pan")) out.add(SLane.instrument(i, "L${l + 1}.$q"))
        }
        return out
    }
}
