package com.kadrava.audio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.session.FrameRange
import com.kadrava.audio.session.TrackModel
import com.kadrava.audio.session.TransportRules
import com.kadrava.audio.waveform.TimelineGrab
import com.kadrava.audio.waveform.WaveGrab
import com.kadrava.audio.waveform.WaveGrammar
import com.kadrava.audio.util.formatPrecise
import com.kadrava.audio.waveform.PeakPyramid
import com.kadrava.audio.waveform.TimelineMath
import com.kadrava.audio.waveform.Viewport
import com.kadrava.audio.session.PeakSource
import com.kadrava.audio.session.TempoMap
import com.kadrava.audio.session.ArrangeMath
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The centre of the workstation: every track's real waveform on one shared time axis (seconds on the ruler, amplitude on the
 * left), the playhead that follows what is heard, the loop band and each track's selected region.
 * One finger pans, two fingers zoom, a tap seeks and selects the row, a long press and drag selects a region.
 * The playhead can be dragged (by its line, or anywhere on the ruler); the start (cyan) and end (pink) markers are dragged by
 * their handles at the bottom. What plays and what "Range: markers" exports lies between the markers.
 */
@Composable
fun TimelinePanel(
    tracks: List<TrackModel>,
    selectedId: Int?,
    sessionRate: Int,
    durationFrames: Long,
    pyramidOf: (Int) -> PeakSource?,
    waveVersion: Int,
    position: State<Long>,
    playing: Boolean,
    loopOn: Boolean,
    markers: FrameRange,
    selectedRegion: Int? = null,
    tempo: TempoMap? = null,
    showGrid: Boolean = false,
    onSelectTrack: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onSelectRange: (Int, Long, Long) -> Unit,
    onMarkers: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    /** Narrowest view in frames (TWILIGHT zooms down to single samples). */
    minSpan: Long = 2048L,
    /** Named markers of the session (TWILIGHT), drawn across the tracks with their names on the ruler. */
    namedMarkers: List<com.kadrava.audio.session.Marker> = emptyList(),
    /** A spectrogram drawn in its track's row instead of the waveform. */
    spectrogram: TimelineImage? = null,
    /** At sample zoom, the samples of the selected track for [start, end) session frames (read off the main thread). */
    samples: (suspend (Long, Long) -> TimelineSamples?)? = null,
    /** Told the visible session range, the lane width and the row height in pixels when they change. */
    onVisible: ((Long, Long, Int, Int) -> Unit)? = null,
    /** Extra keys in the header row (TWILIGHT's view switch, CINDY's tracker, the expand key). */
    headerExtra: (@Composable () -> Unit)? = null,
    /** Tallest a track row may grow (taller when the view is expanded). */
    maxRowDp: Int = 150,
    /** Drawn over the timeline (TWILIGHT's spectrum and before/after map). */
    overlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    /** Automation lanes of the session (F4): each track's gain and pan curves are drawn in its row. */
    automation: List<com.kadrava.audio.session.AutomationLane> = emptyList(),
    /**
     * 0.35.0: audio scrubbing. When the playhead is taken, [onScrubStart] is told where (true: the drag scrubs — the audio
     * follows the finger — and [onScrub] gets every move, [onScrubEnd] where it was let go); false: the playhead only moves.
     */
    onScrubStart: ((Long) -> Boolean)? = null,
    onScrub: ((Long) -> Unit)? = null,
    onScrubEnd: ((Long) -> Unit)? = null,
    /**
     * 0.42.0, the overview: a long press on a region takes it — by its middle it moves, by an edge it resizes — and its
     * edges snap to the other tracks' regions, the playhead and the markers; [onPlaceRegion] gets (track, region, start,
     * end) in session frames when the finger lifts. A long press outside a region still selects a range.
     */
    arrange: Boolean = false,
    onPlaceRegion: ((Int, Int, Long, Long) -> Unit)? = null,
    /**
     * F10.B (0.77.0): the work view's waveform is the editing surface ([WaveGrammar]): a long press selects a region
     * ([onSelectRegion]); the selected region's edges trim it ([onPlaceRegion]), its fade handles set its fades
     * ([onRegionFades]: track, region, fade-in, fade-out in frames of its track), a long press on its body moves it; the
     * time selection's edges move ([onSelectRange]).
     */
    editSurface: Boolean = false,
    onSelectRegion: ((Int?) -> Unit)? = null,
    onRegionFades: ((Int, Int, Long, Long) -> Unit)? = null,
) {
    var viewport by remember { mutableStateOf(Viewport(0, max(durationFrames, minSpan))) }
    var vZoom by remember { mutableFloatStateOf(1f) }
    var canvasW by remember { mutableIntStateOf(1) }
    var canvasH by remember { mutableIntStateOf(1) }
    var drag by remember { mutableStateOf<LongArray?>(null) }
    var pressRegion by remember { mutableStateOf<Int?>(null) }
    var grip by remember { mutableStateOf<RegionGrip?>(null) }
    val arrangeS by rememberUpdatedState(arrange)
    val placeS by rememberUpdatedState(onPlaceRegion)
    var dragTrack by remember { mutableIntStateOf(-1) }
    val dur by rememberUpdatedState(durationFrames)
    val tracksS by rememberUpdatedState(tracks)
    val seekS by rememberUpdatedState(onSeek)
    val selectTrackS by rememberUpdatedState(onSelectTrack)
    val selectRangeS by rememberUpdatedState(onSelectRange)
    val markersS by rememberUpdatedState(markers)
    val playingS by rememberUpdatedState(playing)
    val markersCb by rememberUpdatedState(onMarkers)
    val scrubStartS by rememberUpdatedState(onScrubStart)
    val scrubS by rememberUpdatedState(onScrub)
    val scrubEndS by rememberUpdatedState(onScrubEnd)
    val editS by rememberUpdatedState(editSurface && !arrange)
    val selectRegionS by rememberUpdatedState(onSelectRegion)
    val fadesS by rememberUpdatedState(onRegionFades)
    val selectedIdS by rememberUpdatedState(selectedId)
    val selRegionS by rememberUpdatedState(selectedRegion)
    val namedS by rememberUpdatedState(namedMarkers)
    // F10.B: what a handle drag shows until the finger lifts — the time selection, the region's fades — and the line snapped to
    var liveSel by remember { mutableStateOf<LongArray?>(null) }
    var liveFades by remember { mutableStateOf<LongArray?>(null) }
    var snapAt by remember { mutableStateOf<Long?>(null) }
    // while a marker is dragged it is drawn from here and sent once, when the finger lifts
    var markDrag by remember { mutableStateOf<FrameRange?>(null) }
    // while the playhead is dragged during playback it is drawn here and the transport jumps once, when the finger lifts
    var scrub by remember { mutableStateOf<Long?>(null) }
    val measurer = rememberTextMeasurer()
    val scratch = remember { WaveScratch() }
    val density = LocalDensity.current
    val gutterPx = with(density) { 34.dp.toPx() }
    val rulerPx = with(density) { 22.dp.toPx() }
    val minRowPx = with(density) { 22.dp.toPx() }
    val maxRowPx = with(density) { maxRowDp.dp.toPx() }
    val handlePx = with(density) { 22.dp.toPx() }
    val slopPx = with(density) { WaveGrammar.SLOP_DP.dp.toPx() }
    val fadeBandPx = with(density) { WaveGrammar.FADE_BAND_DP.dp.toPx() }
    val finePx = with(density) { WaveGrammar.FINE_DP.dp.toPx() }
    val snapPx = with(density) { WaveGrammar.SNAP_DP.dp.toPx() }
    LaunchedEffect(durationFrames) { viewport = TimelineMath.whole(durationFrames, minSpan) }
    // at sample zoom the waveform comes from the samples themselves (the peak pyramid stops at 128 frames)
    var shownSamples by remember { mutableStateOf<TimelineSamples?>(null) }
    LaunchedEffect(viewport, waveVersion, selectedId, samples != null) {
        val src = samples
        shownSamples = if (src != null && viewport.span <= SAMPLE_SPAN) { kotlinx.coroutines.delay(40); src(viewport.start, viewport.end) } else null
    }
    LaunchedEffect(viewport, canvasW, canvasH, tracks.size, onVisible != null) {
        val cb = onVisible ?: return@LaunchedEffect
        kotlinx.coroutines.delay(150)
        cb(viewport.start, viewport.end, (canvasW - gutterPx).toInt().coerceAtLeast(1), ((canvasH - rulerPx) / max(1, tracks.size)).coerceIn(minRowPx, maxRowPx).toInt())
    }

    fun waveWidth() = (canvasW - gutterPx).coerceAtLeast(1f)
    fun rowHeight(): Float = ((canvasH - rulerPx) / max(1, tracksS.size)).coerceIn(minRowPx, maxRowPx)
    fun rowAt(y: Float): Int = if (y < rulerPx) -1 else ((y - rulerPx) / rowHeight()).toInt()
    fun xAt(v: Viewport, f: Long, w: Float) = gutterPx + TimelineMath.xOf(v, f, w)

    /** F10.B: where the playhead, markers and (editing) the selected track's selection and selected region are, on screen. */
    fun targets(v: Viewport, w: Float): WaveGrammar.Targets {
        val m = markersS
        val phX = xAt(v, position.value, w).takeIf { it in gutterPx..(gutterPx + w) }
        val base = WaveGrammar.Targets(playheadX = phX, markerStartX = xAt(v, m.start, w), markerEndX = xAt(v, m.end, w))
        if (!editS) return base
        val row = tracksS.indexOfFirst { it.id == selectedIdS }
        val tr = tracksS.getOrNull(row)?.takeIf { it.hasAudio } ?: return base
        val top = rulerPx + row * rowHeight()
        val bottom = top + rowHeight()
        var t = base
        if (tr.hasSelection) t = t.copy(
            selStartX = xAt(v, ArrangeMath.sessionFrame(tr, tr.selStart, sessionRate), w), selEndX = xAt(v, ArrangeMath.sessionFrame(tr, tr.selEnd, sessionRate), w),
            selTop = top, selBottom = bottom)
        val r = selRegionS?.let { tr.region(it) }
        if (r != null) t = t.copy(
            regionX0 = xAt(v, ArrangeMath.sessionFrame(tr, r.offset, sessionRate), w), regionX1 = xAt(v, ArrangeMath.sessionFrame(tr, r.end, sessionRate), w),
            regionTop = top, regionBottom = bottom,
            fadeInX = xAt(v, ArrangeMath.sessionFrame(tr, r.offset + r.fadeIn, sessionRate), w),
            fadeOutX = xAt(v, ArrangeMath.sessionFrame(tr, r.end - r.fadeOut, sessionRate), w))
        return t
    }

    /** The grip on region [hit] of track [tr] (row [row]) taken by [kind] at session frame [f] (overview and work view). */
    fun gripOf(row: Int, tr: TrackModel, hit: com.kadrava.audio.session.Region, kind: ArrangeMath.Grip, f: Long, tol: Long): RegionGrip {
        val a = ArrangeMath.sessionFrame(tr, hit.offset, sessionRate); val b = ArrangeMath.sessionFrame(tr, hit.end, sessionRate)
        val room = com.kadrava.audio.session.RegionEdits.room(hit)
        val toSession = sessionRate.toDouble() / tr.sampleRate
        val m = markersS
        val cands = ArrangeMath.edges(tracksS, sessionRate, tr.id, hit.id) + longArrayOf(position.value, m.start, m.end)
        return RegionGrip(row, tr.id, hit.id, kind, a, b, a - Math.round(room.first * toSession), b + Math.round(room.second * toSession), cands, tol, f, longArrayOf(a, b))
    }

    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TimeReadout(position, sessionRate, durationFrames, Modifier.weight(1f), if (showGrid) tempo else null)
            headerExtra?.invoke()
            AeroButton("Zoom out", { viewport = TimelineMath.zoom(viewport, 0.5, viewport.start + viewport.span / 2, dur, minSpan) }, Modifier.width(36.dp), minHeight = 30.dp) { AeroText("−", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center) }
            AeroButton("Zoom in", { viewport = TimelineMath.zoom(viewport, 2.0, viewport.start + viewport.span / 2, dur, minSpan) }, Modifier.width(36.dp), minHeight = 30.dp) { AeroText("+", weight = FontWeight.Bold, align = androidx.compose.ui.text.style.TextAlign.Center) }
            AeroButton("Fit whole session", { viewport = TimelineMath.whole(dur, minSpan) }, Modifier, minHeight = 30.dp) { AeroText("Fit", size = 11.sp, weight = FontWeight.SemiBold) }
            AeroButton("Vertical zoom out", { vZoom = max(1f, vZoom / 1.5f) }, Modifier.width(42.dp), minHeight = 30.dp) { AeroText("V−", size = 11.sp, weight = FontWeight.Bold) }
            AeroButton("Vertical zoom in", { vZoom = min(16f, vZoom * 1.5f) }, Modifier.width(42.dp), minHeight = 30.dp) { AeroText("V+", size = 11.sp, weight = FontWeight.Bold) }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { canvasW = it.width; canvasH = it.height }
                .semantics { contentDescription = "Timeline with the waveform of every track, the playhead and the start and end markers. Tap: move the playhead. Long press a region: select it, then drag its edges, its fade handles, or long press and drag it. Long press and drag: select a stretch of time" }
                // first, and on the Initial pass: a drag that starts on the playhead or on a marker handle belongs to it, and
                // consuming it keeps pan, tap and long-press selection out of the way
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val w = waveWidth()
                        val v0 = viewport
                        val x = down.position.x
                        if (x < gutterPx) return@awaitEachGesture
                        val m0 = markersS
                        val tg = targets(v0, w)
                        val wg = WaveGrammar.grabAt(x, down.position.y, canvasH.toFloat(), rulerPx, handlePx, slopPx, fadeBandPx, tg)
                        if (wg == WaveGrab.NONE) return@awaitEachGesture
                        down.consume()
                        fun frameAtX(px: Float) = TimelineMath.frameAt(viewport, px - gutterPx, waveWidth())
                        if (wg != WaveGrab.PLAYHEAD && wg != WaveGrab.MARKER_START && wg != WaveGrab.MARKER_END) {
                            // F10.B: an edge of the time selection or of the selected region, or a fade handle
                            val row = tracksS.indexOfFirst { it.id == selectedIdS }
                            val tr = tracksS.getOrNull(row) ?: return@awaitEachGesture
                            val top = rulerPx + row * rowHeight(); val bottom = top + rowHeight()
                            val region = selRegionS?.let { tr.region(it) }
                            val fromF = frameAtX(x)
                            var acc = 0f
                            var lastX = x
                            val sel0 = if (tr.hasSelection) longArrayOf(ArrangeMath.sessionFrame(tr, tr.selStart, sessionRate), ArrangeMath.sessionFrame(tr, tr.selEnd, sessionRate)) else null
                            val edgeF = when (wg) {
                                WaveGrab.SEL_START -> sel0?.get(0); WaveGrab.SEL_END -> sel0?.get(1)
                                WaveGrab.REGION_START -> region?.let { ArrangeMath.sessionFrame(tr, it.offset, sessionRate) }
                                WaveGrab.REGION_END -> region?.let { ArrangeMath.sessionFrame(tr, it.end, sessionRate) }
                                WaveGrab.FADE_IN -> region?.let { ArrangeMath.sessionFrame(tr, it.offset + it.fadeIn, sessionRate) }
                                WaveGrab.FADE_OUT -> region?.let { ArrangeMath.sessionFrame(tr, it.end - it.fadeOut, sessionRate) }
                                else -> null
                            } ?: return@awaitEachGesture
                            // what an edge snaps to: the track's region edges, the playhead, the markers, named markers, the other kind of edge
                            val cands = ArrayList<Long>()
                            for (o in tr.regions) { cands += ArrangeMath.sessionFrame(tr, o.offset, sessionRate); cands += ArrangeMath.sessionFrame(tr, o.end, sessionRate) }
                            cands += position.value; cands += m0.start; cands += m0.end
                            for (k in namedS) cands += k.frame
                            if (sel0 != null && wg != WaveGrab.SEL_START && wg != WaveGrab.SEL_END) { cands += sel0[0]; cands += sel0[1] }
                            val candArr = cands.toLongArray()
                            val tolPx = (snapPx / waveWidth() * viewport.span).toLong()
                            if (wg == WaveGrab.REGION_START || wg == WaveGrab.REGION_END) {
                                grip = gripOf(row, tr, region!!, if (wg == WaveGrab.REGION_START) ArrangeMath.Grip.START else ArrangeMath.Grip.END, edgeF, tolPx)
                            }
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) { ch.consume(); break }
                                ch.consume()
                                // fine: the finger moved above or below the row
                                val away = max(0f, max(top - ch.position.y, ch.position.y - bottom))
                                val k = WaveGrammar.fineFactor(away, finePx)
                                acc += (ch.position.x - lastX) * k
                                lastX = ch.position.x
                                val f = edgeF + (frameAtX(x + acc) - fromF)
                                val tol = if (k < 1f) 0L else tolPx
                                when (wg) {
                                    WaveGrab.SEL_START, WaveGrab.SEL_END -> {
                                        val sf = WaveGrammar.snap(f, candArr, tol)
                                        snapAt = sf.takeIf { tol > 0 && it != f }
                                        liveSel = WaveGrammar.selEdge(wg == WaveGrab.SEL_START, sel0!![0], sel0[1], sf, max(1L, sessionRate / 100L), dur)
                                    }
                                    WaveGrab.REGION_START, WaveGrab.REGION_END -> grip?.let { g ->
                                        grip = g.copy(tol = tol, cur = ArrangeMath.drag(g.kind, g.s0, g.e0, f - edgeF, g.cands, tol, g.lo, g.hi, maxOf(1L, sessionRate / 100L)))
                                    }
                                    WaveGrab.FADE_IN, WaveGrab.FADE_OUT -> region?.let { r ->
                                        val tf = ArrangeMath.trackFrame(tr, f, sessionRate)
                                        liveFades = WaveGrammar.fades(wg == WaveGrab.FADE_IN, r.offset, r.end, r.fadeIn, r.fadeOut, tf)
                                    }
                                    else -> Unit
                                }
                            }
                            // the finger lifted: the edit is made once, as one undoable step
                            liveSel?.let { sel -> selectRangeS(tr.id, sel[0], sel[1]) }
                            grip?.let { g -> if (g.cur[0] != g.s0 || g.cur[1] != g.e0) placeS?.invoke(g.trackId, g.regionId, g.cur[0], g.cur[1]) }
                            liveFades?.let { fd -> region?.let { r -> if (fd[0] != r.fadeIn || fd[1] != r.fadeOut) fadesS?.invoke(tr.id, r.id, fd[0], fd[1]) } }
                            liveSel = null; liveFades = null; grip = null; snapAt = null
                            return@awaitEachGesture
                        }
                        val grab = when (wg) { WaveGrab.MARKER_START -> TimelineGrab.START; WaveGrab.MARKER_END -> TimelineGrab.END; else -> TimelineGrab.PLAYHEAD }
                        // the playhead taken: it scrubs (the audio follows the finger) when scrubbing is on
                        var scrubbing = false
                        var lastScrub = 0L
                        if (grab == TimelineGrab.PLAYHEAD) {
                            val m = markersS
                            val g = frameAtX(x).coerceIn(m.start, max(m.start, m.end))
                            scrubbing = scrubStartS?.invoke(g) == true
                            lastScrub = g
                        }
                        fun moveTo(px: Float) {
                            val f = frameAtX(px)
                            when (grab) {
                                // the playhead never leaves the markers: outside them nothing plays
                                TimelineGrab.PLAYHEAD -> {
                                    val m = markDrag ?: markersS; val g = f.coerceIn(m.start, max(m.start, m.end))
                                    if (scrubbing) { lastScrub = g; scrubS?.invoke(g) } else if (playingS) scrub = g else seekS(g)
                                }
                                TimelineGrab.START -> markDrag = TransportRules.dragMarker(markDrag ?: m0, true, f, dur, MARKER_GAP)
                                TimelineGrab.END -> markDrag = TransportRules.dragMarker(markDrag ?: m0, false, f, dur, MARKER_GAP)
                                TimelineGrab.NONE -> Unit
                            }
                        }
                        if (grab == TimelineGrab.PLAYHEAD) moveTo(x)
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) { ch.consume(); break }
                            ch.consume()
                            moveTo(ch.position.x)
                        }
                        if (scrubbing) scrubEndS?.invoke(lastScrub)
                        scrub?.let { seekS(it) }
                        scrub = null
                        markDrag?.let { markersCb(it.start, it.end) }
                        markDrag = null
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val w = waveWidth()
                        val anchor = TimelineMath.frameAt(viewport, centroid.x - gutterPx, w)
                        var v = TimelineMath.zoom(viewport, zoom.toDouble(), anchor, dur, minSpan)
                        v = TimelineMath.pan(v, (-pan.x / w * v.span).toLong(), dur, minSpan)
                        viewport = v
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { o ->
                        // F10.B: a tap outside the selected region lets go of it (checked before the track may change)
                        if (editS && selRegionS != null && !WaveGrammar.onRegionBody(o.x, o.y, targets(viewport, waveWidth()))) selectRegionS?.invoke(null)
                        tracksS.getOrNull(rowAt(o.y))?.let { selectTrackS(it.id) }
                        seekS(TimelineMath.frameAt(viewport, o.x - gutterPx, waveWidth()))
                    })
                }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { o ->
                            val f = TimelineMath.frameAt(viewport, o.x - gutterPx, waveWidth())
                            // 0.42.0: in the overview a region under the finger is taken (moved or resized)
                            val row = rowAt(o.y)
                            val tr = tracksS.getOrNull(row)
                            pressRegion = null
                            if (editS && tr != null && tr.hasAudio) {
                                val tol = (slopPx / waveWidth() * viewport.span).toLong()
                                // F10.B: a long press on the selected region's body takes it to move it
                                val selR = selRegionS?.let { tr.region(it) }
                                if (tr.id == selectedIdS && selR != null && placeS != null && WaveGrammar.onRegionBody(o.x, o.y, targets(viewport, waveWidth()))) {
                                    grip = gripOf(row, tr, selR, ArrangeMath.Grip.MOVE, f, tol)
                                    return@detectDragGesturesAfterLongPress
                                }
                                // otherwise it may select the region under it (if the finger lifts without moving)
                                pressRegion = com.kadrava.audio.session.RegionEdits.regionAt(tr, ArrangeMath.trackFrame(tr, f, sessionRate))?.id
                            }
                            if (arrangeS && placeS != null && tr != null && tr.hasAudio) {
                                val tol = (slopPx / waveWidth() * viewport.span).toLong()
                                val hit = tr.regions.lastOrNull { r ->
                                    val a = ArrangeMath.sessionFrame(tr, r.offset, sessionRate); val b = ArrangeMath.sessionFrame(tr, r.end, sessionRate)
                                    f >= a - tol && f < b + tol
                                }
                                if (hit != null) {
                                    val a = ArrangeMath.sessionFrame(tr, hit.offset, sessionRate); val b = ArrangeMath.sessionFrame(tr, hit.end, sessionRate)
                                    val kind = when {
                                        b - a > 3 * tol && abs(f - a) <= tol -> ArrangeMath.Grip.START
                                        b - a > 3 * tol && abs(f - b) <= tol -> ArrangeMath.Grip.END
                                        else -> ArrangeMath.Grip.MOVE
                                    }
                                    grip = gripOf(row, tr, hit, kind, f, tol)
                                    selectTrackS(tr.id)
                                    return@detectDragGesturesAfterLongPress
                                }
                            }
                            drag = longArrayOf(f, f)
                            dragTrack = rowAt(o.y).coerceIn(0, max(0, tracksS.size - 1))
                            tracksS.getOrNull(dragTrack)?.let { selectTrackS(it.id) }
                        },
                        onDrag = { change, _ ->
                            grip?.let { g ->
                                val f = TimelineMath.frameAt(viewport, change.position.x - gutterPx, waveWidth())
                                grip = g.copy(cur = ArrangeMath.drag(g.kind, g.s0, g.e0, f - g.from, g.cands, g.tol, g.lo, g.hi, maxOf(1L, sessionRate / 100L)))
                                return@detectDragGesturesAfterLongPress
                            }
                            val a = drag?.get(0) ?: return@detectDragGesturesAfterLongPress
                            drag = longArrayOf(a, TimelineMath.frameAt(viewport, change.position.x - gutterPx, waveWidth()))
                        },
                        onDragEnd = {
                            grip?.let { g ->
                                if (g.cur[0] != g.s0 || g.cur[1] != g.e0) placeS?.invoke(g.trackId, g.regionId, g.cur[0], g.cur[1])
                                grip = null
                                return@detectDragGesturesAfterLongPress
                            }
                            val d = drag
                            val t = tracksS.getOrNull(dragTrack)
                            if (d != null && t != null) {
                                val a = min(d[0], d[1]); val b = max(d[0], d[1])
                                if (b - a < viewport.span / 150) {
                                    selectRangeS(t.id, 0, 0)
                                    // F10.B: a long press that did not move selects the region under it
                                    if (editS) selectRegionS?.invoke(pressRegion)
                                } else {
                                    selectRangeS(t.id, a, b)
                                    if (editS && selRegionS != null) selectRegionS?.invoke(null)
                                }
                            }
                            drag = null; pressRegion = null
                        },
                        onDragCancel = { drag = null; grip = null },
                    )
                }
        ) {
            // own layer (graphicsLayer): the shared light's redraws elsewhere never re-record it.
            // waveforms, ruler, selections: redrawn only when the view, the tracks or a drag change (never per playback frame)
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) {
                drawTimeline(
                    measurer, scratch, tracks, selectedId, sessionRate, viewport, vZoom, pyramidOf, waveVersion,
                    drag, dragTrack, gutterPx, rulerPx, minRowPx, maxRowPx, selectedRegion, if (showGrid) tempo else null,
                    spectrogram, shownSamples, namedMarkers, automation, tempo?.framesPerBeat ?: sessionRate * 0.5,
                    liveSel, liveFades,
                )
            }
            // F10.B: the handles of the selected region (edges, fades) and of the time selection, and the line an edge snapped to
            if (editS) Canvas(Modifier.fillMaxSize()) {
                val w = waveWidth()
                val tg = targets(viewport, w)
                val gw = 4.dp.toPx(); val gh = min(28.dp.toPx(), (tg.regionBottom - tg.regionTop).takeIf { it > 0f } ?: 28.dp.toPx())
                fun handle(x: Float, top: Float, bottom: Float, c: Color) {
                    if (x < gutterPx - 1f || x > gutterPx + w + 1f) return
                    val cy = (top + bottom) / 2
                    drawRoundRect(c, Offset(x - gw / 2, cy - gh / 2), androidx.compose.ui.geometry.Size(gw, gh), androidx.compose.ui.geometry.CornerRadius(gw / 2))
                }
                if (grip == null && tg.regionX0 != null) {
                    handle(tg.regionX0, tg.regionTop, tg.regionBottom, MarkerStart)
                    handle(tg.regionX1!!, tg.regionTop, tg.regionBottom, MarkerStart)
                    val fy = tg.regionTop + 12.dp.toPx()
                    val fr = 6.dp.toPx()
                    val tr = tracksS.firstOrNull { it.id == selectedIdS }
                    val fdIn = liveFades?.let { tr?.let { t -> selRegionS?.let { id -> t.region(id) } }?.let { r -> xAt(viewport, ArrangeMath.sessionFrame(tr, r.offset + it[0], sessionRate), w) } } ?: tg.fadeInX!!
                    val fdOut = liveFades?.let { tr?.let { t -> selRegionS?.let { id -> t.region(id) } }?.let { r -> xAt(viewport, ArrangeMath.sessionFrame(tr, r.end - it[1], sessionRate), w) } } ?: tg.fadeOutX!!
                    for (fx in listOf(fdIn, fdOut)) if (fx in gutterPx..(gutterPx + w)) {
                        drawCircle(Aero.Warn.copy(alpha = 0.9f), fr, Offset(fx, fy))
                        drawCircle(Color.Black.copy(alpha = 0.55f), fr * 0.45f, Offset(fx, fy))
                    }
                }
                val ls = liveSel
                if (ls != null) {
                    handle(xAt(viewport, ls[0], w), tg.selTop, tg.selBottom, Aero.SelectionEdge)
                    handle(xAt(viewport, ls[1], w), tg.selTop, tg.selBottom, Aero.SelectionEdge)
                } else if (tg.selStartX != null) {
                    handle(tg.selStartX, tg.selTop, tg.selBottom, Aero.SelectionEdge)
                    handle(tg.selEndX!!, tg.selTop, tg.selBottom, Aero.SelectionEdge)
                }
                snapAt?.let { sf -> val xs = xAt(viewport, sf, w); drawLine(Color(0xAAFFC857), Offset(xs, rulerPx), Offset(xs, size.height), 1.dp.toPx()) }
            }
            // loop band and playhead: the only layer that follows the position
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) {
                drawTransportOverlay(measurer, viewport, scrub ?: position.value, loopOn, markDrag ?: markers, durationFrames, gutterPx, rulerPx, handlePx)
            }
            // 0.42.0: the region being moved or resized, where it will land (its old place stays drawn until the finger lifts)
            grip?.let { g ->
                Canvas(Modifier.fillMaxSize()) {
                    val w = waveWidth()
                    val rh = rowHeight()
                    val top = rulerPx + g.row * rh
                    val x0 = gutterPx + TimelineMath.xOf(viewport, g.cur[0], w)
                    val x1 = gutterPx + TimelineMath.xOf(viewport, g.cur[1], w)
                    drawRect(Color(0x30FFFFFF), Offset(x0, top + 2f), androidx.compose.ui.geometry.Size(max(2f, x1 - x0), rh - 4f))
                    drawRect(Color(0xE6FFFFFF), Offset(x0, top + 2f), androidx.compose.ui.geometry.Size(max(2f, x1 - x0), rh - 4f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                    val edgeX = when (g.kind) { ArrangeMath.Grip.START -> x0; ArrangeMath.Grip.END -> x1; ArrangeMath.Grip.MOVE -> -1f }
                    if (edgeX >= 0f) drawLine(Color(0xFFFFC857), Offset(edgeX, rulerPx), Offset(edgeX, size.height), 2f)
                    // the line it snapped to, across every track
                    for (c in g.cands) if (c == g.cur[0] || c == g.cur[1]) {
                        val xc = gutterPx + TimelineMath.xOf(viewport, c, w)
                        drawLine(Color(0xAAFFC857), Offset(xc, rulerPx), Offset(xc, size.height), 1f)
                    }
                }
            }
            overlay?.invoke(this)
        }
    }
}

