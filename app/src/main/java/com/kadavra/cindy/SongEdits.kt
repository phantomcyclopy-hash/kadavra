package com.kadavra.cindy

import kotlin.math.abs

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

    /** 0.52.0: a new Sapphire song: as [fromPatch], with every channel empty (silent until an instrument module is added). */
    /** 0.87.0: a new Sapphire song has no channels: the composer adds them one by one (the Tracker's +). */
    fun freshSong(patch: CindyPatch): SSong = fromPatch(patch).copy(channels = emptyList(), clips = emptyList())

    // ------------------------------------------------------------------ 0.52.0: a channel's modules, in the order of the sound

    /**
     * Every channel's [SChannel.chain] made whole: a 0.33 channel instrument becomes the first module (then the channel
     * plays only its modules: [SChannel.NONE]); every effect appears once, in the order of [SChannel.fx]; links to
     * nothing go. Sound is unchanged: an instrument before all the effects is what a channel was before 0.52.
     */
    fun normalize(s0: SSong): SSong {
        val s = masterToBlocks(s0)
        var changed = false
        val chs = s.channels.map { c -> normalizeChannel(c, s.instruments.size).also { if (it !== c) changed = true } }
        return if (changed) s.copy(channels = chs) else s
    }

    // ------------------------------------------------------------------ 0.85.0: the master's automation blocks

    /** The master's curve [param]: the song's tempo, or one of the master's lanes. */
    fun masterCurve(s: SSong, param: String): Curve = if (param == LaneRanges.TEMPO) s.tempo else masterLane(s, param)
    fun setMasterCurve(s: SSong, param: String, c: Curve): SSong =
        if (param == LaneRanges.TEMPO) s.copy(tempo = Curve(c.points.sortedBy { it.tick })) else setMasterLane(s, param, c)

    /**
     * A song from before 0.85.0 whose master has curves (the tempo, its volume, its effects) and no blocks: each curve
     * becomes a row with one block from its first point to its last (four beats for a single point). The points do not
     * move, so it sounds the same.
     */
    fun masterToBlocks(s0: SSong): SSong {
        // 0.86.0: the volume's blocks are in the master's own column, never a row
        val s = if (SLane.VOLUME in s0.master.autos) s0.copy(master = s0.master.copy(autos = s0.master.autos - SLane.VOLUME)) else s0
        if (s.master.blocks.isNotEmpty()) return s
        val curves = (listOf(LaneRanges.TEMPO to s.tempo) + s.master.lanes.map { it.param to it.curve }).filter { !it.second.isEmpty }
        if (curves.isEmpty()) return s
        val blocks = curves.map { (param, c) ->
            val a = c.points.minOf { it.tick }; val b = c.points.maxOf { it.tick }
            SMasterBlock(param, a, if (b > a) b - a else s.ppq * 4)
        }
        return s.copy(master = s.master.copy(autos = (s.master.autos + curves.map { it.first }).distinct() - SLane.VOLUME, blocks = blocks))
    }

    /** A row for [param] beside the master's column (0.86.0: the volume has none — its blocks are in the column). */
    fun addMasterRow(s: SSong, param: String): SSong =
        if (param in s.master.autos || param == SLane.VOLUME) s else s.copy(master = s.master.copy(autos = s.master.autos + param))

    /** Row [param] removed with its blocks and its curve. */
    fun removeMasterRow(s: SSong, param: String): SSong =
        setMasterCurve(s.copy(master = s.master.copy(autos = s.master.autos - param, blocks = s.master.blocks.filter { it.param != param })), param, Curve())

    /** Whether a block of row [param] over [start]..[end] would overlap another of the row (not [except]). */
    fun masterOverlaps(s: SSong, param: String, start: Long, end: Long, except: Int = -1): Boolean =
        s.master.blocks.withIndex().any { (i, b) -> i != except && b.param == param && start < b.end && end > b.start }

    /**
     * A block of row [param] from [start] for [length] ticks, its curve starting where the row stands there ([def] when
     * nothing is drawn yet). Returns the song and the block's index (−1: it would overlap another block of the row).
     */
    fun addMasterBlock(s: SSong, param: String, start: Long, length: Long, def: Float): Pair<SSong, Int> {
        val a = maxOf(0L, start); val len = maxOf(1L, length)
        if (masterOverlaps(s, param, a, a + len)) return s to -1
        val c = masterCurve(s, param)
        val v = c.at(a.toDouble(), def)
        val pts = c.points.filter { it.tick < a || it.tick > a + len } + CurvePoint(a, v, CurveShape.LINEAR) + CurvePoint(a + len, v)
        val t = setMasterCurve(s, param, Curve(pts.sortedBy { it.tick }))
        return addMasterRow(t, param).let { it.copy(master = it.master.copy(blocks = it.master.blocks + SMasterBlock(param, a, len))) } to t.master.blocks.size
    }

    /** Master block [i] to [start] (its points with it); refused (the same song) where it would overlap. */
    fun moveMasterBlock(s: SSong, i: Int, start: Long): SSong {
        val b = s.master.blocks.getOrNull(i) ?: return s
        val a = maxOf(0L, start)
        if (a == b.start || masterOverlaps(s, b.param, a, a + b.length, except = i)) return s
        val dt = a - b.start
        val c = masterCurve(s, b.param)
        val mine = c.points.filter { it.tick in b.start..b.end }.map { it.copy(tick = it.tick + dt) }
        val rest = c.points.filter { it.tick !in b.start..b.end && it.tick !in a..(a + b.length) }
        val t = setMasterCurve(s, b.param, Curve((rest + mine).sortedBy { it.tick }))
        return t.copy(master = t.master.copy(blocks = t.master.blocks.mapIndexed { k, x -> if (k == i) x.copy(start = a) else x }))
    }

    /** Master block [i] made [length] ticks long: shorter drops the points past its new end (ending where it stood). */
    fun resizeMasterBlock(s: SSong, i: Int, length: Long, def: Float): SSong {
        val b = s.master.blocks.getOrNull(i) ?: return s
        val len = maxOf(1L, length)
        if (len == b.length || masterOverlaps(s, b.param, b.start, b.start + len, except = i)) return s
        val c = masterCurve(s, b.param)
        val end = b.start + len
        val v = c.at(end.toDouble(), def)
        val kept = c.points.filter { it.tick !in (end + 1)..b.end }
        val pts = if (kept.any { it.tick == end }) kept else kept + CurvePoint(end, v)
        val t = setMasterCurve(s, b.param, Curve(pts.sortedBy { it.tick }))
        return t.copy(master = t.master.copy(blocks = t.master.blocks.mapIndexed { k, x -> if (k == i) x.copy(length = len) else x }))
    }

    /** Master block [i] removed with its points (the row stays). */
    fun removeMasterBlock(s: SSong, i: Int): SSong {
        val b = s.master.blocks.getOrNull(i) ?: return s
        val c = masterCurve(s, b.param)
        val t = setMasterCurve(s, b.param, Curve(c.points.filter { it.tick !in b.start..b.end }))
        return t.copy(master = t.master.copy(blocks = t.master.blocks.filterIndexed { k, _ -> k != i }))
    }

    /** Master block [i]'s points, from its start (0) to its end ([SMasterBlock.length]). */
    fun masterBlockCurve(s: SSong, i: Int): Curve {
        val b = s.master.blocks.getOrNull(i) ?: return Curve()
        return Curve(masterCurve(s, b.param).points.filter { it.tick in b.start..b.end }.map { it.copy(tick = it.tick - b.start) })
    }

    /**
     * 1.2.0: master block [i] made long enough to hold [end] (from its start), doubling as a block does when a note is
     * drawn past it; at most 1024 beats.
     */
    fun growMasterBlock(s: SSong, i: Int, end: Long): SSong {
        val b = s.master.blocks.getOrNull(i) ?: return s
        var len = maxOf(1L, b.length)
        while (len < end && len < s.ppq * 1024L) len *= 2
        if (len == b.length) return s
        return s.copy(master = s.master.copy(blocks = s.master.blocks.mapIndexed { k, x -> if (k == i) x.copy(length = len) else x }))
    }

    /** Master block [i]'s points replaced by [c] (from its start; kept inside the block). */
    fun setMasterBlockCurve(s: SSong, i: Int, c: Curve): SSong {
        val b = s.master.blocks.getOrNull(i) ?: return s
        val all = masterCurve(s, b.param)
        val mine = c.points.filter { it.tick in 0..b.length }.map { it.copy(tick = it.tick + b.start) }
        return setMasterCurve(s, b.param, Curve((all.points.filter { it.tick !in b.start..b.end } + mine).sortedBy { it.tick }))
    }

    private fun normalizeChannel(c: SChannel, nIns: Int): SChannel {
        val seenFx = HashSet<Int>()
        var chain = c.chain.filter { l ->
            if (l.isInstrument) l.instrument < nIns else l.fx in c.fx.indices && seenFx.add(l.fx)
        }
        var inst = c.instrument
        if (chain.none { it.isInstrument } && c.instrument in 0 until nIns) { chain = listOf(SLink(instrument = c.instrument)) + chain; inst = SChannel.NONE }
        // the effects in the chain's order are the list's order (0, 1, 2…); missing ones join at the end
        var k = 0
        chain = chain.map { if (it.isFx) SLink(fx = k++) else it } + (k until c.fx.size).map { SLink(fx = it) }
        val fxOrder = c.chain.filter { it.isFx && it.fx in c.fx.indices }.map { it.fx }.distinct()
        val fx = if (fxOrder.isNotEmpty() && fxOrder != fxOrder.sorted()) renumber((fxOrder + c.fx.indices.filter { it !in fxOrder }).map { c.fx[it] }) else c.fx
        return if (chain == c.chain && inst == c.instrument && fx == c.fx) c else c.copy(chain = chain, instrument = inst, fx = fx)
    }

    /**
     * Instrument [ins] added to channel [ch] as a module of its own, at the end of its chain (after its effects: they do
     * not process it). Returns the song and the instrument's index (−1: the channel or the song is full).
     */
    fun addInstrumentModule(s0: SSong, ch: Int, ins: TrackerInstrument, at: Int = -1): Pair<SSong, Int> {
        val s = normalize(s0)
        val c = s.channels.getOrNull(ch) ?: return s to -1
        if (c.instrumentLinks.size >= SChannel.MAX_INSTRUMENTS) return s to -1
        val (t, i) = addInstrument(s, ins)
        if (i < 0) return s to -1
        return updateChannel(t, ch) { x ->
            val pos = if (at in 0..x.chain.size) at else x.chain.size
            x.copy(chain = x.chain.toMutableList().also { it.add(pos, SLink(instrument = i)) }, instrument = SChannel.NONE)
        } to i
    }

    /** An effect of [kind] added at the end of channel [ch]'s chain (a free bypassed slot makes room when it is full). */
    fun addFxModule(s0: SSong, ch: Int, slot: com.kadavra.session.InsertSlot): SSong {
        val s = normalize(s0)
        val c = s.channels.getOrNull(ch) ?: return s
        var t = s
        if (c.fx.size >= TrackerChannel.MAX_FX) {
            val free = c.fx.indexOfFirst { it.bypass && it.params.isEmpty() }
            if (free < 0) return s
            t = removeModule(t, ch, c.chain.indexOfFirst { it.isFx && it.fx == free })
        }
        return updateChannel(t, ch) { x ->
            x.copy(fx = renumber(x.fx + slot), chain = x.chain + SLink(fx = x.fx.size))
        }
    }

    /** Module [pos] of channel [ch]'s chain removed (an instrument's entry stays in the store, unused). */
    fun removeModule(s0: SSong, ch: Int, pos: Int): SSong {
        val s = normalize(s0)
        val c = s.channels.getOrNull(ch) ?: return s
        val l = c.chain.getOrNull(pos) ?: return s
        return updateChannel(s, ch) { x ->
            if (l.isInstrument) x.copy(chain = x.chain.filterIndexed { i, _ -> i != pos })
            else x.copy(fx = fxRemove(x.fx, l.fx), chain = x.chain.filterIndexed { i, _ -> i != pos }.map { if (it.isFx && it.fx > l.fx) SLink(fx = it.fx - 1) else it })
        }
    }

    /** Module [from] of channel [ch] moved to place [to] of the chain; the effects' list follows their new order. */
    fun moveModule(s0: SSong, ch: Int, from: Int, to: Int): SSong {
        val s = normalize(s0)
        val c = s.channels.getOrNull(ch) ?: return s
        if (from !in c.chain.indices || to !in c.chain.indices || from == to) return s
        val order = c.chain.toMutableList().also { val x = it.removeAt(from); it.add(to, x) }
        val seq = order.filter { it.isFx }.map { it.fx }
        var k = 0
        return updateChannel(s, ch) { x ->
            x.copy(fx = renumber(seq.map { x.fx[it] }), chain = order.map { if (it.isFx) SLink(fx = k++) else it })
        }
    }

    /** Module [pos] of channel [ch] again, right after it: an instrument as a copy of its own, an effect if there is room. */
    fun duplicateModule(s0: SSong, ch: Int, pos: Int): SSong {
        val s = normalize(s0)
        val c = s.channels.getOrNull(ch) ?: return s
        val l = c.chain.getOrNull(pos) ?: return s
        if (l.isInstrument) {
            val ins = s.instruments.getOrNull(l.instrument) ?: return s
            return addInstrumentModule(s, ch, ins, pos + 1).first
        }
        if (c.fx.size >= TrackerChannel.MAX_FX) return s
        val t = addFxModule(s, ch, c.fx[l.fx])
        return moveModule(t, ch, t.channels[ch].chain.size - 1, pos + 1)
    }

    /** What a module copy holds: an instrument (with its settings) or an effect (with its settings). */
    data class ModuleCopy(val instrument: TrackerInstrument? = null, val fx: com.kadavra.session.InsertSlot? = null)

    fun copyModule(s0: SSong, ch: Int, pos: Int): ModuleCopy? {
        val s = normalize(s0)
        val l = s.channels.getOrNull(ch)?.chain?.getOrNull(pos) ?: return null
        return if (l.isInstrument) s.instruments.getOrNull(l.instrument)?.let { ModuleCopy(instrument = it) }
        else s.channels[ch].fx.getOrNull(l.fx)?.let { ModuleCopy(fx = it) }
    }

    /** [m] pasted at the end of channel [ch]'s chain (as a module of its own). */
    fun pasteModule(s: SSong, ch: Int, m: ModuleCopy): SSong = when {
        m.instrument != null -> addInstrumentModule(s, ch, m.instrument).first
        m.fx != null -> addFxModule(s, ch, m.fx)
        else -> s
    }

    /** The instruments of channel [ch]'s chain, in order (for copying a whole channel). */
    fun chainInstruments(s0: SSong, ch: Int): List<TrackerInstrument> {
        val s = normalize(s0)
        return s.channels.getOrNull(ch)?.instrumentLinks.orEmpty().mapNotNull { s.instruments.getOrNull(it) }
    }

    /**
     * Channel [ch] takes [src]'s modules ([ins]: the instruments of its chain, in order) as modules of its own, with its
     * arpeggiator, volume and pan ([whole]); or only its effects.
     */
    fun pasteChain(s0: SSong, ch: Int, src: SChannel, ins: List<TrackerInstrument>, whole: Boolean): SSong {
        var t = normalize(s0)
        if (ch !in t.channels.indices) return t
        if (!whole) return normalize(updateChannel(t, ch) { c -> c.copy(fx = src.fx, chain = c.chain.filter { it.isInstrument }) })
        val ids = ArrayList<Int>()
        for (x in ins.take(SChannel.MAX_INSTRUMENTS)) { val (u, i) = addInstrument(t, x); if (i >= 0) { t = u; ids.add(i) } }
        var n = 0
        val chain = src.chain.mapNotNull { l -> if (l.isInstrument) ids.getOrNull(n++)?.let { SLink(instrument = it) } else l }
        return normalize(updateChannel(t, ch) { c -> c.copy(chain = chain, instrument = SChannel.NONE, fx = src.fx, arp = src.arp, volume = src.volume, pan = src.pan) })
    }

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
        // 1.3.0: slides stay connected when only one of the pair moves (moved together, nothing changes); a connection
        // that would point back in time is let go
        val links = SlideBend.links(pat.notes)
        val moved = idx.toSet()
        val fix = links.indices.filter { links[it] >= 0 && ((it in moved) != (links[it] in moved)) }.toSet()
        val out = update(s, p, idx) { it.copy(start = it.start + t, pitch = it.pitch + q) }
        if (fix.isEmpty()) return out
        return withPattern(out, p) { pp -> pp.copy(notes = pp.notes.mapIndexed { i, n ->
            if (i !in fix) n else {
                val k = if (i in moved) -1 else 1
                val ndt = n.linkDt + k * t
                if (ndt <= 0) n.copy(linkDt = 0L, linkDp = 0) else n.copy(linkDt = ndt, linkDp = n.linkDp + k * q)
            }
        }) }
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
        val played = Arpeggiator.apply(mine, arp, s.ppq, pat.length, s.seed * 31 + ch, s.barTicks(if (s.beatsPerBar > 0) s.beatsPerBar else 4, if (s.beatUnit > 0) s.beatUnit else 4)) { Scales.snap(it, s.scale, s.scaleRoot, s.customScales) }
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

    /**
     * 0.64.0: a stroke drawn with the finger, as (tick, value) in the order drawn: the points it passes over are replaced
     * by the stroke, simplified (Ramer–Douglas–Peucker within [tolerance] of the value range [lo]..[hi], points at least
     * [minGap] ticks apart) and joined by straight lines — a zigzag that follows the finger, never steps. The points
     * before and after the stroke stay.
     */
    fun drawStroke(c: Curve, stroke: List<Pair<Long, Float>>, lo: Float, hi: Float, tolerance: Float = 0.015f, minGap: Long = 1L): Curve {
        if (stroke.isEmpty()) return c
        // one value per tick (the last drawn there), in time order: drawing back over a place redraws it
        val byTick = java.util.TreeMap<Long, Float>()
        for ((t, v) in stroke) byTick[maxOf(0L, t)] = v.coerceIn(minOf(lo, hi), maxOf(lo, hi))
        val pts = byTick.entries.map { it.key to it.value }
        val t0 = pts.first().first; val t1 = pts.last().first
        val eps = abs(hi - lo) * tolerance
        val keep = BooleanArray(pts.size); keep[0] = true; keep[pts.size - 1] = true
        fun rdp(a: Int, b: Int) {
            if (b <= a + 1) return
            var best = -1; var dmax = eps
            val (ta, va) = pts[a]; val (tb, vb) = pts[b]
            for (i in a + 1 until b) {
                val (t, v) = pts[i]
                val line = if (tb == ta) va else va + (vb - va) * ((t - ta).toFloat() / (tb - ta))
                val dd = abs(v - line)
                if (dd > dmax) { dmax = dd; best = i }
            }
            if (best >= 0) { keep[best] = true; rdp(a, best); rdp(best, b) }
        }
        rdp(0, pts.size - 1)
        // points closer than minGap give way (the stroke's last point always stays)
        val chosen = ArrayList<Pair<Long, Float>>()
        for (i in pts.indices) if (keep[i]) {
            val near = chosen.isNotEmpty() && pts[i].first - chosen.last().first < minGap
            when {
                !near -> chosen += pts[i]
                i == pts.size - 1 && chosen.size > 1 -> chosen[chosen.size - 1] = pts[i]
                i == pts.size - 1 -> chosen += pts[i]
            }
        }
        val outside = c.points.filter { it.tick < t0 || it.tick > t1 }
        return Curve((outside + chosen.map { CurvePoint(it.first, it.second, CurveShape.LINEAR) }).sortedBy { it.tick })
    }

    /** 1.5.3: the point's segment set to one of the four ways (0 step, 1 straight, 2 bent one way, 3 the other). */
    fun setShape(c: Curve, i: Int, way: Int): Curve = Curve(c.points.mapIndexed { k, pt ->
        if (k != i) pt else when (way) {
            0 -> pt.copy(shape = CurveShape.STEP, tension = 0f)
            1 -> pt.copy(shape = CurveShape.LINEAR, tension = 0f)
            2 -> pt.copy(shape = CurveShape.CURVED, tension = 0.5f)
            else -> pt.copy(shape = CurveShape.CURVED, tension = -0.5f)
        }
    })

    /** Which of the four ways [pt] is (see [setShape]). */
    fun shapeOf(pt: CurvePoint): Int = when { pt.shape == CurveShape.STEP -> 0; pt.shape == CurveShape.LINEAR -> 1; pt.tension > 0f -> 2; else -> 3 }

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

    /** 0.85.0: a new, empty channel at place [at] (0 = first); those from [at] on move one along, with their blocks. */
    fun insertChannel(s: SSong, at: Int): SSong {
        if (s.channels.size >= SSong.MAX_CHANNELS) return s
        val t = addChannel(s, instrument = SChannel.NONE)
        val last = t.channels.size - 1
        val to = at.coerceIn(0, last)
        return if (to == last) t else moveChannel(t, last, to - last)
    }

    /** 0.91.0: every channel muted (the mixer's hold: Mute all). */
    fun muteAll(s: SSong): SSong = s.copy(channels = s.channels.map { it.copy(mute = true) })

    /** 0.91.0: no channel muted, none soloed (the mixer's hold: Reset). */
    fun clearMuteSolo(s: SSong): SSong = s.copy(channels = s.channels.map { it.copy(mute = false, solo = false) })

    /** 0.89.0: what the Tracker's + makes: a channel with a block (four beats at [blockAt]), an audio channel, an empty one. */
    enum class NewChannel { BLOCK, AUDIO, EMPTY }

    /**
     * 0.89.0: a new channel of [kind] at place [at] (the + at the end of the channels, or on the line after the selected
     * one). Returns the song and the new block's index (−1 when none was made).
     */
    fun insertChannelOf(s: SSong, at: Int, kind: NewChannel, blockAt: Long): Pair<SSong, Int> {
        if (s.channels.size >= SSong.MAX_CHANNELS) return s to -1
        val to = at.coerceIn(0, s.channels.size)
        val y = insertChannel(s, to)
        return when (kind) {
            NewChannel.EMPTY -> y to -1
            NewChannel.AUDIO -> updateChannel(y, to) { it.copy(audio = true, instrument = SChannel.NONE, name = "Audio ${s.channels.count { c -> c.audio } + 1}") } to -1
            NewChannel.BLOCK -> addBlock(y, to, maxOf(0L, blockAt), y.ppq * 4)
        }
    }

    /** Removes channel [ch] with its notes, pedals and lanes; the channels after it move up. A song keeps one channel. */
    fun removeChannel(s: SSong, ch: Int): SSong {
        // 0.87.0: a song may go back to no channels (it starts with none)
        if (ch !in s.channels.indices) return s
        fun m(c: Int) = if (c > ch) c - 1 else c
        val t = s.copy(channels = s.channels.filterIndexed { i, _ -> i != ch }, patterns = s.patterns.map { pat ->
            pat.copy(notes = pat.notes.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) }, pedals = pat.pedals.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) },
                lanes = pat.lanes.filter { it.ch != ch }.map { it.copy(ch = m(it.ch)) })
        }, clips = s.clips.filter { it.ch != ch || it.ch < 0 }.map { if (it.ch > ch) it.copy(ch = it.ch - 1) else it })
        return if (s.clips.any { it.ch == ch }) prune(t) else t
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
        }, clips = s.clips.map { c -> if (c.ch >= 0) c.copy(ch = where.getOrElse(c.ch) { c.ch }) else c })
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

    // ------------------------------------------------------------------ 0.34.0: blocks — a channel's own clips

    /** Whether the song is made of blocks (every clip belongs to one channel). */
    fun isBlocks(s: SSong): Boolean = s.clips.all { it.ch >= 0 }

    /**
     * A song of whole-song patterns (before 0.34.0) as blocks: each clip becomes one block per channel that has something in
     * its pattern (notes, pedals or a lane), each with a pattern of its own holding only that channel's part; patterns no
     * clip plays are dropped. It sounds the same (but for notes of probability below 100 %, decided anew).
     */
    fun toBlocks(s: SSong): SSong {
        if (isBlocks(s)) return s
        val pats = ArrayList<SPattern>()
        val made = HashMap<Pair<Int, Int>, Int>()
        val kept = HashMap<Int, Int>()
        val clips = ArrayList<SClip>()
        for (c in s.clips) {
            val p = s.patterns.getOrNull(c.pattern) ?: continue
            if (c.ch >= 0) { clips.add(c.copy(pattern = kept.getOrPut(c.pattern) { pats.add(p); pats.size - 1 })); continue }
            for (ch in s.channels.indices) {
                val has = p.notes.any { it.ch == ch } || p.pedals.any { it.ch == ch } || p.lanes.any { it.ch == ch && !it.curve.isEmpty }
                if (!has) continue
                val k = made.getOrPut(c.pattern to ch) {
                    pats.add(SPattern((p.name.ifBlank { "Pattern ${c.pattern + 1}" }).take(24) + " · ${ch + 1}", p.length,
                        p.notes.filter { it.ch == ch }, p.pedals.filter { it.ch == ch }, p.lanes.filter { it.ch == ch }))
                    pats.size - 1
                }
                clips.add(c.copy(pattern = k, ch = ch))
            }
        }
        if (pats.isEmpty()) pats.add(SPattern("Block", s.ppq * 4))
        return s.copy(patterns = pats, clips = clips)
    }

    /** Patterns no clip plays are dropped (a song keeps one pattern); the clips follow. */
    fun prune(s: SSong): SSong {
        val used = s.clips.map { it.pattern }.toSortedSet()
        if (used.size == s.patterns.size) return s
        val keep = s.patterns.indices.filter { it in used }.ifEmpty { listOf(-1) }
        val newIndex = HashMap<Int, Int>().also { m -> keep.forEachIndexed { k, old -> m[old] = k } }
        val pats = keep.map { if (it < 0) SPattern("Block", s.ppq * 4) else s.patterns[it] }
        return s.copy(patterns = pats, clips = s.clips.map { it.copy(pattern = newIndex[it.pattern] ?: 0) })
    }

    /** A pattern's notes, pedals and lanes all on channel [ch]. */
    private fun onChannel(p: SPattern, ch: Int) = p.copy(notes = p.notes.map { it.copy(ch = ch) }, pedals = p.pedals.map { it.copy(ch = ch) }, lanes = p.lanes.map { it.copy(ch = ch) })

    /** The blocks of channel [ch], by start. */
    fun blocksOf(s: SSong, ch: Int): List<Int> = s.clips.indices.filter { s.clips[it].ch == ch }.sortedBy { s.clips[it].start }

    /** A new empty block of [length] ticks on channel [ch] at [start]; returns its index. */
    fun addBlock(s: SSong, ch: Int, start: Long, length: Long): Pair<SSong, Int> {
        if (ch !in s.channels.indices) return s to -1
        val pats = s.patterns + SPattern("Block ${s.clips.size + 1}", maxOf(1L, length))
        return s.copy(patterns = pats, clips = s.clips + SClip(pats.size - 1, maxOf(0L, start), 0L, 0, ch)) to s.clips.size
    }

    /**
     * 1.16.2: a new block on channel [ch] at [start] holding [notes] (steps of [stepTicks] ticks; a held note a little
     * shorter than its steps, so the next starts clean) — a picture's score ([com.kadavra.velazquez.ImageScore]).
     */
    fun addScoreBlock(s: SSong, ch: Int, start: Long, notes: List<com.kadavra.velazquez.ImageScore.Note>, stepTicks: Long, name: String): Pair<SSong, Int> {
        if (ch !in s.channels.indices || notes.isEmpty()) return s to -1
        val st = maxOf(1L, stepTicks)
        val len = (notes.maxOf { it.step + it.steps }).toLong() * st
        val sn = notes.map { n -> SNote(ch, n.step * st, maxOf(1L, n.steps * st - st / 8), n.pitch, n.velocity) }
        val pats = s.patterns + SPattern(name.ifBlank { "Picture" }, maxOf(1L, len), notes = sn)
        return s.copy(patterns = pats, clips = s.clips + SClip(pats.size - 1, maxOf(0L, start), 0L, 0, ch)) to s.clips.size
    }

    /** Whether another clip plays block [ci]'s pattern too. */
    fun isShared(s: SSong, ci: Int): Boolean { val c = s.clips.getOrNull(ci) ?: return false; return s.clips.withIndex().any { (k, x) -> k != ci && x.pattern == c.pattern } }

    /** Block [ci] gets its own copy of its pattern when other clips play it too (so editing it changes only it). */
    fun uniqueBlock(s: SSong, ci: Int): SSong {
        val c = s.clips.getOrNull(ci) ?: return s
        if (!isShared(s, ci)) return s
        val p = pattern(s, c.pattern)
        return s.copy(patterns = s.patterns + p.copy(name = p.name.take(24) + "'"), clips = s.clips.mapIndexed { k, x -> if (k == ci) x.copy(pattern = s.patterns.size) else x })
    }

    /** Block [ci] to [start] on channel [ch] (its notes go with it). */
    fun moveBlock(s: SSong, ci: Int, start: Long, ch: Int): SSong {
        val c = s.clips.getOrNull(ci) ?: return s
        val to = if (c.ch < 0) c.ch else ch.coerceIn(0, s.channels.size - 1)
        var t = updateClip(s, ci) { it.copy(start = maxOf(0L, start), ch = to) }
        if (to != c.ch) { t = uniqueBlock(t, ci); t = withPattern(t, t.clips[ci].pattern) { onChannel(it, to) } }
        return t
    }

    /**
     * 0.84.0: blocks [idx] moved together by [dt] ticks and [dch] channels, as one. The earliest cannot go before the
     * song's start, nor a note block past the first or last channel: the whole group stops there. Automation blocks stay in
     * their channel's row (they move in time only).
     */
    fun moveBlocks(s: SSong, idx: List<Int>, dt: Long, dch: Int): SSong {
        val ids = idx.distinct().filter { it in s.clips.indices }
        if (ids.isEmpty()) return s
        val cs = ids.map { s.clips[it] }
        val t = maxOf(dt, -cs.minOf { it.start })
        val notes = cs.filter { !it.isAutomation && it.ch >= 0 }
        val n = s.channels.size
        val c = if (notes.isEmpty()) 0 else dch.coerceIn(-notes.minOf { it.ch }, n - 1 - notes.maxOf { it.ch })
        if (t == 0L && c == 0) return s
        var r = s
        for (ci in ids) { val k = r.clips[ci]; r = moveBlock(r, ci, k.start + t, if (k.isAutomation || k.ch < 0) k.ch else k.ch + c) }
        return r
    }

    /**
     * 0.87.0: a channel's brief name in the Tracker's head: its own name, or its number and the first word of what it plays
     * ("3 Piano", "1 Audio"), or just its number.
     */
    fun chShortName(song: SSong, ch: Int): String {
        val c = song.channels.getOrNull(ch) ?: return "${ch + 1}"
        if (c.name.isNotBlank()) return c.name.trim()
        val what = if (c.audio == true) "Audio" else song.instruments.getOrNull(c.instrumentLinks.firstOrNull() ?: c.instrument)?.name?.trim().orEmpty()
        val word = what.split(' ', '·', '-', '_').firstOrNull { it.isNotBlank() }.orEmpty().filter { it.isLetterOrDigit() }
        return if (word.isEmpty()) "${ch + 1}" else "${ch + 1} $word"
    }

    /** 0.86.0: a block copied with others: its pattern and settings, and where it sat in the group. */
    data class GroupItem(val pattern: SPattern, val length: Long, val transpose: Int, val dt: Long, val dch: Int, val lane: String, val audio: SAudio?)

    /** Blocks [idx] as a group to copy: times from the earliest, channels from the lowest. */
    fun copyBlocks(s: SSong, idx: List<Int>): List<GroupItem> = copyGroup(s, idx, emptyList()).first

    /** 0.87.0: a master block copied with a group: its row, where it sat (from the group's first), its curve from its start. */
    data class MasterItem(val param: String, val dt: Long, val length: Long, val curve: Curve)

    /** 0.87.0: blocks [idx] and master blocks [midx] as one group: times from the earliest of all, channels from the lowest. */
    fun copyGroup(s: SSong, idx: List<Int>, midx: List<Int>): Pair<List<GroupItem>, List<MasterItem>> {
        val cs = idx.distinct().filter { it in s.clips.indices }.map { s.clips[it] }.filter { it.ch >= 0 }
        val ms = midx.distinct().filter { it in s.master.blocks.indices }
        if (cs.isEmpty() && ms.isEmpty()) return emptyList<GroupItem>() to emptyList()
        val t0 = minOf(cs.minOfOrNull { it.start } ?: Long.MAX_VALUE, ms.minOfOrNull { s.master.blocks[it].start } ?: Long.MAX_VALUE)
        val c0 = cs.minOfOrNull { it.ch } ?: 0
        return cs.map { c -> GroupItem(pattern(s, c.pattern), s.clipLength(c), c.transpose, c.start - t0, c.ch - c0, c.lane, c.audio) } to
            ms.map { i -> val b = s.master.blocks[i]; MasterItem(b.param, b.start - t0, b.length, masterBlockCurve(s, i)) }
    }

    /**
     * 0.87.0: master blocks [ids] moved together by [dt] ticks (the earliest stops at the song's start), their points with
     * them; refused (the same song) where one would overlap a block of its row that is not moving.
     */
    fun moveMasterBlocks(s: SSong, ids: List<Int>, dt: Long): SSong {
        val mine = ids.distinct().filter { it in s.master.blocks.indices }
        if (mine.isEmpty()) return s
        val bs = s.master.blocks
        val d = maxOf(dt, -mine.minOf { bs[it].start })
        if (d == 0L) return s
        for (i in mine) { val b = bs[i]; if (bs.withIndex().any { (k, o) -> k !in mine && o.param == b.param && b.start + d < o.end && b.end + d > o.start }) return s }
        var t = s
        for (param in mine.map { bs[it].param }.distinct()) {
            val ranges = mine.filter { bs[it].param == param }.map { bs[it].start..bs[it].end }
            val c = masterCurve(t, param)
            val moved = c.points.filter { p -> ranges.any { p.tick in it } }.map { it.copy(tick = it.tick + d) }
            val newRanges = ranges.map { (it.first + d)..(it.last + d) }
            val kept = c.points.filter { p -> ranges.none { p.tick in it } && newRanges.none { p.tick in it } }
            t = setMasterCurve(t, param, Curve((kept + moved).sortedBy { it.tick }))
        }
        return t.copy(master = t.master.copy(blocks = t.master.blocks.mapIndexed { k, b -> if (k in mine) b.copy(start = b.start + d) else b }))
    }

    /** 0.87.0: master blocks [ids] removed together with their points (their rows stay). */
    fun removeMasterBlocks(s: SSong, ids: List<Int>): SSong {
        var t = s
        for (i in ids.distinct().filter { it in s.master.blocks.indices }.sortedDescending()) t = removeMasterBlock(t, i)
        return t
    }

    /**
     * 0.87.0: master items of a copied group laid down from [start], each in its row (made if needed), its curve as copied.
     * One that would overlap a block of its row is left out. Returns the song and the new master blocks' indices.
     */
    fun pasteMasterItems(s: SSong, start: Long, items: List<MasterItem>, def: (String) -> Float): Pair<SSong, List<Int>> {
        var t = s; val made = ArrayList<Int>()
        for (it in items) {
            val (u, i) = addMasterBlock(t, it.param, maxOf(0L, start) + it.dt, it.length, def(it.param))
            if (i >= 0) { t = setMasterBlockCurve(u, i, it.curve); made += i }
        }
        return t to made
    }

    /**
     * A copied group pasted with its first block at [start] and its lowest channel at [ch], each block where it sat. A
     * block that would land past the last channel, or an audio clip on an instrument channel (or the reverse), is left
     * out. Returns the song and the new blocks' indices.
     */
    fun pasteBlocks(s: SSong, ch: Int, start: Long, items: List<GroupItem>): Pair<SSong, List<Int>> {
        var t = s; val made = ArrayList<Int>()
        for (it in items) {
            val c = ch + it.dch
            val chan = t.channels.getOrNull(c) ?: continue
            if ((it.audio != null) != (chan.audio == true)) continue
            val (u, i) = pasteBlock(t, c, maxOf(0L, start) + it.dt, it.pattern, it.length, it.transpose, it.lane, it.audio)
            if (i >= 0) { t = u; made += i }
        }
        return t to made
    }

    /** Blocks [idx] removed together (and the patterns no block uses any more). */
    fun removeBlocks(s: SSong, idx: List<Int>): SSong {
        var t = s
        for (ci in idx.distinct().filter { it in s.clips.indices }.sortedDescending()) t = removeClip(t, ci)
        return if (t === s) s else prune(t)
    }

    /** Block [ci] plays [length] ticks: longer repeats its pattern, shorter cuts it. */
    fun resizeBlock(s: SSong, ci: Int, length: Long): SSong = fitBlock(updateClip(s, ci) { it.copy(length = maxOf(1L, length)) }, ci)

    /** A copy of block [ci] (with its own pattern) right after it; returns its index. */
    fun duplicateBlock(s: SSong, ci: Int): Pair<SSong, Int> {
        val c = s.clips.getOrNull(ci) ?: return s to -1
        return pasteBlock(s, if (c.ch >= 0) c.ch else 0, c.start + s.clipLength(c), pattern(s, c.pattern), c.length, c.transpose, c.lane, c.audio)
    }

    /** A block made of [p] on channel [ch] at [start] ([length] 0 = the pattern's); returns its index. */
    fun pasteBlock(s: SSong, ch: Int, start: Long, p: SPattern, length: Long = 0L, transpose: Int = 0, lane: String = "", audio: SAudio? = null): Pair<SSong, Int> {
        if (ch !in s.channels.indices) return s to -1
        // an automation block pasted on another channel brings its row there (0.43.0)
        val t = if (lane.isNotEmpty()) addAutoRow(s, ch, lane) else s
        val pats = t.patterns + onChannel(p, ch)
        return t.copy(patterns = pats, clips = t.clips + SClip(pats.size - 1, maxOf(0L, start), maxOf(0L, length), transpose, ch, lane, audio)) to t.clips.size
    }

    fun removeBlock(s: SSong, ci: Int): SSong = prune(removeClip(s, ci))

    /**
     * Block [ci] stretched in time by [factor]: its pattern's length, notes (starts, lengths, delays and their own curves),
     * pedals and lanes all scale together, so intervals and durations keep their proportions.
     */
    fun stretchBlock(s: SSong, ci: Int, factor: Double): SSong {
        if (factor <= 0.0 || ci !in s.clips.indices) return s
        fun k(t: Long) = Math.round(t * factor)
        fun curve(c: Curve) = Curve(c.points.map { it.copy(tick = k(it.tick)) })
        var t = uniqueBlock(s, ci)
        t = withPattern(t, t.clips[ci].pattern) { p ->
            p.copy(length = maxOf(1L, k(p.length)),
                notes = p.notes.map { n -> n.copy(start = k(n.start), length = maxOf(1L, k(n.length)), delay = k(n.delay), cutAt = if (n.cutAt >= 0) k(n.cutAt) else -1L,
                    expression = curve(n.expression), bend = curve(n.bend)) },
                pedals = p.pedals.map { it.copy(tick = k(it.tick)) }, lanes = p.lanes.map { it.copy(curve = curve(it.curve)) })
        }
        val len = s.clipLength(s.clips[ci])
        // 0.36.0: the block keeps the stretched length; its pattern (the editable area) is then fitted in doublings
        return fitBlock(updateClip(t, ci) { it.copy(length = maxOf(1L, k(len))) }, ci)
    }

    /**
     * 0.36.0: block [ci]'s pattern — its editable area, the white part of the piano roll — is four beats doubled as often as
     * needed (4, 8, 16 …) to hold its notes and its length, and shrinks back when they no longer need it. The block itself
     * plays its own length (set on the grid, so it may cut inside that area), or the whole area when it has none. With
     * [followNotes], notes that now reach past an explicit length make the block follow them again.
     */
    fun fitBlock(s: SSong, ci: Int, followNotes: Boolean = false): SSong {
        val c = s.clips.getOrNull(ci) ?: return s
        val p = pattern(s, c.pattern)
        val notesEnd = p.notes.maxOfOrNull { it.start + it.length } ?: 0L
        val clipLen = if (c.length > 0 && followNotes && notesEnd > c.length) 0L else c.length
        val need = maxOf(s.ppq * 4L, notesEnd, clipLen)
        var len = s.ppq * 4L
        while (len < need && len < s.ppq * 1024L) len *= 2
        if (len == p.length && clipLen == c.length) return s
        return updateClip(withPattern(s, c.pattern) { it.copy(length = len) }, ci) { it.copy(length = clipLen) }
    }

    /** 0.36.0: block [ci]'s notes [semitones] up (its own pattern; nothing written on the block). */
    fun transposeBlock(s: SSong, ci: Int, semitones: Int): SSong {
        if (ci !in s.clips.indices) return s
        val t = uniqueBlock(s, ci)
        return withPattern(t, t.clips[ci].pattern) { p -> p.copy(notes = p.notes.map { it.copy(pitch = (it.pitch + semitones).coerceIn(0, 127)) }) }
    }

    /**
     * Pattern [p] doubled in length (4 → 8 → 16 beats, the new part empty) until it reaches [end] ticks; blocks playing it
     * once grow with it. Up to 1024 beats.
     */
    fun growTo(s: SSong, p: Int, end: Long): SSong {
        if (p !in s.patterns.indices) return s
        val old = s.patterns[p].length
        var len = maxOf(1L, old)
        while (len < end && len < s.ppq * 1024) len *= 2
        if (len == old) return s
        return withPattern(s, p) { it.copy(length = len) }.let { t ->
            t.copy(clips = t.clips.map { c -> if (c.pattern == p && c.length > 0 && c.length < len) c.copy(length = len) else c })
        }
    }

    /** Pattern [p] grown (doubling) to hold every note's end. */
    fun growToNotes(s: SSong, p: Int): SSong = growTo(s, p, pattern(s, p).notes.maxOfOrNull { it.start + it.length } ?: 0L)

    /** Where block [ci] is at the song's [tick] (in its pattern), or −1 outside it. */
    fun blockTick(s: SSong, ci: Int, tick: Long): Long {
        val c = s.clips.getOrNull(ci) ?: return -1L
        val len = s.clipLength(c)
        if (tick < c.start || tick >= c.start + len) return -1L
        val plen = pattern(s, c.pattern).length.takeIf { it > 0 } ?: len
        return (tick - c.start) % plen
    }

    /** The block of channel [ch] at the song's [tick] (the latest placed), or −1. */
    fun blockAt(s: SSong, ch: Int, tick: Long): Int = s.clips.indices.lastOrNull { i -> val c = s.clips[i]; c.ch == ch && !c.isAutomation && tick >= c.start && tick < c.start + s.clipLength(c) } ?: -1

    // ------------------------------------------------------------------ 0.43.0: automation rows and blocks

    /** The automation block of [ch]'s row [lane] under [tick], or −1. */
    fun autoBlockAt(s: SSong, ch: Int, lane: String, tick: Long): Int =
        s.clips.indices.lastOrNull { i -> val c = s.clips[i]; c.ch == ch && c.lane == lane && tick >= c.start && tick < c.start + s.clipLength(c) } ?: -1

    /** Channel [ch] gets an automation row for [param] (at the end of its rows; nothing when it has one already). */
    fun addAutoRow(s: SSong, ch: Int, param: String): SSong {
        val c = s.channels.getOrNull(ch) ?: return s
        if (param in c.autos || param.isEmpty()) return s
        return s.copy(channels = s.channels.mapIndexed { i, x -> if (i == ch) x.copy(autos = x.autos + param) else x })
    }

    /** Channel [ch]'s automation row [param] removed, with its blocks. */
    fun removeAutoRow(s: SSong, ch: Int, param: String): SSong {
        var t = s.copy(channels = s.channels.mapIndexed { i, x -> if (i == ch) x.copy(autos = x.autos - param) else x })
        while (true) {
            val i = t.clips.indexOfFirst { it.ch == ch && it.lane == param }
            if (i < 0) break
            t = removeBlock(t, i)
        }
        return t
    }

    /**
     * A new automation block in [ch]'s row [param] at [start], [length] ticks: a pattern holding only that lane, from the
     * parameter's present level ([level], 0..1 of its range) to the same level at its end, so it starts flat and is drawn on.
     */
    fun addAutoBlock(s: SSong, ch: Int, param: String, start: Long, length: Long, level: Float): Pair<SSong, Int> {
        if (ch !in s.channels.indices) return s to -1
        val (lo, hi, _) = LaneRanges.of(s, ch, param)
        val v = lo + (hi - lo) * level.coerceIn(0f, 1f)
        val len = maxOf(1L, length)
        val curve = Curve(listOf(CurvePoint(0L, v, CurveShape.LINEAR), CurvePoint(len - 1, v, CurveShape.LINEAR)))
        val t0 = addAutoRow(s, ch, param)
        val pats = t0.patterns + SPattern(autoName(param), len, lanes = listOf(SLane(ch, param, curve)))
        return t0.copy(patterns = pats, clips = t0.clips + SClip(pats.size - 1, maxOf(0L, start), 0L, 0, ch, param)) to t0.clips.size
    }

    /**
     * 1.16.0: **bake** — effect [k] of channel [ch] (−1: the master): the modulation of its parameter [target] (every route
     * to it) written as automation over the whole song, the routes taken away; the lane then plays what they played (see
     * [com.kadavra.signal.Bake]). [rate] and [sessionFramesPerBeat] set how the song's ticks fall in time. Null and why when
     * it cannot: a source that hears the sound, an empty song, a parameter with no lane.
     */
    fun bake(s: SSong, ch: Int, k: Int, target: String, rate: Int, sessionFramesPerBeat: Double): Pair<SSong?, String> {
        val slots = if (ch < 0) s.master.fx else s.channels.getOrNull(ch)?.fx.orEmpty()
        val slot = slots.getOrNull(k) ?: return null to "no such effect"
        val spec = com.kadavra.session.InsertSpecs.spec(slot.kind, target) ?: return null to "no such parameter"
        val routes = slot.mods.routes.filter { it.target == target }
        if (routes.isEmpty()) return null to "nothing moves it"
        val end = s.length
        if (end <= 0) return null to "the song is empty: nothing to bake along"
        val shared = if (ch < 0) s.master.mods.sources else s.channels[ch].mods.sources
        val clock = SongClock.of(s, rate, sessionFramesPerBeat)
        val step = maxOf(1L, s.ppq.toLong() / 16)
        val v = com.kadavra.signal.Bake.values(routes, slot.mods.sources, shared, spec, slot.value(target), rate, s.ppq.toInt(), end, step) { clock.framesAt(it) }
            ?: return null to "a source here listens to the sound: only what needs no sound can be baked"
        val curve = Curve(com.kadavra.signal.Bake.points(v, step).map { (t, x) -> CurvePoint(t, x, CurveShape.LINEAR) })
        val param = "fx$k.$target"
        // the routes to it go (a source nothing else uses goes with them)
        var mods = slot.mods
        while (true) { val i = mods.routes.indexOfFirst { it.target == target }; if (i < 0) break; mods = mods.remove(i) }
        val newSlots = slots.mapIndexed { i, x -> if (i == k) x.copy(mods = mods) else x }
        if (ch < 0) {
            val m = s.master
            val lanes = m.lanes.filter { it.param != param } + SLane(-1, param, curve)
            val blocks = m.blocks.filter { it.param != param } + SMasterBlock(param, 0L, end)
            return s.copy(master = m.copy(fx = newSlots, lanes = lanes, autos = if (param in m.autos) m.autos else m.autos + param, blocks = blocks)) to "baked"
        }
        val t0 = removeAutoRow(s.copy(channels = s.channels.mapIndexed { i, x -> if (i == ch) x.copy(fx = newSlots) else x }), ch, param)
        val t1 = addAutoRow(t0, ch, param)
        val pats = t1.patterns + SPattern(autoName(param), end, lanes = listOf(SLane(ch, param, curve)))
        return t1.copy(patterns = pats, clips = t1.clips + SClip(pats.size - 1, 0L, 0L, 0, ch, param)) to "baked"
    }

    /** 1.16.1: how far one take moves every seed. */
    const val TAKE_STEP = 7919L

    /**
     * 1.16.1: take [n] of the song — every seed moved by (n − the take now) × [TAKE_STEP]: the notes' probability and the
     * arpeggiator (the song's seed), and every modulator's (the channels', the master's, each effect's). Going back gives
     * back exactly the song as it was.
     */
    fun take(s: SSong, n: Int): SSong {
        val d = (n - s.take) * TAKE_STEP
        if (d == 0L) return s
        fun ms(m: com.kadavra.signal.ModSet) = if (m.sources.isEmpty()) m else m.copy(sources = m.sources.map { it.copy(seed = it.seed + d) })
        fun fx(l: List<com.kadavra.session.InsertSlot>) = l.map { if (it.mods.sources.isEmpty()) it else it.copy(mods = ms(it.mods)) }
        return s.copy(seed = s.seed + d, take = n,
            channels = s.channels.map { c -> c.copy(fx = fx(c.fx), mods = ms(c.mods)) },
            master = s.master.copy(fx = fx(s.master.fx), mods = ms(s.master.mods)))
    }

    /** The short name of a parameter for a row's head and a block. */
    fun autoName(param: String): String = when (param) {
        SLane.VOLUME -> "Volume"; SLane.PAN -> "Pan"; SLane.VELOCITY -> "Velocity"; SLane.PITCH -> "Pitch"
        else -> param.replace("inst", "i").replace(".mix", " mix").replace(Regex("^fx([0-9])[.]"), "fx$1 ")
    }

    /** Where [param] of [ch] stands when nothing automates it, as 0..1 of its range (where a new block starts). */
    fun restLevel(s: SSong, ch: Int, param: String): Float {
        val (lo, hi, def) = LaneRanges.of(s, ch, param)
        val c = s.channels.getOrNull(ch)
        val v = when (param) { SLane.VOLUME -> c?.volume ?: def; SLane.PAN -> c?.pan ?: def; else -> def }
        return if (hi > lo) ((v - lo) / (hi - lo)).coerceIn(0f, 1f) else 0f
    }

    /**
     * Block [ci] alone, playing over and over from the song's start (for listening to it while it is edited): its channel
     * unmuted, at a steady tempo.
     */
    fun soloSong(s: SSong, ci: Int, repeats: Int = 1000): SSong? {
        val c = s.clips.getOrNull(ci) ?: return null
        val p = pattern(s, c.pattern)
        val len = s.clipLength(c)
        if (len <= 0) return null
        val ch = if (c.ch >= 0) c.ch else 0
        return s.copy(patterns = listOf(p.copy(length = minOf(maxOf(1L, p.length), len))), clips = listOf(SClip(0, 0L, len * repeats, c.transpose, c.ch, audio = c.audio)), tempo = Curve(),
            channels = s.channels.mapIndexed { i, x -> if (i == ch) x.copy(mute = false) else x })
    }

    // ------------------------------------------------------------------ 0.34.0: channels as a whole

    /** A copy of channel [ch] (its settings and its blocks, with patterns of their own) right after it. */
    fun cloneChannel(s: SSong, ch: Int): SSong {
        val c = s.channels.getOrNull(ch) ?: return s
        if (s.channels.size >= SSong.MAX_CHANNELS) return s
        // 0.52.0: the clone's instrument modules are copies of their own
        var t0 = s
        val chain = c.chain.map { l -> if (!l.isInstrument) l else s.instruments.getOrNull(l.instrument)?.let { x -> val (u, i) = addInstrument(t0, x); if (i >= 0) { t0 = u; SLink(instrument = i) } else l } ?: l }
        var t = t0.copy(channels = t0.channels + c.copy(name = (c.name.ifBlank { "Channel ${ch + 1}" }).take(20) + " copy", chain = chain))
        val n = t.channels.size - 1
        for (ci in blocksOf(s, ch)) { val b = s.clips[ci]; t = pasteBlock(t, n, b.start, pattern(s, b.pattern), b.length, b.transpose, b.lane, b.audio).first }
        return moveChannel(t, n, ch + 1 - n)
    }

    /** Channel [ch] without its blocks. */
    fun clearChannel(s: SSong, ch: Int): SSong = prune(s.copy(clips = s.clips.filter { it.ch != ch || ch < 0 }))

    /** What of a channel is copied and pasted. */
    enum class ChannelPart { EFFECTS, INSTRUMENT, ALL }

    /**
     * Channel [ch] takes [part] of [src] (copied from a channel, [ins] its instrument): its effects; its instrument (as a new
     * instrument of this song); or everything — instrument, effects, arpeggiator, volume and pan (not its name or colour).
     */
    fun pasteChannel(s: SSong, ch: Int, src: SChannel, ins: TrackerInstrument?, part: ChannelPart): SSong {
        if (ch !in s.channels.indices) return s
        var t = s
        var i = s.channels[ch].instrument
        if (part != ChannelPart.EFFECTS && ins != null) { val (u, k) = addInstrument(t, ins); if (k >= 0) { t = u; i = k } }
        return updateChannel(t, ch) { c ->
            when (part) {
                ChannelPart.EFFECTS -> c.copy(fx = src.fx)
                ChannelPart.INSTRUMENT -> c.copy(instrument = i)
                ChannelPart.ALL -> c.copy(instrument = i, fx = src.fx, arp = src.arp, volume = src.volume, pan = src.pan)
            }
        }
    }

    // ------------------------------------------------------------------ 0.33.0: effect chains (a channel's or the master's)

    /** A new effect at the end of the chain (or in its first empty slot); a chain holds [TrackerChannel.MAX_FX]. */
    fun fxAdd(list: List<com.kadavra.session.InsertSlot>, kind: com.kadavra.session.InsertKind): List<com.kadavra.session.InsertSlot> {
        if (list.size < TrackerChannel.MAX_FX) return renumber(list + com.kadavra.session.InsertSlot(list.size + 1, kind, mix = 1.0))
        val free = list.indexOfFirst { it.bypass && it.params.isEmpty() }
        if (free < 0) return list
        return list.mapIndexed { k, x -> if (k == free) com.kadavra.session.InsertSlot(k + 1, kind, mix = 1.0) else x }
    }

    fun fxRemove(list: List<com.kadavra.session.InsertSlot>, k: Int): List<com.kadavra.session.InsertSlot> = renumber(list.filterIndexed { i, _ -> i != k })

    fun fxMove(list: List<com.kadavra.session.InsertSlot>, k: Int, d: Int): List<com.kadavra.session.InsertSlot> {
        val to = k + d
        if (k !in list.indices || to !in list.indices) return list
        return renumber(list.toMutableList().also { val x = it.removeAt(k); it.add(to, x) })
    }

    fun fxUpdate(list: List<com.kadavra.session.InsertSlot>, k: Int, f: (com.kadavra.session.InsertSlot) -> com.kadavra.session.InsertSlot) =
        list.mapIndexed { i, x -> if (i == k) f(x) else x }

    private fun renumber(l: List<com.kadavra.session.InsertSlot>) = l.mapIndexed { i, x -> x.copy(id = i + 1) }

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
        param == SLane.VELOCITY -> Triple(0f, 1f, 1f)
        param == SLane.PITCH -> Triple(-12f, 12f, 0f)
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
            val spec = slot?.let { com.kadavra.session.InsertSpecs.spec(it.kind, fp.groupValues[2]) }
            if (slot != null && spec != null) return Triple(spec.min.toFloat(), spec.max.toFloat(), slot.value(spec.id).toFloat())
        }
        return of(param)
    }

    /**
     * The parameters of [slots] that can change while they play, as lanes: the delay's and the reverb's (all), and since
     * 1.16.0 every parameter the modulation layer moves (what can be baked).
     */
    private fun fxParams(slots: List<com.kadavra.session.InsertSlot>): List<String> = slots.withIndex().flatMap { (k, x) ->
        if (x.bypass) emptyList() else listOf(SLane.fxMix(k)) + com.kadavra.session.InsertSpecs.laneTargets(x.kind).map { "fx$k.$it" }
    }

    /**
     * The lanes of one module (0.34.0) of channel [ch] (−1 = the master): "mix" (volume and pan; the master's volume and the
     * tempo), "inst" (the parameters of the channel's layered instrument) or "fx<k>" (that effect's mix and parameters).
     */
    fun moduleParams(s: SSong, ch: Int, module: String): List<String> {
        val all = if (ch < 0) masterParams(s) else params(s, ch)
        return when (module) {
            "mix" -> all.filter { it == SLane.VOLUME || it == SLane.PAN || it == TEMPO || it == SLane.VELOCITY || it == SLane.PITCH }
            "inst" -> all.filter { it.startsWith("inst") }
            // 0.52.0: one instrument module's own parameters ("inst<i>.…")
            else -> all.filter { it.startsWith("$module.") }
        }
    }

    /** What the master's lanes can be: its volume, the tempo, its effects' mix and parameters. */
    fun masterParams(s: SSong): List<String> = listOf(SLane.VOLUME, TEMPO) + fxParams(s.master.fx)

    /** The selected note's own curves, edited by the same editor. */
    const val NOTE_EXPRESSION = "note.expression"
    const val NOTE_BEND = "note.bend"

    /** What a channel's lanes can be: its volume, pan, effects' mix and its layered instruments' parameters. */
    fun params(s: SSong, ch: Int): List<String> {
        val out = mutableListOf(SLane.VOLUME, SLane.PAN, SLane.VELOCITY, SLane.PITCH)
        val c = s.channels.getOrNull(ch)
        out.addAll(fxParams(c?.fx.orEmpty().take(TrackerChannel.MAX_FX)))
        val chIns = c?.instrument ?: -1
        // 0.52.0: a channel's instrument modules, else its 0.33 instrument, else what its notes play
        val links = c?.instrumentLinks.orEmpty().filter { it in s.instruments.indices }
        val used = when {
            links.isNotEmpty() -> links.toSortedSet()
            chIns >= 0 -> sortedSetOf(chIns)
            else -> s.patterns.flatMap { p -> p.notes.filter { it.ch == ch }.map { s.instrumentOf(it) } }.filter { it >= 0 }.toSortedSet()
        }
        for (i in used) {
            val ins = s.instruments.getOrNull(i) ?: continue
            if (!ins.isLayered) continue
            out.add(SLane.instrument(i, "level")); out.add(SLane.instrument(i, "wheel"))
            for (l in ins.layers.indices) for (q in listOf("pitch", "cutoff", "resonance", "level", "pan")) out.add(SLane.instrument(i, "L${l + 1}.$q"))
        }
        return out
    }
}