/** 0.42.0: a region held by the finger in the overview: how (move or an edge), where it was and where it is now (session frames). */
private data class RegionGrip(
    val row: Int, val trackId: Int, val regionId: Int, val kind: ArrangeMath.Grip,
    val s0: Long, val e0: Long, val lo: Long, val hi: Long, val cands: LongArray, val tol: Long, val from: Long, val cur: LongArray,
)

@Composable
private fun TimeReadout(position: State<Long>, rate: Int, duration: Long, modifier: Modifier = Modifier, tempo: TempoMap? = null) {
    val bars = tempo?.let { "  ·  bar ${it.barBeat(position.value)}" } ?: ""
    AeroText("${formatPrecise(position.value.toDouble() / rate)} / ${formatPrecise(duration.toDouble() / rate)}$bars", modifier, size = 12.sp, color = Aero.Text, weight = FontWeight.Medium)
}

/** Buffers and the Path of the waveform pass, reused on every draw instead of allocated. */
private class WaveScratch {
    var buf = FloatArray(0)
    var mins = FloatArray(0)
    var maxs = FloatArray(0)
    val path = Path()
    fun ensure(cols: Int) {
        if (buf.size < cols * 2) buf = FloatArray(cols * 2)
        if (mins.size < cols) { mins = FloatArray(cols); maxs = FloatArray(cols) }
    }
}

private val SmallStyle = TextStyle(fontFamily = Aero.sans, fontSize = 9.sp, color = Aero.TextDim)
private val NameStyle = TextStyle(fontFamily = Aero.sans, fontSize = 10.sp, color = Aero.TrackName, fontWeight = FontWeight.SemiBold)
private val NameDimStyle = NameStyle.copy(color = Aero.TrackNameDim)

/**
 * drawText never asked for a negative layout size: without an explicit size Compose lays the text out in
 * (canvas width - x) by (canvas height - y), so a label that starts at or beyond the canvas edge (a ruler mark at the right
 * end, a row label on a row cut off at the bottom) crashed with "maxWidth(-7)". Such a label is simply not drawn.
 */
private fun DrawScope.drawLabel(m: TextMeasurer, text: String, x: Float, y: Float, style: TextStyle, translate: Boolean = true) {
    if (!TimelineMath.labelFits(x, y, size.width, size.height)) return
    // 1.5.8: in the chosen language ("empty", "Sapphire — nothing exported yet"); a track's name stays as it was written
    drawText(m, if (translate) Lang.t(text) else text, Offset(x, y), style)
}

/** The dB scale's numbers: tabular figures, so that a column of them lines up digit under digit. */
private val DbStyle = SmallStyle.copy(fontFeatureSettings = "tnum")

/**
 * 1.5.8: a dB number at the line [y]: right-aligned against the gutter's edge ([right]) and centred on the line by its own
 * measured height (it sat a little below, and the column was ragged on the left: "0" against "−12"), kept inside its lane
 * ([top], [height]) where the line is the lane's edge.
 */
private fun DrawScope.drawDbLabel(m: TextMeasurer, text: String, right: Float, y: Float, top: Float, height: Float) {
    val lay = m.measure(text, DbStyle)
    val x = right - lay.size.width
    val ty = TimelineMath.labelTop(y, lay.size.height.toFloat(), top, height)
    if (x < 0f || !TimelineMath.labelFits(x, ty, size.width, size.height)) return
    drawText(lay, topLeft = Offset(x, ty))
}

private fun DrawScope.drawTimeline(
    m: TextMeasurer, scratch: WaveScratch, tracks: List<TrackModel>, selectedId: Int?, rate: Int, v: Viewport, vZoom: Float,
    pyramidOf: (Int) -> PeakSource?, @Suppress("UNUSED_PARAMETER") version: Int,
    drag: LongArray?, dragTrack: Int,
    gutter: Float, ruler: Float, minRow: Float, maxRow: Float,
    selectedRegion: Int?, grid: TempoMap?,
    image: TimelineImage? = null, smp: TimelineSamples? = null, named: List<com.kadrava.audio.session.Marker> = emptyList(),
    automation: List<com.kadrava.audio.session.AutomationLane> = emptyList(),
    framesPerBeat: Double = rate * 0.5,
    /** F10.B: the selected track's time selection while one of its edges is dragged (session frames). */
    liveSel: LongArray? = null,
    /** F10.B: the selected region's fades while a fade handle is dragged (frames of its track). */
    liveFades: LongArray? = null,
) {
    val w = size.width - gutter
    val h = size.height
    if (w <= 1f) return
    val rows = max(1, tracks.size)
    val rowH = ((h - ruler) / rows).coerceIn(minRow, maxRow)
    val small = SmallStyle
    val px = 1.dp.toPx()

    // ruler; the unit of the gridline labels sits above them
    drawRect(Color(0x0DFFFFFF), Offset(gutter, 0f), Size(w, ruler))
    // 1.5.8: the unit right-aligned over its column of numbers, centred in the ruler's height
    drawDbLabel(m, "dB", gutter - 4.dp.toPx(), ruler / 2f, 0f, ruler)
    if (grid == null) {
        for (t in TimelineMath.ticks(v, rate, w)) {
            val x = gutter + TimelineMath.xOf(v, t.frame, w)
            val len = if (t.major) 9.dp.toPx() else 4.dp.toPx()
            drawLine(Color(0x66FFFFFF), Offset(x, ruler - len), Offset(x, ruler), px)
            if (t.label != null) {
                drawLabel(m, t.label, x + 3.dp.toPx(), 1.dp.toPx(), small)
            }
        }
    } else {
        // the beat grid (F2.6): bars numbered on the ruler, beats as faint lines across the tracks
        val minFrames = v.span.toDouble() / w * 6.dp.toPx()
        var lastLabelX = -1e9f
        for (g in grid.gridLines(v.start, v.end, minFrames)) {
            val x = gutter + TimelineMath.xOf(v, g.frame, w)
            drawLine(if (g.bar) Color(0x33FFFFFF) else Color(0x14FFFFFF), Offset(x, if (g.bar) 0f else ruler - 4.dp.toPx()), Offset(x, h), px)
            if (g.bar && x - lastLabelX > 28.dp.toPx()) { drawLabel(m, "${g.barNumber}", x + 3.dp.toPx(), 1.dp.toPx(), small); lastLabelX = x }
        }
    }

    tracks.forEachIndexed { i, t ->
        val top = ruler + i * rowH
        if (top + 4f > h) return@forEachIndexed
        val sel = t.id == selectedId
        // neutral waveform ink: the selected row at full strength, the others a step quieter
        val color = if (sel) Aero.Wave.copy(alpha = 0.95f) else Aero.Wave.copy(alpha = 0.58f)
        drawRoundRect(if (sel) Color(0x14FFFFFF) else Color(0x08FFFFFF), Offset(gutter, top + 1f), Size(w, rowH - 2f), CornerRadius(8.dp.toPx()))
        if (sel) drawRoundRect(Color(0x47FFFFFF), Offset(gutter, top + 1f), Size(w, rowH - 2f), CornerRadius(8.dp.toPx()), style = Stroke(px))
        val pyr = pyramidOf(t.id)
        val img = image?.takeIf { it.trackId == t.id && t.hasAudio }
        val sm = smp?.takeIf { it.trackId == t.id && t.hasAudio }
        if (img != null) clipRect(gutter, top + 1f, gutter + w, top + rowH - 1f) {
            val x0 = gutter + TimelineMath.xOf(v, img.start, w)
            val x1 = gutter + TimelineMath.xOf(v, img.end, w)
            drawImage(img.image, srcOffset = IntOffset(0, 0), srcSize = IntSize(img.image.width, img.image.height),
                dstOffset = IntOffset(x0.toInt(), (top + 1f).toInt()), dstSize = IntSize(max(1, (x1 - x0).toInt()), max(1, (rowH - 2f).toInt())))
        }
        else if (sm != null) drawSamples(sm, v, vZoom, w, gutter, top, rowH, color, px)
        else if (pyr != null && t.hasAudio) drawWave(pyr, scratch, t, v, rate, vZoom, w, gutter, top, rowH, color)
        else if (t.instrument?.song != null) drawLabel(m, "Sapphire — nothing exported yet", gutter + 8.dp.toPx(), top + rowH / 2 - 6.dp.toPx(), small)
        else if (t.instrument != null) drawNotes(m, t.instrument, v, w, gutter, top, rowH, px, sel, small, framesPerBeat)
        else drawLabel(m, "empty", gutter + 8.dp.toPx(), top + rowH / 2 - 6.dp.toPx(), small)
        if (t.hasAudio) drawRegions(t, sel, if (sel) selectedRegion else null, v, rate, w, gutter, top, rowH, px, if (sel) liveFades else null)
        if (sel && rowH >= 48.dp.toPx()) {
            // dB gridlines per lane (stereo rows have two), spaced so the labels never overlap, whatever V+ does
            val lanes = if (pyr != null && pyr.channels == 2 && rowH >= 56.dp.toPx()) 2 else 1
            val laneH = rowH / lanes
            for (lane in 0 until lanes) {
                val laneTop = top + lane * laneH
                for ((amp, label) in TimelineMath.dbTicks(vZoom, laneH, 12.dp.toPx())) {
                    val y = laneTop + TimelineMath.yOf(amp, laneH, vZoom)
                    drawLine(Color(0x14FFFFFF), Offset(gutter, y), Offset(gutter + w, y), px)
                    drawDbLabel(m, label, gutter - 4.dp.toPx(), y, laneTop, laneH)
                }
            }
        }
        if (automation.isNotEmpty()) {
            // gain (0..2 bottom to top, unity in the middle) and pan (left at the top) as thin lines over the row
            automation.firstOrNull { it.target == com.kadrava.audio.session.AutoTarget.trackGain(t.id) }?.let { l ->
                drawLane(l, v, w, gutter, top, rowH, px, AutoGain, sel) { g -> (1.0 - (g / 2.0).coerceIn(0.0, 1.0)).toFloat() }
            }
            automation.firstOrNull { it.target == com.kadrava.audio.session.AutoTarget.trackPan(t.id) }?.let { l ->
                drawLane(l, v, w, gutter, top, rowH, px, AutoPan, sel) { p -> ((p.coerceIn(-1.0, 1.0) + 1.0) / 2.0).toFloat() }
            }
        }
        drawLabel(m, "${t.id} ${t.name}", gutter + 6.dp.toPx(), top + 3.dp.toPx(), if (sel) NameStyle else NameDimStyle, translate = false)
        val ls = if (sel) liveSel else null
        if (t.hasSelection || ls != null) {
            val a = ls?.get(0) ?: (t.offsetFrames + t.selStart * rate / max(1, t.sampleRate))
            val b = ls?.get(1) ?: (t.offsetFrames + t.selEnd * rate / max(1, t.sampleRate))
            val x0 = gutter + TimelineMath.xOf(v, a, w).coerceIn(0f, w)
            val x1 = gutter + TimelineMath.xOf(v, b, w).coerceIn(0f, w)
            if (x1 > x0) {
                drawRect(Aero.SelectionFill, Offset(x0, top + 1f), Size(x1 - x0, rowH - 2f))
                drawLine(Aero.SelectionEdge, Offset(x0, top + 1f), Offset(x0, top + rowH - 1f), px)
                drawLine(Aero.SelectionEdge, Offset(x1, top + 1f), Offset(x1, top + rowH - 1f), px)
            }
        }
        if (drag != null && i == dragTrack) {
            val x0 = gutter + TimelineMath.xOf(v, min(drag[0], drag[1]), w).coerceIn(0f, w)
            val x1 = gutter + TimelineMath.xOf(v, max(drag[0], drag[1]), w).coerceIn(0f, w)
            drawRect(Color(0x3DFFFFFF), Offset(x0, top + 1f), Size(max(1f, x1 - x0), rowH - 2f))
        }
    }
    if (named.isNotEmpty()) drawNamedMarkers(m, named, v, w, gutter, ruler, px)
}

/**
 * An instrument track's row (CINDY, F5.6): its recorded notes as bars, low notes at the bottom; without notes, what the
 * track is.
 */
private fun DrawScope.drawNotes(
    m: androidx.compose.ui.text.TextMeasurer, ins: com.kadrava.audio.cindy.InstrumentModel, v: Viewport, w: Float, gutter: Float, top: Float, rowH: Float,
    px: Float, sel: Boolean, style: androidx.compose.ui.text.TextStyle, framesPerBeat: Double,
) {
    ins.song?.let { song -> drawClips(m, song, v, w, gutter, top, rowH, px, sel, style, framesPerBeat); return }
    ins.tracker?.let { song -> drawSong(m, song, v, w, gutter, top, rowH, px, sel, style, framesPerBeat); return }
    val ev = ins.notes
    if (ev.isEmpty()) {
        drawLabel(m, "instrument: ${ins.patch.name} — play it from KEYS or MIDI", gutter + 8f * px, top + rowH / 2 - 6f * px, style)
        return
    }
    var lo = 127; var hi = 0
    for (e in ev) if (e.velocity > 0f) { if (e.note < lo) lo = e.note; if (e.note > hi) hi = e.note }
    if (hi < lo) return
    val span = (hi - lo + 1).coerceAtLeast(12)
    val noteH = ((rowH - 22f * px) / span).coerceIn(1.5f * px, 6f * px)
    val c = AutoGain.copy(alpha = if (sel) 0.85f else 0.45f)
    val open = HashMap<Int, Long>()
    clipRect(gutter, top + 1f, gutter + w, top + rowH - 1f) {
        fun bar(note: Int, a: Long, b: Long) {
            val x0 = gutter + TimelineMath.xOf(v, a, w); val x1 = gutter + TimelineMath.xOf(v, b, w)
            if (x1 < gutter || x0 > gutter + w) return
            val y = top + rowH - 4f * px - (note - lo + 1) * noteH
            drawRect(c, Offset(x0, y), Size(max(px, x1 - x0), noteH * 0.8f))
        }
        for (e in ev) {
            if (e.velocity > 0f) { open[e.note]?.let { bar(e.note, it, e.frame) }; open[e.note] = e.frame }
            else open.remove(e.note)?.let { bar(e.note, it, e.frame) }
        }
        for ((n, a) in open) bar(n, a, a + (v.end - v.start) / 50)
    }
}

/** A tracker song in its track's row: one block per pattern played, with its number, at the song's tempo. */
private fun DrawScope.drawSong(
    m: androidx.compose.ui.text.TextMeasurer, song: com.kadrava.audio.cindy.TrackerSong, v: Viewport, w: Float, gutter: Float, top: Float, rowH: Float,
    px: Float, sel: Boolean, style: androidx.compose.ui.text.TextStyle, framesPerBeat: Double,
) {
    val (pats, rows, _) = song.flow
    if (pats.isEmpty()) { drawLabel(m, "tracker song — empty", gutter + 8f * px, top + rowH / 2 - 6f * px, style); return }
    val fpr = framesPerBeat / song.lpb.coerceAtLeast(1)
    val c = AutoGain.copy(alpha = if (sel) 0.30f else 0.16f)
    clipRect(gutter, top + 1f, gutter + w, top + rowH - 1f) {
        var i = 0
        while (i < pats.size) {
            // one block per pass through a pattern (a new block where the pattern changes or starts again)
            var j = i + 1
            while (j < pats.size && pats[j] == pats[i] && rows[j] == rows[j - 1] + 1) j++
            val x0 = gutter + TimelineMath.xOf(v, (i * fpr).toLong(), w)
            val x1 = gutter + TimelineMath.xOf(v, (j * fpr).toLong(), w)
            if (x1 >= gutter && x0 <= gutter + w) {
                drawRect(c, Offset(x0 + px, top + 18f * px), Size(max(px, x1 - x0 - 2 * px), rowH - 22f * px))
                if (x1 - x0 > 26f * px) drawLabel(m, "P%02d".format(pats[i]), x0 + 4f * px, top + 20f * px, style)
            }
            i = j
        }
    }
}

/** A Sapphire song (0.32.0): its clips as blocks with their pattern's name, and the notes inside as thin lines. */
private fun DrawScope.drawClips(
    m: androidx.compose.ui.text.TextMeasurer, song: com.kadrava.audio.cindy.SSong, v: Viewport, w: Float, gutter: Float, top: Float, rowH: Float,
    px: Float, sel: Boolean, style: androidx.compose.ui.text.TextStyle, framesPerBeat: Double,
) {
    if (song.clips.isEmpty()) { drawLabel(m, "Sapphire song — no clips placed", gutter + 8f * px, top + rowH / 2 - 6f * px, style); return }
    val c = AutoGain.copy(alpha = if (sel) 0.28f else 0.15f)
    val ink = AutoGain.copy(alpha = if (sel) 0.8f else 0.45f)
    val f = framesPerBeat / song.ppq
    clipRect(gutter, top + 1f, gutter + w, top + rowH - 1f) {
        for (clip in song.clips) {
            val len = song.clipLength(clip)
            val x0 = gutter + TimelineMath.xOf(v, (clip.start * f).toLong(), w)
            val x1 = gutter + TimelineMath.xOf(v, ((clip.start + len) * f).toLong(), w)
            if (x1 < gutter || x0 > gutter + w) continue
            val y0 = top + 18f * px; val h = rowH - 22f * px
            drawRect(c, Offset(x0 + px, y0), Size(max(px, x1 - x0 - 2 * px), h))
            val pat = song.patterns.getOrNull(clip.pattern) ?: continue
            val plen = if (pat.length > 0) pat.length else len
            if (x1 - x0 > 2 * px && pat.notes.size <= 4000) {
                val lo = pat.notes.minOfOrNull { it.pitch } ?: 0; val hi = pat.notes.maxOfOrNull { it.pitch } ?: 127
                var rep = 0L
                while (rep * plen < len) {
                    for (n in pat.notes) {
                        val a = clip.start + rep * plen + n.start
                        if (a >= clip.start + len) continue
                        val nx0 = gutter + TimelineMath.xOf(v, (a * f).toLong(), w)
                        val nx1 = gutter + TimelineMath.xOf(v, ((a + n.length) * f).toLong(), w)
                        val y = y0 + h - 2f * px - (n.pitch - lo).toFloat() / maxOf(1, hi - lo) * (h - 4f * px)
                        drawLine(ink, Offset(nx0, y), Offset(max(nx0 + px, min(nx1, x1)), y), 1.5f * px)
                    }
                    rep++
                }
            }
            if (x1 - x0 > 40f * px) drawLabel(m, pat.name, x0 + 4f * px, top + 20f * px, style)
        }
    }
}

private val AutoGain = Color(0xFF7CF0B0)
private val AutoPan = Color(0xFF8FC8FF)

/** One automation lane in a track's row: [yOf] maps a value to 0 (top) .. 1 (bottom); points as small dots. */
private fun DrawScope.drawLane(
    l: com.kadrava.audio.session.AutomationLane, v: Viewport, w: Float, gutter: Float, top: Float, rowH: Float, px: Float, color: Color, sel: Boolean,
    yOf: (Double) -> Float,
) {
    val pts = l.points
    if (pts.isEmpty()) return
    val off = l.mode == com.kadrava.audio.session.AutoMode.OFF
    val c = color.copy(alpha = if (off) 0.25f else if (sel) 0.9f else 0.5f)
    val y = { value: Double -> top + 2f + yOf(value) * (rowH - 4f) }
    clipRect(gutter, top + 1f, gutter + w, top + rowH - 1f) {
        var px0 = gutter
        var py0 = y(pts.first().value)
        for (p in pts) {
            val x = gutter + TimelineMath.xOf(v, p.frame, w)
            val yy = y(p.value)
            if (x >= gutter - w && px0 <= gutter + 2 * w) drawLine(c, Offset(px0, py0), Offset(x, yy), 1.5f * px)
            if (sel && x >= gutter && x <= gutter + w && pts.size <= 400) drawCircle(c, 2.5f * px, Offset(x, yy))
            px0 = x; py0 = yy
        }
        drawLine(c, Offset(px0, py0), Offset(gutter + w, py0), 1.5f * px)
    }
}

/** Named session markers (TWILIGHT): a thin amber line across the tracks and the name on the ruler. */
private fun DrawScope.drawNamedMarkers(m: TextMeasurer, named: List<com.kadrava.audio.session.Marker>, v: Viewport, w: Float, gutter: Float, ruler: Float, px: Float) {
    var lastX = -1e9f
    for (mk in named) {
        if (mk.frame < v.start || mk.frame > v.end) continue
        val x = gutter + TimelineMath.xOf(v, mk.frame, w)
        drawLine(NamedMarker.copy(alpha = 0.7f), Offset(x, ruler * 0.4f), Offset(x, size.height), px)
        if (x - lastX > 36.dp.toPx()) { drawLabel(m, mk.name, x + 2.dp.toPx(), ruler * 0.45f, SmallStyle.copy(color = NamedMarker)); lastX = x }
    }
}

/** The samples themselves at sample zoom: a line per channel lane, dots once samples are far apart. */
private fun DrawScope.drawSamples(s: TimelineSamples, v: Viewport, vZoom: Float, w: Float, gutter: Float, top: Float, rowH: Float, color: Color, px: Float) {
    val ch = max(1, s.channels)
    val laneH = rowH / ch
    val n = s.data.size / ch
    if (n == 0) return
    val dotGap = w / max(1L, v.span) * s.sessionPerSample.toFloat()
    clipRect(gutter, top, gutter + w, top + rowH) {
        for (c in 0 until ch) {
            val mid = top + laneH * (c + 0.5f)
            drawLine(Color(0x1FFFFFFF), Offset(gutter, mid), Offset(gutter + w, mid), px)
            val path = Path()
            for (i in 0 until n) {
                val f = s.firstSession + i * s.sessionPerSample
                val x = gutter + ((f - v.start) / v.span * w).toFloat()
                val y = mid - (s.data[i * ch + c] * vZoom).coerceIn(-1f, 1f) * laneH / 2 * 0.92f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                if (dotGap >= 6.dp.toPx()) drawCircle(color, 2.dp.toPx(), Offset(x, y))
            }
            drawPath(path, color, style = Stroke(1.2f * px))
        }
    }
}

/** A picture to draw in a track's row over session frames [start, end) (TWILIGHT's spectrogram). */
class TimelineImage(val trackId: Int, val start: Long, val end: Long, val image: androidx.compose.ui.graphics.ImageBitmap)

/** Samples of a track for the sample zoom: interleaved [data], sample i at session frame firstSession + i·sessionPerSample. */
class TimelineSamples(val trackId: Int, val data: FloatArray, val channels: Int, val firstSession: Double, val sessionPerSample: Double)

/** Views narrower than this (frames) draw samples when a sample source is given. */
const val SAMPLE_SPAN = 6000L

private val NamedMarker = Color(0xFFFFC857)

/** Start and end marker colours: cyan and pink. */
val MarkerStart = Color(0xFF4FD8EB)
val MarkerEnd = Color(0xFFFF6FB5)
private const val MARKER_GAP = 1024L

/**
 * Markers, loop band and playhead. Outside the markers the timeline is dimmed (that part is not played nor exported with
 * "Range: markers"); with Loop on the part between them carries the functional amber. Each marker is a full-height line with a
 * handle at the bottom: a soft rounded tab, lit from above, carrying its letter (S cyan for start, E pink for end) and lying
 * inside the marked range. The playhead is a hairline of plain white with a small cap on the ruler.
 */
private fun DrawScope.drawTransportOverlay(
    m: TextMeasurer, v: Viewport, pos: Long, loopOn: Boolean, marks: FrameRange, duration: Long, gutter: Float, ruler: Float, handle: Float,
) {
    val w = size.width - gutter
    val h = size.height
    if (w <= 1f || duration <= 0L) return
    val px = 1.dp.toPx()
    val xs = gutter + TimelineMath.xOf(v, marks.start, w)
    val xe = gutter + TimelineMath.xOf(v, marks.end, w)
    val x0 = xs.coerceIn(gutter, gutter + w)
    val x1 = xe.coerceIn(gutter, gutter + w)
    if (marks.start > 0 && x0 > gutter) drawRect(Color(0x73000000), Offset(gutter, 0f), Size(x0 - gutter, h))
    if (marks.end < duration && x1 < gutter + w) drawRect(Color(0x73000000), Offset(x1, 0f), Size(gutter + w - x1, h))
    if (loopOn && x1 > x0) drawRect(Aero.Warn.copy(alpha = 0.08f), Offset(x0, 0f), Size(x1 - x0, h))
    val tab = handle * 0.74f
    if (xs in gutter..(gutter + w)) {
        drawLine(MarkerStart.copy(alpha = 0.9f), Offset(xs, 0f), Offset(xs, h), 1.5f * px)
        drawMarkerHandle(m, "S", MarkerStart, Offset(xs, h - tab - 2 * px), tab)
    }
    if (xe in gutter..(gutter + w)) {
        drawLine(MarkerEnd.copy(alpha = 0.9f), Offset(xe, 0f), Offset(xe, h), 1.5f * px)
        drawMarkerHandle(m, "E", MarkerEnd, Offset(xe - tab, h - tab - 2 * px), tab)
    }
    val x = gutter + TimelineMath.xOf(v, pos, w)
    if (x in gutter..(gutter + w)) {
        drawLine(Aero.Playhead, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
        drawCircle(Aero.Playhead, 3.5f * px, Offset(x, ruler / 2))
    }
}

/** Marker letters: small, semibold, in a dark ink that sits softly on the coloured glass of the tab. */
private val MarkerLetter = TextStyle(fontFamily = Aero.sans, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color(0xD90B0F14))

/** One marker handle: a rounded tab with a gentle top-lit gradient, a faint rim and its letter centred. */
private fun DrawScope.drawMarkerHandle(m: TextMeasurer, letter: String, color: Color, topLeft: Offset, size: Float) {
    val r = CornerRadius(size * 0.38f)
    // soft halo so the tab reads on any waveform
    drawRoundRect(color.copy(alpha = 0.22f), topLeft - Offset(1.5f, 1.5f), Size(size + 3f, size + 3f), CornerRadius(r.x + 1.5f))
    drawRoundRect(
        Brush.verticalGradient(listOf(lerp(color, Color.White, 0.28f), color, lerp(color, Color.Black, 0.12f)), topLeft.y, topLeft.y + size),
        topLeft, Size(size, size), r,
    )
    drawRoundRect(Color.White.copy(alpha = 0.30f), topLeft, Size(size, size), r, style = Stroke(0.8f))
    val layout = m.measure(letter, MarkerLetter)
    drawText(layout, topLeft = Offset(topLeft.x + (size - layout.size.width) / 2f, topLeft.y + (size - layout.size.height) / 2f))
}

/**
 * Region edges, fades and the selected region (F2.4). A track that is one whole file shows nothing extra; otherwise each
 * region's edges are marked, its fades drawn as slopes, and the selected region of the selected track tinted.
 */
private fun DrawScope.drawRegions(
    t: TrackModel, sel: Boolean, selectedRegion: Int?, v: Viewport, rate: Int, w: Float, gutter: Float, top: Float, rowH: Float, px: Float,
    liveFades: LongArray? = null,
) {
    if (t.isSingleFile && selectedRegion == null) return
    fun xOfTrack(f: Long) = gutter + TimelineMath.xOf(v, t.offsetFrames + f * rate / max(1, t.sampleRate), w)
    for (r in t.regions) {
        val x0 = xOfTrack(r.offset)
        val x1 = xOfTrack(r.end)
        if (x1 < gutter || x0 > gutter + w) continue
        val a = x0.coerceIn(gutter, gutter + w)
        val b = x1.coerceIn(gutter, gutter + w)
        if (r.id == selectedRegion) {
            drawRect(MarkerStart.copy(alpha = 0.10f), Offset(a, top + 1f), Size(max(1f, b - a), rowH - 2f))
            drawRect(MarkerStart.copy(alpha = 0.55f), Offset(a, top + 1f), Size(max(1f, b - a), rowH - 2f), style = Stroke(px))
        }
        val edge = if (sel) Color(0x8CFFFFFF) else Color(0x4DFFFFFF)
        if (x0 in gutter..(gutter + w)) drawLine(edge, Offset(x0, top + 2f), Offset(x0, top + rowH - 2f), px)
        if (x1 in gutter..(gutter + w)) drawLine(edge, Offset(x1, top + 2f), Offset(x1, top + rowH - 2f), px)
        val fin = if (r.id == selectedRegion && liveFades != null) liveFades[0] else r.fadeIn
        val fout = if (r.id == selectedRegion && liveFades != null) liveFades[1] else r.fadeOut
        if (fin > 0) drawLine(Aero.Warn.copy(alpha = 0.8f), Offset(x0, top + rowH - 2f), Offset(xOfTrack(r.offset + fin), top + 2f), px)
        if (fout > 0) drawLine(Aero.Warn.copy(alpha = 0.8f), Offset(xOfTrack(r.end - fout), top + 2f), Offset(x1, top + rowH - 2f), px)
    }
}

private fun DrawScope.drawWave(
    pyr: PeakSource, sc: WaveScratch, t: TrackModel, v: Viewport, rate: Int, vZoom: Float,
    w: Float, gutter: Float, top: Float, rowH: Float, color: Color,
) {
    val cols = w.toInt().coerceAtLeast(1)
    sc.ensure(cols)
    val buf = sc.buf
    val mins = sc.mins
    val maxs = sc.maxs
    val path = sc.path
    val start = (v.start - t.offsetFrames) * t.sampleRate / rate
    val end = (v.end - t.offsetFrames) * t.sampleRate / rate
    val lanes = if (pyr.channels == 2 && rowH >= 56.dp.toPx()) 2 else 1
    for (lane in 0 until lanes) {
        val laneTop = top + lane * rowH / lanes
        val laneH = rowH / lanes
        path.reset()
        val chans = if (lanes == 2) intArrayOf(lane) else IntArray(pyr.channels) { it }
        var first = true
        for (ch in chans) {
            pyr.query(start, end, cols, ch, buf)
            for (c in 0 until cols) {
                if (first || buf[2 * c] < mins[c]) mins[c] = buf[2 * c]
                if (first || buf[2 * c + 1] > maxs[c]) maxs[c] = buf[2 * c + 1]
            }
            first = false
        }
        for (c in 0 until cols) {
            val x = gutter + c + 0.5f
            val y0 = laneTop + TimelineMath.yOf(maxs[c], laneH, vZoom)
            val y1 = laneTop + TimelineMath.yOf(mins[c], laneH, vZoom)
            path.moveTo(x, y0)
            path.lineTo(x, if (abs(y1 - y0) < 1f) y0 + 1f else y1)
        }
        drawLine(Color(0x1FFFFFFF), Offset(gutter, laneTop + laneH / 2), Offset(gutter + w, laneTop + laneH / 2), 1f)
        drawPath(path, color, style = Stroke(1f))
    }
}
